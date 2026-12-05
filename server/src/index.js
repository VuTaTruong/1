'use strict';
require('dotenv').config();
const express = require('express');
const helmet = require('helmet');
const rateLimit = require('express-rate-limit');
const Database = require('better-sqlite3');
const crypto = require('node:crypto');
const path = require('node:path');

const PORT = Number(process.env.PORT || 8080);
const INGEST_TOKEN = process.env.VUTARIDE_INGEST_TOKEN || '';
const PUBLIC_BASE_URL = (process.env.PUBLIC_BASE_URL || '').replace(/\/$/, '');
const DB_PATH = process.env.DB_PATH || path.join(__dirname, '..', 'data', 'vutaride.sqlite');
if (!INGEST_TOKEN || INGEST_TOKEN.length < 32) throw new Error('Set VUTARIDE_INGEST_TOKEN to a random secret of at least 32 characters');
if (!PUBLIC_BASE_URL.startsWith('https://')) throw new Error('PUBLIC_BASE_URL must be an HTTPS URL');
require('node:fs').mkdirSync(path.dirname(DB_PATH), { recursive: true });
const db = new Database(DB_PATH);
db.pragma('journal_mode = WAL');
db.exec(`
CREATE TABLE IF NOT EXISTS locations (
 id INTEGER PRIMARY KEY AUTOINCREMENT, session_id TEXT NOT NULL,
 latitude REAL NOT NULL, longitude REAL NOT NULL, speed_kmh REAL,
 distance_km REAL, elapsed_seconds INTEGER, recording INTEGER NOT NULL,
 timestamp_utc TEXT NOT NULL, received_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_locations_session_time ON locations(session_id, id DESC);
CREATE TABLE IF NOT EXISTS shares (
 token_hash TEXT PRIMARY KEY, session_id TEXT NOT NULL,
 expires_at TEXT NOT NULL, revoked_at TEXT, created_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS contacts (
 id TEXT PRIMARY KEY, name TEXT NOT NULL, destination TEXT NOT NULL,
 active INTEGER NOT NULL DEFAULT 1, created_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS access_logs (
 id INTEGER PRIMARY KEY AUTOINCREMENT, share_id TEXT NOT NULL,
 accessed_at TEXT NOT NULL, ip_hash TEXT NOT NULL, user_agent TEXT
);
CREATE INDEX IF NOT EXISTS idx_access_share ON access_logs(share_id, id DESC);
`);
// Forward-compatible migration for existing 2.7.0 databases.
const columns = db.prepare('PRAGMA table_info(shares)').all().map(c => c.name);
if (!columns.includes('share_id')) db.exec('ALTER TABLE shares ADD COLUMN share_id TEXT');
if (!columns.includes('contact_id')) db.exec('ALTER TABLE shares ADD COLUMN contact_id TEXT');
db.exec("UPDATE shares SET share_id=lower(hex(randomblob(12))) WHERE share_id IS NULL");

