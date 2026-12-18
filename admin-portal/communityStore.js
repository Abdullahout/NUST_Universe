'use strict';

const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const NUST_ALLOWED_BASE_DOMAINS = [
  'nust.edu.pk',
  'seecs.edu.pk', 'nbs.edu.pk', 'smme.edu.pk', 'sada.edu.pk', 'scme.edu.pk',
  'nice.edu.pk', 'igis.edu.pk', 'iese.edu.pk', 'scee.edu.pk', 's3h.edu.pk',
  'asab.edu.pk', 'sns.edu.pk', 'nshs.edu.pk', 'sines.edu.pk', 'rcms.edu.pk',
  'ceme.edu.pk', 'mcs.edu.pk', 'pnec.edu.pk', 'cae.edu.pk', 'mce.edu.pk',
  'nbc.edu.pk', 'amc.edu.pk'
];
const OTP_EXPIRY_MS = 10 * 60 * 1000;
const OTP_RESEND_COOLDOWN_MS = 60 * 1000;
const OTP_MAX_ATTEMPTS = 5;
const OTP_MAX_PER_DAY = 8;
const SESSION_TTL_MS = 90 * 24 * 60 * 60 * 1000; // 90 days
const REPORT_AUTO_HIDE_THRESHOLD = 3;
const TRUSTED_APPROVED_POST_THRESHOLD = 2;

const REACTIONS = ['UPVOTE', 'FIRE', 'LAUGH', 'HELPFUL', 'CARE'];

const COMMUNITIES = [
  { id: 'NUST', name: 'c/NUST', title: 'NUST H-12 Main', description: 'Campus-wide discussions, Lost & Found, rides, and H-12 life for verified NUSTians.', colorHex: '#0D5E6E' },
  { id: 'SMME', name: 'c/SMME', title: 'SMME', description: 'School of Mechanical & Manufacturing Engineering (ME, DME, RIME, BMES).', colorHex: '#FF5A36' },
  { id: 'SEECS', name: 'c/SEECS', title: 'SEECS', description: 'School of Electrical Engineering & Computer Science (CS, SE, DS, AI, EE).', colorHex: '#0F9D6E' },
  { id: 'NBS', name: 'c/NBS', title: 'NBS', description: 'NUST Business School (BBA, ACF, Tourism, MBA).', colorHex: '#E88C00' },
  { id: 'SADA', name: 'c/SADA', title: 'SADA', description: 'School of Art, Design & Architecture.', colorHex: '#E11D64' },
  { id: 'SCME', name: 'c/SCME', title: 'SCME', description: 'School of Chemical & Materials Engineering.', colorHex: '#6D4AFF' },
  { id: 'NICE', name: 'c/NICE', title: 'NICE / SCEE', description: 'Civil & Environmental Engineering (NICE, IGIS, IESE).', colorHex: '#0284C7' },
  { id: 'S3H', name: 'c/S3H', title: 'S3H', description: 'School of Social Sciences & Humanities.', colorHex: '#D97706' },
  { id: 'ASAB', name: 'c/ASAB', title: 'ASAB', description: 'Atta-ur-Rahman School of Applied Biosciences.', colorHex: '#059669' },
  { id: 'SNS', name: 'c/SNS', title: 'SNS', description: 'School of Natural Sciences (Physics, Math, Chemistry).', colorHex: '#4F46E5' },
  { id: 'NSHS', name: 'c/NSHS', title: 'NSHS', description: 'NUST School of Health Sciences.', colorHex: '#DC2626' }
];

const COMMUNITY_IDS = new Set(COMMUNITIES.map((c) => c.id));

const BLOCKED_KEYWORDS = [
  'exam leak', 'paper leak', 'leaked paper', 'paid assignment', 'do my assignment'
];

function sha256(str) {
  return crypto.createHash('sha256').update(String(str)).digest('hex');
}

function makeId(prefix) {
  return `${prefix}_${crypto.randomBytes(6).toString('hex')}`;
}

function getReviewerConfig() {
  const email = String(process.env.REVIEWER_EMAIL || '').trim().toLowerCase();
  const otp = String(process.env.REVIEWER_OTP || '').trim();
  if (!email || !/^\d{6}$/.test(otp)) return null;
  return { email, otp };
}

function isAllowedNustDomain(domain) {
  return NUST_ALLOWED_BASE_DOMAINS.some((base) => domain === base || domain.endsWith(`.${base}`));
}

function normalizeStudentEmail(raw) {
  const email = String(raw || '').trim().toLowerCase();
  if (!email || email.length > 120) return null;
  const parts = email.split('@');
  if (parts.length !== 2) return null;
  const [local, domain] = parts;
  if (!local || local.includes('+') || local.includes(' ') || !/^[a-z0-9._-]+$/.test(local)) {
    return null;
  }
  if (
    !domain ||
    domain.startsWith('.') ||
    domain.startsWith('-') ||
    domain.includes('..') ||
    !/^[a-z0-9.-]+$/.test(domain)
  ) {
    return null;
  }
  const reviewer = getReviewerConfig();
  if (reviewer && email === reviewer.email) {
    return email;
  }
  if (!isAllowedNustDomain(domain)) {
    return null;
  }
  return email;
}

