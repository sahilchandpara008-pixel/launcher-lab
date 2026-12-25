import type { Admin, AdminEnv } from "./env";
import { can } from "./env";
import { json, errorJson, csv, now, utcDay } from "../shared/http";
import { ANDROID_EVENTS, META_ACTIVATION_EVENT } from "../shared/events";
import { AD_LIMITS, DEFAULT_CONFIG, diffConfig, validateConfig, type AndroidConfig } from "../shared/config";
import {
  audit, getSetting, putSetting, getIntegration, putIntegration, setHealth,
  CREDENTIALS, USER_SETTABLE, storeCredential, deleteCredential, listCredentials, rotateCredentials, encryptionReady, readCredential,
} from "./store";
import { META_TEST_EVENT_NAMES, buildTestEvent, campaignInsights, deliver, loadMeta, testConnection, validateMetaConfig, type MetaConfig } from "./meta";
import { admobReport, finishOAuth, loadAdmob, redirectUri, startOAuth, type AdmobConfig } from "./admob";

export class HttpError extends Error {
  constructor(public status: number, public code: string, message: string, public extra: Record<string, unknown> = {}) { super(message); }
}

export interface Ctx { request: Request; env: AdminEnv; admin: Admin; url: URL; params: Record<string, string>; exec: ExecutionContext }
type Handler = (c: Ctx) => Promise<Response>;

function need(c: Ctx, perm: string) {
  if (!can(c.admin, perm)) throw new HttpError(403, "forbidden", "Your role does not allow this action.");
}

async function body<T = Record<string, unknown>>(c: Ctx): Promise<T> {
  const text = await c.request.text();
  if (text.length > 64 * 1024) throw new HttpError(413, "too_large", "Request is too large.");
  try {
    const v = JSON.parse(text || "{}");
    if (typeof v !== "object" || v === null || Array.isArray(v)) throw new Error();
    return v as T;
  } catch {
    throw new HttpError(400, "invalid_json", "Body must be a JSON object.");
  }
}

// ---- Date ranges ------------------------------------------------------------------------------
const DAY = /^\d{4}-\d{2}-\d{2}$/;
export function range(url: URL): { from: string; to: string; label: string } {
  const preset = url.searchParams.get("range") || "7d";
  const today = utcDay(now());
  const shift = (n: number) => utcDay(now() - n * 86400);
  switch (preset) {
    case "today": return { from: today, to: today, label: "Today (UTC)" };
    case "yesterday": return { from: shift(1), to: shift(1), label: "Yesterday (UTC)" };
    case "7d": return { from: shift(6), to: today, label: "Last 7 days" };
    case "30d": return { from: shift(29), to: today, label: "Last 30 days" };
    case "90d": return { from: shift(89), to: today, label: "Last 90 days" };
    case "custom": {
      const from = url.searchParams.get("from") || "", to = url.searchParams.get("to") || "";
      if (!DAY.test(from) || !DAY.test(to) || from > to) throw new HttpError(400, "invalid_range", "Choose a valid start and end date.");
      if ((Date.parse(to) - Date.parse(from)) / 86400000 > 400) throw new HttpError(400, "invalid_range", "Choose 400 days or fewer.");
      return { from, to, label: `${from} to ${to}` };
    }
    default: throw new HttpError(400, "invalid_range", "Unknown date range.");
  }
}

// ---- Configuration ------------------------------------------------------------------------------
async function configState(env: AdminEnv) {
  const row = await env.DB.prepare("SELECT * FROM application_configuration WHERE id = 1").first<Record<string, any>>();
  if (!row) throw new HttpError(500, "config_missing", "Configuration row is missing. Run the migrations.");
  function readConfig(json: string): AndroidConfig {
    const v = validateConfig(JSON.parse(json));
    if (!v.ok) throw new HttpError(500, "invalid_config", "Stored configuration failed validation.");
    return v.config;
  }
  const published = readConfig(row.published_json);
  const draft = row.draft_json ? readConfig(row.draft_json) : null;
  return { row, published, draft };
}

async function publishConfig(c: Ctx, cfg: AndroidConfig, action: "publish" | "rollback", note: string | null, basedOn: number | null) {
  const v = validateConfig(cfg);
  if (!v.ok) throw new HttpError(400, "invalid_config", "Configuration is not valid.", { errors: v.errors });
  const t = now();
  const res = await c.env.DB.prepare("INSERT INTO configuration_revisions(json, action, based_on, note, created_at, created_by) VALUES (?, ?, ?, ?, ?, ?) RETURNING revision")
    .bind(v.json, action, basedOn, note, t, c.admin.email).first<{ revision: number }>();
  await c.env.DB.prepare("UPDATE application_configuration SET published_revision = ?, published_json = ?, published_at = ?, published_by = ?, draft_json = NULL, draft_updated_at = NULL, draft_updated_by = NULL WHERE id = 1")
    .bind(res!.revision, v.json, t, c.admin.email).run();
  return res!.revision;
}

const routes: [string, string, Handler][] = [];
const on = (method: string, path: string, h: Handler) => routes.push([method, path, h]);

on("GET", "/me", async (c) => json({ email: c.admin.email, role: c.admin.role, permissions: c.admin.permissions, environment: c.env.ENVIRONMENT, logout_url: c.url.hostname === "reelhome-panel.help-raxmon.workers.dev" ? "/logout" : "/cdn-cgi/access/logout" }));

// Overview -------------------------------------------------------------------------------------------
on("GET", "/overview", async (c) => {
  need(c, "view");
  const r = range(c.url);
  const [totals, byDay, top, cfg, health, appInfo, creds, queue] = await Promise.all([
    c.env.DB.prepare("SELECT COALESCE(SUM(count),0) AS n FROM event_daily_metrics WHERE day BETWEEN ? AND ?").bind(r.from, r.to).first<{ n: number }>(),
    c.env.DB.prepare("SELECT day, SUM(count) AS n FROM event_daily_metrics WHERE day BETWEEN ? AND ? GROUP BY day ORDER BY day").bind(r.from, r.to).all(),
    c.env.DB.prepare("SELECT event, SUM(count) AS n FROM event_daily_metrics WHERE day BETWEEN ? AND ? GROUP BY event ORDER BY n DESC LIMIT 8").bind(r.from, r.to).all(),
    configState(c.env),
    c.env.DB.prepare("SELECT integration, status, checked_at, detail FROM integration_health").all(),
    getSetting(c.env, "app_info"),
    listCredentials(c.env),
    c.env.DB.prepare("SELECT status, COUNT(*) AS n FROM event_delivery_queue GROUP BY status").all(),
  ]);
  const activations = await c.env.DB.prepare("SELECT COALESCE(SUM(count),0) AS n FROM event_daily_metrics WHERE day BETWEEN ? AND ? AND event = ?").bind(r.from, r.to, META_ACTIVATION_EVENT).first<{ n: number }>();
  return json({
    range: r,
    source: "First-party events accepted by reelhome-control (D1 event_daily_metrics). Counted only from users who opted in, for events you enabled.",
    events_total: totals?.n ?? 0,
    activations: activations?.n ?? 0,
    events_by_day: byDay.results,
    top_events: top.results,
    analytics_enabled_events: cfg.published.analytics_events.length,
    meta_enabled_events: cfg.published.meta_events.length,
    ads: cfg.published.ads,
    config: { revision: cfg.row.published_revision, published_at: cfg.row.published_at, published_by: cfg.row.published_by, has_draft: !!cfg.draft },
    health: health.results,
    app: appInfo,
    credentials_set: creds.filter((x) => x.set).map((x) => x.id),
    capi_queue: queue.results,
  });
});

