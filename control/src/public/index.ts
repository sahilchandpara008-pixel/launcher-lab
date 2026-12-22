// reelhome-control: the only public Worker. It serves the Android app and nothing else.
//   GET  /api/v1/android/config   published remote configuration (no login, JSON only)
//   POST /api/v1/android/events   anonymous first-party usage counters (consent required)
//   GET  /api/v1/android/content  published featured rows and banners (not used by 2.5.0 yet)
// No administrator route exists on this Worker.

import { ANDROID_EVENT_SET } from "../shared/events";
import { PACKAGE, validateConfig, type AndroidConfig } from "../shared/config";
import { json, errorJson, now, utcDay } from "../shared/http";
import { sha256Hex } from "../shared/crypto";

export interface PublicEnv {
  DB: D1Database;
  EVENTS_RL?: RateLimit;
  CONFIG_RL?: RateLimit;
  RL_SALT?: string;
}

const CONFIG_TTL_MS = 30_000;
const BUDGET_TTL_MS = 30_000;
const MAX_EVENT_BYTES = 1024;
const EVENT_KEYS = ["schema", "package", "version_code", "event", "event_id", "event_time", "consent"];
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

// Per-isolate caches. The Cache API does nothing on workers.dev, so this keeps D1 reads low.
let configCache: { at: number; json: string; config: AndroidConfig; revision: number } | null = null;
let settingsCache: { at: number; minVersion: number; budget: number } | null = null;
let budgetCache: { at: number; day: string; count: number } | null = null;

async function loadConfig(env: PublicEnv) {
  if (configCache && Date.now() - configCache.at < CONFIG_TTL_MS) return configCache;
  const row = await env.DB.prepare("SELECT published_json, published_revision FROM application_configuration WHERE id = 1").first<{ published_json: string; published_revision: number }>();
  if (!row) throw new Error("no configuration row");
  const v = validateConfig(JSON.parse(row.published_json));
  if (!v.ok) throw new Error("stored configuration failed validation");
  configCache = { at: Date.now(), json: v.json, config: v.config, revision: row.published_revision };
  return configCache;
}

async function loadSettings(env: PublicEnv) {
  if (settingsCache && Date.now() - settingsCache.at < CONFIG_TTL_MS) return settingsCache;
  const rows = await env.DB.prepare("SELECT key, value_json FROM settings WHERE key IN ('general','app_info')").all<{ key: string; value_json: string }>();
  let minVersion = 17, budget = 15000;
  for (const r of rows.results) {
    const v = JSON.parse(r.value_json);
    if (r.key === "app_info" && Number.isInteger(v.min_event_version_code)) minVersion = v.min_event_version_code;
    if (r.key === "general" && Number.isInteger(v.daily_event_budget)) budget = v.daily_event_budget;
  }
  settingsCache = { at: Date.now(), minVersion, budget };
  return settingsCache;
}

async function todayCount(env: PublicEnv, day: string) {
  if (budgetCache && budgetCache.day === day && Date.now() - budgetCache.at < BUDGET_TTL_MS) return budgetCache;
  const r = await env.DB.prepare("SELECT COALESCE(SUM(count),0) AS n FROM event_daily_metrics WHERE day = ?").bind(day).first<{ n: number }>();
  budgetCache = { at: Date.now(), day, count: r?.n ?? 0 };
  return budgetCache;
}

async function limited(rl: RateLimit | undefined, request: Request, env: PublicEnv, scope: string) {
  if (!rl) return false;
  // The address is hashed in memory for the limiter key only. It is never stored or logged.
  const ip = request.headers.get("cf-connecting-ip") || "unknown";
  const key = scope + ":" + (await sha256Hex((env.RL_SALT || "reelhome") + ip)).slice(0, 32);
  const { success } = await rl.limit({ key });
  return !success;
}

async function handleConfig(request: Request, env: PublicEnv) {
  if (await limited(env.CONFIG_RL, request, env, "cfg")) return errorJson(429, "rate_limited", "Too many requests.");
  try {
    const c = await loadConfig(env);
    return new Response(c.json, {
      status: 200,
      headers: {
        "content-type": "application/json; charset=utf-8",
        "cache-control": "public, max-age=60",
        "x-content-type-options": "nosniff",
        "x-reelhome-revision": String(c.revision),
      },
    });
  } catch {
    // Never invent a configuration: the app keeps its cached copy when this is not 200.
    return errorJson(503, "unavailable", "Configuration is temporarily unavailable.");
  }
}

