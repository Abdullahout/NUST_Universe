'use strict';

const https = require('https');
const fs = require('fs');
const path = require('path');

const RTDB_URL = process.env.NUST_SHUTTLES_RTDB_URL || 'https://nust-shuttles-default-rtdb.firebaseio.com/.json';
const SEAT_CAPACITY = 13;
const STOP_PROXIMITY_METERS = 58;
const DWELL_SPEED_THRESHOLD_KMH = 6.5;
const DWELL_CONFIRM_SECONDS = 6;
const TICK_INTERVAL_MS = 2000;
const POLL_FALLBACK_MS = 4000;
const MAX_STORED_SAMPLES = 2500;
const MLP_TRANSITION_START = 20;
const MLP_HIDDEN_SIZE = 8;
const FEATURE_COUNT = 6;

const OCCUPANCY_LEVELS = {
  PLENTY: {
    code: 'PLENTY',
    label: 'Plenty of Seats',
    yAvail: 0.98,
    yOcc: 0.20,
    estOccupied: 2.5,
    binaryYes: true
  },
  HALF: {
    code: 'HALF',
    label: 'Half Full',
    yAvail: 0.85,
    yOcc: 0.55,
    estOccupied: 7.0,
    binaryYes: true
  },
  FEW: {
    code: 'FEW',
    label: '1–2 Seats Left',
    yAvail: 0.35,
    yOcc: 0.88,
    estOccupied: 11.5,
    binaryYes: true
  },
  FULL: {
    code: 'FULL',
    label: 'Full (No Seats)',
    yAvail: 0.02,
    yOcc: 1.00,
    estOccupied: 13.0,
    binaryYes: false
  }
};

// Physics-informed prior for 6-feature Logistic Regression:
// [remainingSeatsNorm, accumulatedHeatNorm, stopTemp, timeOfDayBusyness, isAtTerminal, isPostTerminal]
const LOGISTIC_PRIOR_W = [2.6, -1.45, -1.15, -0.85, 0.45, 0.20];
const LOGISTIC_PRIOR_B = -0.30;

function clamp(v, min, max) {
  return Math.max(min, Math.min(max, v));
}

function sigmoid(z) {
  if (z >= 0) {
    const ez = Math.exp(-z);
    return 1 / (1 + ez);
  }
  const ez = Math.exp(z);
  return ez / (1 + ez);
}