// Analytics -------------------------------------------------------------------------------------------
on("GET", "/analytics", async (c) => {
  need(c, "view");
  const r = range(c.url);
  const event = c.url.searchParams.get("event");
  const version = c.url.searchParams.get("version");
  const where = ["day BETWEEN ?1 AND ?2"];
  const binds: unknown[] = [r.from, r.to];
  if (event) { where.push(`event = ?${binds.length + 1}`); binds.push(event); }
  if (version) { where.push(`version_code = ?${binds.length + 1}`); binds.push(Number(version)); }
  const rows = await c.env.DB.prepare(`SELECT day, event, version_code, count FROM event_daily_metrics WHERE ${where.join(" AND ")} ORDER BY day, event`).bind(...binds).all<{ day: string; event: string; version_code: number; count: number }>();
  if (c.url.searchParams.get("format") === "csv") {
    return csv([["day_utc", "event", "version_code", "count"], ...rows.results.map((x) => [x.day, x.event, x.version_code, x.count])], `reelhome-events-${r.from}-${r.to}.csv`);
  }
  return json({ range: r, source: "D1 event_daily_metrics (first-party, consented)", rows: rows.results });
});

on("GET", "/live", async (c) => {
  need(c, "view");
  const since = Math.max(Number(c.url.searchParams.get("since") || 0), now() - 48 * 3600);
  const event = c.url.searchParams.get("event");
  const q = event
    ? c.env.DB.prepare("SELECT event, version_code, event_time, received_at FROM event_ingestion WHERE received_at > ? AND event = ? ORDER BY received_at DESC LIMIT 100").bind(since, event)
    : c.env.DB.prepare("SELECT event, version_code, event_time, received_at FROM event_ingestion WHERE received_at > ? ORDER BY received_at DESC LIMIT 100").bind(since);
  const rows = await q.all();
  const last5 = await c.env.DB.prepare("SELECT COUNT(*) AS n FROM event_ingestion WHERE received_at > ?").bind(now() - 300).first<{ n: number }>();
  return json({ server_time: now(), last_5_minutes: last5?.n ?? 0, rows: rows.results, note: "Event ids and network addresses are not shown. Raw events are kept for the retention window only." });
});

// Event manager ----------------------------------------------------------------------------------------
on("GET", "/events", async (c) => {
  need(c, "view");
  const r = range(c.url);
  const [defs, counts, lastSeen, cfg] = await Promise.all([
    c.env.DB.prepare("SELECT * FROM event_definitions ORDER BY rowid").all<Record<string, any>>(),
    c.env.DB.prepare("SELECT event, SUM(count) AS n FROM event_daily_metrics WHERE day BETWEEN ? AND ? GROUP BY event").bind(r.from, r.to).all<{ event: string; n: number }>(),
    c.env.DB.prepare("SELECT event, MAX(day) AS day FROM event_daily_metrics GROUP BY event").all<{ event: string; day: string }>(),
    configState(c.env),
  ]);
  const cnt = new Map(counts.results.map((x) => [x.event, x.n]));
  const seen = new Map(lastSeen.results.map((x) => [x.event, x.day]));
  const working = cfg.draft || cfg.published;
  return json({
    range: r,
    meta_sdk_active_in_current_release: cfg.published.meta_events.includes(META_ACTIVATION_EVENT),
    events: defs.results.map((d) => ({
      ...d,
      analytics_published: cfg.published.analytics_events.includes(d.event),
      meta_published: cfg.published.meta_events.includes(d.event),
      analytics_draft: working.analytics_events.includes(d.event),
      meta_draft: working.meta_events.includes(d.event),
      count: cnt.get(d.event) ?? 0,
      last_received_day: seen.get(d.event) ?? null,
    })),
  });
});

// Configuration ------------------------------------------------------------------------------------------
on("GET", "/config", async (c) => {
  need(c, "view");
  const s = await configState(c.env);
  const revs = await c.env.DB.prepare("SELECT revision, action, based_on, note, created_at, created_by FROM configuration_revisions ORDER BY revision DESC LIMIT 50").all();
  return json({
    published: s.published, published_revision: s.row.published_revision, published_at: s.row.published_at, published_by: s.row.published_by,
    draft: s.draft, draft_updated_at: s.row.draft_updated_at, draft_updated_by: s.row.draft_updated_by,
    diff: s.draft ? diffConfig(s.published, s.draft) : [],
    revisions: revs.results, limits: AD_LIMITS, defaults: DEFAULT_CONFIG,
    public_url: (c.env.PUBLIC_API_URL || "https://reelhome-control.help-raxmon.workers.dev") + "/api/v1/android/config",
    cache_note: "reelhome-control caches the published file for up to 30 seconds per server, and the app checks on foreground at most once a minute and keeps ad settings for 24 hours.",
  });
});

on("GET", "/config/revisions/:rev", async (c) => {
  need(c, "view");
  const r = await c.env.DB.prepare("SELECT * FROM configuration_revisions WHERE revision = ?").bind(Number(c.params.rev)).first<Record<string, any>>();
  if (!r) throw new HttpError(404, "not_found", "Revision not found.");
  const s = await configState(c.env);
  const cfg = JSON.parse(r.json);
  return json({ ...r, json: cfg, diff_to_published: diffConfig(cfg, s.published) });
});

on("PUT", "/config/draft", async (c) => {
  const b = await body<{ config: unknown }>(c);
  const v = validateConfig(b.config);
  if (!v.ok) throw new HttpError(400, "invalid_config", "Configuration is not valid.", { errors: v.errors });
  const s = await configState(c.env);
  // Event lists need events.edit; everything else needs config.edit.
  const evChanged = JSON.stringify(v.config.analytics_events) !== JSON.stringify((s.draft || s.published).analytics_events) || JSON.stringify(v.config.meta_events) !== JSON.stringify((s.draft || s.published).meta_events);
  const adsChanged = JSON.stringify(v.config.ads) !== JSON.stringify((s.draft || s.published).ads);
  if (adsChanged) need(c, "config.edit");
  if (evChanged && !can(c.admin, "events.edit") && !can(c.admin, "marketing.edit")) throw new HttpError(403, "forbidden", "Your role cannot change event settings.");
  await c.env.DB.prepare("UPDATE application_configuration SET draft_json = ?, draft_updated_at = ?, draft_updated_by = ? WHERE id = 1").bind(v.json, now(), c.admin.email).run();
  const changes = diffConfig(s.published, v.config);
  await audit(c.env, c.admin, "config.draft_saved", "android_config", changes.map((d) => `${d.path}: ${JSON.stringify(d.from)} → ${JSON.stringify(d.to)}`).join("; ") || "no changes from published");
  return json({ ok: true, draft: v.config, diff: changes });
});

on("DELETE", "/config/draft", async (c) => {
  if (!can(c.admin, "config.edit") && !can(c.admin, "events.edit") && !can(c.admin, "marketing.edit")) throw new HttpError(403, "forbidden", "Your role cannot discard drafts.");
  await c.env.DB.prepare("UPDATE application_configuration SET draft_json = NULL, draft_updated_at = NULL, draft_updated_by = NULL WHERE id = 1").run();
  await audit(c.env, c.admin, "config.draft_discarded", "android_config", null);
  return json({ ok: true });
});

