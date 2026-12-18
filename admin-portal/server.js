#!/usr/bin/env node
'use strict';

const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const os = require('os');
const { ShuttleSeatEngine } = require('./shuttleEngine');
const { CommunityStore } = require('./communityStore');

const PORT = Number(process.env.PORT) || 8080;
const HOST = process.env.HOST || '0.0.0.0';
const MOD_PORT = Number(process.env.MOD_PORT) || 8090;
const MOD_HOST = process.env.MOD_HOST || '0.0.0.0';
const ROOT_DIR = __dirname;
const DATA_FILE = path.join(ROOT_DIR, 'data.json');
const AUTH_FILE = path.join(ROOT_DIR, 'admin-auth.json');
const MODEL_FILE = path.join(ROOT_DIR, 'shuttle-model.json');
const COMMUNITY_FILE = path.join(ROOT_DIR, 'community.json');
const APP_RELEASE_FILE = path.join(ROOT_DIR, 'app-release.json');
const DOWNLOADS_DIR = path.join(ROOT_DIR, 'downloads');
const HTML_FILE = path.join(ROOT_DIR, 'index.html');
const MODERATE_HTML_FILE = path.join(ROOT_DIR, 'moderate.html');
const UPLOADS_DIR = path.join(ROOT_DIR, 'uploads');
const MAX_JSON_BYTES = 12 * 1024 * 1024; // 12 MB (supports multi-photo uploads)
const DEFAULT_H12_LAT = 33.6425;
const DEFAULT_H12_LNG = 72.9910;

const MIME_BY_EXT = {
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.png': 'image/png',
  '.webp': 'image/webp'
};

if (!fs.existsSync(UPLOADS_DIR)) {
  fs.mkdirSync(UPLOADS_DIR, { recursive: true });
}
if (!fs.existsSync(DOWNLOADS_DIR)) {
  fs.mkdirSync(DOWNLOADS_DIR, { recursive: true });
}

const DEFAULT_SMME_DEPARTMENT = {
  id: 'dept_smme',
  shortCode: 'SMME',
  name: 'School of Mechanical & Manufacturing Engineering',
  heroBadge: 'EST. 2008 • NUST H-12 ISLAMABAD',
  heroTitle: 'Welcome to NUST Universe',
  bannerImageUrl: 'drawable:smme',
  stats: [
    { value: '2008', label: 'Founded' },
    { value: '4', label: 'Departments' },
    { value: 'H-12', label: 'East Wing' }
  ],
  storyTitle: 'The Story of SMME',
  storySubtitle: 'Heritage, Innovation & Life at NUST H-12',
  sections: [
    {
      heading: 'Origins & Founding Vision (2008)',
      body: "Established in 2008 at the heart of the National University of Sciences and Technology's flagship H-12 campus in Islamabad, the School of Mechanical and Manufacturing Engineering (SMME) was founded to elevate Pakistan's engineering landscape through precision manufacturing, mechanical design, and applied research."
    }
  ]
};

const shuttleEngine = new ShuttleSeatEngine(MODEL_FILE);
const communityStore = new CommunityStore(COMMUNITY_FILE);

function loadAppReleaseInfo(req) {
  const forwardedProto = String(req.headers['x-forwarded-proto'] || '').split(',')[0].trim();
  const proto = forwardedProto === 'https' ? 'https' : 'http';
  const rawHost = String(req.headers['x-forwarded-host'] || req.headers.host || 'nust.ficer.org').trim();
  const hostHeader = (rawHost === 'ficer.org' || rawHost === 'www.ficer.org') ? 'nust.ficer.org' : rawHost;
  const defaultDownload = `${proto}://${hostHeader}/downloads/latest.apk`;

  let fileCfg = {};
  try {
    if (fs.existsSync(APP_RELEASE_FILE)) {
      fileCfg = JSON.parse(fs.readFileSync(APP_RELEASE_FILE, 'utf8'));
    }
  } catch { /* ignore */ }

  return {
    latestVersionCode: Number(process.env.APP_LATEST_VERSION_CODE || fileCfg.latestVersionCode || 8),
    latestVersionName: String(process.env.APP_LATEST_VERSION_NAME || fileCfg.latestVersionName || '2.1.0'),
    downloadUrl: String(process.env.APP_DOWNLOAD_URL || fileCfg.downloadUrl || defaultDownload),
    releaseNotes: String(
      process.env.APP_RELEASE_NOTES !== undefined
        ? process.env.APP_RELEASE_NOTES
        : (fileCfg.releaseNotes !== undefined ? fileCfg.releaseNotes : '')
    ),
    forceUpdate: Boolean(fileCfg.forceUpdate)
  };
}

function loadStore() {
  const raw = fs.readFileSync(DATA_FILE, 'utf8');
  const parsed = JSON.parse(raw);
  const departments = Array.isArray(parsed.departments) && parsed.departments.length > 0
    ? parsed.departments
    : [DEFAULT_SMME_DEPARTMENT];
  return {
    cafes: Array.isArray(parsed.cafes) ? parsed.cafes : [],
    clubs: Array.isArray(parsed.clubs) ? parsed.clubs : [],
    marcas: Array.isArray(parsed.marcas) ? parsed.marcas : [],
    departments
  };
}

function saveStore(store) {
  const tmpFile = `${DATA_FILE}.tmp`;
  fs.writeFileSync(tmpFile, JSON.stringify(store, null, 2), 'utf8');
  fs.renameSync(tmpFile, DATA_FILE);
}

// --- Secure Admin Feedback Key Verification (env var overrides claimed scrypt hash) ---
function loadSavedAdminAuth() {
  try {
    if (!fs.existsSync(AUTH_FILE)) return null;
    const parsed = JSON.parse(fs.readFileSync(AUTH_FILE, 'utf8'));
    if (parsed && typeof parsed.salt === 'string' && typeof parsed.hash === 'string') {
      return parsed;
    }
  } catch {
    return null;
  }
  return null;
}

function saveAdminKeyHash(rawKey) {
  const trimmed = String(rawKey || '').trim();
  if (trimmed.length < 6) {
    throw new Error('Admin Feedback Key must be at least 6 characters.');
  }
  const salt = crypto.randomBytes(16).toString('hex');
  const hash = crypto.scryptSync(trimmed, salt, 32).toString('hex');
  const tmp = `${AUTH_FILE}.tmp`;
  fs.writeFileSync(tmp, JSON.stringify({ salt, hash, updatedAt: Date.now() }, null, 2), 'utf8');
  fs.renameSync(tmp, AUTH_FILE);
}

function isAdminKeyConfigured() {
  const envKey = String(process.env.ADMIN_FEEDBACK_KEY || '').trim();
  if (envKey.length > 0) return { configured: true, source: 'env' };
  const saved = loadSavedAdminAuth();
  if (saved) return { configured: true, source: 'local-hash' };
  return { configured: false, source: 'none' };
}

function verifyAdminKeyHeader(req) {
  const provided = String(req.headers['x-admin-key'] || '').trim();
  if (!provided) return false;

  const envKey = String(process.env.ADMIN_FEEDBACK_KEY || '').trim();
  if (envKey.length > 0) {
    const a = Buffer.from(provided, 'utf8');
    const b = Buffer.from(envKey, 'utf8');
    return a.length === b.length && crypto.timingSafeEqual(a, b);
  }

  const saved = loadSavedAdminAuth();
  if (!saved) return false;
  const derived = crypto.scryptSync(provided, saved.salt, 32);
  const expected = Buffer.from(saved.hash, 'hex');
  return derived.length === expected.length && crypto.timingSafeEqual(derived, expected);
}

function isProxiedRequest(req) {
  return Boolean(
    req.headers['cf-connecting-ip'] ||
    req.headers['cf-ray'] ||
    req.headers['x-forwarded-for'] ||
    req.headers.forwarded
  );
}

function extractClientIp(req) {
  const raw = String(req.socket?.remoteAddress || '').trim();
  return raw.startsWith('::ffff:') ? raw.slice(7) : raw;
}