const app = express();
app.disable('x-powered-by');
app.set('trust proxy', 1);
app.use(helmet({ contentSecurityPolicy: { directives: { defaultSrc: ["'self'"], scriptSrc: ["'self'"], styleSrc: ["'self'", "'unsafe-inline'"], connectSrc: ["'self'"], frameSrc: ['https://www.openstreetmap.org'], imgSrc: ["'self'", 'https://*.tile.openstreetmap.org', 'data:'] } } }));
app.use(express.json({ limit: '16kb' }));
app.use('/api/', rateLimit({ windowMs: 60_000, limit: 120, standardHeaders: 'draft-7', legacyHeaders: false }));
const sha = value => crypto.createHash('sha256').update(value).digest('hex');
const safeEqual = (a, b) => { const aa = Buffer.from(a); const bb = Buffer.from(b); return aa.length === bb.length && crypto.timingSafeEqual(aa, bb); };
function requireIngest(req, res, next) {
  const auth = req.get('authorization') || '';
  const supplied = auth.startsWith('Bearer ') ? auth.slice(7) : '';
  if (!supplied || !safeEqual(supplied, INGEST_TOKEN)) return res.status(401).json({ error: 'unauthorized' });
  next();
}
function validSession(s) { return typeof s === 'string' && /^[A-Za-z0-9_-]{8,80}$/.test(s); }
app.get('/healthz', (_req, res) => res.json({ ok: true, service: 'vutaride-live', version: '2.8.0' }));
// Compatible with VutaRide 2.6 POST payload.
app.post('/api/v1/locations', requireIngest, (req, res) => {
  const p = req.body || {};
  if (!validSession(p.session_id) || !Number.isFinite(p.latitude) || !Number.isFinite(p.longitude) || Math.abs(p.latitude) > 90 || Math.abs(p.longitude) > 180 || typeof p.timestamp_utc !== 'string') return res.status(400).json({ error: 'invalid_payload' });
  const received = new Date().toISOString();
  db.prepare(`INSERT INTO locations(session_id,latitude,longitude,speed_kmh,distance_km,elapsed_seconds,recording,timestamp_utc,received_at) VALUES(?,?,?,?,?,?,?,?,?)`)
    .run(p.session_id, p.latitude, p.longitude, finiteOrNull(p.speed_kmh), finiteOrNull(p.distance_km), intOrNull(p.elapsed_seconds), p.recording ? 1 : 0, p.timestamp_utc.slice(0, 40), received);
  // Retain at most 20,000 points per session; expire old data after 30 days.
  db.prepare(`DELETE FROM locations WHERE session_id=? AND id NOT IN (SELECT id FROM locations WHERE session_id=? ORDER BY id DESC LIMIT 20000)`).run(p.session_id, p.session_id);
  db.prepare(`DELETE FROM locations WHERE received_at < datetime('now','-30 days')`).run();
  res.status(201).json({ ok: true, received_at: received });
});
function finiteOrNull(v) { return Number.isFinite(v) ? v : null; }
function intOrNull(v) { return Number.isInteger(v) && v >= 0 ? v : null; }
// Family contacts are named recipients. A share URL remains a bearer link: anyone
// possessing it can view the ride until expiry/revocation; contact metadata is not identity proof.
app.get('/api/v1/contacts', requireIngest, (_req, res) => {
  res.json({ contacts: db.prepare('SELECT id,name,destination,created_at FROM contacts WHERE active=1 ORDER BY created_at DESC').all() });
});
app.post('/api/v1/contacts', requireIngest, (req, res) => {
  const name = typeof req.body?.name === 'string' ? req.body.name.trim().slice(0, 80) : '';
  const destination = typeof req.body?.destination === 'string' ? req.body.destination.trim().slice(0, 160) : '';
  if (!name || !destination) return res.status(400).json({ error: 'name_and_destination_required' });
  const id = crypto.randomUUID();
  db.prepare('INSERT INTO contacts(id,name,destination,created_at) VALUES(?,?,?,?)').run(id,name,destination,new Date().toISOString());
  res.status(201).json({ id,name,destination });
});
app.delete('/api/v1/contacts/:id', requireIngest, (req, res) => {
  const result = db.prepare('UPDATE contacts SET active=0 WHERE id=?').run(req.params.id);
  res.json({ removed: result.changes > 0 });
});
// Create an individual, expiring link for an optional family contact.
app.post('/api/v1/sessions/:sessionId/share', requireIngest, (req, res) => {
  const sessionId = req.params.sessionId;
  if (!validSession(sessionId)) return res.status(400).json({ error: 'invalid_session' });
  const hours = Number(req.body?.expires_in_hours || 12);
  if (!Number.isInteger(hours) || hours < 1 || hours > 72) return res.status(400).json({ error: 'expiry_must_be_1_to_72_hours' });
  const contactId = typeof req.body?.contact_id === 'string' ? req.body.contact_id : null;
  if (contactId && !db.prepare('SELECT id FROM contacts WHERE id=? AND active=1').get(contactId)) return res.status(404).json({ error: 'contact_not_found' });
  const token = crypto.randomBytes(32).toString('base64url');
  const shareId = crypto.randomUUID();
  const expires = new Date(Date.now() + hours * 3600_000).toISOString();
  db.prepare('INSERT INTO shares(token_hash,session_id,expires_at,created_at,share_id,contact_id) VALUES(?,?,?,?,?,?)').run(sha(token), sessionId, expires, new Date().toISOString(), shareId, contactId);
  res.status(201).json({ share_id: shareId, url: `${PUBLIC_BASE_URL}/s/${token}`, expires_at: expires });
});
app.get('/api/v1/sessions/:sessionId/shares', requireIngest, (req, res) => {
  if (!validSession(req.params.sessionId)) return res.status(400).json({ error: 'invalid_session' });
  const rows = db.prepare(`SELECT s.share_id,s.expires_at,s.revoked_at,s.created_at,c.name AS contact_name,
    (SELECT COUNT(*) FROM access_logs a WHERE a.share_id=s.share_id) AS access_count,
    (SELECT MAX(accessed_at) FROM access_logs a WHERE a.share_id=s.share_id) AS last_access_at
    FROM shares s LEFT JOIN contacts c ON c.id=s.contact_id WHERE s.session_id=? ORDER BY s.created_at DESC LIMIT 50`).all(req.params.sessionId);
  res.json({ shares: rows });
});
app.post('/api/v1/shares/:shareId/revoke', requireIngest, (req, res) => {
  const result = db.prepare('UPDATE shares SET revoked_at=? WHERE share_id=? AND revoked_at IS NULL').run(new Date().toISOString(), req.params.shareId);
  res.json({ revoked: result.changes > 0 });
});
app.post('/api/v1/sessions/:sessionId/stop', requireIngest, (req, res) => {
  if (!validSession(req.params.sessionId)) return res.status(400).json({ error: 'invalid_session' });
  const result = db.prepare('UPDATE shares SET revoked_at=? WHERE session_id=? AND revoked_at IS NULL').run(new Date().toISOString(), req.params.sessionId);
  res.json({ revoked_count: result.changes });
});
app.get('/api/v1/shares/:shareId/access-logs', requireIngest, (req, res) => {
  const logs = db.prepare('SELECT accessed_at,user_agent FROM access_logs WHERE share_id=? ORDER BY id DESC LIMIT 100').all(req.params.shareId);
  res.json({ logs });
});
function logShareAccess(shareId, req) {
  const ipHash = sha(String(req.ip || '').slice(0, 64));
  const ua = String(req.get('user-agent') || '').slice(0, 240);
  db.prepare('INSERT INTO access_logs(share_id,accessed_at,ip_hash,user_agent) VALUES(?,?,?,?)').run(shareId,new Date().toISOString(),ipHash,ua);
}
function getActiveShare(token) {
  if (typeof token !== 'string' || token.length < 32 || token.length > 128) return null;
  return db.prepare(`SELECT session_id,expires_at,share_id FROM shares WHERE token_hash=? AND revoked_at IS NULL AND expires_at > ?`).get(sha(token), new Date().toISOString()) || null;
}
app.get('/api/v1/share/:token', (req, res) => {
  const share = getActiveShare(req.params.token);
  if (!share) return res.status(404).json({ error: 'share_not_found_or_expired' });
  const latest = db.prepare('SELECT latitude,longitude,speed_kmh,distance_km,elapsed_seconds,recording,timestamp_utc,received_at FROM locations WHERE session_id=? ORDER BY id DESC LIMIT 1').get(share.session_id);
  if (!latest) return res.status(404).json({ error: 'no_location_yet' });
  res.set('Cache-Control', 'no-store').json({ location: latest, expires_at: share.expires_at });
});
app.post('/api/v1/share/:token/revoke', requireIngest, (req, res) => {
  const tokenHash = sha(req.params.token);
  const result = db.prepare('UPDATE shares SET revoked_at=? WHERE token_hash=? AND revoked_at IS NULL').run(new Date().toISOString(), tokenHash);
  res.json({ revoked: result.changes > 0 });
});
app.get('/s/:token', (req, res) => { const share=getActiveShare(req.params.token); if (!share) return res.status(404).send('Liên kết chia sẻ không hợp lệ hoặc đã hết hạn.'); logShareAccess(share.share_id, req); res.set('Cache-Control', 'no-store').sendFile(path.join(__dirname, '..', 'public', 'index.html')); });
app.use('/s', express.static(path.join(__dirname, '..', 'public'), { maxAge: '5m' }));
app.use((err, _req, res, _next) => { console.error(err.message); res.status(500).json({ error: 'internal_error' }); });
app.listen(PORT, '0.0.0.0', () => console.log(`VutaRide Live server listening on ${PORT}`));