on("POST", "/config/publish", async (c) => {
  need(c, "config.publish");
  const b = await body<{ note?: string; expected_revision?: number }>(c);
  const s = await configState(c.env);
  if (!s.draft) throw new HttpError(400, "no_draft", "There is no draft to publish.");
  if (b.expected_revision !== undefined && b.expected_revision !== s.row.published_revision) throw new HttpError(409, "conflict", "Someone published a newer revision. Reload and review the draft.");
  const changes = diffConfig(s.published, s.draft);
  const rev = await publishConfig(c, s.draft, "publish", (b.note || "").slice(0, 300) || null, s.row.published_revision);
  await audit(c.env, c.admin, "config.published", `revision ${rev}`, changes.map((d) => `${d.path}: ${JSON.stringify(d.from)} → ${JSON.stringify(d.to)}`).join("; "));
  return json({ ok: true, revision: rev });
});

on("POST", "/config/rollback", async (c) => {
  need(c, "config.publish");
  const b = await body<{ revision: number; note?: string }>(c);
  const r = await c.env.DB.prepare("SELECT json FROM configuration_revisions WHERE revision = ?").bind(Number(b.revision)).first<{ json: string }>();
  if (!r) throw new HttpError(404, "not_found", "Revision not found.");
  const s = await configState(c.env);
  const rev = await publishConfig(c, JSON.parse(r.json), "rollback", (b.note || `Rollback to revision ${b.revision}`).slice(0, 300), Number(b.revision));
  await audit(c.env, c.admin, "config.rolled_back", `revision ${rev}`, `restored revision ${b.revision} over ${s.row.published_revision}`);
  return json({ ok: true, revision: rev });
});

on("POST", "/config/emergency-ads", async (c) => {
  need(c, "config.publish");
  const b = await body<{ enabled: boolean }>(c);
  if (typeof b.enabled !== "boolean") throw new HttpError(400, "invalid", "enabled must be true or false.");
  const s = await configState(c.env);
  const next = { ...s.published, ads: { ...s.published.ads, enabled: b.enabled } };
  const rev = await publishConfig(c, next, "publish", b.enabled ? "Ads switched back on" : "Emergency: all ads switched off", s.row.published_revision);
  await audit(c.env, c.admin, b.enabled ? "ads.enabled" : "ads.emergency_disabled", `revision ${rev}`, `ads.enabled → ${b.enabled}${s.draft ? " (an unpublished draft was cleared)" : ""}`);
  return json({ ok: true, revision: rev });
});

// Settings -----------------------------------------------------------------------------------------------
const SETTING_RULES: Record<string, { perm: string; validate: (v: any) => string[] }> = {
  general: {
    perm: "*",
    validate: (v) => {
      const e: string[] = [];
      const int = (k: string, min: number, max: number) => { if (!Number.isInteger(v[k]) || v[k] < min || v[k] > max) e.push(`${k} must be ${min}–${max}.`); };
      int("event_retention_hours", 6, 168); int("delivery_log_retention_days", 1, 90); int("health_log_retention_days", 1, 90);
      int("audit_retention_days", 30, 1095); int("daily_event_budget", 0, 60000); int("live_poll_seconds", 10, 120);
      return e;
    },
  },
  app_info: {
    perm: "config.edit",
    validate: (v) => {
      const e: string[] = [];
      if (typeof v.current_version_name !== "string" || !/^\d+\.\d+\.\d+$/.test(v.current_version_name)) e.push("current_version_name must look like 2.5.0.");
      if (!Number.isInteger(v.current_version_code) || v.current_version_code < 1) e.push("current_version_code must be a whole number.");
      if (!Number.isInteger(v.min_event_version_code) || v.min_event_version_code < 1) e.push("min_event_version_code must be a whole number.");
      if (!["not_verified", "internal_testing", "closed_testing", "open_testing", "production"].includes(v.store_status)) e.push("store_status is not valid.");
      return e;
    },
  },
  admob_checklist: { perm: "admob.edit", validate: () => [] },
  privacy: { perm: "*", validate: () => [] },
};

on("GET", "/settings/:key", async (c) => {
  need(c, "view");
  if (!SETTING_RULES[c.params.key]) throw new HttpError(404, "not_found", "Unknown setting.");
  return json({ key: c.params.key, value: (await getSetting(c.env, c.params.key)) ?? {} });
});

on("PUT", "/settings/:key", async (c) => {
  const rule = SETTING_RULES[c.params.key];
  if (!rule) throw new HttpError(404, "not_found", "Unknown setting.");
  need(c, rule.perm);
  const b = await body<{ value: Record<string, unknown> }>(c);
  if (typeof b.value !== "object" || b.value === null) throw new HttpError(400, "invalid", "value must be an object.");
  const current = (await getSetting(c.env, c.params.key)) ?? {};
  const merged = { ...current, ...b.value };
  const errors = rule.validate(merged);
  if (errors.length) throw new HttpError(400, "invalid", "Setting is not valid.", { errors });
  await putSetting(c.env, c.params.key, merged, c.admin.email);
  await audit(c.env, c.admin, "settings.updated", c.params.key, Object.keys(b.value).join(", "));
  return json({ ok: true, value: merged });
});

// Credentials --------------------------------------------------------------------------------------------
on("GET", "/credentials", async (c) => {
  need(c, "view");
  return json({ encryption_ready: encryptionReady(c.env), key_id: c.env.CREDENTIALS_KEY_ID || "k1", previous_key_configured: !!c.env.CREDENTIALS_KEY_PREVIOUS, credentials: await listCredentials(c.env) });
});

on("PUT", "/credentials/:id", async (c) => {
  need(c, "*");
  const id = c.params.id;
  if (!USER_SETTABLE.has(id)) throw new HttpError(400, "not_settable", "This credential cannot be typed in.");
  if (!encryptionReady(c.env)) throw new HttpError(503, "encryption_not_ready", "The CREDENTIALS_KEY Worker secret is missing, so credentials cannot be stored safely.");
  const b = await body<{ value: string }>(c);
  const value = typeof b.value === "string" ? b.value.trim() : "";
  if (value.length < 4 || value.length > 1024 || /\s/.test(value)) throw new HttpError(400, "invalid", "Paste the value exactly, without spaces.");
  if (id === "meta.test_event_code" && !/^TEST[A-Z0-9]{2,20}$/i.test(value)) throw new HttpError(400, "invalid", "A test event code looks like TEST12345.");
  await storeCredential(c.env, id, value, c.admin.email);
  await audit(c.env, c.admin, "credential.replaced", id, "value stored encrypted (not logged)");
  return json({ ok: true });
});

on("DELETE", "/credentials/:id", async (c) => {
  need(c, "*");
  if (!CREDENTIALS[c.params.id]) throw new HttpError(404, "not_found", "Unknown credential.");
  await deleteCredential(c.env, c.params.id);
  await audit(c.env, c.admin, "credential.revoked", c.params.id, "removed from the dashboard (revoke it at the provider too)");
  return json({ ok: true });
});

on("POST", "/credentials/rotate", async (c) => {
  need(c, "*");
  const n = await rotateCredentials(c.env);
  await audit(c.env, c.admin, "credential.key_rotated", c.env.CREDENTIALS_KEY_ID || "k1", `${n} credential(s) re-encrypted`);
  return json({ ok: true, rotated: n });
});

