-- ReelHome admin database (Cloudflare D1, SQLite).
-- Designed for the Workers Free plan: few indexes on hot tables (each index adds a written row),
-- raw events kept briefly and rolled up into daily counts.

PRAGMA foreign_keys = ON;

-- Roles and administrators ------------------------------------------------------------
CREATE TABLE admin_roles (
  role        TEXT PRIMARY KEY CHECK (role IN ('OWNER','ADMINISTRATOR','MARKETING_MANAGER','VIEWER')),
  description TEXT NOT NULL,
  permissions TEXT NOT NULL            -- JSON array of permission strings
);

CREATE TABLE admins (
  email        TEXT PRIMARY KEY COLLATE NOCASE,
  role         TEXT NOT NULL REFERENCES admin_roles(role),
  display_name TEXT,
  status       TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active','disabled')),
  created_at   INTEGER NOT NULL,
  created_by   TEXT NOT NULL,
  last_seen_at INTEGER
);

CREATE TABLE audit_logs (
  id       INTEGER PRIMARY KEY AUTOINCREMENT,
  at       INTEGER NOT NULL,
  actor    TEXT NOT NULL,
  role     TEXT NOT NULL,
  action   TEXT NOT NULL,
  target   TEXT,
  summary  TEXT                         -- never contains credential values
);
CREATE INDEX idx_audit_at ON audit_logs(at);

-- Android remote configuration ---------------------------------------------------------
CREATE TABLE application_configuration (
  id                 INTEGER PRIMARY KEY CHECK (id = 1),
  published_revision INTEGER NOT NULL,
  published_json     TEXT NOT NULL,
  published_at       INTEGER NOT NULL,
  published_by       TEXT NOT NULL,
  draft_json         TEXT,
  draft_updated_at   INTEGER,
  draft_updated_by   TEXT
);

CREATE TABLE configuration_revisions (
  revision   INTEGER PRIMARY KEY AUTOINCREMENT,
  json       TEXT NOT NULL,
  action     TEXT NOT NULL CHECK (action IN ('initial','publish','rollback')),
  based_on   INTEGER,
  note       TEXT,
  created_at INTEGER NOT NULL,
  created_by TEXT NOT NULL
);

-- Settings and integrations -------------------------------------------------------------
CREATE TABLE settings (
  key        TEXT PRIMARY KEY,
  value_json TEXT NOT NULL,
  updated_at INTEGER NOT NULL,
  updated_by TEXT NOT NULL
);

CREATE TABLE integration_settings (
  integration TEXT PRIMARY KEY CHECK (integration IN ('meta','admob','tmdb')),
  config_json TEXT NOT NULL,           -- non-secret settings only
  enabled     INTEGER NOT NULL DEFAULT 0,
  updated_at  INTEGER NOT NULL,
  updated_by  TEXT NOT NULL
);

-- Write-only secrets entered in the dashboard. AES-256-GCM; the key lives in Worker secrets.
CREATE TABLE encrypted_credentials (
  id          TEXT PRIMARY KEY,         -- e.g. meta.capi_access_token
  integration TEXT NOT NULL,
  ciphertext  TEXT NOT NULL,            -- base64
  iv          TEXT NOT NULL,            -- base64, 12 random bytes per write
  key_id      TEXT NOT NULL,
  masked      TEXT NOT NULL,            -- e.g. ••••••3f9a
  created_at  INTEGER NOT NULL,
  created_by  TEXT NOT NULL,
  rotated_at  INTEGER
);

CREATE TABLE integration_health (
  integration TEXT PRIMARY KEY,
  status      TEXT NOT NULL,            -- not_configured | ok | error | warning
  checked_at  INTEGER NOT NULL,
  detail      TEXT
);

CREATE TABLE oauth_states (
  state      TEXT PRIMARY KEY,
  provider   TEXT NOT NULL,
  actor      TEXT NOT NULL,
  created_at INTEGER NOT NULL
);

-- Events ----------------------------------------------------------------------------------
CREATE TABLE event_definitions (
  event            TEXT PRIMARY KEY,    -- exact, case-sensitive Android event name
  friendly_name    TEXT NOT NULL,
  description      TEXT NOT NULL,
  category         TEXT NOT NULL,
  min_version_code INTEGER NOT NULL,
  meta_standard    INTEGER NOT NULL DEFAULT 0  -- 1 = Meta SDK standard event name
);