function isPrivateLanOrVpnIp(ip) {
  if (!ip) return false;
  if (ip === '127.0.0.1' || ip === '::1') return true;
  // IPv6 ULA (fc00::/7) or link-local (fe80::/10)
  const lower = ip.toLowerCase();
  if (lower.startsWith('fc') || lower.startsWith('fd') || lower.startsWith('fe80:')) {
    return true;
  }
  const parts = ip.split('.').map((n) => Number(n));
  if (parts.length !== 4 || parts.some((n) => !Number.isInteger(n) || n < 0 || n > 255)) {
    return false;
  }
  const [a, b] = parts;
  if (a === 127) return true;                          // 127.0.0.0/8 loopback
  if (a === 10) return true;                           // 10.0.0.0/8 VPN / private
  if (a === 192 && b === 168) return true;             // 192.168.0.0/16 LAN / OpenWrt
  if (a === 172 && b >= 16 && b <= 31) return true;    // 172.16.0.0/12 VPN / private
  if (a === 100 && b >= 64 && b <= 127) return true;   // 100.64.0.0/10 Tailscale / WireGuard CGNAT
  return false;
}

function isPrivateLanOrVpnRequest(req) {
  if (isProxiedRequest(req)) return false;
  return isPrivateLanOrVpnIp(extractClientIp(req));
}

// Brute-force protection for the private Moderation Web UI
const MOD_MAX_AUTH_FAILURES = 8;
const MOD_LOCKOUT_WINDOW_MS = 15 * 60 * 1000;
const modAuthFailures = new Map();

function checkModRateLimit(ip) {
  const now = Date.now();
  const list = (modAuthFailures.get(ip) || []).filter((ts) => now - ts < MOD_LOCKOUT_WINDOW_MS);
  if (list.length === 0) modAuthFailures.delete(ip);
  else modAuthFailures.set(ip, list);
  return list.length < MOD_MAX_AUTH_FAILURES;
}

function recordModAuthFailure(ip) {
  const now = Date.now();
  const list = (modAuthFailures.get(ip) || []).filter((ts) => now - ts < MOD_LOCKOUT_WINDOW_MS);
  list.push(now);
  modAuthFailures.set(ip, list);
}

function clearModAuthFailures(ip) {
  modAuthFailures.delete(ip);
}

function isLoopbackRequest(req) {
  // Never treat Cloudflare Tunnel / reverse-proxied requests as trusted localhost
  if (
    process.env.ADMIN_FEEDBACK_KEY ||
    req.headers['x-forwarded-for'] ||
    req.headers['cf-connecting-ip']
  ) {
    return false;
  }
  const addr = req.socket?.remoteAddress || '';
  return addr === '127.0.0.1' || addr === '::1' || addr === '::ffff:127.0.0.1';
}

function isAuthorizedAdminRequest(req) {
  // Local laptop access stays password-free when running locally; remote cloud access requires valid X-Admin-Key
  if (isLoopbackRequest(req)) return true;
  return verifyAdminKeyHeader(req);
}

function sendJson(res, statusCode, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(statusCode, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store'
  });
  res.end(body);
}

function sendError(res, statusCode, message) {
  sendJson(res, statusCode, { error: message });
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > MAX_JSON_BYTES) {
        reject(new Error('Request payload too large'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (chunks.length === 0) {
        resolve({});
        return;
      }
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString('utf8')));
      } catch {
        reject(new Error('Invalid JSON payload'));
      }
    });
    req.on('error', reject);
  });
}

function makeId(prefix) {
  return `${prefix}_${crypto.randomBytes(5).toString('hex')}`;
}

function clampScore(value, fallback = 4.2) {
  const n = Number(value);
  if (!Number.isFinite(n)) return fallback;
  return Math.round(Math.min(5, Math.max(1, n)) * 10) / 10;
}

function sanitizeImageRef(raw) {
  const val = String(raw || '').trim();
  if (!val) return '';
  if (
    val.startsWith('http://') ||
    val.startsWith('https://') ||
    val.startsWith('/uploads/') ||
    val.startsWith('drawable:')
  ) {
    return val;
  }
  return '';
}

function sanitizeOptionalUrl(raw) {
  const val = String(raw || '').trim();
  if (!val) return null;
  if (val.startsWith('http://') || val.startsWith('https://')) {
    return val;
  }
  return null;
}

function resolvePublicImageUrl(ref, req, fallback = '') {
  if (!ref || String(ref).startsWith('drawable:')) return fallback;
  if (ref.startsWith('/uploads/')) {
    const forwardedProto = String(req.headers['x-forwarded-proto'] || '').split(',')[0].trim();
    const proto = forwardedProto === 'https' ? 'https' : 'http';
    const hostHeader = req.headers['x-forwarded-host'] || req.headers.host || `127.0.0.1:${PORT}`;
    return `${proto}://${hostHeader}${ref}`;
  }
  return ref;
}

function saveBase64Upload(rawName, dataBase64) {
  const ext = path.extname(String(rawName || 'photo.jpg')).toLowerCase() || '.jpg';
  if (!MIME_BY_EXT[ext]) {
    throw new Error('Allowed image types: .jpg, .jpeg, .png, .webp');
  }
  const b64 = String(dataBase64 || '').replace(/^data:[^;]+;base64,/, '');
  if (!b64) throw new Error('Missing image data');
  const buffer = Buffer.from(b64, 'base64');
  if (buffer.length === 0 || buffer.length > 4 * 1024 * 1024) {
    throw new Error('Image must be under 4 MB');
  }
  const generatedName = `${crypto.randomBytes(8).toString('hex')}${ext}`;
  const destPath = path.resolve(UPLOADS_DIR, generatedName);
  if (!destPath.startsWith(UPLOADS_DIR + path.sep)) {
    throw new Error('Invalid upload path');
  }
  fs.writeFileSync(destPath, buffer);
  return `/uploads/${generatedName}`;
}

function formatNow() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function makeAcronym(name) {
  const words = name.trim().split(/\s+/).filter(Boolean);
  if (words.length >= 2) {
    return words.map((w) => w[0]).join('').slice(0, 5).toUpperCase();
  }
  return name.replace(/[^a-zA-Z0-9]/g, '').slice(0, 4).toUpperCase() || 'NUST';
}

function parseBulkMenuLines(rawText, defaultCategory) {
  const lines = String(rawText || '').split(/\r?\n/);
  const items = [];
  let currentCategory = String(defaultCategory || 'Menu').trim() || 'Menu';

  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line) continue;

    const bracketCat = line.match(/^\[(.+)\]$/);
    if (bracketCat) {
      currentCategory = bracketCat[1].trim();
      continue;
    }
    if (line.endsWith(':') && !/\d/.test(line)) {
      currentCategory = line.slice(0, -1).trim();
      continue;
    }

    if (line.includes('|')) {
      const parts = line.split('|').map((s) => s.trim());
      if (parts.length >= 3) {
        const price = parseInt(parts[2].replace(/[^\d]/g, ''), 10);
        if (parts[1] && Number.isInteger(price) && price > 0) {
          items.push({
            id: makeId('item'),
            category: parts[0] || currentCategory,
            itemName: parts[1],
            pricePkr: price,
            isAvailable: true,
            testerNote: parts[3] || ''
          });
          continue;
        }
      }
    }

    const match = line.match(/^(.+?)[\s,\-–—:=]+(?:PKR|Rs\.?)?\s*(\d{2,6})\s*$/i);
    if (match) {
      const itemName = match[1].trim();
      const price = parseInt(match[2], 10);
      if (itemName && Number.isInteger(price) && price > 0) {
        items.push({
          id: makeId('item'),
          category: currentCategory,
          itemName,
          pricePkr: price,
          isAvailable: true,
          testerNote: ''
        });
      }
    }
  }
  return items;
}

function sanitizeStats(rawStats, fallbackStats) {
  if (!Array.isArray(rawStats)) return fallbackStats;
  const cleaned = rawStats
    .filter((s) => s && typeof s === 'object')
    .map((s) => ({
      value: String(s.value || '').trim().slice(0, 24),
      label: String(s.label || '').trim().slice(0, 32)
    }))
    .filter((s) => s.value || s.label)
    .slice(0, 4);
  return cleaned.length > 0 ? cleaned : fallbackStats;
}

function sanitizeSections(rawSections, fallbackSections) {
  if (!Array.isArray(rawSections)) return fallbackSections;
  const cleaned = rawSections
    .filter((s) => s && typeof s === 'object')
    .map((s) => ({
      heading: String(s.heading || '').trim().slice(0, 120),
      body: String(s.body || '').trim().slice(0, 2400)
    }))
    .filter((s) => s.heading || s.body)
    .slice(0, 10);
  return cleaned.length > 0 ? cleaned : fallbackSections;
}