// Meta ------------------------------------------------------------------------------------------------------
on("GET", "/meta", async (c) => {
  need(c, "view");
  const row = await getIntegration<MetaConfig>(c.env, "meta");
  const creds = (await listCredentials(c.env)).filter((x) => x.integration === "meta");
  const cfg = await configState(c.env);
  const health = await c.env.DB.prepare("SELECT status, checked_at, detail FROM integration_health WHERE integration = 'meta'").first();
  const queue = await c.env.DB.prepare("SELECT status, COUNT(*) AS n FROM event_delivery_queue GROUP BY status").all();
  const privacy = (await getSetting<Record<string, any>>(c.env, "privacy")) || {};
  const ready = !!privacy.meta_disclosed_in_policy && !!privacy.consent_verified && !!privacy.data_processing_reviewed;
  return json({
    config: row?.config, updated_at: row?.updated_at, updated_by: row?.updated_by,
    credentials: creds, health,
    android: {
      meta_sdk_in_current_release: true,
      current_release: "2.5.1 (18)",
      explanation: "The signed version 18 includes the SDK. Delivery requires opt-in and fb_mobile_activate_app in the published configuration. Verify receipt in Meta Events Manager.",
      meta_events_published: cfg.published.meta_events,
      activation_event_published: cfg.published.meta_events.includes(META_ACTIVATION_EVENT),
    },
    website_pixel: { installed: true, explanation: "The production site uses shared Pixel 2041004783112823 after consent. Website settings are independent of dashboard test credentials." },
    capi: { production_allowed: false, production_blockers: [
      ...(ready ? [] : ["Privacy requirements are not all confirmed on the Privacy and Consent page."]),
      "No authorised production event source exists: the website uses only a browser Pixel and the Android app does not send server events.",
      ...(row?.config.environment !== "production" ? ["Environment is set to test."] : []),
    ], queue: queue.results },
    test_event_names: META_TEST_EVENT_NAMES,
  });
});

on("PUT", "/meta", async (c) => {
  need(c, "marketing.edit");
  const b = await body(c);
  const row = await getIntegration<MetaConfig>(c.env, "meta");
  const v = validateMetaConfig(b, row!.config);
  if (!v.ok) throw new HttpError(400, "invalid", "Meta settings are not valid.", { errors: v.errors });
  if (v.config.environment === "production" && row!.config.environment !== "production") need(c, "*");
  await putIntegration(c.env, "meta", v.config, v.config.switches.integration, c.admin.email);
  const changed = Object.keys(b).filter((k) => JSON.stringify((b as any)[k]) !== JSON.stringify((row!.config as any)[k]));
  await audit(c.env, c.admin, "meta.settings_saved", "meta", changed.join(", ") || "no changes");
  return json({ ok: true, config: v.config });
});

on("POST", "/meta/test-connection", async (c) => {
  need(c, "marketing.test");
  const r = await testConnection(c.env);
  await audit(c.env, c.admin, "meta.test_connection", "meta", r.checks.map((x) => `${x.name}=${x.status}`).join(", "));
  return json(r);
});

on("POST", "/meta/validate", async (c) => {
  need(c, "view");
  const cfg = await loadMeta(c.env);
  const creds = await listCredentials(c.env);
  const has = (id: string) => creds.find((x) => x.id === id)?.set;
  const checks = [
    { name: "Business Portfolio ID", ok: !!cfg.business_portfolio_id, detail: cfg.business_portfolio_id ? "Present" : "Optional, recommended" },
    { name: "Ad Account ID", ok: !!cfg.ad_account_id, detail: cfg.ad_account_id ? `act_${cfg.ad_account_id}` : "Needed for campaign reporting" },
    { name: "Dataset ID", ok: !!cfg.dataset_id, detail: cfg.dataset_id || "Needed for Conversions API" },
    { name: "Pixel ID", ok: !!cfg.pixel_id, detail: cfg.pixel_id ? (cfg.pixel_id === cfg.dataset_id ? "Same as the dataset (normal for new setups)" : "Different from the dataset ID — check this is intended") : "Dashboard test ID unset" },
    { name: "Meta App ID", ok: !!cfg.app_id, detail: cfg.app_id ? "Present (used by Codex for the Android SDK)" : "Needed only when the Android SDK is added" },
    { name: "Conversions API token", ok: !!has("meta.capi_access_token"), detail: has("meta.capi_access_token") ? "Stored encrypted" : "Not set" },
    { name: "Test event code", ok: !!has("meta.test_event_code"), detail: has("meta.test_event_code") ? "Stored" : "Needed for Send Test Event" },
    { name: "Marketing API token", ok: !!has("meta.marketing_access_token"), detail: has("meta.marketing_access_token") ? "Stored encrypted" : "Needed for campaign reporting" },
    { name: "API version", ok: /^v\d{2}\.0$/.test(cfg.api_version), detail: cfg.api_version },
  ];
  return json({ checks });
});

on("POST", "/meta/test-event", async (c) => {
  need(c, "marketing.test");
  const b = await body<{ event_name: string }>(c);
  if (!META_TEST_EVENT_NAMES.includes(b.event_name)) throw new HttpError(400, "invalid", "Choose one of the listed test events.");
  const cfg = await loadMeta(c.env);
  if (!cfg.switches.conversions_api) throw new HttpError(400, "disabled", "Turn on the Conversions API switch first.");
  if (!(await readCredential(c.env, "meta.test_event_code"))) throw new HttpError(400, "no_test_code", "Add the test event code first, so the event only appears in Test events.");
  const eventId = crypto.randomUUID();
  const payload = await buildTestEvent(b.event_name, eventId, c.request.headers.get("user-agent") || "");
  const row = await c.env.DB.prepare("INSERT INTO event_delivery_queue(destination, event_name, event_id, source, is_test, payload_json, status, attempts, next_attempt_at, created_at, created_by) VALUES ('meta_capi', ?, ?, 'admin_test', 1, ?, 'pending', 0, ?, ?, ?) RETURNING id")
    .bind(b.event_name, eventId, JSON.stringify(payload), now(), now(), c.admin.email).first<{ id: number }>();
  const result = await deliver(c.env, row!.id);
  await audit(c.env, c.admin, "meta.test_event_sent", b.event_name, `${result.outcome}: ${result.detail}`);
  return json({ id: row!.id, event_id: eventId, ...result });
});

on("GET", "/meta/deliveries", async (c) => {
  need(c, "view");
  const status = c.url.searchParams.get("status");
  const q = status
    ? c.env.DB.prepare("SELECT id, event_name, event_id, source, is_test, status, attempts, next_attempt_at, last_error, created_at, created_by FROM event_delivery_queue WHERE status = ? ORDER BY id DESC LIMIT 100").bind(status)
    : c.env.DB.prepare("SELECT id, event_name, event_id, source, is_test, status, attempts, next_attempt_at, last_error, created_at, created_by FROM event_delivery_queue ORDER BY id DESC LIMIT 100");
  const logs = await c.env.DB.prepare("SELECT id, queue_id, at, outcome, http_status, detail FROM event_delivery_logs ORDER BY id DESC LIMIT 100").all();
  return json({ deliveries: (await q.all()).results, logs: logs.results });
});

on("POST", "/meta/deliveries/:id/retry", async (c) => {
  need(c, "marketing.test");
  const id = Number(c.params.id);
  const r = await c.env.DB.prepare("UPDATE event_delivery_queue SET status = 'pending', attempts = 0, next_attempt_at = ? WHERE id = ? AND status = 'failed' AND is_test = 1").bind(now(), id).run();
  if (!r.meta.changes) throw new HttpError(400, "not_retryable", "Only failed test deliveries can be retried.");
  const result = await deliver(c.env, id);
  await audit(c.env, c.admin, "meta.delivery_retried", String(id), result.outcome);
  return json(result);
});