function inferDepartmentAndBatch(email) {
  const lower = String(email || '').toLowerCase();
  const [local = '', domain = ''] = lower.split('@');
  const deptMap = [
    ['smme', 'SMME'], ['seecs', 'SEECS'], ['nbs', 'NBS'], ['sada', 'SADA'],
    ['scme', 'SCME'], ['nice', 'NICE'], ['igis', 'NICE'], ['iese', 'NICE'], ['scee', 'NICE'],
    ['s3h', 'S3H'], ['asab', 'ASAB'], ['sns', 'SNS'], ['nshs', 'NSHS']
  ];
  let department = 'NUST';
  for (const [needle, code] of deptMap) {
    if (local.includes(needle) || domain.includes(needle)) {
      department = code;
      break;
    }
  }
  const batchMatch =
    local.match(/(?:ug|pg|be|bs|bba|barch|ms|phd|mbbs)[a-z]*(\d{2})/) ||
    local.match(/(\d{2})(?:smme|seecs|nbs|sada|scme|nice|s3h|asab|sns|nshs)/);
  const batch = batchMatch ? `20${batchMatch[1]}` : '';
  return { department, batch };
}

function sanitizeHandle(raw) {
  const clean = String(raw || '').trim().replace(/^u\//i, '').replace(/[^a-zA-Z0-9_]/g, '');
  if (clean.length < 3 || clean.length > 22) return null;
  return clean;
}

function containsBlockedKeyword(text) {
  const lower = String(text || '').toLowerCase();
  return BLOCKED_KEYWORDS.some((kw) => lower.includes(kw));
}

function createInitialState() {
  const now = Date.now();
  return {
    users: [],
    sessions: [],
    otps: [],
    bannedEmailHashes: [],
    posts: [
      {
        id: 'post_welcome_nust',
        communityId: 'NUST',
        authorId: 'system_nust_universe',
        authorHandle: 'nust_universe',
        authorDepartment: 'NUST',
        authorBatch: '',
        authorTrustTier: 'MOD',
        flair: 'Announcement',
        title: 'Welcome to NUST Universe',
        body: 'c/NUST • H-12',
        imageUrl: '',
        status: 'PUBLISHED',
        isPinned: true,
        reactions: { UPVOTE: [], FIRE: [], LAUGH: [], HELPFUL: [], CARE: [] },
        reports: [],
        createdAt: now - 3600_000,
        updatedAt: now - 3600_000
      }
    ],
    comments: [],
    cafeReviews: []
  };
}

class CommunityStore {
  constructor(filePath) {
    this.filePath = filePath;
    this.state = this.load();
  }

  load() {
    try {
      if (fs.existsSync(this.filePath)) {
        const parsed = JSON.parse(fs.readFileSync(this.filePath, 'utf8'));
        return {
          users: Array.isArray(parsed.users) ? parsed.users : [],
          sessions: Array.isArray(parsed.sessions) ? parsed.sessions : [],
          otps: Array.isArray(parsed.otps) ? parsed.otps : [],
          bannedEmailHashes: Array.isArray(parsed.bannedEmailHashes) ? parsed.bannedEmailHashes : [],
          posts: Array.isArray(parsed.posts) ? parsed.posts : createInitialState().posts,
          comments: Array.isArray(parsed.comments) ? parsed.comments : [],
          cafeReviews: Array.isArray(parsed.cafeReviews) ? parsed.cafeReviews : []
        };
      }
    } catch (err) {
      console.error('[CommunityStore] Failed to load community.json, initializing fresh:', err.message);
    }
    const initial = createInitialState();
    this.state = initial;
    this.save();
    return initial;
  }

  save() {
    const tmp = `${this.filePath}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(this.state, null, 2), 'utf8');
    fs.renameSync(tmp, this.filePath);
  }

  async sendOtpEmailViaResend(toEmail, otpCode) {
    const apiKey = String(process.env.RESEND_API_KEY || '').trim();
    const fromEmail = String(process.env.RESEND_FROM_EMAIL || 'NUST Universe <noreply@ficer.org>').trim();

    if (!apiKey) {
      console.log(`[CommunityStore DEV OTP] RESEND_API_KEY not set. OTP for ${toEmail}: ${otpCode}`);
      return { delivered: false, mode: 'dev-console' };
    }

    const html = `
      <div style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; max-width: 480px; margin: 0 auto; padding: 24px; background: #ECF4F3; border-radius: 16px;">
        <div style="background: #0D5E6E; color: #ffffff; padding: 18px 20px; border-radius: 12px 12px 0 0;">
          <h2 style="margin: 0; font-size: 20px;">NUST Universe</h2>
          <p style="margin: 4px 0 0; font-size: 13px; opacity: 0.9;">For NUSTians Only • Passwordless Sign-In</p>
        </div>
        <div style="background: #ffffff; padding: 22px 20px; border-radius: 0 0 12px 12px; border: 1px solid #CBE0DE;">
          <p style="margin: 0 0 12px; color: #0B2A32; font-size: 15px;">Your one-time verification code is:</p>
          <div style="font-size: 32px; font-weight: 800; letter-spacing: 8px; color: #0D5E6E; background: #D1F0F4; padding: 14px 18px; border-radius: 10px; text-align: center; margin: 12px 0 16px;">
            ${otpCode}
          </div>
          <p style="margin: 0; color: #4A656B; font-size: 13px;">This code expires in <strong>10 minutes</strong>. Never share your OTP with anyone.</p>
        </div>
      </div>
    `;

    const response = await fetch('https://api.resend.com/emails', {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${apiKey}`,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        from: fromEmail,
        to: [toEmail],
        subject: `${otpCode} is your NUST Universe login code`,
        html,
        text: `Your NUST Universe verification code is ${otpCode}. It expires in 10 minutes. Do not share this code.`
      })
    });

    if (!response.ok) {
      const errText = await response.text().catch(() => '');
      throw new Error(`Email delivery failed (${response.status}): ${errText.slice(0, 200)}`);
    }
    return { delivered: true, mode: 'resend' };
  }

  async requestOtp(rawEmail) {
    const email = normalizeStudentEmail(rawEmail);
    if (!email) {
      throw new Error('Only official NUST emails are allowed (e.g. @student.nust.edu.pk, @nust.edu.pk, or NUST school domains).');
    }
    const emailHash = sha256(email);
    if (this.state.bannedEmailHashes.includes(emailHash)) {
      throw new Error('This NUST account has been permanently suspended.');
    }

    const reviewer = getReviewerConfig();
    if (reviewer && email === reviewer.email) {
      const existingUser = this.state.users.find((u) => u.emailHash === emailHash);
      return {
        ok: true,
        email,
        isExistingUser: Boolean(existingUser),
        inferredDepartment: existingUser ? existingUser.department : 'NUST',
        inferredBatch: '',
        deliveryMode: 'reviewer',
        message: 'Enter your reviewer verification code.'
      };
    }

    const now = Date.now();
    // Clean expired OTPs older than 24h
    this.state.otps = this.state.otps.filter((o) => now - o.createdAt < 24 * 60 * 60 * 1000);

    const recentForEmail = this.state.otps.filter((o) => o.emailHash === emailHash);
    if (recentForEmail.length >= OTP_MAX_PER_DAY) {
      throw new Error('Too many login codes requested today. Please try again tomorrow.');
    }
    const latest = recentForEmail[recentForEmail.length - 1];
    if (latest && now - latest.createdAt < OTP_RESEND_COOLDOWN_MS) {
      const waitSec = Math.ceil((OTP_RESEND_COOLDOWN_MS - (now - latest.createdAt)) / 1000);
      throw new Error(`Please wait ${waitSec}s before requesting another code.`);
    }

    const code = String(crypto.randomInt(100000, 1000000));
    const salt = crypto.randomBytes(12).toString('hex');
    const codeHash = crypto.scryptSync(code, salt, 24).toString('hex');

    const delivery = await this.sendOtpEmailViaResend(email, code);

    this.state.otps.push({
      id: makeId('otp'),
      emailHash,
      salt,
      codeHash,
      attempts: 0,
      used: false,
      createdAt: now,
      expiresAt: now + OTP_EXPIRY_MS
    });
    this.save();

    const existingUser = this.state.users.find((u) => u.emailHash === emailHash);
    const inferred = inferDepartmentAndBatch(email);

    return {
      ok: true,
      email,
      isExistingUser: Boolean(existingUser),
      inferredDepartment: existingUser ? existingUser.department : inferred.department,
      inferredBatch: existingUser ? existingUser.batch : inferred.batch,
      deliveryMode: delivery.mode,
      message: delivery.delivered
        ? 'Code sent.'
        : 'Dev mode: check server logs for OTP.'
    };
  }

  verifyOtp({ email: rawEmail, code: rawCode, handle: rawHandle, department: rawDept, acceptedTerms }) {
    const email = normalizeStudentEmail(rawEmail);
    if (!email) throw new Error('Valid NUST email is required.');
    const code = String(rawCode || '').trim();
    if (!/^\d{6}$/.test(code)) throw new Error('Enter the 6-digit verification code.');

    const emailHash = sha256(email);
    if (this.state.bannedEmailHashes.includes(emailHash)) {
      throw new Error('This NUST account has been permanently suspended.');
    }

    const now = Date.now();
    const reviewer = getReviewerConfig();
    const isReviewerLogin = Boolean(reviewer && email === reviewer.email);
    let otp = null;

    if (isReviewerLogin) {
      const a = Buffer.from(code, 'utf8');
      const b = Buffer.from(reviewer.otp, 'utf8');
      if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) {
        throw new Error('Incorrect verification code.');
      }
    } else {
      const candidates = this.state.otps.filter((o) => o.emailHash === emailHash && !o.used);
      otp = candidates[candidates.length - 1];
      if (!otp || now > otp.expiresAt) {
        throw new Error('Verification code expired or not found. Request a new code.');
      }
      if (otp.attempts >= OTP_MAX_ATTEMPTS) {
        throw new Error('Too many wrong attempts. Please request a new code.');
      }

      const derived = crypto.scryptSync(code, otp.salt, 24);
      const expected = Buffer.from(otp.codeHash, 'hex');
      const match = derived.length === expected.length && crypto.timingSafeEqual(derived, expected);
      if (!match) {
        otp.attempts += 1;
        this.save();
        throw new Error('Incorrect verification code. Please check your email and try again.');
      }
    }

    let user = this.state.users.find((u) => u.emailHash === emailHash);
    if (!user) {
      if (!acceptedTerms && !isReviewerLogin) {
        throw new Error('You must accept the NUST Universe Terms & Conditions to create an account.');
      }
      const handle = sanitizeHandle(rawHandle || (isReviewerLogin ? 'app_reviewer' : ''));
      if (!handle) {
        throw new Error('Choose a username (3–22 letters, numbers, or underscores).');
      }
      const taken = this.state.users.some((u) => u.handle.toLowerCase() === handle.toLowerCase());
      if (taken) {
        throw new Error(`Username u/${handle} is already taken. Try another handle.`);
      }
      const inferred = inferDepartmentAndBatch(email);
      const chosenDept = COMMUNITY_IDS.has(String(rawDept || '').toUpperCase())
        ? String(rawDept).toUpperCase()
        : inferred.department;

      const [localPart, domainPart] = email.split('@');
      user = {
        id: makeId('usr'),
        emailHash,
        emailMasked: `${localPart.slice(0, Math.min(3, localPart.length))}***@${domainPart}`,
        handle,
        department: chosenDept,
        batch: inferred.batch,
        bio: '',
        trustTier: isReviewerLogin ? 'TRUSTED' : 'NEW',
        approvedPostsCount: isReviewerLogin ? TRUSTED_APPROVED_POST_THRESHOLD : 0,
        blockedUserIds: [],
        acceptedTermsVersion: '2026-12',
        acceptedTermsAt: now,
        createdAt: now
      };
      this.state.users.push(user);
    }

    if (otp) otp.used = true;
    // Issue passwordless session token
    const rawToken = crypto.randomBytes(32).toString('hex');
    this.state.sessions.push({
      id: makeId('sess'),
      userId: user.id,
      tokenHash: sha256(rawToken),
      createdAt: now,
      expiresAt: now + SESSION_TTL_MS
    });
    // Prune expired sessions
    this.state.sessions = this.state.sessions.filter((s) => s.expiresAt > now);
    this.save();

    return {
      ok: true,
      token: rawToken,
      user: this.serializeUserProfile(user)
    };
  }

  authenticateBearer(req) {
    const auth = String(req.headers.authorization || '').trim();
    if (!auth.toLowerCase().startsWith('bearer ')) return null;
    const rawToken = auth.slice(7).trim();
    if (!rawToken) return null;
    const tokenHash = sha256(rawToken);
    const now = Date.now();
    const sess = this.state.sessions.find((s) => s.tokenHash === tokenHash && s.expiresAt > now);
    if (!sess) return null;
    const user = this.state.users.find((u) => u.id === sess.userId);
    if (!user || this.state.bannedEmailHashes.includes(user.emailHash)) return null;
    return { user, session: sess };
  }

  logout(session) {
    if (!session) return;
    this.state.sessions = this.state.sessions.filter((s) => s.id !== session.id);
    this.save();
  }

  updateProfile(user, { bio, department }) {
    if (bio !== undefined) {
      user.bio = String(bio || '').trim().slice(0, 160);
    }
    if (department !== undefined) {
      const dept = String(department || '').trim().toUpperCase();
      if (COMMUNITY_IDS.has(dept)) {
        user.department = dept;
      }
    }
    this.save();
    return this.serializeUserProfile(user);
  }

  deleteAccount(user) {
    this.state.sessions = this.state.sessions.filter((s) => s.userId !== user.id);
    this.state.users = this.state.users.filter((u) => u.id !== user.id);
    // Anonymize authored posts/comments to [deleted]
    this.state.posts.forEach((p) => {
      if (p.authorId === user.id) {
        p.authorHandle = '[deleted]';
      }
    });
    this.state.comments.forEach((c) => {
      if (c.authorId === user.id) {
        c.authorHandle = '[deleted]';
      }
    });
    this.save();
  }

  serializeUserProfile(user) {
    const userPosts = this.state.posts.filter((p) => p.authorId === user.id && p.status !== 'DELETED');
    const userComments = this.state.comments.filter((c) => c.authorId === user.id && !c.isDeleted);
    let reactionsReceived = 0;
    for (const p of userPosts) {
      for (const r of REACTIONS) {
        reactionsReceived += (p.reactions?.[r] || []).length;
      }
    }
    return {
      id: user.id,
      handle: user.handle,
      emailMasked: user.emailMasked,
      department: user.department,
      batch: user.batch || '',
      bio: user.bio || '',
      trustTier: user.trustTier,
      approvedPostsCount: user.approvedPostsCount || 0,
      postsCount: userPosts.filter((p) => p.status === 'PUBLISHED').length,
      pendingPostsCount: userPosts.filter((p) => p.status === 'PENDING_REVIEW').length,
      commentsCount: userComments.length,
      reactionsReceived,
      createdAt: user.createdAt
    };
  }

  serializeBlockedUsers(user) {
    const ids = Array.isArray(user?.blockedUserIds) ? user.blockedUserIds : [];
    return ids.map((id) => {
      const target = this.state.users.find((u) => u.id === id);
      return {
        id,
        handle: target ? target.handle : 'user',
        department: target ? target.department : 'NUST'
      };
    });
  }

  blockUser(user, targetUserId) {
    const cleanId = String(targetUserId || '').trim();
    if (!cleanId || cleanId === 'system_nust_universe') {
      throw new Error('Invalid user.');
    }
    if (cleanId === user.id) {
      throw new Error('You cannot block yourself.');
    }
    if (!Array.isArray(user.blockedUserIds)) user.blockedUserIds = [];
    if (!user.blockedUserIds.includes(cleanId)) {
      user.blockedUserIds.push(cleanId);
      this.save();
    }
    return { ok: true, blockedUsers: this.serializeBlockedUsers(user) };
  }

  unblockUser(user, targetUserId) {
    const cleanId = String(targetUserId || '').trim();
    if (!Array.isArray(user.blockedUserIds)) user.blockedUserIds = [];
    user.blockedUserIds = user.blockedUserIds.filter((id) => id !== cleanId);
    this.save();
    return { ok: true, blockedUsers: this.serializeBlockedUsers(user) };
  }

  getProfileBundle(user) {
    const profile = this.serializeUserProfile(user);
    const myPosts = this.state.posts
      .filter((p) => p.authorId === user.id && p.status !== 'DELETED')
      .sort((a, b) => b.createdAt - a.createdAt)
      .slice(0, 30)
      .map((p) => this.serializePost(p, user.id));
    const myComments = this.state.comments
      .filter((c) => c.authorId === user.id && !c.isDeleted)
      .sort((a, b) => b.createdAt - a.createdAt)
      .slice(0, 30);
    const blockedUsers = this.serializeBlockedUsers(user);
    return { user: profile, posts: myPosts, comments: myComments, blockedUsers };
  }

  listCommunities() {
    return COMMUNITIES.map((c) => {
      const postCount = this.state.posts.filter(
        (p) => p.status === 'PUBLISHED' && (c.id === 'NUST' ? true : p.communityId === c.id)
      ).length;
      return { ...c, postCount };
    });
  }

  serializePost(post, viewerUserId = null, resolveImg = null) {
    const reactionCounts = {};
    let totalReactions = 0;
    let viewerReaction = null;
    for (const key of REACTIONS) {
      const list = Array.isArray(post.reactions?.[key]) ? post.reactions[key] : [];
      reactionCounts[key] = list.length;
      totalReactions += list.length;
      if (viewerUserId && list.includes(viewerUserId)) {
        viewerReaction = key;
      }
    }
    const commentCount = this.state.comments.filter((c) => c.postId === post.id && !c.isDeleted).length;
    return {
      id: post.id,
      communityId: post.communityId,
      communityName: `c/${post.communityId}`,
      authorId: post.authorId || '',
      authorHandle: post.authorHandle,
      authorDepartment: post.authorDepartment || 'NUST',
      authorBatch: post.authorBatch || '',
      authorTrustTier: post.authorTrustTier || 'NEW',
      flair: post.flair || 'Discussion',
      title: post.title,
      body: post.body,
      imageUrl: post.imageUrl ? (resolveImg ? resolveImg(post.imageUrl) : post.imageUrl) : '',
      status: post.status,
      isPinned: Boolean(post.isPinned),
      reactionCounts,
      totalReactions,
      viewerReaction,
      commentCount,
      canDelete: Boolean(viewerUserId && post.authorId === viewerUserId),
      createdAt: post.createdAt
    };
  }

  listPosts({ communityId = 'NUST', sort = 'hot', viewerUserId = null, blockedUserIds = [], resolveImg = null }) {
    const blockedSet = new Set(Array.isArray(blockedUserIds) ? blockedUserIds : []);
    const targetComm = String(communityId || 'NUST').toUpperCase();
    const published = this.state.posts.filter((p) => {
      if (p.status !== 'PUBLISHED') return false;
      if (blockedSet.has(p.authorId)) return false;
      if (targetComm === 'NUST' || targetComm === 'ALL') return true;
      return p.communityId === targetComm;
    });

    const now = Date.now();
    const score = (p) => {
      const reacts = REACTIONS.reduce((sum, r) => sum + (p.reactions?.[r]?.length || 0), 0);
      const comments = this.state.comments.filter((c) => c.postId === p.id && !c.isDeleted).length;
      const ageHours = Math.max(1, (now - p.createdAt) / 3600_000);
      return (reacts * 1.5 + comments * 2.0 + 1) / Math.pow(ageHours + 2, 1.25);
    };

    published.sort((a, b) => {
      if (Boolean(a.isPinned) !== Boolean(b.isPinned)) return a.isPinned ? -1 : 1;
      if (sort === 'new') return b.createdAt - a.createdAt;
      return score(b) - score(a);
    });

    return published.slice(0, 80).map((p) => this.serializePost(p, viewerUserId, resolveImg));
  }

  getPostDetail(postId, viewerUserId = null, resolveImg = null, blockedUserIds = []) {
    const blockedSet = new Set(Array.isArray(blockedUserIds) ? blockedUserIds : []);
    const post = this.state.posts.find((p) => p.id === postId && p.status !== 'DELETED');
    if (!post) throw new Error('Post not found.');
    if (blockedSet.has(post.authorId)) throw new Error('Post unavailable.');
    if (post.status !== 'PUBLISHED' && post.authorId !== viewerUserId) {
      throw new Error('This post is currently awaiting moderation or unavailable.');
    }
    const comments = this.state.comments
      .filter((c) => c.postId === postId && !c.isDeleted && !blockedSet.has(c.authorId))
      .sort((a, b) => a.createdAt - b.createdAt)
      .map((c) => ({
        id: c.id,
        postId: c.postId,
        parentCommentId: c.parentCommentId || null,
        authorId: c.authorId || '',
        authorHandle: c.authorHandle,
        authorDepartment: c.authorDepartment || 'NUST',
        authorBatch: c.authorBatch || '',
        authorTrustTier: c.authorTrustTier || 'NEW',
        body: c.body,
        createdAt: c.createdAt
      }));
    return {
      post: this.serializePost(post, viewerUserId, resolveImg),
      comments
    };
  }

  // ==================== TRUSTED-ACCOUNT CIBO CAFE REVIEWS ====================
  getCafeRatingSummary(cafeId) {
    const list = (this.state.cafeReviews || []).filter((r) => r.cafeId === cafeId);
    if (list.length === 0) {
      return { reviewCount: 0, overallRating: 0, tasteScore: 0, hygieneScore: 0, valueScore: 0 };
    }
    const avg = (fn) => Math.round((list.reduce((sum, r) => sum + fn(r), 0) / list.length) * 10) / 10;
    const tasteScore = avg((r) => Number(r.tasteScore) || 0);
    const hygieneScore = avg((r) => Number(r.hygieneScore) || 0);
    const valueScore = avg((r) => Number(r.valueScore) || 0);
    const overallRating = Math.round(((tasteScore + hygieneScore + valueScore) / 3) * 10) / 10;
    return { reviewCount: list.length, overallRating, tasteScore, hygieneScore, valueScore };
  }

  getCafeReviews(cafeId, viewerUserId = null, blockedUserIds = []) {
    const blockedSet = new Set(Array.isArray(blockedUserIds) ? blockedUserIds : []);
    const allForCafe = (this.state.cafeReviews || []).filter((r) => r.cafeId === cafeId);
    const summary = this.getCafeRatingSummary(cafeId);
    const reviews = allForCafe
      .filter((r) => !blockedSet.has(r.authorId))
      .sort((a, b) => (b.updatedAt || b.createdAt) - (a.updatedAt || a.createdAt))
      .map((r) => ({
        id: r.id,
        cafeId: r.cafeId,
        authorId: r.authorId,
        authorHandle: r.authorHandle,
        authorDepartment: r.authorDepartment || 'NUST',
        tasteScore: r.tasteScore,
        hygieneScore: r.hygieneScore,
        valueScore: r.valueScore,
        overallRating: r.overallRating,
        comment: r.comment || '',
        canDelete: Boolean(viewerUserId && r.authorId === viewerUserId),
        createdAt: r.createdAt,
        updatedAt: r.updatedAt || r.createdAt
      }));
    return { ...summary, reviews };
  }

  upsertCafeReview(user, cafeId, { tasteScore, hygieneScore, valueScore, comment }) {
    if (user.trustTier !== 'TRUSTED' && user.trustTier !== 'MOD') {
      throw new Error('Only trusted accounts (2 verified posts) can submit cafe reviews.');
    }
    const cleanCafeId = String(cafeId || '').trim();
    if (!cleanCafeId) throw new Error('Invalid cafe.');
    const clamp = (v) => {
      const n = Number(v);
      if (!Number.isFinite(n) || n < 1 || n > 5) throw new Error('Scores must be between 1 and 5.');
      return Math.round(n * 10) / 10;
    };
    const taste = clamp(tasteScore);
    const hygiene = clamp(hygieneScore);
    const value = clamp(valueScore);
    const overall = Math.round(((taste + hygiene + value) / 3) * 10) / 10;
    const cleanComment = String(comment || '').trim().slice(0, 400);
    if (cleanComment && containsBlockedKeyword(cleanComment)) {
      throw new Error('Review blocked by campus safety filter.');
    }

    if (!Array.isArray(this.state.cafeReviews)) this.state.cafeReviews = [];
    const now = Date.now();
    let existing = this.state.cafeReviews.find((r) => r.cafeId === cleanCafeId && r.authorId === user.id);
    if (existing) {
      existing.tasteScore = taste;
      existing.hygieneScore = hygiene;
      existing.valueScore = value;
      existing.overallRating = overall;
      existing.comment = cleanComment;
      existing.authorHandle = user.handle;
      existing.authorDepartment = user.department;
      existing.updatedAt = now;
    } else {
      existing = {
        id: makeId('rev'),
        cafeId: cleanCafeId,
        authorId: user.id,
        authorHandle: user.handle,
        authorDepartment: user.department,
        tasteScore: taste,
        hygieneScore: hygiene,
        valueScore: value,
        overallRating: overall,
        comment: cleanComment,
        createdAt: now,
        updatedAt: now
      };
      this.state.cafeReviews.unshift(existing);
    }
    this.save();
    return {
      ok: true,
      review: { ...existing, canDelete: true },
      summary: this.getCafeRatingSummary(cleanCafeId)
    };
  }

  deleteCafeReview(user, cafeId, reviewId) {
    if (!Array.isArray(this.state.cafeReviews)) this.state.cafeReviews = [];
    const rev = this.state.cafeReviews.find((r) => r.id === reviewId && r.cafeId === cafeId);
    if (!rev) throw new Error('Review not found.');
    if (rev.authorId !== user.id && user.trustTier !== 'MOD') {
      throw new Error('Not authorized to delete this review.');
    }
    this.state.cafeReviews = this.state.cafeReviews.filter((r) => r.id !== reviewId);
    this.save();
    return { ok: true, summary: this.getCafeRatingSummary(cafeId) };
  }

  createPost(user, { communityId, flair, title, body, imageUrl }) {
    const comm = String(communityId || 'NUST').trim().toUpperCase();
    if (!COMMUNITY_IDS.has(comm)) throw new Error('Invalid community selected.');
    const cleanTitle = String(title || '').trim();
    const cleanBody = String(body || '').trim();
    if (cleanTitle.length < 4 || cleanTitle.length > 160) {
      throw new Error('Post title must be between 4 and 160 characters.');
    }
    if (cleanBody.length > 2500) {
      throw new Error('Post body must be under 2,500 characters.');
    }
    if (containsBlockedKeyword(`${cleanTitle} ${cleanBody}`)) {
      throw new Error('Post blocked by campus safety filter (academic dishonesty or prohibited content).');
    }

    const now = Date.now();
    // Graduated trust: NEW users' first 2 posts go to human review; TRUSTED & MOD publish immediately
    const status = (user.trustTier === 'TRUSTED' || user.trustTier === 'MOD')
      ? 'PUBLISHED'
      : 'PENDING_REVIEW';

    const post = {
      id: makeId('post'),
      communityId: comm,
      authorId: user.id,
      authorHandle: user.handle,
      authorDepartment: user.department,
      authorBatch: user.batch || '',
      authorTrustTier: user.trustTier,
      flair: String(flair || 'Discussion').trim().slice(0, 28) || 'Discussion',
      title: cleanTitle,
      body: cleanBody,
      imageUrl: String(imageUrl || '').trim(),
      status,
      isPinned: false,
      reactions: { UPVOTE: [user.id], FIRE: [], LAUGH: [], HELPFUL: [], CARE: [] },
      reports: [],
      createdAt: now,
      updatedAt: now
    };
    this.state.posts.unshift(post);
    this.save();

    return {
      ok: true,
      status,
      message: status === 'PENDING_REVIEW'
        ? 'Submitted for quick human review! Once 2 of your posts are approved, you unlock instant posting.'
        : 'Published live to c/' + comm,
      post: this.serializePost(post, user.id)
    };
  }

  toggleReaction(user, postId, reactionType) {
    const key = String(reactionType || '').trim().toUpperCase();
    if (!REACTIONS.includes(key)) {
      throw new Error(`Invalid reaction. Allowed: ${REACTIONS.join(', ')}`);
    }
    const post = this.state.posts.find((p) => p.id === postId && p.status === 'PUBLISHED');
    if (!post) throw new Error('Post not found.');

    if (!post.reactions) {
      post.reactions = { UPVOTE: [], FIRE: [], LAUGH: [], HELPFUL: [], CARE: [] };
    }
    const alreadyHad = Array.isArray(post.reactions[key]) && post.reactions[key].includes(user.id);
    // Remove user from any previous reaction on this post (1 active reaction per user)
    for (const r of REACTIONS) {
      post.reactions[r] = (post.reactions[r] || []).filter((uid) => uid !== user.id);
    }
    if (!alreadyHad) {
      post.reactions[key].push(user.id);
    }
    post.updatedAt = Date.now();
    this.save();
    return this.serializePost(post, user.id);
  }

  addComment(user, postId, { body, parentCommentId }) {
    const post = this.state.posts.find((p) => p.id === postId && p.status === 'PUBLISHED');
    if (!post) throw new Error('Post not found.');
    const cleanBody = String(body || '').trim();
    if (cleanBody.length < 1 || cleanBody.length > 1000) {
      throw new Error('Comment must be between 1 and 1,000 characters.');
    }
    if (containsBlockedKeyword(cleanBody)) {
      throw new Error('Comment blocked by campus safety filter.');
    }
    let validParent = null;
    if (parentCommentId) {
      const parent = this.state.comments.find((c) => c.id === parentCommentId && c.postId === postId && !c.isDeleted);
      if (parent) validParent = parent.id;
    }

    const comment = {
      id: makeId('cmt'),
      postId,
      parentCommentId: validParent,
      authorId: user.id,
      authorHandle: user.handle,
      authorDepartment: user.department,
      authorBatch: user.batch || '',
      authorTrustTier: user.trustTier,
      body: cleanBody,
      isDeleted: false,
      createdAt: Date.now()
    };
    this.state.comments.push(comment);
    this.save();
    return comment;
  }

  reportPost(user, postId, reason) {
    const post = this.state.posts.find((p) => p.id === postId && p.status === 'PUBLISHED');
    if (!post) throw new Error('Post not found.');
    if (!Array.isArray(post.reports)) post.reports = [];
    if (post.reports.some((r) => r.userId === user.id)) {
      return { ok: true, hidden: false, message: 'You already reported this post.' };
    }
    post.reports.push({
      userId: user.id,
      reason: String(reason || 'Community guideline violation').trim().slice(0, 120),
      createdAt: Date.now()
    });
    let hidden = false;
    if (post.reports.length >= REPORT_AUTO_HIDE_THRESHOLD && !post.isPinned) {
      post.status = 'HIDDEN_BY_REPORTS';
      hidden = true;
    }
    this.save();
    return {
      ok: true,
      hidden,
      message: hidden
        ? 'Post hidden pending moderator review after multiple student reports.'
        : 'Report received. Moderators will review this post.'
    };
  }

  deletePost(user, postId) {
    const post = this.state.posts.find((p) => p.id === postId);
    if (!post) throw new Error('Post not found.');
    if (post.authorId !== user.id && user.trustTier !== 'MOD') {
      throw new Error('Only the author or a moderator can delete this post.');
    }
    post.status = 'DELETED';
    this.save();
    return { ok: true };
  }

  // ==================== ADMIN / MODERATION QUEUE ====================
  getModerationOverview(resolveImg = null) {
    const enrich = (p) => {
      const author = this.state.users.find((u) => u.id === p.authorId);
      return {
        ...this.serializePost(p, null, resolveImg),
        authorId: p.authorId,
        authorApprovedPosts: author ? (author.approvedPostsCount || 0) : 0,
        authorEmailMasked: author ? (author.emailMasked || '') : '',
        reports: p.reports || []
      };
    };
    const pending = this.state.posts
      .filter((p) => p.status === 'PENDING_REVIEW' || p.status === 'HIDDEN_BY_REPORTS')
      .sort((a, b) => b.createdAt - a.createdAt)
      .map(enrich);
    const recentPublished = this.state.posts
      .filter((p) => p.status === 'PUBLISHED')
      .sort((a, b) => b.createdAt - a.createdAt)
      .slice(0, 40)
      .map(enrich);
    const users = this.state.users
      .map((u) => this.serializeUserProfile(u))
      .sort((a, b) => b.createdAt - a.createdAt);
    return {
      stats: {
        pendingCount: pending.length,
        reportedCount: this.state.posts.filter((p) => p.status !== 'DELETED' && (p.reports?.length || 0) > 0).length,
        publishedCount: this.state.posts.filter((p) => p.status === 'PUBLISHED').length,
        usersCount: users.length
      },
      pending,
      recentPublished,
      users
    };
  }

  moderatePost(postId, action) {
    const post = this.state.posts.find((p) => p.id === postId);
    if (!post) throw new Error('Post not found.');
    const act = String(action || '').toLowerCase();
    if (act === 'approve') {
      const wasPending = post.status === 'PENDING_REVIEW';
      post.status = 'PUBLISHED';
      post.reports = [];
      if (wasPending) {
        const author = this.state.users.find((u) => u.id === post.authorId);
        if (author) {
          author.approvedPostsCount = (author.approvedPostsCount || 0) + 1;
          if (author.trustTier === 'NEW' && author.approvedPostsCount >= TRUSTED_APPROVED_POST_THRESHOLD) {
            author.trustTier = 'TRUSTED';
            post.authorTrustTier = 'TRUSTED';
          }
        }
      }
    } else if (act === 'reject' || act === 'delete') {
      post.status = 'DELETED';
    } else if (act === 'pin') {
      post.isPinned = !post.isPinned;
    } else {
      throw new Error('Unknown moderation action (use approve, reject, pin, or delete).');
    }
    post.updatedAt = Date.now();
    this.save();
    return { ok: true, post: this.serializePost(post) };
  }

  setUserTrust(userId, tier) {
    const user = this.state.users.find((u) => u.id === userId);
    if (!user) throw new Error('User not found.');
    const next = String(tier || '').toUpperCase();
    if (next === 'BANNED') {
      if (!this.state.bannedEmailHashes.includes(user.emailHash)) {
        this.state.bannedEmailHashes.push(user.emailHash);
      }
      this.state.sessions = this.state.sessions.filter((s) => s.userId !== user.id);
      user.trustTier = 'BANNED';
    } else if (['NEW', 'TRUSTED', 'MOD'].includes(next)) {
      this.state.bannedEmailHashes = this.state.bannedEmailHashes.filter((h) => h !== user.emailHash);
      user.trustTier = next;
    } else {
      throw new Error('Tier must be NEW, TRUSTED, MOD, or BANNED.');
    }
    this.save();
    return { ok: true, user: this.serializeUserProfile(user) };
  }
}

module.exports = { CommunityStore, COMMUNITIES, REACTIONS };