function serveUploadedFile(req, res, encodedName) {
  const safeName = path.basename(decodeURIComponent(encodedName));
  const resolved = path.resolve(UPLOADS_DIR, safeName);
  if (!resolved.startsWith(UPLOADS_DIR + path.sep)) {
    return sendError(res, 403, 'Forbidden path');
  }
  const ext = path.extname(resolved).toLowerCase();
  const contentType = MIME_BY_EXT[ext];
  if (!contentType || !fs.existsSync(resolved)) {
    return sendError(res, 404, 'File not found');
  }
  res.writeHead(200, { 'Content-Type': contentType, 'Cache-Control': 'public, max-age=3600' });
  fs.createReadStream(resolved).pipe(res);
}

function sendHtml(res, statusCode, html) {
  res.writeHead(statusCode, {
    'Content-Type': 'text/html; charset=utf-8',
    'Cache-Control': 'public, max-age=300'
  });
  res.end(html);
}

const PRIVACY_POLICY_HTML = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Privacy Policy — NUST Universe</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; max-width: 760px; margin: 36px auto; padding: 0 20px 60px; color: #0B2A32; background: #F5F9F9; line-height: 1.6; }
    h1 { color: #0B3B45; margin-bottom: 4px; }
    h2 { color: #0D5E6E; margin-top: 26px; font-size: 18px; }
    .meta { color: #527077; font-size: 13px; margin-bottom: 24px; }
    .card { background: #fff; border: 1px solid #D5E5E3; border-radius: 12px; padding: 20px 24px; }
    a { color: #0D5E6E; }
  </style>
</head>
<body>
  <div class="card">
    <h1>Privacy Policy — NUST Universe</h1>
    <div class="meta">Package / Bundle ID: <code>org.ficer.nustuniverse</code> · Effective December 2026</div>
    <p>NUST Universe is an independent, unofficial campus utility and community app built for NUST students and faculty. It is not affiliated with or endorsed by NUST.</p>
    <h2>1. Information We Collect</h2>
    <ul>
      <li><strong>NUST Email Address:</strong> Collected only when you sign in to Community features. We store a one-way cryptographic SHA-256 hash and a masked version (e.g. <code>abc***@student.nust.edu.pk</code>) for passwordless OTP verification, 1-account-per-user enforcement, and moderation. Your full email is never shown publicly.</li>
      <li><strong>User Profile &amp; Community Content:</strong> Your chosen public username (<code>u/handle</code>), department tag, optional bio, posts, photos you choose to upload, comments, reactions, cafe reviews, reports, and blocked user list.</li>
      <li><strong>Optional Location (While In Use):</strong> Used solely on-device in the Shuttles tab to display your position on the campus map and calculate shuttle distance/direction. Your location is never uploaded to our servers, stored, or shared with third parties.</li>
    </ul>
    <h2>2. How We Use Information</h2>
    <p>We use your data strictly to authenticate NUST members via one-time email codes (delivered via Resend), display community discussions and trusted cafe reviews, enforce community safety (moderation, blocking, and reporting), and keep the app reliable. We never sell user data or run third-party ad trackers.</p>
    <h2>3. User Safety, Blocking &amp; Moderation</h2>
    <p>Users can report objectionable posts (3 unique reports automatically hide a post pending review) and immediately block any user to hide their posts and comments. New accounts' first 2 posts undergo human moderation.</p>
    <h2>4. Data Retention &amp; Account Deletion</h2>
    <p>You can permanently delete your account at any time in the app (<strong>Profile → Delete</strong>) or via our <a href="/delete-account">Account Deletion page</a>. Deleting your account immediately revokes active sessions and removes your profile; authored content is anonymized to <code>[deleted]</code>. One-way hashes of permanently banned emails may be retained solely to prevent ban evasion.</p>
    <h2>5. Contact</h2>
    <p>Questions or privacy requests: <a href="https://github.com/Abdullahout">github.com/Abdullahout</a> or email <code>privacy@ficer.org</code>.</p>
  </div>
</body>
</html>`;

const DELETE_ACCOUNT_HTML = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Delete Account — NUST Universe</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; max-width: 720px; margin: 36px auto; padding: 0 20px 60px; color: #0B2A32; background: #F5F9F9; line-height: 1.6; }
    h1 { color: #0B3B45; margin-bottom: 4px; }
    h2 { color: #0D5E6E; margin-top: 22px; font-size: 17px; }
    .meta { color: #527077; font-size: 13px; margin-bottom: 20px; }
    .card { background: #fff; border: 1px solid #D5E5E3; border-radius: 12px; padding: 20px 24px; }
    a { color: #0D5E6E; }
  </style>
</head>
<body>
  <div class="card">
    <h1>Delete Your NUST Universe Account</h1>
    <div class="meta">App: NUST Universe (<code>org.ficer.nustuniverse</code>)</div>
    <h2>Option 1 — Instant In-App Deletion (Recommended)</h2>
    <ol>
      <li>Open <strong>NUST Universe</strong> and go to the <strong>Profile</strong> tab.</li>
      <li>Tap <strong>Delete</strong> and confirm.</li>
    </ol>
    <p>Your login sessions are immediately revoked and your account profile is permanently removed.</p>
    <h2>Option 2 — Request Deletion by Email</h2>
    <p>If you no longer have access to the app, send an email from your registered NUST email address to <strong>privacy@ficer.org</strong> with the subject <code>Delete NUST Universe Account</code>. Requests are processed within 7 days.</p>
    <h2>What Data Is Deleted vs. Retained</h2>
    <ul>
      <li><strong>Deleted immediately:</strong> Active session tokens, your profile record (username, department, bio, blocked list), and any pending OTP codes.</li>
      <li><strong>Anonymized:</strong> Past public posts or comments have their author handle replaced with <code>[deleted]</code>.</li>
      <li><strong>Retained only if banned:</strong> A one-way SHA-256 hash of permanently suspended emails may be kept solely to prevent abuse.</li>
    </ul>
    <p><a href="/privacy">View Privacy Policy</a></p>
  </div>
</body>
</html>`;

const server = http.createServer(async (req, res) => {
  try {
    const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
    const pathname = url.pathname;
    const method = req.method || 'GET';

    // ==================== PUBLIC POLICY & HEALTH ENDPOINTS ====================
    if (method === 'GET' && pathname === '/privacy') {
      return sendHtml(res, 200, PRIVACY_POLICY_HTML);
    }

    if (method === 'GET' && pathname === '/delete-account') {
      return sendHtml(res, 200, DELETE_ACCOUNT_HTML);
    }

    if (method === 'GET' && pathname === '/health') {
      return sendJson(res, 200, {
        ok: true,
        service: 'nust-universe-backend',
        shuttleFeedMode: shuttleEngine.feedMode,
        lastTelemetryAt: shuttleEngine.lastTelemetryAt
      });
    }

    if (method === 'GET' && pathname === '/cafes') {
      const store = loadStore();
      const response = store.cafes.map((cafe) => {
        const rating = communityStore.getCafeRatingSummary(cafe.id);
        return {
          ...cafe,
          overallRating: rating.overallRating,
          tasteScore: rating.tasteScore,
          hygieneScore: rating.hygieneScore,
          valueScore: rating.valueScore,
          reviewCount: rating.reviewCount,
          verifiedBy: '',
          lastVerifiedDate: '',
          reviewSummary: '',
          bannerImageUrl: resolvePublicImageUrl(cafe.bannerImageUrl || '', req, '')
        };
      });
      return sendJson(res, 200, response);
    }

    const cafeReviewsMatch = pathname.match(/^\/api\/cafes\/([^/]+)\/reviews$/);
    if (method === 'GET' && cafeReviewsMatch) {
      const auth = communityStore.authenticateBearer(req);
      const cafeId = decodeURIComponent(cafeReviewsMatch[1]);
      return sendJson(
        res,
        200,
        communityStore.getCafeReviews(cafeId, auth?.user?.id || null, auth?.user?.blockedUserIds || [])
      );
    }

    if (method === 'POST' && cafeReviewsMatch) {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      const cafeId = decodeURIComponent(cafeReviewsMatch[1]);
      const body = await readJsonBody(req);
      return sendJson(res, 201, communityStore.upsertCafeReview(auth.user, cafeId, body));
    }

    const cafeReviewDeleteMatch = pathname.match(/^\/api\/cafes\/([^/]+)\/reviews\/([^/]+)$/);
    if (method === 'DELETE' && cafeReviewDeleteMatch) {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      return sendJson(
        res,
        200,
        communityStore.deleteCafeReview(
          auth.user,
          decodeURIComponent(cafeReviewDeleteMatch[1]),
          decodeURIComponent(cafeReviewDeleteMatch[2])
        )
      );
    }

    if (method === 'GET' && pathname === '/clubs') {
      const store = loadStore();
      return sendJson(res, 200, store.clubs);
    }

    if (method === 'GET' && pathname === '/marcas') {
      const store = loadStore();
      const response = store.marcas.map((spot) => ({
        ...spot,
        photoUrls: (spot.photoUrls || [])
          .map((u) => resolvePublicImageUrl(u, req, ''))
          .filter(Boolean)
      }));
      return sendJson(res, 200, response);
    }

    if (method === 'GET' && (pathname === '/home' || pathname === '/departments')) {
      const store = loadStore();
      const departments = store.departments.map((dept) => ({
        ...dept,
        bannerImageUrl: resolvePublicImageUrl(dept.bannerImageUrl || '', req, '')
      }));
      return sendJson(res, 200, departments);
    }

    if (method === 'GET' && pathname === '/api/shuttles/predictions') {
      return sendJson(res, 200, shuttleEngine.getPublicPredictionsPayload());
    }

    if (method === 'GET' && pathname === '/api/app-version') {
      return sendJson(res, 200, loadAppReleaseInfo(req));
    }

    if (method === 'GET' && pathname === '/downloads/latest.apk') {
      const apkPath = path.join(DOWNLOADS_DIR, 'latest.apk');
      if (!fs.existsSync(apkPath)) {
        return sendError(res, 404, 'No APK uploaded to downloads/latest.apk yet.');
      }
      const stat = fs.statSync(apkPath);
      res.writeHead(200, {
        'Content-Type': 'application/vnd.android.package-archive',
        'Content-Disposition': 'attachment; filename="NUST-Universe-latest.apk"',
        'Content-Length': stat.size,
        'Cache-Control': 'no-store'
      });
      fs.createReadStream(apkPath).pipe(res);
      return;
    }

    // ==================== PASSWORDLESS STUDENT AUTH (@...edu.pk) ====================
    if (method === 'POST' && pathname === '/api/auth/request-otp') {
      const body = await readJsonBody(req);
      const result = await communityStore.requestOtp(body.email);
      return sendJson(res, 200, result);
    }

    if (method === 'POST' && pathname === '/api/auth/verify-otp') {
      const body = await readJsonBody(req);
      const result = communityStore.verifyOtp(body);
      return sendJson(res, 200, result);
    }

    if (method === 'GET' && pathname === '/api/auth/me') {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      return sendJson(res, 200, communityStore.getProfileBundle(auth.user));
    }

    if (method === 'PATCH' && pathname === '/api/auth/profile') {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      const body = await readJsonBody(req);
      return sendJson(res, 200, { ok: true, user: communityStore.updateProfile(auth.user, body) });
    }

    if (method === 'POST' && pathname === '/api/auth/logout') {
      const auth = communityStore.authenticateBearer(req);
      if (auth) communityStore.logout(auth.session);
      return sendJson(res, 200, { ok: true });
    }

    if (method === 'DELETE' && pathname === '/api/auth/account') {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      communityStore.deleteAccount(auth.user);
      return sendJson(res, 200, { ok: true, message: 'Account deleted.' });
    }

    // ==================== BLOCK / UNBLOCK USER (UGC SAFETY) ====================
    if (method === 'POST' && pathname === '/api/users/block') {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      const body = await readJsonBody(req);
      return sendJson(res, 200, communityStore.blockUser(auth.user, body.userId));
    }

    const unblockUserMatch = pathname.match(/^\/api\/users\/block\/([^/]+)$/);
    if (method === 'DELETE' && unblockUserMatch) {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      return sendJson(res, 200, communityStore.unblockUser(auth.user, decodeURIComponent(unblockUserMatch[1])));
    }

    // ==================== NUSTIANS-ONLY REDDIT COMMUNITY BOARDS ====================
    const resolveCommunityImg = (u) => resolvePublicImageUrl(u, req, '');

    if (method === 'GET' && pathname === '/api/communities') {
      return sendJson(res, 200, communityStore.listCommunities());
    }

    if (method === 'GET' && pathname === '/api/posts') {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      const communityId = url.searchParams.get('community') || 'NUST';
      const sort = url.searchParams.get('sort') || 'hot';
      const posts = communityStore.listPosts({
        communityId,
        sort,
        viewerUserId: auth.user.id,
        blockedUserIds: auth.user.blockedUserIds || [],
        resolveImg: resolveCommunityImg
      });
      return sendJson(res, 200, {
        communityId: communityId.toUpperCase(),
        sort,
        posts
      });
    }

    if (method === 'POST' && pathname === '/api/posts') {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in with your NUST email.');
      const body = await readJsonBody(req);
      let imageUrl = '';
      if (body.imageBase64) {
        imageUrl = saveBase64Upload(body.imageFilename || 'post.jpg', body.imageBase64);
      }
      const created = communityStore.createPost(auth.user, {
        communityId: body.communityId,
        flair: body.flair,
        title: body.title,
        body: body.body,
        imageUrl
      });
      if (created.post && created.post.imageUrl) {
        created.post.imageUrl = resolveCommunityImg(created.post.imageUrl);
      }
      return sendJson(res, 201, created);
    }

    const postReactMatch = pathname.match(/^\/api\/posts\/([^/]+)\/react$/);
    if (method === 'POST' && postReactMatch) {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in with your NUST email.');
      const body = await readJsonBody(req);
      const updated = communityStore.toggleReaction(auth.user, decodeURIComponent(postReactMatch[1]), body.reaction);
      if (updated.imageUrl) updated.imageUrl = resolveCommunityImg(updated.imageUrl);
      return sendJson(res, 200, { ok: true, post: updated });
    }

    const postCommentsMatch = pathname.match(/^\/api\/posts\/([^/]+)\/comments$/);
    if (method === 'POST' && postCommentsMatch) {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in with your NUST email.');
      const body = await readJsonBody(req);
      const comment = communityStore.addComment(auth.user, decodeURIComponent(postCommentsMatch[1]), body);
      return sendJson(res, 201, { ok: true, comment });
    }

    const postReportMatch = pathname.match(/^\/api\/posts\/([^/]+)\/report$/);
    if (method === 'POST' && postReportMatch) {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required to report posts.');
      const body = await readJsonBody(req);
      const result = communityStore.reportPost(auth.user, decodeURIComponent(postReportMatch[1]), body.reason);
      return sendJson(res, 200, result);
    }

    const postIdMatch = pathname.match(/^\/api\/posts\/([^/]+)$/);
    if (method === 'GET' && postIdMatch) {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      const detail = communityStore.getPostDetail(
        decodeURIComponent(postIdMatch[1]),
        auth.user.id,
        resolveCommunityImg,
        auth.user.blockedUserIds || []
      );
      return sendJson(res, 200, detail);
    }

    if (method === 'DELETE' && postIdMatch) {
      const auth = communityStore.authenticateBearer(req);
      if (!auth) return sendError(res, 401, 'Sign in required.');
      return sendJson(res, 200, communityStore.deletePost(auth.user, decodeURIComponent(postIdMatch[1])));
    }

    if (method === 'GET' && pathname.startsWith('/uploads/')) {
      const filePart = pathname.slice('/uploads/'.length);
      return serveUploadedFile(req, res, filePart);
    }

    // ==================== ADMIN-ONLY SHUTTLE FEEDBACK ENDPOINT ====================
    if (method === 'POST' && pathname === '/api/shuttles/feedback') {
      const keyState = isAdminKeyConfigured();
      if (!isLoopbackRequest(req)) {
        if (!keyState.configured) {
          return sendError(
            res,
            403,
            'Admin Feedback Key is not configured on the server yet. Set ADMIN_FEEDBACK_KEY env var or set it in the Admin Web Portal.'
          );
        }
        if (!verifyAdminKeyHeader(req)) {
          return sendError(res, 403, 'Invalid or missing X-Admin-Key. Only the verified Admin App can submit seat feedback.');
        }
      }
      const body = await readJsonBody(req);
      const result = shuttleEngine.recordAdminFeedback({
        shuttleId: body.shuttleId,
        busNumber: body.busNumber,
        occupancyLevel: body.occupancyLevel,
        note: body.note
      });
      return sendJson(res, 201, result);
    }

    // ==================== ADMIN WEB PORTAL & WRITE ROUTES ====================
    // Local laptop works password-free; remote cloud admin calls require X-Admin-Key
    if (method === 'GET' && (pathname === '/' || pathname === '/index.html')) {
      if (!isLoopbackRequest(req) && !isAdminKeyConfigured().configured) {
        return sendError(res, 403, 'Set ADMIN_FEEDBACK_KEY on your cloud host to access the admin portal remotely.');
      }
      const html = fs.readFileSync(HTML_FILE, 'utf8');
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store' });
      res.end(html);
      return;
    }

    if (!isAuthorizedAdminRequest(req)) {
      return sendError(
        res,
        403,
        'Admin editing endpoints require localhost access or a valid X-Admin-Key header.'
      );
    }

    if (method === 'GET' && pathname === '/admin/data') {
      const store = loadStore();
      return sendJson(res, 200, {
        ...store,
        adminKeyStatus: isAdminKeyConfigured(),
        shuttleLive: shuttleEngine.getPublicPredictionsPayload(),
        shuttleModel: shuttleEngine.getModelSummary()
      });
    }

    if (method === 'POST' && pathname === '/admin/auth/set-key') {
      const body = await readJsonBody(req);
      saveAdminKeyHash(body.adminKey);
      return sendJson(res, 200, { ok: true, adminKeyStatus: isAdminKeyConfigured() });
    }

    if (method === 'POST' && pathname === '/admin/shuttles/reset-model') {
      const summary = shuttleEngine.resetModel();
      return sendJson(res, 200, { ok: true, shuttleModel: summary });
    }

    // ==================== COMMUNITY MODERATION ADMIN ROUTES ====================
    // Block Cloudflare-proxied public requests from reaching moderation endpoints on port 8080
    if (pathname.startsWith('/admin/community/') && !isPrivateLanOrVpnRequest(req)) {
      return sendError(
        res,
        403,
        `Post moderation is restricted to the private LAN/VPN portal (http://192.168.18.74:${MOD_PORT}).`
      );
    }

    if (method === 'GET' && pathname === '/admin/community/queue') {
      return sendJson(res, 200, communityStore.getModerationOverview(resolveCommunityImg));
    }

    const modPostMatch = pathname.match(/^\/admin\/community\/posts\/([^/]+)\/moderate$/);
    if (method === 'POST' && modPostMatch) {
      const body = await readJsonBody(req);
      return sendJson(res, 200, communityStore.moderatePost(decodeURIComponent(modPostMatch[1]), body.action));
    }

    const modUserMatch = pathname.match(/^\/admin\/community\/users\/([^/]+)\/trust$/);
    if (method === 'POST' && modUserMatch) {
      const body = await readJsonBody(req);
      return sendJson(res, 200, communityStore.setUserTrust(decodeURIComponent(modUserMatch[1]), body.tier));
    }

    // List all uploaded media files (for the Photo Library picker & cleanup)
    if (method === 'GET' && pathname === '/admin/uploads') {
      const files = fs.readdirSync(UPLOADS_DIR)
        .filter((name) => Boolean(MIME_BY_EXT[path.extname(name).toLowerCase()]))
        .map((name) => {
          const full = path.join(UPLOADS_DIR, name);
          const st = fs.statSync(full);
          return {
            filename: name,
            url: `/uploads/${name}`,
            sizeBytes: st.size,
            modifiedAt: st.mtimeMs
          };
        })
        .sort((a, b) => b.modifiedAt - a.modifiedAt);
      return sendJson(res, 200, { files });
    }

    const deleteUploadMatch = pathname.match(/^\/admin\/uploads\/([^/]+)$/);
    if (method === 'DELETE' && deleteUploadMatch) {
      const safeName = path.basename(decodeURIComponent(deleteUploadMatch[1]));
      const target = path.resolve(UPLOADS_DIR, safeName);
      if (!target.startsWith(UPLOADS_DIR + path.sep)) {
        return sendError(res, 403, 'Invalid path');
      }
      if (fs.existsSync(target)) {
        fs.unlinkSync(target);
      }
      return sendJson(res, 200, { ok: true });
    }

    // Reorder or sort top-level collections (cafes, marcas, clubs, departments)
    if (method === 'POST' && pathname === '/admin/reorder') {
      const body = await readJsonBody(req);
      const collection = String(body.collection || '');
      if (!['cafes', 'marcas', 'clubs', 'departments'].includes(collection)) {
        return sendError(res, 400, 'Invalid collection');
      }
      const store = loadStore();
      const list = store[collection] || [];
      if (Array.isArray(body.ids) && body.ids.length > 0) {
        const byId = new Map(list.map((item) => [item.id, item]));
        const next = [];
        for (const id of body.ids) {
          if (byId.has(id)) {
            next.push(byId.get(id));
            byId.delete(id);
          }
        }
        for (const rem of byId.values()) next.push(rem);
        store[collection] = next;
      } else if (body.sortBy === 'name_asc') {
        store[collection] = [...list].sort((a, b) => String(a.name || '').localeCompare(String(b.name || '')));
      } else if (body.sortBy === 'name_desc') {
        store[collection] = [...list].sort((a, b) => String(b.name || '').localeCompare(String(a.name || '')));
      }
      saveStore(store);
      return sendJson(res, 200, { ok: true, count: store[collection].length });
    }

    // Upload a local image file (sent as JSON { filename, dataBase64 })
    if (method === 'POST' && pathname === '/admin/upload') {
      const body = await readJsonBody(req);
      const rawName = String(body.filename || 'photo.jpg');
      const ext = path.extname(rawName).toLowerCase() || '.jpg';
      if (!MIME_BY_EXT[ext]) {
        return sendError(res, 400, 'Allowed image types: .jpg, .jpeg, .png, .webp');
      }
      const b64 = String(body.dataBase64 || '').replace(/^data:[^;]+;base64,/, '');
      if (!b64) return sendError(res, 400, 'Missing image data');
      const buffer = Buffer.from(b64, 'base64');
      if (buffer.length === 0 || buffer.length > 8 * 1024 * 1024) {
        return sendError(res, 400, 'Image must be between 1 byte and 8 MB');
      }
      const generatedName = `${crypto.randomBytes(8).toString('hex')}${ext}`;
      const destPath = path.resolve(UPLOADS_DIR, generatedName);
      if (!destPath.startsWith(UPLOADS_DIR + path.sep)) {
        return sendError(res, 403, 'Invalid upload path');
      }
      fs.writeFileSync(destPath, buffer);
      return sendJson(res, 201, { url: `/uploads/${generatedName}` });
    }

    // ==================== DEPARTMENTS (EDITABLE HOME TAB) ====================
    if (method === 'POST' && pathname === '/admin/departments') {
      const body = await readJsonBody(req);
      const store = loadStore();
      const id = String(body.id || '').trim() || makeId('dept');
      const existingIdx = store.departments.findIndex((d) => d.id === id);
      const prev = existingIdx >= 0 ? store.departments[existingIdx] : null;

      const name = String(body.name !== undefined ? body.name : (prev?.name || '')).trim();
      if (!name) return sendError(res, 400, 'Department full name is required');

      const shortCode = String(body.shortCode !== undefined ? body.shortCode : (prev?.shortCode || makeAcronym(name))).trim().toUpperCase() || makeAcronym(name);
      const bannerRef = body.bannerImageUrl !== undefined
        ? (sanitizeImageRef(body.bannerImageUrl) || 'drawable:smme')
        : (prev?.bannerImageUrl || 'drawable:smme');

      const defaultStats = [
        { value: 'NUST', label: 'H-12' },
        { value: shortCode, label: 'School' },
        { value: 'Islamabad', label: 'Campus' }
      ];
      const defaultSections = [
        {
          heading: `About ${shortCode}`,
          body: `${name} is part of the National University of Sciences and Technology (NUST) H-12 campus in Islamabad.`
        }
      ];

      const updatedDept = {
        id,
        shortCode,
        name,
        heroBadge: String(body.heroBadge !== undefined ? body.heroBadge : (prev?.heroBadge || `${shortCode} • NUST H-12 ISLAMABAD`)).trim() || `${shortCode} • NUST H-12`,
        heroTitle: String(body.heroTitle !== undefined ? body.heroTitle : (prev?.heroTitle || 'Welcome to NUST Universe')).trim() || 'Welcome to NUST Universe',
        bannerImageUrl: bannerRef,
        stats: sanitizeStats(body.stats, prev?.stats || defaultStats),
        storyTitle: String(body.storyTitle !== undefined ? body.storyTitle : (prev?.storyTitle || `The Story of ${shortCode}`)).trim() || `The Story of ${shortCode}`,
        storySubtitle: String(body.storySubtitle !== undefined ? body.storySubtitle : (prev?.storySubtitle || 'Heritage, Academics & Life at NUST H-12')).trim(),
        sections: sanitizeSections(body.sections, prev?.sections || defaultSections)
      };

      if (existingIdx >= 0) store.departments[existingIdx] = updatedDept;
      else store.departments.push(updatedDept);

      saveStore(store);
      return sendJson(res, 200, updatedDept);
    }

    const deptPhotoMatch = pathname.match(/^\/admin\/departments\/([^/]+)\/photo$/);
    if (method === 'POST' && deptPhotoMatch) {
      const deptId = decodeURIComponent(deptPhotoMatch[1]);
      const body = await readJsonBody(req);
      const ref = body.bannerImageUrl === '' ? '' : sanitizeImageRef(body.bannerImageUrl);
      if (body.bannerImageUrl !== '' && !ref) return sendError(res, 400, 'Valid image URL is required');
      const store = loadStore();
      const dept = store.departments.find((d) => d.id === deptId);
      if (!dept) return sendError(res, 404, 'Department not found');
      dept.bannerImageUrl = ref;
      saveStore(store);
      return sendJson(res, 200, dept);
    }

    const deleteDeptMatch = pathname.match(/^\/admin\/departments\/([^/]+)$/);
    if (method === 'DELETE' && deleteDeptMatch) {
      const deptId = decodeURIComponent(deleteDeptMatch[1]);
      const store = loadStore();
      if (store.departments.length <= 1) {
        return sendError(res, 400, 'At least one department must remain on the Home tab.');
      }
      store.departments = store.departments.filter((d) => d.id !== deptId);
      saveStore(store);
      return sendJson(res, 200, { ok: true });
    }

    // ==================== CAFES ====================
    if (method === 'POST' && pathname === '/admin/cafes') {
      const body = await readJsonBody(req);
      const store = loadStore();
      const id = String(body.id || '').trim() || makeId('cafe');
      const existingIdx = store.cafes.findIndex((c) => c.id === id);
      const prev = existingIdx >= 0 ? store.cafes[existingIdx] : null;

      const name = String(body.name !== undefined ? body.name : (prev?.name || '')).trim();
      if (!name) return sendError(res, 400, 'Cafe name is required');

      const taste = clampScore(body.tasteScore !== undefined ? body.tasteScore : prev?.tasteScore, 4.2);
      const hygiene = clampScore(body.hygieneScore !== undefined ? body.hygieneScore : prev?.hygieneScore, 4.2);
      const value = clampScore(body.valueScore !== undefined ? body.valueScore : prev?.valueScore, 4.2);
      const overall = Math.round(((taste + hygiene + value) / 3) * 10) / 10;

      const bannerRef = body.bannerImageUrl !== undefined
        ? sanitizeImageRef(body.bannerImageUrl)
        : (prev?.bannerImageUrl || '');

      const updatedCafe = {
        id,
        shortCode: String(body.shortCode || prev?.shortCode || makeAcronym(name).slice(0, 3)).trim(),
        name,
        zone: String(body.zone !== undefined ? body.zone : (prev?.zone || 'NUST H-12 Campus')).trim() || 'NUST H-12 Campus',
        openHours: String(body.openHours !== undefined ? body.openHours : (prev?.openHours || '08:00 AM – 09:00 PM')).trim() || '08:00 AM – 09:00 PM',
        priceTier: String(body.priceTier !== undefined ? body.priceTier : (prev?.priceTier || 'PKR 150 – 600')).trim() || 'PKR 150 – 600',
        overallRating: overall,
        tasteScore: taste,
        hygieneScore: hygiene,
        valueScore: value,
        verifiedBy: String(body.verifiedBy !== undefined ? body.verifiedBy : (prev?.verifiedBy || 'Campus Food Panel')).trim() || 'Campus Food Panel',
        lastVerifiedDate: String(body.lastVerifiedDate !== undefined ? body.lastVerifiedDate : (prev?.lastVerifiedDate || 'Dec 2026')).trim() || 'Dec 2026',
        reviewSummary: String(body.reviewSummary !== undefined ? body.reviewSummary : (prev?.reviewSummary || '')).trim(),
        bannerImageUrl: bannerRef,
        menuItems: prev ? prev.menuItems : []
      };

      if (existingIdx >= 0) store.cafes[existingIdx] = updatedCafe;
      else store.cafes.push(updatedCafe);
      saveStore(store);
      return sendJson(res, 200, updatedCafe);
    }

    const cafePhotoMatch = pathname.match(/^\/admin\/cafes\/([^/]+)\/photo$/);
    if (method === 'POST' && cafePhotoMatch) {
      const cafeId = decodeURIComponent(cafePhotoMatch[1]);
      const body = await readJsonBody(req);
      const ref = body.bannerImageUrl === '' ? '' : sanitizeImageRef(body.bannerImageUrl);
      if (body.bannerImageUrl !== '' && !ref) return sendError(res, 400, 'Valid image URL is required');
      const store = loadStore();
      const cafe = store.cafes.find((c) => c.id === cafeId);
      if (!cafe) return sendError(res, 404, 'Cafe not found');
      cafe.bannerImageUrl = ref;
      saveStore(store);
      return sendJson(res, 200, cafe);
    }

    const menuReorderMatch = pathname.match(/^\/admin\/cafes\/([^/]+)\/menu\/reorder$/);
    if (method === 'POST' && menuReorderMatch) {
      const cafeId = decodeURIComponent(menuReorderMatch[1]);
      const body = await readJsonBody(req);
      const store = loadStore();
      const cafe = store.cafes.find((c) => c.id === cafeId);
      if (!cafe) return sendError(res, 404, 'Cafe not found');
      const items = Array.isArray(cafe.menuItems) ? cafe.menuItems : [];
      if (Array.isArray(body.itemIds) && body.itemIds.length > 0) {
        const byId = new Map(items.map((it) => [it.id, it]));
        const next = [];
        for (const id of body.itemIds) {
          if (byId.has(id)) {
            next.push(byId.get(id));
            byId.delete(id);
          }
        }
        for (const rem of byId.values()) next.push(rem);
        cafe.menuItems = next;
      } else if (body.sortBy === 'category') {
        cafe.menuItems = [...items].sort((a, b) =>
          String(a.category || '').localeCompare(String(b.category || '')) ||
          String(a.itemName || '').localeCompare(String(b.itemName || ''))
        );
      } else if (body.sortBy === 'name_asc') {
        cafe.menuItems = [...items].sort((a, b) => String(a.itemName || '').localeCompare(String(b.itemName || '')));
      } else if (body.sortBy === 'price_asc') {
        cafe.menuItems = [...items].sort((a, b) => (Number(a.pricePkr) || 0) - (Number(b.pricePkr) || 0));
      } else if (body.sortBy === 'price_desc') {
        cafe.menuItems = [...items].sort((a, b) => (Number(b.pricePkr) || 0) - (Number(a.pricePkr) || 0));
      }
      saveStore(store);
      return sendJson(res, 200, { ok: true, count: cafe.menuItems.length });
    }

    const deleteCafeMatch = pathname.match(/^\/admin\/cafes\/([^/]+)$/);
    if (method === 'DELETE' && deleteCafeMatch) {
      const cafeId = decodeURIComponent(deleteCafeMatch[1]);
      const store = loadStore();
      store.cafes = store.cafes.filter((c) => c.id !== cafeId);
      saveStore(store);
      return sendJson(res, 200, { ok: true });
    }

    const bulkMenuMatch = pathname.match(/^\/admin\/cafes\/([^/]+)\/menu\/bulk$/);
    if (method === 'POST' && bulkMenuMatch) {
      const cafeId = decodeURIComponent(bulkMenuMatch[1]);
      const body = await readJsonBody(req);
      const store = loadStore();
      const cafe = store.cafes.find((c) => c.id === cafeId);
      if (!cafe) return sendError(res, 404, 'Cafe not found');
      const parsed = parseBulkMenuLines(body.text, body.category);
      if (parsed.length === 0) {
        return sendError(res, 400, 'No valid lines found. Example: "Chicken Biryani - 340"');
      }
      cafe.menuItems.push(...parsed);
      saveStore(store);
      return sendJson(res, 200, { added: parsed.length, items: parsed });
    }

    const menuMatch = pathname.match(/^\/admin\/cafes\/([^/]+)\/menu$/);
    if (method === 'POST' && menuMatch) {
      const cafeId = decodeURIComponent(menuMatch[1]);
      const body = await readJsonBody(req);
      const itemName = String(body.itemName || '').trim();
      const pricePkr = Number(body.pricePkr);
      if (!itemName || !Number.isInteger(pricePkr) || pricePkr <= 0) {
        return sendError(res, 400, 'Item name and positive integer PKR price are required');
      }
      const store = loadStore();
      const cafe = store.cafes.find((c) => c.id === cafeId);
      if (!cafe) return sendError(res, 404, 'Cafe not found');

      const itemId = String(body.id || '').trim() || makeId('item');
      const newItem = {
        id: itemId,
        category: String(body.category || 'General').trim() || 'General',
        itemName,
        pricePkr,
        isAvailable: body.isAvailable !== false,
        testerNote: String(body.testerNote || '').trim()
      };
      const idx = cafe.menuItems.findIndex((i) => i.id === itemId);
      if (idx >= 0) cafe.menuItems[idx] = newItem;
      else cafe.menuItems.push(newItem);

      saveStore(store);
      return sendJson(res, 200, newItem);
    }

    const deleteMenuMatch = pathname.match(/^\/admin\/cafes\/([^/]+)\/menu\/([^/]+)$/);
    if (method === 'DELETE' && deleteMenuMatch) {
      const cafeId = decodeURIComponent(deleteMenuMatch[1]);
      const itemId = decodeURIComponent(deleteMenuMatch[2]);
      const store = loadStore();
      const cafe = store.cafes.find((c) => c.id === cafeId);
      if (!cafe) return sendError(res, 404, 'Cafe not found');
      cafe.menuItems = cafe.menuItems.filter((i) => i.id !== itemId);
      saveStore(store);
      return sendJson(res, 200, { ok: true });
    }

    // ==================== CLUBS ====================
    if (method === 'POST' && pathname === '/admin/clubs') {
      const body = await readJsonBody(req);
      const store = loadStore();
      const id = String(body.id || '').trim() || makeId('club');
      const existingIdx = store.clubs.findIndex((c) => c.id === id);
      const prev = existingIdx >= 0 ? store.clubs[existingIdx] : null;

      const name = String(body.name !== undefined ? body.name : (prev?.name || '')).trim();
      if (!name) return sendError(res, 400, 'Club name is required');

      const updatedClub = {
        id,
        acronym: String(body.acronym || prev?.acronym || makeAcronym(name)).trim(),
        name,
        category: String(body.category || prev?.category || 'Tech & Academic').trim(),
        description: String(body.description !== undefined ? body.description : (prev?.description || '')).trim(),
        schoolOrOffice: String(body.schoolOrOffice !== undefined ? body.schoolOrOffice : (prev?.schoolOrOffice || 'H-12 Campus')).trim(),
        isActive: body.isActive !== undefined ? body.isActive !== false : (prev ? prev.isActive !== false : true),
        contactEmail: String(body.contactEmail !== undefined ? body.contactEmail : (prev?.contactEmail || '')).trim(),
        announcements: prev ? prev.announcements : []
      };

      if (existingIdx >= 0) store.clubs[existingIdx] = updatedClub;
      else store.clubs.push(updatedClub);

      saveStore(store);
      return sendJson(res, 200, updatedClub);
    }

    const deleteClubMatch = pathname.match(/^\/admin\/clubs\/([^/]+)$/);
    if (method === 'DELETE' && deleteClubMatch) {
      const clubId = decodeURIComponent(deleteClubMatch[1]);
      const store = loadStore();
      store.clubs = store.clubs.filter((c) => c.id !== clubId);
      saveStore(store);
      return sendJson(res, 200, { ok: true });
    }

    const annMatch = pathname.match(/^\/admin\/clubs\/([^/]+)\/announcements$/);
    if (method === 'POST' && annMatch) {
      const clubId = decodeURIComponent(annMatch[1]);
      const body = await readJsonBody(req);
      const title = String(body.title || '').trim();
      const text = String(body.body || '').trim();
      if (!title || !text) return sendError(res, 400, 'Title and details are required');
      const store = loadStore();
      const club = store.clubs.find((c) => c.id === clubId);
      if (!club) return sendError(res, 404, 'Club not found');

      const ann = {
        id: String(body.id || '').trim() || makeId('ann'),
        title,
        body: text,
        publishedAt: formatNow(),
        eventDate: String(body.eventDate || '').trim(),
        venue: String(body.venue || '').trim(),
        isPinned: Boolean(body.isPinned),
        actionUrl: sanitizeOptionalUrl(body.actionUrl)
      };
      club.announcements.unshift(ann);
      saveStore(store);
      return sendJson(res, 201, ann);
    }

    const deleteAnnMatch = pathname.match(/^\/admin\/clubs\/([^/]+)\/announcements\/([^/]+)$/);
    if (method === 'DELETE' && deleteAnnMatch) {
      const clubId = decodeURIComponent(deleteAnnMatch[1]);
      const annId = decodeURIComponent(deleteAnnMatch[2]);
      const store = loadStore();
      const club = store.clubs.find((c) => c.id === clubId);
      if (!club) return sendError(res, 404, 'Club not found');
      club.announcements = club.announcements.filter((a) => a.id !== annId);
      saveStore(store);
      return sendJson(res, 200, { ok: true });
    }

    // ==================== MARCAS ====================
    if (method === 'POST' && pathname === '/admin/marcas') {
      const body = await readJsonBody(req);
      const store = loadStore();
      const id = String(body.id || '').trim() || makeId('marca');
      const existingIdx = store.marcas.findIndex((m) => m.id === id);
      const prev = existingIdx >= 0 ? store.marcas[existingIdx] : null;

      const name = String(body.name !== undefined ? body.name : (prev?.name || '')).trim();
      if (!name) return sendError(res, 400, 'Spot name is required');

      const rawLat = body.latitude !== undefined && body.latitude !== '' ? Number(body.latitude) : (prev?.latitude ?? DEFAULT_H12_LAT);
      const rawLng = body.longitude !== undefined && body.longitude !== '' ? Number(body.longitude) : (prev?.longitude ?? DEFAULT_H12_LNG);
      const lat = Number.isFinite(rawLat) && rawLat >= -90 && rawLat <= 90 ? rawLat : DEFAULT_H12_LAT;
      const lng = Number.isFinite(rawLng) && rawLng >= -180 && rawLng <= 180 ? rawLng : DEFAULT_H12_LNG;

      const photoUrls = body.photoUrls !== undefined
        ? (Array.isArray(body.photoUrls) ? body.photoUrls : []).map(sanitizeImageRef).filter(Boolean)
        : (prev?.photoUrls || []);

      const updatedMarca = {
        id,
        name,
        zone: String(body.zone !== undefined ? body.zone : (prev?.zone || 'Academic Core')).trim() || 'Academic Core',
        summary: String(body.summary !== undefined ? body.summary : (prev?.summary || '')).trim(),
        bestTimeToVisit: String(body.bestTimeToVisit !== undefined ? body.bestTimeToVisit : (prev?.bestTimeToVisit || 'Morning or Sunset')).trim() || 'Morning or Sunset',
        latitude: lat,
        longitude: lng,
        photoUrls
      };

      if (existingIdx >= 0) store.marcas[existingIdx] = updatedMarca;
      else store.marcas.push(updatedMarca);

      saveStore(store);
      return sendJson(res, 200, updatedMarca);
    }

    const marcaPhotosReorderMatch = pathname.match(/^\/admin\/marcas\/([^/]+)\/photos\/reorder$/);
    if (method === 'POST' && marcaPhotosReorderMatch) {
      const marcaId = decodeURIComponent(marcaPhotosReorderMatch[1]);
      const body = await readJsonBody(req);
      const next = (Array.isArray(body.photoUrls) ? body.photoUrls : [])
        .map(sanitizeImageRef)
        .filter(Boolean);
      const store = loadStore();
      const spot = store.marcas.find((m) => m.id === marcaId);
      if (!spot) return sendError(res, 404, 'Spot not found');
      spot.photoUrls = next;
      saveStore(store);
      return sendJson(res, 200, spot);
    }

    const marcaPhotosMatch = pathname.match(/^\/admin\/marcas\/([^/]+)\/photos$/);
    if (method === 'POST' && marcaPhotosMatch) {
      const marcaId = decodeURIComponent(marcaPhotosMatch[1]);
      const body = await readJsonBody(req);
      const incoming = (Array.isArray(body.photoUrls) ? body.photoUrls : [body.url])
        .map(sanitizeImageRef)
        .filter(Boolean);
      if (incoming.length === 0) return sendError(res, 400, 'At least one valid photo URL is required');
      const store = loadStore();
      const spot = store.marcas.find((m) => m.id === marcaId);
      if (!spot) return sendError(res, 404, 'Spot not found');
      const existing = (spot.photoUrls || []).filter((u) => !u.startsWith('drawable:'));
      spot.photoUrls = [...existing, ...incoming];
      saveStore(store);
      return sendJson(res, 200, spot);
    }

    if (method === 'DELETE' && marcaPhotosMatch) {
      const marcaId = decodeURIComponent(marcaPhotosMatch[1]);
      const body = await readJsonBody(req);
      const targetUrl = String(body.url || '').trim();
      const store = loadStore();
      const spot = store.marcas.find((m) => m.id === marcaId);
      if (!spot) return sendError(res, 404, 'Spot not found');
      spot.photoUrls = (spot.photoUrls || []).filter((u) => u !== targetUrl);
      saveStore(store);
      return sendJson(res, 200, spot);
    }

    const deleteMarcaMatch = pathname.match(/^\/admin\/marcas\/([^/]+)$/);
    if (method === 'DELETE' && deleteMarcaMatch) {
      const marcaId = decodeURIComponent(deleteMarcaMatch[1]);
      const store = loadStore();
      store.marcas = store.marcas.filter((m) => m.id !== marcaId);
      saveStore(store);
      return sendJson(res, 200, { ok: true });
    }

    sendError(res, 404, 'Endpoint not found');
  } catch (err) {
    sendError(res, 400, err.message || 'Bad request');
  }
});

function getLocalLanIps() {
  const nets = os.networkInterfaces();
  const ips = [];
  for (const name of Object.keys(nets)) {
    for (const net of nets[name] || []) {
      if (net.family === 'IPv4' && !net.internal) {
        ips.push(net.address);
      }
    }
  }
  return ips;
}

shuttleEngine.start();

// ==================== DEDICATED PRIVATE LAN / VPN MODERATION SERVER ====================
// Runs in-process (shares live communityStore) on MOD_PORT (default 8090), NOT tunneled by Cloudflare.
// Enforces TWO layers: (1) Direct private LAN/VPN source IP (no Cloudflare/proxy headers) + (2) Secret Admin Key.
const moderationServer = http.createServer(async (req, res) => {
  res.setHeader('X-Frame-Options', 'DENY');
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('Referrer-Policy', 'no-referrer');

  try {
    if (!isPrivateLanOrVpnRequest(req)) {
      return sendError(res, 403, 'Forbidden: Moderation portal is restricted to local LAN / VPN access only.');
    }

    const url = new URL(req.url || '/', `http://${req.headers.host || '192.168.18.74'}`);
    const pathname = url.pathname;
    const method = req.method || 'GET';
    const clientIp = extractClientIp(req);

    // Serve the self-contained Moderation Web UI HTML (API calls inside require the Secret Admin Key)
    if (method === 'GET' && (pathname === '/' || pathname === '/moderate' || pathname === '/index.html')) {
      if (!fs.existsSync(MODERATE_HTML_FILE)) {
        return sendError(res, 404, 'moderate.html not found.');
      }
      const html = fs.readFileSync(MODERATE_HTML_FILE, 'utf8');
      res.writeHead(200, {
        'Content-Type': 'text/html; charset=utf-8',
        'Cache-Control': 'no-store'
      });
      res.end(html);
      return;
    }

    // Serve uploaded post photos locally inside LAN/VPN for moderation preview
    if (method === 'GET' && pathname.startsWith('/uploads/')) {
      const filePart = pathname.slice('/uploads/'.length);
      return serveUploadedFile(req, res, filePart);
    }

    // All /mod/api/* routes strictly require a configured Secret Admin Key (no loopback bypass)
    if (pathname.startsWith('/mod/api/')) {
      if (!isAdminKeyConfigured().configured) {
        return sendError(
          res,
          403,
          'ADMIN_FEEDBACK_KEY is not configured on the server. Set ADMIN_FEEDBACK_KEY in your environment first.'
        );
      }
      if (!checkModRateLimit(clientIp)) {
        return sendError(res, 429, 'Too many invalid Admin Key attempts. Wait 15 minutes and try again.');
      }
      if (!verifyAdminKeyHeader(req)) {
        recordModAuthFailure(clientIp);
        return sendError(res, 401, 'Invalid Secret Admin Key.');
      }
      clearModAuthFailures(clientIp);

      const resolveLocalImg = (u) => {
        if (!u || String(u).startsWith('drawable:')) return '';
        if (String(u).startsWith('/uploads/')) return u;
        return u;
      };

      if (method === 'GET' && pathname === '/mod/api/queue') {
        return sendJson(res, 200, {
          ok: true,
          clientIp,
          serverTime: Date.now(),
          ...communityStore.getModerationOverview(resolveLocalImg)
        });
      }

      const modPostMatch = pathname.match(/^\/mod\/api\/posts\/([^/]+)\/moderate$/);
      if (method === 'POST' && modPostMatch) {
        const body = await readJsonBody(req);
        const postId = decodeURIComponent(modPostMatch[1]);
        if (body.action === 'approve_and_pin') {
          communityStore.moderatePost(postId, 'approve');
          return sendJson(res, 200, communityStore.moderatePost(postId, 'pin'));
        }
        return sendJson(res, 200, communityStore.moderatePost(postId, body.action));
      }

      const modUserMatch = pathname.match(/^\/mod\/api\/users\/([^/]+)\/trust$/);
      if (method === 'POST' && modUserMatch) {
        const body = await readJsonBody(req);
        return sendJson(
          res,
          200,
          communityStore.setUserTrust(decodeURIComponent(modUserMatch[1]), body.tier)
        );
      }

      return sendError(res, 404, 'Moderation endpoint not found.');
    }

    return sendError(res, 404, 'Not found.');
  } catch (err) {
    return sendError(res, 400, err.message || 'Bad request');
  }
});

process.on('SIGINT', () => {
  shuttleEngine.stop();
  moderationServer.close();
  process.exit(0);
});
process.on('SIGTERM', () => {
  shuttleEngine.stop();
  moderationServer.close();
  process.exit(0);
});

server.listen(PORT, HOST, () => {
  console.log('======================================================');
  console.log('NUST Universe 24/7 Campus API, Admin Portal & Shuttle Seat AI');
  console.log(`Admin Web UI (laptop): http://localhost:${PORT}/`);
  console.log(`Shuttle Seat Predictions: http://localhost:${PORT}/api/shuttles/predictions`);
  console.log(`Admin Key Status: ${isAdminKeyConfigured().configured ? 'CONFIGURED (' + isAdminKeyConfigured().source + ')' : 'NOT SET (set in Web Portal or ADMIN_FEEDBACK_KEY env)'}`);
  console.log('Android App Sync URL (same Wi-Fi or HTTPS cloud URL):');
  const ips = getLocalLanIps();
  if (ips.length === 0) {
    console.log(`  http://10.0.2.2:${PORT} (Android Emulator)`);
  } else {
    ips.forEach((ip) => console.log(`  http://${ip}:${PORT}`));
  }
  console.log('======================================================');
});

moderationServer.listen(MOD_PORT, MOD_HOST, () => {
  console.log('------------------------------------------------------');
  console.log('NUST Universe PRIVATE Post Moderation Web UI (LAN / VPN ONLY)');
  console.log(`  Local/VPN URL: http://192.168.18.74:${MOD_PORT}/`);
  console.log(`  Bound: ${MOD_HOST}:${MOD_PORT} (Private LAN/VPN IPs + Secret Admin Key required)`);
  console.log('------------------------------------------------------');
});