on("POST", "/meta/deliveries/:id/cancel", async (c) => {
  need(c, "marketing.test");
  await c.env.DB.prepare("UPDATE event_delivery_queue SET status = 'cancelled' WHERE id = ? AND status IN ('pending','failed')").bind(Number(c.params.id)).run();
  await audit(c.env, c.admin, "meta.delivery_cancelled", c.params.id, null);
  return json({ ok: true });
});

on("POST", "/meta/disconnect", async (c) => {
  need(c, "*");
  const row = await getIntegration<MetaConfig>(c.env, "meta");
  const cfg = { ...row!.config, switches: { integration: false, website_pixel: false, conversions_api: false, android_measurement: false, campaign_reporting: false, test_mode: true }, environment: "test" as const };
  await putIntegration(c.env, "meta", cfg, false, c.admin.email);
  for (const id of ["meta.capi_access_token", "meta.marketing_access_token", "meta.test_event_code"]) await deleteCredential(c.env, id);
  await c.env.DB.prepare("UPDATE event_delivery_queue SET status = 'cancelled' WHERE status = 'pending'").run();
  await setHealth(c.env, "meta", "not_configured", "Disconnected");
  await audit(c.env, c.admin, "meta.disconnected", "meta", "switches off, tokens removed, pending deliveries cancelled");
  return json({ ok: true });
});

on("GET", "/meta/campaigns", async (c) => {
  need(c, "reports.view");
  const r = range(c.url);
  const data: any = await campaignInsights(c.env, r.from, r.to, c.url.searchParams.get("refresh") === "1");
  if (c.url.searchParams.get("format") === "csv") {
    return csv([["campaign_id", "campaign_name", "objective", "currency", "spend", "impressions", "reach", "clicks", "ctr", "cpc", "cpm", "link_clicks", "meta_reported_installs"],
      ...data.rows.map((x: any) => [x.campaign_id, x.campaign_name, x.objective, x.currency, x.spend, x.impressions, x.reach, x.clicks, x.ctr, x.cpc, x.cpm, x.link_clicks, x.meta_reported_installs])], `meta-campaigns-${r.from}-${r.to}.csv`);
  }
  return json({ range: r, source: "Meta Marketing API insights (read only)", ...data });
});

on("GET", "/meta/diagnostics", async (c) => {
  need(c, "view");
  const cfg = await loadMeta(c.env);
  const creds = await listCredentials(c.env);
  const has = (id: string) => !!creds.find((x) => x.id === id)?.set;
  const health = await c.env.DB.prepare("SELECT status, checked_at, detail FROM integration_health WHERE integration = 'meta'").first<Record<string, any>>();
  const failed = await c.env.DB.prepare("SELECT COUNT(*) AS n FROM event_delivery_queue WHERE status = 'failed'").first<{ n: number }>();
  const pub = await configState(c.env);
  const items = [
    { name: "Integration switched on", status: cfg.switches.integration ? "ok" : "warning", detail: cfg.switches.integration ? "On" : "Off" },
    { name: "Dataset and token", status: cfg.dataset_id && has("meta.capi_access_token") ? "ok" : "not_configured", detail: "Needed for Conversions API tests" },
    { name: "Last connection test", status: health?.status === "ok" ? "ok" : health?.status === "error" ? "error" : "not_checked", detail: health ? `${health.detail} (${new Date(health.checked_at * 1000).toISOString()})` : "Never run" },
    { name: "Failed deliveries", status: (failed?.n ?? 0) > 0 ? "warning" : "ok", detail: `${failed?.n ?? 0} failed` },
    { name: "Android Meta SDK", status: "ok", detail: "SDK included in signed version 18. Delivery requires consent." },
    { name: "meta_events in published config", status: pub.published.meta_events.length ? "warning" : "ok", detail: pub.published.meta_events.length ? `${pub.published.meta_events.length} listed for opted-in version 18 users` : "No events enabled" },
    { name: "Website Pixel", status: "ok", detail: "Opt-in Pixel published. Check delivery separately." },
    { name: "Production delivery", status: "disabled", detail: "Kept off until an authorised source and the privacy checklist are in place." },
  ];
  return json({ items });
});

// AdMob ------------------------------------------------------------------------------------------------------
on("GET", "/admob", async (c) => {
  need(c, "view");
  const cfg = await loadAdmob(c.env);
  const creds = (await listCredentials(c.env)).filter((x) => x.integration === "admob");
  const checklist = await getSetting(c.env, "admob_checklist");
  const health = await c.env.DB.prepare("SELECT status, checked_at, detail FROM integration_health WHERE integration = 'admob'").first();
  const s = await configState(c.env);
  return json({ config: cfg, credentials: creds, checklist, health, ads: s.published.ads, redirect_uri: redirectUri(c.request), test_ads_note: "Debug builds always use Google test ad units. The IDs above are used only by release builds." });
});

on("PUT", "/admob", async (c) => {
  need(c, "admob.edit");
  const b = await body<{ oauth_client_id?: string; reporting_enabled?: boolean }>(c);
  const cfg = await loadAdmob(c.env);
  const next: AdmobConfig = { ...cfg };
  if (b.oauth_client_id !== undefined) {
    if (typeof b.oauth_client_id !== "string" || (b.oauth_client_id && !/^[0-9a-z-]+\.apps\.googleusercontent\.com$/.test(b.oauth_client_id.trim()))) throw new HttpError(400, "invalid", "The client ID ends with .apps.googleusercontent.com.");
    next.oauth_client_id = b.oauth_client_id.trim();
  }
  if (b.reporting_enabled !== undefined) next.reporting_enabled = !!b.reporting_enabled;
  await putIntegration(c.env, "admob", next, next.reporting_enabled, c.admin.email);
  await audit(c.env, c.admin, "admob.settings_saved", "admob", Object.keys(b).join(", "));
  return json({ ok: true, config: next });
});

on("POST", "/admob/oauth/start", async (c) => {
  need(c, "*");
  try { return json({ url: await startOAuth(c.env, c.request, c.admin.email) }); }
  catch (e) { throw new HttpError(400, "oauth", (e as Error).message); }
});

on("GET", "/admob/oauth/callback", async (c) => {
  need(c, "*");
  let msg = "connected";
  try { await finishOAuth(c.env, c.request, c.admin.email); await audit(c.env, c.admin, "admob.connected", "admob", "refresh token stored encrypted"); }
  catch (e) { msg = "error"; await audit(c.env, c.admin, "admob.connect_failed", "admob", (e as Error).message); }
  return Response.redirect(new URL(`/monetisation/overview?admob=${msg}`, c.request.url).toString(), 302);
});

on("POST", "/admob/disconnect", async (c) => {
  need(c, "*");
  await deleteCredential(c.env, "admob.refresh_token");
  const cfg = await loadAdmob(c.env);
  await putIntegration(c.env, "admob", { ...cfg, reporting_enabled: false }, false, c.admin.email);
  await setHealth(c.env, "admob", "not_configured", "Disconnected");
  await audit(c.env, c.admin, "admob.disconnected", "admob", null);
  return json({ ok: true });
});

on("GET", "/admob/report", async (c) => {
  need(c, "reports.view");
  const r = range(c.url);
  const data: any = await admobReport(c.env, r.from, r.to, c.url.searchParams.get("refresh") === "1").catch((e) => ({ status: "error", message: (e as Error).message, rows: [] }));
  if (c.url.searchParams.get("format") === "csv") {
    return csv([["date", "ad_unit", "ad_unit_name", "earnings", "requests", "matched", "match_rate", "impressions", "show_rate", "clicks", "ctr", "rpm"],
      ...data.rows.map((x: any) => [x.date, x.ad_unit, x.ad_unit_name, x.earnings, x.requests, x.matched, x.match_rate, x.impressions, x.show_rate, x.clicks, x.ctr, x.rpm])], `admob-${r.from}-${r.to}.csv`);
  }
  return json({ range: r, source: "AdMob Reporting API (networkReport:generate)", ...data });
});