function haversineMeters(lat1, lng1, lat2, lng2) {
  const R = 6371000;
  const toRad = Math.PI / 180;
  const dLat = (lat2 - lat1) * toRad;
  const dLng = (lng2 - lng1) * toRad;
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(lat1 * toRad) * Math.cos(lat2 * toRad) *
    Math.sin(dLng / 2) * Math.sin(dLng / 2);
  return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

// Consistent time-of-day busyness curve in Pakistan Standard Time (UTC+5, NUST H-12 Islamabad)
function computeTimeOfDayBusyness(nowMs = Date.now()) {
  const pktDate = new Date(nowMs + 5 * 60 * 60 * 1000);
  const hour = pktDate.getUTCHours() + pktDate.getUTCMinutes() / 60;

  const gaussian = (center, sigma, amp) => {
    const diff = hour - center;
    return amp * Math.exp(-(diff * diff) / (2 * sigma * sigma));
  };

  // Campus class transition & commute peaks:
  // 08:45 morning rush, 10:55 mid-morning break, 13:05 lunch rush, 15:00 afternoon switch, 17:05 home rush
  const peakSignal = Math.max(
    gaussian(8.75, 0.65, 0.94),
    gaussian(10.92, 0.45, 0.66),
    gaussian(13.08, 0.72, 0.96),
    gaussian(15.00, 0.48, 0.70),
    gaussian(17.08, 0.72, 0.95)
  );

  const daytimeBase = hour >= 7.5 && hour <= 20.5 ? 0.16 : 0.06;
  return clamp(Math.max(daytimeBase, peakSignal), 0.05, 1.0);
}

function normalizeStopName(raw) {
  const s = String(raw || '').trim();
  if (!s) return null;
  const lower = s.toLowerCase();
  if (lower === 'nil' || lower === 'nill' || lower === 'null' || lower === 'none' || lower === 'n/a') {
    return null;
  }
  return s;
}

function parseFiniteNumber(v) {
  if (typeof v === 'number' && Number.isFinite(v)) return v;
  if (typeof v === 'string' && v.trim() !== '') {
    const n = Number(v);
    if (Number.isFinite(n)) return n;
  }
  return null;
}

function parseActiveStatus(obj) {
  if (typeof obj.isActive === 'boolean') return obj.isActive;
  if (typeof obj.active === 'boolean') return obj.active;
  const statusStr = String(obj.activeStatus || obj.status || '').trim().toLowerCase();
  if (['start', 'started', 'active', 'running', 'moving', 'online', 'on', 'true', '1'].includes(statusStr)) {
    return true;
  }
  if (['stop', 'stopped', 'inactive', 'offline', 'off', 'false', '0', 'parked'].includes(statusStr)) {
    return false;
  }
  const spd = parseFiniteNumber(obj.speedKmh ?? obj.speed);
  return spd !== null && spd > 1.0;
}

function parseShuttlesFromRtdb(rawRoot) {
  if (!rawRoot || typeof rawRoot !== 'object') return [];
  const candidates = [];

  const visit = (node, keyHint) => {
    if (!node || typeof node !== 'object') return;
    if (Array.isArray(node)) {
      node.forEach((item, idx) => visit(item, `${keyHint}_${idx}`));
      return;
    }

    const lat = parseFiniteNumber(node.latitude ?? node.lat);
    // Explicitly handle NUST RTDB typo "logitude"
    const lng = parseFiniteNumber(node.longitude ?? node.logitude ?? node.lng ?? node.lon);
    if (lat !== null && lng !== null && Math.abs(lat) > 0.1 && Math.abs(lng) > 0.1) {
      const id = String(node.deviceId || node.id || keyHint || 'shuttle').trim();
      const busNumber = String(node.busNumber ?? node.shuttleNumber ?? node.bus_no ?? node.number ?? '').trim();
      const name = busNumber ? `Shuttle ${busNumber}` : String(node.name || `Shuttle ${id.slice(-3)}`);
      const isActive = parseActiveStatus(node);
      const rawStatus = String(node.activeStatus || node.status || (isActive ? 'start' : 'stop')).trim();
      const speedKmh = parseFiniteNumber(node.speedKmh ?? node.speed);
      const lastActiveTime = parseFiniteNumber(node.lastActiveTime ?? node.timestamp ?? node.updatedAt);

      const routePath = [];
      let routeName = 'H-12 Loop';
      const routeObj = Array.isArray(node.route) ? node.route[0] : node.route;
      if (routeObj && typeof routeObj === 'object') {
        if (routeObj.routeName || routeObj.name) {
          routeName = String(routeObj.routeName || routeObj.name);
        }
        const pathArr = Array.isArray(routeObj.path) ? routeObj.path : [];
        for (const pt of pathArr) {
          if (!pt || typeof pt !== 'object') continue;
          const pLat = parseFiniteNumber(pt.lat ?? pt.latitude);
          const pLng = parseFiniteNumber(pt.lng ?? pt.longitude ?? pt.logitude);
          if (pLat !== null && pLng !== null) {
            routePath.push({
              lat: pLat,
              lng: pLng,
              stopName: normalizeStopName(pt.point ?? pt.stopName ?? pt.name)
            });
          }
        }
      }

      candidates.push({
        id,
        busNumber,
        name,
        routeName,
        latitude: lat,
        longitude: lng,
        isActive,
        rawStatus,
        speedKmh,
        lastActiveTime,
        routePath
      });
      return;
    }

    for (const [k, v] of Object.entries(node)) {
      if (v && typeof v === 'object') visit(v, k);
    }
  };

  visit(rawRoot, 'root');
  return candidates;
}

function createInitialMlpWeights() {
  // Deterministic small Xavier-like init (no random instability on boot)
  const w1 = [];
  const b1 = [];
  for (let h = 0; h < MLP_HIDDEN_SIZE; h++) {
    const row = [];
    for (let f = 0; f < FEATURE_COUNT; f++) {
      const seed = Math.sin((h + 1) * 12.9898 + (f + 1) * 78.233) * 43758.5453;
      const frac = seed - Math.floor(seed);
      row.push((frac - 0.5) * 0.45);
    }
    w1.push(row);
    b1.push(0);
  }
  // Output 0: seat availability logit; Output 1: occupancy logit
  const w2Avail = Array.from({ length: MLP_HIDDEN_SIZE }, (_, h) => (h % 2 === 0 ? 0.22 : -0.22));
  const b2Avail = 0;
  const w2Occ = Array.from({ length: MLP_HIDDEN_SIZE }, (_, h) => (h % 2 === 0 ? -0.20 : 0.20));
  const b2Occ = 0;
  return { w1, b1, w2Avail, b2Avail, w2Occ, b2Occ };
}

class ShuttleSeatEngine {
  constructor(modelFilePath) {
    this.modelFilePath = modelFilePath;
    this.rtdbRaw = {};
    this.shuttles = new Map();
    this.stops = new Map(); // stopKey -> { key, name, lat, lng, isTerminal, orderIndex, temperature, lastVisitedAt, visitCount }
    this.orderedStopKeys = [];

    this.feedMode = 'connecting'; // 'sse' | 'polling' | 'offline' | 'connecting'
    this.lastTelemetryAt = null;
    this.lastError = null;

    this.sseReq = null;
    this.pollTimer = null;
    this.tickTimer = null;
    this.reconnectTimer = null;
    this.saveTimer = null;
    this.started = false;

    this.model = {
      version: 1,
      terminalBaselineLoad: 4.5, // Learned baseline occupied seats (out of 13) when departing a terminal
      logistic: {
        w: [...LOGISTIC_PRIOR_W],
        b: LOGISTIC_PRIOR_B
      },
      mlp: createInitialMlpWeights(),
      metrics: {
        sampleCount: 0,
        trainAccuracy: null,
        avgLoss: null,
        lastTrainedAt: null
      },
      samples: [] // { id, timestamp, shuttleId, busNumber, occupancyLevel, yAvail, yOcc, estOccupied, features, stopName, note }
    };

    this.loadPersistedModel();
  }

  loadPersistedModel() {
    try {
      if (!fs.existsSync(this.modelFilePath)) return;
      const raw = JSON.parse(fs.readFileSync(this.modelFilePath, 'utf8'));
      if (raw && typeof raw === 'object') {
        if (typeof raw.terminalBaselineLoad === 'number' && Number.isFinite(raw.terminalBaselineLoad)) {
          this.model.terminalBaselineLoad = clamp(raw.terminalBaselineLoad, 0, SEAT_CAPACITY);
        }
        if (raw.logistic && Array.isArray(raw.logistic.w) && raw.logistic.w.length === FEATURE_COUNT) {
          this.model.logistic = {
            w: raw.logistic.w.map(Number),
            b: Number(raw.logistic.b) || 0
          };
        }
        if (raw.mlp && Array.isArray(raw.mlp.w1) && raw.mlp.w1.length === MLP_HIDDEN_SIZE) {
          this.model.mlp = raw.mlp;
        }
        if (raw.metrics && typeof raw.metrics === 'object') {
          this.model.metrics = { ...this.model.metrics, ...raw.metrics };
        }
        if (Array.isArray(raw.samples)) {
          this.model.samples = raw.samples.slice(-MAX_STORED_SAMPLES);
          this.model.metrics.sampleCount = this.model.samples.length;
        }
        if (raw.stopTemperatures && typeof raw.stopTemperatures === 'object') {
          for (const [key, s] of Object.entries(raw.stopTemperatures)) {
            if (!s || !s.name) continue;
            this.stops.set(key, {
              key,
              name: s.name,
              lat: Number(s.lat) || 0,
              lng: Number(s.lng) || 0,
              isTerminal: Boolean(s.isTerminal),
              orderIndex: Number(s.orderIndex) || 0,
              temperature: clamp(Number(s.temperature) || 0.35, 0.05, 1.0),
              lastVisitedAt: Number(s.lastVisitedAt) || Date.now(),
              visitCount: Number(s.visitCount) || 0
            });
          }
        }
      }
    } catch (err) {
      console.error('[ShuttleEngine] Could not load persisted model:', err.message);
    }
  }

  scheduleSave(immediate = false) {
    if (immediate) {
      if (this.saveTimer) {
        clearTimeout(this.saveTimer);
        this.saveTimer = null;
      }
      this.savePersistedModel();
      return;
    }
    if (this.saveTimer) return;
    this.saveTimer = setTimeout(() => {
      this.saveTimer = null;
      this.savePersistedModel();
    }, 15000);
  }

  savePersistedModel() {
    try {
      const stopTemperatures = {};
      for (const [k, s] of this.stops.entries()) {
        stopTemperatures[k] = {
          name: s.name,
          lat: s.lat,
          lng: s.lng,
          isTerminal: s.isTerminal,
          orderIndex: s.orderIndex,
          temperature: Math.round(s.temperature * 1000) / 1000,
          lastVisitedAt: s.lastVisitedAt,
          visitCount: s.visitCount
        };
      }
      const payload = {
        version: this.model.version,
        terminalBaselineLoad: Math.round(this.model.terminalBaselineLoad * 100) / 100,
        logistic: this.model.logistic,
        mlp: this.model.mlp,
        metrics: this.model.metrics,
        samples: this.model.samples.slice(-MAX_STORED_SAMPLES),
        stopTemperatures
      };
      const tmp = `${this.modelFilePath}.tmp`;
      fs.writeFileSync(tmp, JSON.stringify(payload, null, 2), 'utf8');
      fs.renameSync(tmp, this.modelFilePath);
    } catch (err) {
      console.error('[ShuttleEngine] Could not save model:', err.message);
    }
  }

  start() {
    if (this.started) return;
    this.started = true;
    this.fetchPollOnce();
    this.connectSseStream();
    this.tickTimer = setInterval(() => this.stepPhysicsTick(), TICK_INTERVAL_MS);
  }

  stop() {
    this.started = false;
    if (this.sseReq) {
      this.sseReq.destroy();
      this.sseReq = null;
    }
    if (this.pollTimer) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
    }
    if (this.tickTimer) {
      clearInterval(this.tickTimer);
      this.tickTimer = null;
    }
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    this.savePersistedModel();
  }

  startPollingFallback() {
    if (this.pollTimer) return;
    this.feedMode = 'polling';
    this.pollTimer = setInterval(() => this.fetchPollOnce(), POLL_FALLBACK_MS);
  }

  stopPollingFallback() {
    if (this.pollTimer) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
    }
  }

  fetchPollOnce() {
    const req = https.get(RTDB_URL, { timeout: 10000 }, (res) => {
      if (res.statusCode !== 200) {
        this.lastError = `RTDB HTTP ${res.statusCode}`;
        res.resume();
        return;
      }
      const chunks = [];
      res.on('data', (c) => chunks.push(c));
      res.on('end', () => {
        try {
          const parsed = JSON.parse(Buffer.concat(chunks).toString('utf8'));
          this.rtdbRaw = parsed && typeof parsed === 'object' ? parsed : {};
          this.lastError = null;
          if (this.feedMode === 'connecting' || this.feedMode === 'offline') {
            this.feedMode = 'polling';
          }
          this.ingestRtdbRoot(this.rtdbRaw);
        } catch (e) {
          this.lastError = `RTDB parse error: ${e.message}`;
        }
      });
    });
    req.on('error', (err) => {
      this.lastError = err.message;
      if (!this.lastTelemetryAt) this.feedMode = 'offline';
    });
    req.on('timeout', () => {
      req.destroy();
    });
  }

  connectSseStream() {
    if (!this.started) return;
    if (this.sseReq) {
      this.sseReq.destroy();
      this.sseReq = null;
    }

    const req = https.get(
      RTDB_URL,
      { headers: { Accept: 'text/event-stream' } },
      (res) => {
        if (res.statusCode !== 200) {
          this.lastError = `SSE HTTP ${res.statusCode}`;
          res.resume();
          this.startPollingFallback();
          this.scheduleSseReconnect();
          return;
        }

        this.feedMode = 'sse';
        this.lastError = null;
        this.stopPollingFallback();

        let buffer = '';
        let eventName = 'message';
        let dataLines = [];

        const dispatchEvent = () => {
          if (dataLines.length === 0) return;
          const payloadStr = dataLines.join('\n');
          dataLines = [];
          if (eventName === 'keep-alive' || !payloadStr || payloadStr === 'null') return;
          try {
            const evt = JSON.parse(payloadStr);
            this.applyRtdbSseEvent(eventName, evt);
          } catch {
            // Ignore partial/malformed frame
          }
        };

        res.setEncoding('utf8');
        res.on('data', (chunk) => {
          buffer += chunk;
          let nl;
          while ((nl = buffer.indexOf('\n')) >= 0) {
            const line = buffer.slice(0, nl).replace(/\r$/, '');
            buffer = buffer.slice(nl + 1);
            if (line === '') {
              dispatchEvent();
              eventName = 'message';
            } else if (line.startsWith('event:')) {
              eventName = line.slice(6).trim();
            } else if (line.startsWith('data:')) {
              dataLines.push(line.slice(5).trim());
            }
          }
        });

        res.on('end', () => {
          this.startPollingFallback();
          this.scheduleSseReconnect();
        });
        res.on('error', (err) => {
          this.lastError = err.message;
          this.startPollingFallback();
          this.scheduleSseReconnect();
        });
      }
    );

    req.on('error', (err) => {
      this.lastError = err.message;
      this.startPollingFallback();
      this.scheduleSseReconnect();
    });

    this.sseReq = req;
  }

  scheduleSseReconnect() {
    if (!this.started || this.reconnectTimer) return;
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null;
      this.connectSseStream();
    }, 10000);
  }

  applyRtdbSseEvent(eventName, evt) {
    if (!evt || typeof evt !== 'object') return;
    const rtdbPath = String(evt.path || '/');
    const data = evt.data;

    if (rtdbPath === '/') {
      if (eventName === 'patch' && data && typeof data === 'object') {
        this.rtdbRaw = { ...this.rtdbRaw, ...data };
      } else {
        this.rtdbRaw = data && typeof data === 'object' ? data : {};
      }
      this.ingestRtdbRoot(this.rtdbRaw);
      return;
    }

    const segments = rtdbPath.split('/').filter(Boolean);
    if (segments.length === 0) return;

    let cursor = this.rtdbRaw;
    for (let i = 0; i < segments.length - 1; i++) {
      const seg = segments[i];
      if (!cursor[seg] || typeof cursor[seg] !== 'object') cursor[seg] = {};
      cursor = cursor[seg];
    }
    const lastSeg = segments[segments.length - 1];
    if (eventName === 'patch' && data && typeof data === 'object' && cursor[lastSeg] && typeof cursor[lastSeg] === 'object') {
      cursor[lastSeg] = { ...cursor[lastSeg], ...data };
    } else if (data === null) {
      delete cursor[lastSeg];
    } else {
      cursor[lastSeg] = data;
    }
    this.ingestRtdbRoot(this.rtdbRaw);
  }

  syncStopsFromRoute(routePath) {
    if (!Array.isArray(routePath) || routePath.length === 0) return;
    const named = routePath.filter((p) => p.stopName);
    if (named.length === 0) return;

    const orderedKeys = [];
    const now = Date.now();
    named.forEach((pt, idx) => {
      const key = pt.stopName.toLowerCase().replace(/[^a-z0-9]+/g, '_');
      const isTerminal = idx === 0 || idx === named.length - 1;
      if (!orderedKeys.includes(key)) orderedKeys.push(key);

      const existing = this.stops.get(key);
      if (existing) {
        existing.lat = pt.lat;
        existing.lng = pt.lng;
        existing.orderIndex = idx;
        if (isTerminal) existing.isTerminal = true;
      } else {
        this.stops.set(key, {
          key,
          name: pt.stopName,
          lat: pt.lat,
          lng: pt.lng,
          isTerminal,
          orderIndex: idx,
          temperature: 0.35,
          lastVisitedAt: now,
          visitCount: 0
        });
      }
    });

    if (orderedKeys.length >= this.orderedStopKeys.length) {
      this.orderedStopKeys = orderedKeys;
    }
  }

  ingestRtdbRoot(rootObj) {
    const now = Date.now();
    this.lastTelemetryAt = now;
    const parsedList = parseShuttlesFromRtdb(rootObj);

    for (const s of parsedList) {
      this.syncStopsFromRoute(s.routePath);

      const prev = this.shuttles.get(s.id);
      let derivedSpeedKmh = s.speedKmh;
      if (prev && prev.lastTelemetryAt) {
        const dtSec = Math.max(0.5, (now - prev.lastTelemetryAt) / 1000);
        const movedM = haversineMeters(prev.latitude, prev.longitude, s.latitude, s.longitude);
        if (movedM >= 1.5 && movedM < 500) {
          const empKmh = (movedM / dtSec) * 3.6;
          derivedSpeedKmh = derivedSpeedKmh !== null ? 0.5 * derivedSpeedKmh + 0.5 * empKmh : empKmh;
        } else if (derivedSpeedKmh === null) {
          derivedSpeedKmh = 0;
        }
      }

      const nearestStop = this.findNearestStop(s.latitude, s.longitude);
      const nextStop = this.findNextStop(nearestStop);

      if (!prev) {
        this.shuttles.set(s.id, {
          ...s,
          derivedSpeedKmh: derivedSpeedKmh ?? 0,
          lastTelemetryAt: now,
          estimatedOccupiedSeats: this.model.terminalBaselineLoad,
          accumulatedHeat: 0.35,
          stopsVisitedSinceTerminal: nearestStop && nearestStop.stop.isTerminal ? 0 : 1,
          nearestStopKey: nearestStop ? nearestStop.stop.key : null,
          nearestStopDistanceM: nearestStop ? nearestStop.distanceM : null,
          nextStopKey: nextStop ? nextStop.key : null,
          dwellStopKey: null,
          dwellSeconds: 0,
          dwellHandledForKey: null,
          lastAdminCorrectionAt: null
        });
      } else {
        prev.busNumber = s.busNumber || prev.busNumber;
        prev.name = s.name;
        prev.routeName = s.routeName;
        prev.latitude = s.latitude;
        prev.longitude = s.longitude;
        prev.isActive = s.isActive;
        prev.rawStatus = s.rawStatus;
        prev.speedKmh = s.speedKmh;
        prev.derivedSpeedKmh = derivedSpeedKmh ?? 0;
        prev.lastActiveTime = s.lastActiveTime;
        prev.lastTelemetryAt = now;
        if (s.routePath.length > 0) prev.routePath = s.routePath;
        prev.nearestStopKey = nearestStop ? nearestStop.stop.key : prev.nearestStopKey;
        prev.nearestStopDistanceM = nearestStop ? nearestStop.distanceM : null;
        prev.nextStopKey = nextStop ? nextStop.key : prev.nextStopKey;
      }
    }
  }

  findNearestStop(lat, lng) {
    let best = null;
    let bestDist = Infinity;
    for (const stop of this.stops.values()) {
      const d = haversineMeters(lat, lng, stop.lat, stop.lng);
      if (d < bestDist) {
        bestDist = d;
        best = stop;
      }
    }
    return best ? { stop: best, distanceM: bestDist } : null;
  }

  findNextStop(nearestInfo) {
    if (!nearestInfo || this.orderedStopKeys.length === 0) return null;
    const idx = this.orderedStopKeys.indexOf(nearestInfo.stop.key);
    if (idx < 0) return nearestInfo.stop;
    const nextIdx = (idx + 1) % this.orderedStopKeys.length;
    return this.stops.get(this.orderedStopKeys[nextIdx]) || nearestInfo.stop;
  }

  stepPhysicsTick() {
    const now = Date.now();
    const dtSec = TICK_INTERVAL_MS / 1000;
    const busyness = computeTimeOfDayBusyness(now);

    // 1. Identify which stops currently have an active dwelling shuttle
    const coolingStopKeys = new Set();

    for (const shuttle of this.shuttles.values()) {
      if (!shuttle.isActive) {
        shuttle.dwellSeconds = 0;
        continue;
      }

      const nearest = this.findNearestStop(shuttle.latitude, shuttle.longitude);
      if (!nearest) continue;
      shuttle.nearestStopKey = nearest.stop.key;
      shuttle.nearestStopDistanceM = nearest.distanceM;
      const nextStop = this.findNextStop(nearest);
      shuttle.nextStopKey = nextStop ? nextStop.key : nearest.stop.key;

      const atStop = nearest.distanceM <= STOP_PROXIMITY_METERS;
      const lowSpeed = (shuttle.derivedSpeedKmh || 0) <= DWELL_SPEED_THRESHOLD_KMH;

      if (atStop) {
        if (shuttle.dwellStopKey === nearest.stop.key) {
          shuttle.dwellSeconds += lowSpeed ? dtSec : dtSec * 0.45;
        } else {
          shuttle.dwellStopKey = nearest.stop.key;
          shuttle.dwellSeconds = dtSec;
        }

        if (shuttle.dwellSeconds >= DWELL_CONFIRM_SECONDS) {
          coolingStopKeys.add(nearest.stop.key);

          // Trigger stop pickup/dropoff load update ONCE per visit to this stop
          if (shuttle.dwellHandledForKey !== nearest.stop.key) {
            shuttle.dwellHandledForKey = nearest.stop.key;
            const stop = nearest.stop;
            const tempBeforeCool = stop.temperature;
            stop.visitCount += 1;
            stop.lastVisitedAt = now;

            if (stop.isTerminal) {
              // Terminal resets accumulated route heat toward the model-learned terminal baseline
              shuttle.estimatedOccupiedSeats = clamp(this.model.terminalBaselineLoad, 0, SEAT_CAPACITY);
              shuttle.accumulatedHeat = tempBeforeCool * 0.35;
              shuttle.stopsVisitedSinceTerminal = 0;
            } else {
              shuttle.stopsVisitedSinceTerminal += 1;
              if (tempBeforeCool >= 0.45) {
                // Hot stop -> pickups dominate (filling seats up to 13)
                const pickupSeats = 1.4 + 5.6 * (tempBeforeCool - 0.35);
                shuttle.estimatedOccupiedSeats = clamp(
                  shuttle.estimatedOccupiedSeats + pickupSeats,
                  0,
                  SEAT_CAPACITY
                );
                shuttle.accumulatedHeat = clamp(shuttle.accumulatedHeat + tempBeforeCool, 0, 5.0);
              } else {
                // Cold stop -> drop-offs dominate (freeing seats)
                const dropoffSeats = 1.2 + 4.4 * (0.45 - tempBeforeCool);
                shuttle.estimatedOccupiedSeats = clamp(
                  shuttle.estimatedOccupiedSeats - dropoffSeats,
                  0,
                  SEAT_CAPACITY
                );
                shuttle.accumulatedHeat = Math.max(0, shuttle.accumulatedHeat - 0.28 * (1 - tempBeforeCool));
              }
            }
          }
        }
      } else {
        shuttle.dwellStopKey = null;
        shuttle.dwellSeconds = 0;
        if (nearest.distanceM > STOP_PROXIMITY_METERS * 1.8) {
          shuttle.dwellHandledForKey = null;
        }
      }
    }

    // 2. Update Place Temperatures for all named stops
    for (const stop of this.stops.values()) {
      if (coolingStopKeys.has(stop.key)) {
        // Cool down exponentially while shuttle dwells here
        stop.temperature = clamp(stop.temperature * Math.exp(-0.18 * dtSec), 0.05, 1.0);
        stop.lastVisitedAt = now;
      } else {
        // Warm up proportionally to time-of-day campus busyness
        const heatRatePerSec = 0.00035 + 0.0021 * busyness;
        stop.temperature = clamp(stop.temperature + heatRatePerSec * dtSec, 0.05, 1.0);
      }
    }

    if (this.stops.size > 0) {
      this.scheduleSave(false);
    }
  }

  buildFeatureVector(shuttle, nowMs = Date.now()) {
    const remainingSeatsNorm = clamp((SEAT_CAPACITY - shuttle.estimatedOccupiedSeats) / SEAT_CAPACITY, 0, 1);
    const accumulatedHeatNorm = clamp((shuttle.accumulatedHeat || 0) / 3.0, 0, 1);

    const nearestStop = shuttle.nearestStopKey ? this.stops.get(shuttle.nearestStopKey) : null;
    const nextStop = shuttle.nextStopKey ? this.stops.get(shuttle.nextStopKey) : null;
    const atStop = nearestStop && (shuttle.nearestStopDistanceM ?? 999) <= STOP_PROXIMITY_METERS * 1.4;
    const activeStop = atStop ? nearestStop : (nextStop || nearestStop);

    const stopTemp = activeStop ? clamp(activeStop.temperature, 0, 1) : 0.35;
    const busyness = computeTimeOfDayBusyness(nowMs);
    const isAtTerminal = nearestStop && nearestStop.isTerminal && (shuttle.nearestStopDistanceM ?? 999) <= STOP_PROXIMITY_METERS * 1.8 ? 1.0 : 0.0;
    const isPostTerminal = !isAtTerminal && (shuttle.stopsVisitedSinceTerminal ?? 3) <= 2 ? 1.0 : 0.0;

    return {
      features: [
        remainingSeatsNorm,
        accumulatedHeatNorm,
        stopTemp,
        busyness,
        isAtTerminal,
        isPostTerminal
      ],
      stopName: activeStop ? activeStop.name : 'Campus Loop',
      stopTemp,
      busyness,
      isAtTerminal: isAtTerminal > 0.5,
      isPostTerminal: isPostTerminal > 0.5
    };
  }

  predictLogistic(features) {
    let z = this.model.logistic.b;
    for (let i = 0; i < FEATURE_COUNT; i++) {
      z += this.model.logistic.w[i] * features[i];
    }
    return sigmoid(z);
  }

  forwardMlp(features) {
    const { w1, b1, w2Avail, b2Avail, w2Occ, b2Occ } = this.model.mlp;
    const h = new Array(MLP_HIDDEN_SIZE);
    for (let j = 0; j < MLP_HIDDEN_SIZE; j++) {
      let sum = b1[j];
      for (let i = 0; i < FEATURE_COUNT; i++) {
        sum += w1[j][i] * features[i];
      }
      h[j] = Math.tanh(sum);
    }
    let zAvail = b2Avail;
    let zOcc = b2Occ;
    for (let j = 0; j < MLP_HIDDEN_SIZE; j++) {
      zAvail += w2Avail[j] * h[j];
      zOcc += w2Occ[j] * h[j];
    }
    return {
      h,
      pAvail: sigmoid(zAvail),
      pOcc: sigmoid(zOcc)
    };
  }

  predictForShuttle(shuttle, nowMs = Date.now()) {
    const ctx = this.buildFeatureVector(shuttle, nowMs);
    const pLogistic = this.predictLogistic(ctx.features);
    const sampleCount = this.model.samples.length;

    let pSeatAvailable = pLogistic;
    let modelStage = sampleCount === 0 ? 'Physics Prior' : 'Calibrated Logistic';

    if (sampleCount >= MLP_TRANSITION_START) {
      const mlpOut = this.forwardMlp(ctx.features);
      const blend = clamp((sampleCount - MLP_TRANSITION_START) / 15, 0, 1);
      pSeatAvailable = (1 - blend) * pLogistic + blend * mlpOut.pAvail;
      modelStage = blend >= 0.99 ? 'Tiny 2-Layer ANN' : 'Logistic → ANN Blend';
    }

    pSeatAvailable = clamp(pSeatAvailable, 0.01, 0.99);
    const seatAvailable = pSeatAvailable >= 0.50;
    const margin = Math.abs(pSeatAvailable - 0.50) * 2; // 0..1

    let confidence = 'Low';
    if (sampleCount >= 8 && margin >= 0.45) confidence = 'High';
    else if (margin >= 0.28) confidence = 'Medium';

    const estimatedFreeSeats = Math.round(clamp(SEAT_CAPACITY - shuttle.estimatedOccupiedSeats, 0, SEAT_CAPACITY));
    const stopHeatLabel = ctx.stopTemp >= 0.68 ? 'Hot' : (ctx.stopTemp >= 0.38 ? 'Warm' : 'Cold');

    return {
      shuttleId: shuttle.id,
      busNumber: shuttle.busNumber,
      name: shuttle.name,
      isActive: shuttle.isActive,
      seatAvailable,
      availabilityLabel: seatAvailable ? 'Yes' : 'No',
      pSeatAvailable: Math.round(pSeatAvailable * 1000) / 1000,
      confidencePercent: Math.round((seatAvailable ? pSeatAvailable : 1 - pSeatAvailable) * 100),
      confidence,
      estimatedFreeSeats,
      estimatedOccupiedSeats: Math.round(shuttle.estimatedOccupiedSeats * 10) / 10,
      seatCapacity: SEAT_CAPACITY,
      currentOrNextStop: ctx.stopName,
      stopTemperature: Math.round(ctx.stopTemp * 100) / 100,
      stopHeatLabel,
      timeOfDayBusyness: Math.round(ctx.busyness * 100) / 100,
      isAtTerminal: ctx.isAtTerminal,
      isPostTerminal: ctx.isPostTerminal,
      modelStage,
      trainingSamples: sampleCount,
      lastAdminCorrectionAt: shuttle.lastAdminCorrectionAt
    };
  }

  recordAdminFeedback({ shuttleId, busNumber, occupancyLevel, note }) {
    const levelKey = String(occupancyLevel || '').trim().toUpperCase();
    const spec = OCCUPANCY_LEVELS[levelKey];
    if (!spec) {
      throw new Error('Invalid occupancyLevel. Expected PLENTY, HALF, FEW, or FULL.');
    }

    const idStr = String(shuttleId || '').trim();
    const busStr = String(busNumber || '').trim();
    let shuttle = this.shuttles.get(idStr);
    if (!shuttle && busStr) {
      for (const candidate of this.shuttles.values()) {
        if (candidate.busNumber === busStr) {
          shuttle = candidate;
          break;
        }
      }
    }

    // If shuttle hasn't been seen yet in RTDB, create a lightweight snapshot so admin training still works
    const now = Date.now();
    if (!shuttle) {
      shuttle = {
        id: idStr || `bus_${busStr || 'unknown'}`,
        busNumber: busStr,
        name: busStr ? `Shuttle ${busStr}` : 'Shuttle',
        routeName: 'H-12 Loop',
        latitude: 33.6425,
        longitude: 72.9910,
        isActive: true,
        rawStatus: 'start',
        derivedSpeedKmh: 12,
        lastTelemetryAt: now,
        estimatedOccupiedSeats: this.model.terminalBaselineLoad,
        accumulatedHeat: 0.4,
        stopsVisitedSinceTerminal: 1,
        nearestStopKey: null,
        nearestStopDistanceM: null,
        nextStopKey: null,
        dwellStopKey: null,
        dwellSeconds: 0,
        dwellHandledForKey: null,
        lastAdminCorrectionAt: null
      };
      this.shuttles.set(shuttle.id, shuttle);
    }

    // 1. Capture feature vector BEFORE nudging live load state (so model learns from true pre-observation features!)
    const ctx = this.buildFeatureVector(shuttle, now);
    const sample = {
      id: `fb_${now}_${Math.random().toString(36).slice(2, 7)}`,
      timestamp: now,
      shuttleId: shuttle.id,
      busNumber: shuttle.busNumber || busStr,
      occupancyLevel: spec.code,
      yAvail: spec.yAvail,
      yOcc: spec.yOcc,
      estOccupied: spec.estOccupied,
      features: ctx.features,
      stopName: ctx.stopName,
      note: String(note || '').trim().slice(0, 160)
    };

    this.model.samples.push(sample);
    if (this.model.samples.length > MAX_STORED_SAMPLES) {
      this.model.samples = this.model.samples.slice(-MAX_STORED_SAMPLES);
    }

    // 2. Immediately calibrate live shuttle seat tracker + learned terminal baseline
    shuttle.estimatedOccupiedSeats = clamp(
      0.85 * spec.estOccupied + 0.15 * shuttle.estimatedOccupiedSeats,
      0,
      SEAT_CAPACITY
    );
    shuttle.lastAdminCorrectionAt = now;

    if (ctx.isAtTerminal || ctx.isPostTerminal) {
      this.model.terminalBaselineLoad = clamp(
        0.82 * this.model.terminalBaselineLoad + 0.18 * spec.estOccupied,
        0,
        SEAT_CAPACITY
      );
    }

    // 3. Retrain regularized Logistic Regression & (when enough samples) Tiny 2-Layer MLP
    this.retrainModels();
    this.scheduleSave(true);

    return {
      ok: true,
      recorded: {
        id: sample.id,
        shuttleId: shuttle.id,
        busNumber: shuttle.busNumber,
        occupancyLevel: spec.code,
        label: spec.label,
        stopName: sample.stopName,
        timestamp: now
      },
      prediction: this.predictForShuttle(shuttle, now),
      modelMetrics: this.getModelSummary()
    };
  }

  retrainModels() {
    const samples = this.model.samples;
    const n = samples.length;
    if (n === 0) return;

    // --- Stage 1: L2-Regularized Logistic Regression (anchored gently toward physics prior) ---
    const w = [...this.model.logistic.w];
    let b = this.model.logistic.b;
    const lrLog = 0.18;
    const l2Prior = 0.08; // Prevents overfitting on small sample counts while enabling fast adaptation

    for (let epoch = 0; epoch < 65; epoch++) {
      const gradW = new Array(FEATURE_COUNT).fill(0);
      let gradB = 0;
      let weightSum = 0;

      for (let idx = 0; idx < n; idx++) {
        const s = samples[idx];
        // Slight recency weighting (1.0 -> 1.6 for newest observations) for fast campus adaptation
        const recencyW = 1.0 + 0.6 * (idx / Math.max(1, n - 1));
        weightSum += recencyW;

        let z = b;
        for (let i = 0; i < FEATURE_COUNT; i++) z += w[i] * s.features[i];
        const p = sigmoid(z);
        const err = (p - s.yAvail) * recencyW;

        for (let i = 0; i < FEATURE_COUNT; i++) {
          gradW[i] += err * s.features[i];
        }
        gradB += err;
      }

      for (let i = 0; i < FEATURE_COUNT; i++) {
        w[i] -= lrLog * (gradW[i] / weightSum + l2Prior * (w[i] - LOGISTIC_PRIOR_W[i]));
      }
      b -= lrLog * (gradB / weightSum + l2Prior * (b - LOGISTIC_PRIOR_B));
    }

    this.model.logistic = { w, b };

    // --- Stage 2: Tiny 2-Layer Multi-Task MLP (6 -> 8 tanh -> [pAvail, pOcc]) ---
    if (n >= MLP_TRANSITION_START) {
      const mlp = this.model.mlp;
      const lrMlp = 0.045;
      const l2 = 0.008;

      for (let epoch = 0; epoch < 110; epoch++) {
        const dW1 = Array.from({ length: MLP_HIDDEN_SIZE }, () => new Array(FEATURE_COUNT).fill(0));
        const dB1 = new Array(MLP_HIDDEN_SIZE).fill(0);
        const dW2A = new Array(MLP_HIDDEN_SIZE).fill(0);
        let dB2A = 0;
        const dW2O = new Array(MLP_HIDDEN_SIZE).fill(0);
        let dB2O = 0;
        let wSum = 0;

        for (let idx = 0; idx < n; idx++) {
          const s = samples[idx];
          const recencyW = 1.0 + 0.5 * (idx / Math.max(1, n - 1));
          wSum += recencyW;

          const { h, pAvail, pOcc } = this.forwardMlp(s.features);
          // Cross-entropy gradient for seat availability + auxiliary occupancy loss for fast representation learning
          const dZAvail = (pAvail - s.yAvail) * recencyW;
          const dZOcc = 0.65 * (pOcc - s.yOcc) * recencyW;

          dB2A += dZAvail;
          dB2O += dZOcc;

          for (let j = 0; j < MLP_HIDDEN_SIZE; j++) {
            dW2A[j] += dZAvail * h[j];
            dW2O[j] += dZOcc * h[j];
            const dH = dZAvail * mlp.w2Avail[j] + dZOcc * mlp.w2Occ[j];
            const dPreH = dH * (1 - h[j] * h[j]);
            dB1[j] += dPreH;
            for (let i = 0; i < FEATURE_COUNT; i++) {
              dW1[j][i] += dPreH * s.features[i];
            }
          }
        }

        for (let j = 0; j < MLP_HIDDEN_SIZE; j++) {
          mlp.w2Avail[j] -= lrMlp * (dW2A[j] / wSum + l2 * mlp.w2Avail[j]);
          mlp.w2Occ[j] -= lrMlp * (dW2O[j] / wSum + l2 * mlp.w2Occ[j]);
          mlp.b1[j] -= lrMlp * (dB1[j] / wSum);
          for (let i = 0; i < FEATURE_COUNT; i++) {
            mlp.w1[j][i] -= lrMlp * (dW1[j][i] / wSum + l2 * mlp.w1[j][i]);
          }
        }
        mlp.b2Avail -= lrMlp * (dB2A / wSum);
        mlp.b2Occ -= lrMlp * (dB2O / wSum);
      }
    }

    // --- Evaluate calibrated training metrics ---
    let correct = 0;
    let lossSum = 0;
    const blend = n >= MLP_TRANSITION_START ? clamp((n - MLP_TRANSITION_START) / 15, 0, 1) : 0;

    for (const s of samples) {
      const pLog = this.predictLogistic(s.features);
      const p = blend > 0 ? (1 - blend) * pLog + blend * this.forwardMlp(s.features).pAvail : pLog;
      const pSafe = clamp(p, 1e-5, 1 - 1e-5);
      lossSum += -(s.yAvail * Math.log(pSafe) + (1 - s.yAvail) * Math.log(1 - pSafe));
      const predYes = p >= 0.5;
      const actualYes = s.yAvail >= 0.5;
      if (predYes === actualYes) correct += 1;
    }

    this.model.metrics = {
      sampleCount: n,
      trainAccuracy: Math.round((correct / n) * 1000) / 10,
      avgLoss: Math.round((lossSum / n) * 1000) / 1000,
      lastTrainedAt: Date.now()
    };
  }

  resetModel() {
    this.model = {
      version: 1,
      terminalBaselineLoad: 4.5,
      logistic: {
        w: [...LOGISTIC_PRIOR_W],
        b: LOGISTIC_PRIOR_B
      },
      mlp: createInitialMlpWeights(),
      metrics: {
        sampleCount: 0,
        trainAccuracy: null,
        avgLoss: null,
        lastTrainedAt: null
      },
      samples: []
    };
    this.scheduleSave(true);
    return this.getModelSummary();
  }

  getModelSummary() {
    const n = this.model.samples.length;
    const stage = n === 0
      ? 'Physics Prior'
      : n < MLP_TRANSITION_START
        ? 'Calibrated Logistic'
        : n < MLP_TRANSITION_START + 15
          ? 'Logistic → ANN Blend'
          : 'Tiny 2-Layer ANN';

    return {
      stage,
      sampleCount: n,
      mlpActivationThreshold: MLP_TRANSITION_START,
      trainAccuracy: this.model.metrics.trainAccuracy,
      avgLoss: this.model.metrics.avgLoss,
      lastTrainedAt: this.model.metrics.lastTrainedAt,
      terminalBaselineLoad: Math.round(this.model.terminalBaselineLoad * 10) / 10,
      logisticWeights: this.model.logistic.w.map((v) => Math.round(v * 1000) / 1000),
      logisticBias: Math.round(this.model.logistic.b * 1000) / 1000,
      recentSamples: this.model.samples.slice(-15).reverse()
    };
  }

  getPublicPredictionsPayload() {
    const now = Date.now();
    const predictions = [];
    for (const shuttle of this.shuttles.values()) {
      predictions.push(this.predictForShuttle(shuttle, now));
    }
    predictions.sort((a, b) => Number(b.isActive) - Number(a.isActive) || a.name.localeCompare(b.name));

    const stops = Array.from(this.stops.values())
      .sort((a, b) => a.orderIndex - b.orderIndex)
      .map((s) => ({
        key: s.key,
        name: s.name,
        lat: s.lat,
        lng: s.lng,
        isTerminal: s.isTerminal,
        temperature: Math.round(s.temperature * 100) / 100,
        heatLabel: s.temperature >= 0.68 ? 'Hot' : (s.temperature >= 0.38 ? 'Warm' : 'Cold'),
        lastVisitedAt: s.lastVisitedAt,
        visitCount: s.visitCount
      }));

    return {
      generatedAt: now,
      feedMode: this.feedMode,
      lastTelemetryAt: this.lastTelemetryAt,
      timeOfDayBusyness: Math.round(computeTimeOfDayBusyness(now) * 100) / 100,
      modelStage: this.getModelSummary().stage,
      trainingSamples: this.model.samples.length,
      trainAccuracy: this.model.metrics.trainAccuracy,
      terminalBaselineLoad: Math.round(this.model.terminalBaselineLoad * 10) / 10,
      predictions,
      stops
    };
  }
}

module.exports = {
  ShuttleSeatEngine,
  OCCUPANCY_LEVELS,
  computeTimeOfDayBusyness
};