async function handleEvent(request: Request, env: PublicEnv, ctx: ExecutionContext) {
  const type = request.headers.get("content-type") || "";
  if (!/^application\/json\b/i.test(type)) return errorJson(415, "unsupported_media_type", "Send application/json.");
  const declared = Number(request.headers.get("content-length") || "0");
  if (declared > MAX_EVENT_BYTES) return errorJson(413, "too_large", "Event body is too large.");
  const raw = await request.text();
  if (new TextEncoder().encode(raw).length > MAX_EVENT_BYTES) return errorJson(413, "too_large", "Event body is too large.");
  if (await limited(env.EVENTS_RL, request, env, "evt")) return errorJson(429, "rate_limited", "Too many events.");

  let body: Record<string, unknown>;
  try {
    const parsed = JSON.parse(raw);
    if (typeof parsed !== "object" || parsed === null || Array.isArray(parsed)) throw new Error();
    body = parsed;
  } catch {
    return errorJson(400, "invalid_json", "Body must be a JSON object.");
  }
  const keys = Object.keys(body);
  const unexpected = keys.filter((k) => !EVENT_KEYS.includes(k));
  const missing = EVENT_KEYS.filter((k) => !(k in body));
  if (unexpected.length || missing.length) return errorJson(400, "invalid_fields", "Unexpected or missing fields.", { unexpected, missing });

  const t = now();
  const errors: string[] = [];
  if (body.schema !== 1) errors.push("schema");
  if (body.package !== PACKAGE) errors.push("package");
  if (typeof body.version_code !== "number" || !Number.isInteger(body.version_code) || body.version_code < 1 || body.version_code > 100000) errors.push("version_code");
  if (typeof body.event !== "string" || !ANDROID_EVENT_SET.has(body.event)) errors.push("event");
  if (typeof body.event_id !== "string" || !UUID.test(body.event_id)) errors.push("event_id");
  if (typeof body.event_time !== "number" || !Number.isInteger(body.event_time) || body.event_time < t - 7 * 86400 || body.event_time > t + 600) errors.push("event_time");
  if (body.consent !== true) errors.push("consent");
  if (errors.length) return errorJson(400, "invalid_event", "Event failed validation.", { fields: errors });

  let cfg, settings;
  try {
    [cfg, settings] = await Promise.all([loadConfig(env), loadSettings(env)]);
  } catch {
    return errorJson(503, "unavailable", "Event collection is temporarily unavailable.");
  }
  const event = body.event as string;
  const version = body.version_code as number;
  if (!cfg.config.analytics_events.includes(event)) return errorJson(403, "event_disabled", "This event is not enabled.");
  if (version < settings.minVersion) return errorJson(403, "version_not_accepted", "This app version does not send events.");

  const day = utcDay(t);
  const counted = await todayCount(env, day);
  if (counted.count >= settings.budget) return errorJson(429, "daily_budget_reached", "Daily event budget reached.");

  const ins = await env.DB.prepare(
    "INSERT OR IGNORE INTO event_ingestion(event_id, event, version_code, event_time, received_at, source) VALUES (?, ?, ?, ?, ?, 'android')",
  ).bind((body.event_id as string).toLowerCase(), event, version, body.event_time as number, t).run();
  if (!ins.meta.changes) return new Response(null, { status: 204 });
  ctx.waitUntil(
    env.DB.prepare(
      "INSERT INTO event_daily_metrics(day, event, version_code, count) VALUES (?, ?, ?, 1) ON CONFLICT(day, event, version_code) DO UPDATE SET count = count + 1",
    ).bind(day, event, version).run().then(() => { if (budgetCache && budgetCache.day === day) budgetCache.count++; }),
  );
  return new Response(null, { status: 202 });
}

async function handleContent(env: PublicEnv) {
  const t = now();
  const live = (p: string) => `${p}status = 'published' AND (${p}starts_at IS NULL OR ${p}starts_at <= ?1) AND (${p}ends_at IS NULL OR ${p}ends_at > ?1)`;
  const [cols, items, banners] = await env.DB.batch([
    env.DB.prepare(`SELECT id, kind, title, slug, description, position FROM content_collections WHERE ${live("")} ORDER BY position, id`).bind(t),
    env.DB.prepare(`SELECT i.collection_id, i.tmdb_id, i.media_type, i.title, i.poster_path, i.position FROM collection_items i JOIN content_collections c ON c.id = i.collection_id WHERE ${live("c.")} ORDER BY i.collection_id, i.position, i.id`).bind(t),
    env.DB.prepare(`SELECT id, title, subtitle, tmdb_id, media_type, image_path, action_url, position FROM banners WHERE ${live("")} ORDER BY position, id`).bind(t),
  ]);
  const byCol = new Map<number, unknown[]>();
  for (const i of items.results as Record<string, unknown>[]) {
    const list = byCol.get(i.collection_id as number) || [];
    list.push({ tmdb_id: i.tmdb_id, media_type: i.media_type, title: i.title, poster_path: i.poster_path });
    byCol.set(i.collection_id as number, list);
  }
  return json(
    {
      schema: 1,
      package: PACKAGE,
      collections: (cols.results as Record<string, unknown>[]).map((c) => ({ kind: c.kind, slug: c.slug, title: c.title, description: c.description, items: byCol.get(c.id as number) || [] })),
      banners: (banners.results as Record<string, unknown>[]).map((b) => ({ title: b.title, subtitle: b.subtitle, tmdb_id: b.tmdb_id, media_type: b.media_type, image_path: b.image_path, action_url: b.action_url })),
    },
    200,
    { "cache-control": "public, max-age=300" },
  );
}

export default {
  async fetch(request: Request, env: PublicEnv, ctx: ExecutionContext): Promise<Response> {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const m = request.method;
    if (path === "/api/v1/android/config") {
      if (m === "GET" || m === "HEAD") return handleConfig(request, env);
      return errorJson(405, "method_not_allowed", "Use GET.");
    }
    if (path === "/api/v1/android/events") {
      if (m === "POST") return handleEvent(request, env, ctx);
      return errorJson(405, "method_not_allowed", "Use POST.");
    }
    if (path === "/api/v1/android/content" && m === "GET") {
      try { return await handleContent(env); } catch { return errorJson(503, "unavailable", "Content is temporarily unavailable."); }
    }
    if (path === "/" || path === "/health") return json({ service: "reelhome-control", ok: true });
    return errorJson(404, "not_found", "Not found.");
  },
} satisfies ExportedHandler<PublicEnv>;

// Exported for tests.
export const __test = { reset() { configCache = null; settingsCache = null; budgetCache = null; } };