// Content ------------------------------------------------------------------------------------------------------
const KINDS = ["collection", "featured_movies", "featured_tv"];
const ts = (v: unknown) => (v === null || v === undefined || v === "" ? null : Number.isInteger(v) ? (v as number) : (() => { throw new HttpError(400, "invalid", "Dates must be Unix seconds."); })());

on("GET", "/content", async (c) => {
  need(c, "view");
  const [cols, items, banners] = await c.env.DB.batch([
    c.env.DB.prepare("SELECT * FROM content_collections ORDER BY kind, position, id"),
    c.env.DB.prepare("SELECT * FROM collection_items ORDER BY collection_id, position, id"),
    c.env.DB.prepare("SELECT * FROM banners ORDER BY position, id"),
  ]);
  return json({ collections: cols.results, items: items.results, banners: banners.results, android_note: "ReelHome 2.5.0 does not read this content yet. See ANDROID_API_CONTRACT.md (GET /api/v1/android/content) for Codex." });
});

on("POST", "/content/collections", async (c) => {
  need(c, "content.edit");
  const b = await body<Record<string, any>>(c);
  if (!KINDS.includes(b.kind)) throw new HttpError(400, "invalid", "Unknown kind.");
  const title = String(b.title || "").trim();
  if (!title || title.length > 80) throw new HttpError(400, "invalid", "Title is required (80 characters max).");
  const slug = String(b.slug || title).toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 60);
  const exists = await c.env.DB.prepare("SELECT 1 FROM content_collections WHERE slug = ?").bind(slug).first();
  if (exists) throw new HttpError(409, "conflict", "A collection with this slug already exists.");
  const pos = await c.env.DB.prepare("SELECT COALESCE(MAX(position),0)+1 AS p FROM content_collections").first<{ p: number }>();
  const r = await c.env.DB.prepare("INSERT INTO content_collections(kind, title, slug, description, status, position, starts_at, ends_at, updated_at, updated_by) VALUES (?, ?, ?, ?, 'draft', ?, ?, ?, ?, ?) RETURNING id")
    .bind(b.kind, title, slug, b.description ? String(b.description).slice(0, 300) : null, pos!.p, ts(b.starts_at), ts(b.ends_at), now(), c.admin.email).first<{ id: number }>();
  await audit(c.env, c.admin, "content.collection_created", slug, title);
  return json({ ok: true, id: r!.id });
});

on("PATCH", "/content/collections/:id", async (c) => {
  need(c, "content.edit");
  const b = await body<Record<string, any>>(c);
  const cur = await c.env.DB.prepare("SELECT * FROM content_collections WHERE id = ?").bind(Number(c.params.id)).first<Record<string, any>>();
  if (!cur) throw new HttpError(404, "not_found", "Collection not found.");
  const next = {
    title: b.title !== undefined ? String(b.title).trim().slice(0, 80) : cur.title,
    description: b.description !== undefined ? (b.description ? String(b.description).slice(0, 300) : null) : cur.description,
    status: b.status !== undefined ? b.status : cur.status,
    position: b.position !== undefined ? Number(b.position) : cur.position,
    starts_at: b.starts_at !== undefined ? ts(b.starts_at) : cur.starts_at,
    ends_at: b.ends_at !== undefined ? ts(b.ends_at) : cur.ends_at,
  };
  if (!next.title) throw new HttpError(400, "invalid", "Title is required.");
  if (!["draft", "published"].includes(next.status)) throw new HttpError(400, "invalid", "Status must be draft or published.");
  if (next.starts_at && next.ends_at && next.ends_at <= next.starts_at) throw new HttpError(400, "invalid", "End must be after start.");
  await c.env.DB.prepare("UPDATE content_collections SET title = ?, description = ?, status = ?, position = ?, starts_at = ?, ends_at = ?, updated_at = ?, updated_by = ? WHERE id = ?")
    .bind(next.title, next.description, next.status, next.position, next.starts_at, next.ends_at, now(), c.admin.email, cur.id).run();
  await audit(c.env, c.admin, "content.collection_updated", cur.slug, Object.keys(b).join(", "));
  return json({ ok: true });
});

on("DELETE", "/content/collections/:id", async (c) => {
  need(c, "content.edit");
  const cur = await c.env.DB.prepare("SELECT slug FROM content_collections WHERE id = ?").bind(Number(c.params.id)).first<{ slug: string }>();
  if (!cur) throw new HttpError(404, "not_found", "Collection not found.");
  await c.env.DB.batch([
    c.env.DB.prepare("DELETE FROM collection_items WHERE collection_id = ?").bind(Number(c.params.id)),
    c.env.DB.prepare("DELETE FROM content_collections WHERE id = ?").bind(Number(c.params.id)),
  ]);
  await audit(c.env, c.admin, "content.collection_deleted", cur.slug, null);
  return json({ ok: true });
});

on("POST", "/content/collections/:id/items", async (c) => {
  need(c, "content.edit");
  const b = await body<Record<string, any>>(c);
  const id = Number(c.params.id);
  if (!Number.isInteger(b.tmdb_id) || b.tmdb_id <= 0 || !["movie", "tv"].includes(b.media_type)) throw new HttpError(400, "invalid", "Pick a title from TMDB search.");
  const count = await c.env.DB.prepare("SELECT COUNT(*) AS n, COALESCE(MAX(position),0) AS p FROM collection_items WHERE collection_id = ?").bind(id).first<{ n: number; p: number }>();
  if ((count?.n ?? 0) >= 50) throw new HttpError(400, "too_many", "A collection holds 50 titles at most.");
  const poster = typeof b.poster_path === "string" && /^\/[A-Za-z0-9_-]+\.(jpg|png|webp)$/.test(b.poster_path) ? b.poster_path : null;
  try {
    await c.env.DB.prepare("INSERT INTO collection_items(collection_id, tmdb_id, media_type, title, poster_path, position, note) VALUES (?, ?, ?, ?, ?, ?, ?)")
      .bind(id, b.tmdb_id, b.media_type, String(b.title || "").slice(0, 200), poster, (count?.p ?? 0) + 1, b.note ? String(b.note).slice(0, 200) : null).run();
  } catch {
    throw new HttpError(409, "conflict", "This title is already in the collection.");
  }
  await audit(c.env, c.admin, "content.item_added", String(id), `${b.media_type}:${b.tmdb_id}`);
  return json({ ok: true });
});

on("PUT", "/content/collections/:id/order", async (c) => {
  need(c, "content.edit");
  const b = await body<{ item_ids: number[] }>(c);
  if (!Array.isArray(b.item_ids) || b.item_ids.length > 50) throw new HttpError(400, "invalid", "item_ids must be a list.");
  await c.env.DB.batch(b.item_ids.map((itemId, i) => c.env.DB.prepare("UPDATE collection_items SET position = ? WHERE id = ? AND collection_id = ?").bind(i + 1, Number(itemId), Number(c.params.id))));
  await audit(c.env, c.admin, "content.items_reordered", c.params.id, null);
  return json({ ok: true });
});

on("DELETE", "/content/items/:id", async (c) => {
  need(c, "content.edit");
  await c.env.DB.prepare("DELETE FROM collection_items WHERE id = ?").bind(Number(c.params.id)).run();
  await audit(c.env, c.admin, "content.item_removed", c.params.id, null);
  return json({ ok: true });
});