-- Raw accepted events, kept for a short window (default 48 h). WITHOUT ROWID: the event_id
-- primary key is the table itself, which also deduplicates.
CREATE TABLE event_ingestion (
  event_id     TEXT PRIMARY KEY,
  event        TEXT NOT NULL,
  version_code INTEGER NOT NULL,
  event_time   INTEGER NOT NULL,
  received_at  INTEGER NOT NULL,
  source       TEXT NOT NULL DEFAULT 'android'
) WITHOUT ROWID;
-- No secondary index on purpose: each index row is another billed write per event. The
-- table is small (48 h window), so Live Activity and cleanup scan it.

-- Daily counts, incremented as each new (non-duplicate) event is accepted.
CREATE TABLE event_daily_metrics (
  day          TEXT NOT NULL,           -- YYYY-MM-DD (UTC)
  event        TEXT NOT NULL,
  version_code INTEGER NOT NULL,
  count        INTEGER NOT NULL,
  PRIMARY KEY (day, event, version_code)
) WITHOUT ROWID;

-- Server-side Meta Conversions API delivery ------------------------------------------------
CREATE TABLE event_delivery_queue (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  destination     TEXT NOT NULL CHECK (destination IN ('meta_capi')),
  event_name      TEXT NOT NULL,
  event_id        TEXT NOT NULL,
  source          TEXT NOT NULL,        -- admin_test (only authorised source today)
  is_test         INTEGER NOT NULL,
  payload_json    TEXT NOT NULL,        -- no access tokens
  status          TEXT NOT NULL CHECK (status IN ('pending','delivered','failed','cancelled')),
  attempts        INTEGER NOT NULL DEFAULT 0,
  next_attempt_at INTEGER NOT NULL,
  last_error      TEXT,
  created_at      INTEGER NOT NULL,
  created_by      TEXT NOT NULL,
  UNIQUE (destination, event_id)
);
CREATE INDEX idx_queue_status ON event_delivery_queue(status, next_attempt_at);

CREATE TABLE event_delivery_logs (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  queue_id    INTEGER NOT NULL REFERENCES event_delivery_queue(id) ON DELETE CASCADE,
  at          INTEGER NOT NULL,
  outcome     TEXT NOT NULL,            -- delivered | retry | failed
  http_status INTEGER,
  detail      TEXT                      -- sanitised
);
CREATE INDEX idx_delivery_logs_at ON event_delivery_logs(at);

-- Cached external reports (Meta Marketing API, AdMob Reporting API) ------------------------
CREATE TABLE campaign_reports (
  cache_key  TEXT PRIMARY KEY,
  data_json  TEXT NOT NULL,
  fetched_at INTEGER NOT NULL
);

CREATE TABLE admob_reports (
  cache_key  TEXT PRIMARY KEY,
  data_json  TEXT NOT NULL,
  fetched_at INTEGER NOT NULL
);

-- Content (references to TMDB titles, never full catalogue copies) -------------------------
CREATE TABLE content_collections (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  kind        TEXT NOT NULL CHECK (kind IN ('collection','featured_movies','featured_tv')),
  title       TEXT NOT NULL,
  slug        TEXT NOT NULL UNIQUE,
  description TEXT,
  status      TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft','published')),
  position    INTEGER NOT NULL DEFAULT 0,
  starts_at   INTEGER,
  ends_at     INTEGER,
  updated_at  INTEGER NOT NULL,
  updated_by  TEXT NOT NULL
);

CREATE TABLE collection_items (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  collection_id INTEGER NOT NULL REFERENCES content_collections(id) ON DELETE CASCADE,
  tmdb_id       INTEGER NOT NULL,
  media_type    TEXT NOT NULL CHECK (media_type IN ('movie','tv')),
  title         TEXT NOT NULL,
  poster_path   TEXT,
  position      INTEGER NOT NULL DEFAULT 0,
  note          TEXT,
  UNIQUE (collection_id, tmdb_id, media_type)
);
CREATE INDEX idx_items_collection ON collection_items(collection_id, position);

CREATE TABLE banners (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  title       TEXT NOT NULL,
  subtitle    TEXT,
  tmdb_id     INTEGER,
  media_type  TEXT CHECK (media_type IN ('movie','tv')),
  image_path  TEXT,                    -- TMDB backdrop path, e.g. /abc.jpg
  action_url  TEXT,
  status      TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft','published')),
  position    INTEGER NOT NULL DEFAULT 0,
  starts_at   INTEGER,
  ends_at     INTEGER,
  updated_at  INTEGER NOT NULL,
  updated_by  TEXT NOT NULL
);

CREATE TABLE system_health_logs (
  id         INTEGER PRIMARY KEY AUTOINCREMENT,
  at         INTEGER NOT NULL,
  check_name TEXT NOT NULL,
  status     TEXT NOT NULL,
  latency_ms INTEGER,
  detail     TEXT
);
CREATE INDEX idx_health_at ON system_health_logs(at);