function bannerFields(b: Record<string, any>, cur: Record<string, any> = {}) {
  const pick = (k: string) => (b[k] !== undefined ? b[k] : cur[k]);
  const f = {
    title: String(pick("title") || "").trim().slice(0, 80), subtitle: pick("subtitle") ? String(pick("subtitle")).slice(0, 140) : null,
    tmdb_id: pick("tmdb_id") ?? null, media_type: pick("media_type") ?? null,
    image_path: pick("image_path") ?? null, action_url: pick("action_url") ?? null,
    status: pick("status") || "draft", position: Number(pick("position") ?? 0),
    starts_at: b.starts_at !== undefined ? ts(b.starts_at) : cur.starts_at ?? null, ends_at: b.ends_at !== undefined ? ts(b.ends_at) : cur.ends_at ?? null,
  };
  if (!f.title) throw new HttpError(400, "invalid", "Title is required.");
  if (f.tmdb_id !== null && (!Number.isInteger(f.tmdb_id) || !["movie", "tv"].includes(f.media_type))) throw new HttpError(400, "invalid", "Pick a TMDB title or leave it empty.");
  if (f.image_path !== null && !/^\/[A-Za-z0-9_-]+\.(jpg|png|webp)$/.test(f.image_path)) throw new HttpError(400, "invalid", "Image must be a TMDB image path like /abc.jpg.");
  if (f.action_url !== null && f.action_url !== "" && !/^(https:\/\/|reelhome:\/\/)[^\s]{1,300}$/.test(f.action_url)) throw new HttpError(400, "invalid", "Link must start with https:// or reelhome://.");
  if (!["draft", "published"].includes(f.status)) throw new HttpError(400, "invalid", "Status must be draft or published.");
  if (f.starts_at && f.ends_at && f.ends_at <= f.starts_at) throw new HttpError(400, "invalid", "End must be after start.");
  return f;
}

on("POST", "/content/banners", async (c) => {
  need(c, "content.edit");
  const f = bannerFields(await body(c));
  const r = await c.env.DB.prepare("INSERT INTO banners(title, subtitle, tmdb_id, media_type, image_path, action_url, status, position, starts_at, ends_at, updated_at, updated_by) VALUES (?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id")
    .bind(f.title, f.subtitle, f.tmdb_id, f.media_type, f.image_path, f.action_url || null, f.status, f.position, f.starts_at, f.ends_at, now(), c.admin.email).first<{ id: number }>();
  await audit(c.env, c.admin, "content.banner_created", String(r!.id), f.title);
  return json({ ok: true, id: r!.id });
});

on("PATCH", "/content/banners/:id", async (c) => {
  need(c, "content.edit");
  const cur = await c.env.DB.prepare("SELECT * FROM banners WHERE id = ?").bind(Number(c.params.id)).first<Record<string, any>>();
  if (!cur) throw new HttpError(404, "not_found", "Banner not found.");
  const b = await body(c);
  const f = bannerFields(b, cur);
  await c.env.DB.prepare("UPDATE banners SET title=?, subtitle=?, tmdb_id=?, media_type=?, image_path=?, action_url=?, status=?, position=?, starts_at=?, ends_at=?, updated_at=?, updated_by=? WHERE id=?")
    .bind(f.title, f.subtitle, f.tmdb_id, f.media_type, f.image_path, f.action_url || null, f.status, f.position, f.starts_at, f.ends_at, now(), c.admin.email, cur.id).run();
  await audit(c.env, c.admin, "content.banner_updated", String(cur.id), Object.keys(b).join(", "));
  return json({ ok: true });
});

on("DELETE", "/content/banners/:id", async (c) => {
  need(c, "content.edit");
  await c.env.DB.prepare("DELETE FROM banners WHERE id = ?").bind(Number(c.params.id)).run();
  await audit(c.env, c.admin, "content.banner_deleted", c.params.id, null);
  return json({ ok: true });
});

// Use a service binding for deployed Workers on the same account. Local tests can use HTTP.
function movieRequest(env: AdminEnv, url: URL, init?: RequestInit) {
  const request = new Request(url, init);
  return env.MOVIES ? env.MOVIES.fetch(request) : fetch(request);
}

on("GET", "/tmdb/search", async (c) => {
  need(c, "view");
  const q = (c.url.searchParams.get("q") || "").trim().slice(0, 100);
  const type = c.url.searchParams.get("type") === "tv" ? "tv" : c.url.searchParams.get("type") === "movie" ? "movie" : "multi";
  if (q.length < 2) return json({ results: [] });
  const base = c.env.TMDB_PROXY_URL || "https://reelhome-api.help-raxmon.workers.dev";
  const u = new URL("/3/search/multi", base);
  u.searchParams.set("query", q);
  u.searchParams.set("include_adult", "false");
  const res = await movieRequest(c.env, u, { headers: { "X-ReelHome": "1", accept: "application/json" } });
  if (!res.ok) throw new HttpError(502, "tmdb_unavailable", `The movie API returned ${res.status}.`);
  const data: any = await res.json();
  const results = (data.results || [])
    .filter((x: any) => (x.media_type === "movie" || x.media_type === "tv") && (type === "multi" || x.media_type === type))
    .slice(0, 20)
    .map((x: any) => ({ tmdb_id: x.id, media_type: x.media_type, title: x.title || x.name, year: (x.release_date || x.first_air_date || "").slice(0, 4), poster_path: x.poster_path, backdrop_path: x.backdrop_path }));
  return json({ results, source: "TMDB via reelhome-api" });
});

// System -----------------------------------------------------------------------------------------------------
async function timed(name: string, fn: () => Promise<{ status: string; detail: string }>) {
  const t = Date.now();
  try { const r = await fn(); return { check: name, ...r, latency_ms: Date.now() - t }; }
  catch (e) { return { check: name, status: "error", detail: (e as Error).message.slice(0, 200), latency_ms: Date.now() - t }; }
}

export async function runHealth(env: AdminEnv) {
  const checks = await Promise.all([
    timed("D1 database", async () => { await env.DB.prepare("SELECT 1").first(); return { status: "ok", detail: "reelhome-admin-db reachable" }; }),
    timed("Android config endpoint", async () => {
      if (!env.CONTROL) return { status: "not_checked", detail: "No service binding to reelhome-control" };
      const r = await env.CONTROL.fetch("https://reelhome-control/api/v1/android/config");
      const type = r.headers.get("content-type") || "";
      const text = await r.text();
      const v = r.status === 200 && type.includes("json") ? validateConfig(JSON.parse(text)) : null;
      return r.status === 200 && v?.ok ? { status: "ok", detail: `200 JSON, ${text.length} bytes, revision ${r.headers.get("x-reelhome-revision")}` } : { status: "error", detail: `HTTP ${r.status} ${type}` };
    }),
    timed("Movie API (reelhome-api)", async () => {
      const r = await movieRequest(env, new URL("/health", env.TMDB_PROXY_URL || "https://reelhome-api.help-raxmon.workers.dev"));
      return r.ok ? { status: "ok", detail: `HTTP ${r.status}` } : { status: "error", detail: `HTTP ${r.status}` };
    }),
    timed("Credential encryption", async () => ({ status: env.CREDENTIALS_KEY ? "ok" : "error", detail: env.CREDENTIALS_KEY ? `Key ${env.CREDENTIALS_KEY_ID || "k1"} loaded` : "CREDENTIALS_KEY secret missing" })),
    timed("Cloudflare Access", async () => ({ status: env.ACCESS_AUD && env.ACCESS_TEAM_DOMAIN ? "ok" : "error", detail: env.ACCESS_TEAM_DOMAIN || "Not configured" })),
  ]);
  const t = now();
  await env.DB.batch(checks.map((c) => env.DB.prepare("INSERT INTO system_health_logs(at, check_name, status, latency_ms, detail) VALUES (?, ?, ?, ?, ?)").bind(t, c.check, c.status, c.latency_ms, c.detail)));
  return checks;
}

on("GET", "/health", async (c) => {
  need(c, "view");
  const [integrations, history] = await Promise.all([
    c.env.DB.prepare("SELECT integration, status, checked_at, detail FROM integration_health").all(),
    c.env.DB.prepare("SELECT at, check_name, status, latency_ms FROM system_health_logs WHERE at > ? ORDER BY at DESC LIMIT 200").bind(now() - 7 * 86400).all(),
  ]);
  const usage = await c.env.DB.batch([
    c.env.DB.prepare("SELECT COUNT(*) AS n FROM event_ingestion"),
    c.env.DB.prepare("SELECT COALESCE(SUM(count),0) AS n FROM event_daily_metrics WHERE day = ?").bind(utcDay(now())),
    c.env.DB.prepare("SELECT COUNT(*) AS n FROM audit_logs"),
    c.env.DB.prepare("SELECT COUNT(*) AS n FROM event_delivery_queue"),
  ]);
  const general = (await getSetting<Record<string, number>>(c.env, "general")) || {};
  return json({
    integrations: integrations.results, history: history.results,
    usage: {
      raw_events_stored: (usage[0].results[0] as any).n, events_today: (usage[1].results[0] as any).n, daily_event_budget: general.daily_event_budget,
      audit_rows: (usage[2].results[0] as any).n, capi_queue_rows: (usage[3].results[0] as any).n,
      note: "Exact Cloudflare usage (requests, D1 rows read/written) is in the Cloudflare dashboard under Workers & Pages and D1 → Metrics.",
    },
  });
});

on("POST", "/health/run", async (c) => {
  need(c, "view");
  return json({ checks: await runHealth(c.env) });
});

on("GET", "/admins", async (c) => {
  need(c, "*");
  const rows = await c.env.DB.prepare("SELECT email, role, display_name, status, created_at, created_by, last_seen_at FROM admins ORDER BY created_at").all();
  const owners = (c.env.OWNER_EMAILS || "").split(",").map((s) => s.trim().toLowerCase()).filter(Boolean);
  return json({ admins: rows.results, owner_emails: owners, roles: ["OWNER", "ADMINISTRATOR", "MARKETING_MANAGER", "VIEWER"], access_note: "Each person must also be allowed by the Cloudflare Access policy, or Access blocks them before they reach the dashboard." });
});

on("POST", "/admins", async (c) => {
  need(c, "*");
  const b = await body<{ email: string; role: string; display_name?: string }>(c);
  const email = String(b.email || "").trim().toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 200) throw new HttpError(400, "invalid", "Enter a valid email.");
  if (!["ADMINISTRATOR", "MARKETING_MANAGER", "VIEWER"].includes(b.role)) throw new HttpError(400, "invalid", "Owners are set with OWNER_EMAILS. Choose another role.");
  await c.env.DB.prepare("INSERT INTO admins(email, role, display_name, status, created_at, created_by) VALUES (?1, ?2, ?3, 'active', ?4, ?5) ON CONFLICT(email) DO UPDATE SET role = ?2, display_name = ?3, status = 'active'")
    .bind(email, b.role, b.display_name ? String(b.display_name).slice(0, 80) : null, now(), c.admin.email).run();
  await audit(c.env, c.admin, "admin.added", email, b.role);
  return json({ ok: true });
});

on("PATCH", "/admins/:email", async (c) => {
  need(c, "*");
  const email = decodeURIComponent(c.params.email).toLowerCase();
  const owners = (c.env.OWNER_EMAILS || "").split(",").map((s) => s.trim().toLowerCase());
  if (owners.includes(email)) throw new HttpError(400, "owner", "Owners are managed with OWNER_EMAILS.");
  const b = await body<{ role?: string; status?: string }>(c);
  if (b.role && !["ADMINISTRATOR", "MARKETING_MANAGER", "VIEWER"].includes(b.role)) throw new HttpError(400, "invalid", "Invalid role.");
  if (b.status && !["active", "disabled"].includes(b.status)) throw new HttpError(400, "invalid", "Invalid status.");
  await c.env.DB.prepare("UPDATE admins SET role = COALESCE(?, role), status = COALESCE(?, status) WHERE email = ?").bind(b.role ?? null, b.status ?? null, email).run();
  await audit(c.env, c.admin, "admin.updated", email, JSON.stringify(b));
  return json({ ok: true });
});

on("DELETE", "/admins/:email", async (c) => {
  need(c, "*");
  const email = decodeURIComponent(c.params.email).toLowerCase();
  if (email === c.admin.email) throw new HttpError(400, "self", "You cannot remove yourself.");
  const owners = (c.env.OWNER_EMAILS || "").split(",").map((s) => s.trim().toLowerCase());
  if (owners.includes(email)) throw new HttpError(400, "owner", "Owners are managed with OWNER_EMAILS.");
  await c.env.DB.prepare("DELETE FROM admins WHERE email = ?").bind(email).run();
  await audit(c.env, c.admin, "admin.removed", email, null);
  return json({ ok: true });
});

on("GET", "/audit", async (c) => {
  need(c, "system.view");
  const r = range(c.url);
  const from = Date.parse(r.from + "T00:00:00Z") / 1000, to = Date.parse(r.to + "T23:59:59Z") / 1000;
  const actor = c.url.searchParams.get("actor");
  const action = c.url.searchParams.get("action");
  const where = ["at BETWEEN ?1 AND ?2"]; const binds: unknown[] = [from, to];
  if (actor) { where.push(`actor = ?${binds.length + 1}`); binds.push(actor.toLowerCase()); }
  if (action) { where.push(`action LIKE ?${binds.length + 1}`); binds.push(action + "%"); }
  const rows = await c.env.DB.prepare(`SELECT id, at, actor, role, action, target, summary FROM audit_logs WHERE ${where.join(" AND ")} ORDER BY id DESC LIMIT 1000`).bind(...binds).all<Record<string, any>>();
  if (c.url.searchParams.get("format") === "csv") return csv([["time_utc", "actor", "role", "action", "target", "summary"], ...rows.results.map((x) => [new Date(x.at * 1000).toISOString(), x.actor, x.role, x.action, x.target, x.summary])], `reelhome-audit-${r.from}-${r.to}.csv`);
  return json({ range: r, rows: rows.results });
});

// Router --------------------------------------------------------------------------------------------------------
export async function route(c: Omit<Ctx, "params">, path: string): Promise<Response> {
  for (const [method, pattern, h] of routes) {
    if (method !== c.request.method) continue;
    const pp = pattern.split("/"), ap = path.split("/");
    if (pp.length !== ap.length) continue;
    const params: Record<string, string> = {};
    let ok = true;
    for (let i = 0; i < pp.length; i++) {
      if (pp[i].startsWith(":")) params[pp[i].slice(1)] = ap[i];
      else if (pp[i] !== ap[i]) { ok = false; break; }
    }
    if (ok) return h({ ...c, params });
  }
  return errorJson(404, "not_found", "Unknown API route.");
}

export { ANDROID_EVENTS };
