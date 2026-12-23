// SAMPLE DATA FOR THE VERCEL PREVIEW ONLY. This file is bundled only when VITE_FIXTURES=1 and is never part of
// the production dashboard. Nothing here is real ReelHome data, and no request leaves the browser.
import { ApiError } from "./api";
import { DEFAULT_CONFIG, AD_LIMITS, diffConfig, validateConfig, type AndroidConfig } from "../../../src/shared/config";
import { ANDROID_EVENTS } from "../../../src/shared/events";
import { JOURNEYS } from "./labels";

const PERMS: Record<string, string[]> = {
  OWNER: ["*"],
  ADMINISTRATOR: ["view", "config.edit", "config.publish", "content.edit", "admob.edit", "events.edit", "system.view"],
  MARKETING_MANAGER: ["view", "marketing.edit", "marketing.test", "reports.view"],
  VIEWER: ["view", "reports.view"],
};
function role(): keyof typeof PERMS {
  const q = new URLSearchParams(location.search).get("role")?.toUpperCase();
  if (q && PERMS[q]) sessionStorage.setItem("rh-fixture-role", q);
  const r = sessionStorage.getItem("rh-fixture-role") || "OWNER";
  return (PERMS[r] ? r : "OWNER") as keyof typeof PERMS;
}
const can = (p: string) => PERMS[role()].includes("*") || PERMS[role()].includes(p);
const need = (p: string) => { if (!can(p)) throw new ApiError(403, "forbidden", "Your role does not allow this action."); };
const now = () => Math.floor(Date.now() / 1000);
const day = (n: number) => new Date(Date.now() - n * 864e5).toISOString().slice(0, 10);
const delay = () => new Promise((r) => setTimeout(r, 180));

// ---- State --------------------------------------------------------------------------------------------
const enabled = ["fb_mobile_activate_app", "fb_mobile_tutorial_completion", "setup_skipped", "fb_mobile_content_view", "trailer_tap", "fb_mobile_add_to_wishlist", "fb_mobile_search", "ad_break_earned"];
let published: AndroidConfig = { ...DEFAULT_CONFIG, analytics_events: enabled, meta_events: ["fb_mobile_activate_app", "fb_mobile_content_view", "fb_mobile_add_to_wishlist"] };
let revision = 6;
let draft: AndroidConfig | null = null;
let draftBy: string | null = null;
const revisions = [
  { revision: 6, action: "publish", based_on: 5, note: "Event settings", created_at: now() - 86400 * 2, created_by: "owner@example.test" },
  { revision: 5, action: "publish", based_on: 4, note: null, created_at: now() - 86400 * 5, created_by: "owner@example.test" },
  { revision: 1, action: "initial", based_on: null, note: "Initial configuration", created_at: now() - 86400 * 30, created_by: "system" },
];
const revJson = new Map<number, AndroidConfig>([[6, published], [5, { ...published, meta_events: [] }], [1, DEFAULT_CONFIG]]);

const BASE: Record<string, number> = { fb_mobile_activate_app: 42, fb_mobile_content_view: 31, fb_mobile_add_to_wishlist: 7, fb_mobile_search: 12, trailer_tap: 9, fb_mobile_tutorial_completion: 3, setup_skipped: 2, ad_break_earned: 1 };
const metrics: { day: string; event: string; version_code: number; count: number }[] = [];
for (let d = 0; d < 30; d++) for (const [e, b] of Object.entries(BASE)) {
  const c = Math.max(0, Math.round(b * (0.6 + 0.4 * Math.sin(d / 3 + b)) - (d > 20 ? b * 0.5 : 0)));
  if (c) metrics.push({ day: day(d), event: e, version_code: d > 6 ? 17 : 18, count: c });
}
const settings: Record<string, any> = {
  general: { event_retention_hours: 48, delivery_log_retention_days: 30, health_log_retention_days: 30, audit_retention_days: 365, daily_event_budget: 15000, live_poll_seconds: 15 },
  app_info: { app_name: "ReelHome – Movies & TV Picks", package: "com.reelhome.app", current_version_name: "2.5.2", current_version_code: 19, min_event_version_code: 17, store_url: "https://play.google.com/store/apps/details?id=com.reelhome.app", store_status: "closed_testing", website: "https://example.test", privacy_url: "https://example.test/privacy/", support_email: "support@example.test", movie_api: "https://example.test/api/" },
  admob_checklist: { account_connected: { status: "ok", note: "" }, app_approval: { status: "pending", note: "Requires review" }, store_linked: { status: "pending", note: "" }, app_ads_txt: { status: "ok", note: "" }, consent_message: { status: "error", note: "UMP error 3 on a test phone" }, ad_units: { status: "warning", note: "No fill on a test phone" }, last_verified: now() - 86400 },
  privacy: { first_party_disclosed: true, consent_verified: true },
};
let adminsList = [
  { email: "owner@example.test", role: "OWNER", display_name: "Sample owner", status: "active", created_at: now() - 86400 * 30, created_by: "OWNER_EMAILS", last_seen_at: now() - 60 },
  { email: "marketing@example.test", role: "MARKETING_MANAGER", display_name: null, status: "active", created_at: now() - 86400 * 9, created_by: "owner@example.test", last_seen_at: now() - 86400 * 2 },
];
const audit: any[] = [{ id: 3, at: now() - 86400 * 2, actor: "owner@example.test", role: "OWNER", action: "config.published", target: "revision 6", summary: "analytics_events: + ad_break_earned" }];
const content = { collections: [{ id: 1, kind: "featured_movies", title: "Weekend picks", slug: "weekend-picks", description: null, status: "published", position: 1, starts_at: null, ends_at: null, updated_at: now() - 3600, updated_by: "owner@example.test" }], items: [{ id: 1, collection_id: 1, tmdb_id: 1, media_type: "movie", title: "Sample film one", poster_path: null, position: 1 }, { id: 2, collection_id: 1, tmdb_id: 2, media_type: "movie", title: "Sample film two", poster_path: null, position: 2 }], banners: [] as any[] };
const health = [
  { check_name: "D1 database", status: "ok", latency_ms: 12, at: now() - 900 },
  { check_name: "Android config endpoint", status: "ok", latency_ms: 31, at: now() - 900 },
  { check_name: "Movie API (reelhome-api)", status: "ok", latency_ms: 140, at: now() - 900 },
  { check_name: "Credential encryption", status: "ok", latency_ms: 0, at: now() - 900 },
];
const cred = (id: string, label: string, integration: string, set: boolean, user_settable = true) => ({ id, label, integration, help: "Sample.", user_settable, set, masked: set ? "••••••••abcd" : null, updated_at: set ? now() - 86400 * 3 : null, updated_by: set ? "owner@example.test" : null, rotated_at: null, key_id: set ? "k1" : null, needs_rotation: false });
const credentials = [cred("meta.capi_access_token", "Conversions API access token", "meta", true), cred("meta.marketing_access_token", "Marketing API token (read only)", "meta", false), cred("meta.test_event_code", "Test event code", "meta", true), cred("admob.oauth_client_secret", "Google OAuth client secret", "admob", false), cred("admob.refresh_token", "AdMob refresh token", "admob", false, false)];
const metaCfg = { integration_name: "ReelHome Meta (sample)", business_portfolio_id: "", ad_account_id: "", app_id: "2341938849713677", pixel_id: "2041004783112823", dataset_id: "", api_version: "v26.0", environment: "test", attribution_window: "7d_click_1d_view", switches: { integration: true, website_pixel: true, conversions_api: false, android_measurement: true, campaign_reporting: false, test_mode: true } };

function range(q: URLSearchParams) {
  const r = q.get("range") || "7d";
  const n = r === "today" ? 0 : r === "yesterday" ? 1 : r === "30d" ? 29 : r === "90d" ? 89 : 6;
  const from = r === "custom" ? q.get("from")! : day(n), to = r === "yesterday" ? day(1) : r === "custom" ? q.get("to")! : day(0);
  return { from, to, label: { today: "Today (UTC)", yesterday: "Yesterday (UTC)", "7d": "Last 7 days", "30d": "Last 30 days", "90d": "Last 90 days" }[r] || `${from} to ${to}` };
}
const inRange = (r: { from: string; to: string }) => metrics.filter((m) => m.day >= r.from && m.day <= r.to);
const cfgState = () => ({ published, published_revision: revision, published_at: now() - 86400 * 2, published_by: "owner@example.test", draft, draft_updated_at: draft ? now() - 600 : null, draft_updated_by: draftBy, diff: draft ? diffConfig(published, draft) : [], revisions, limits: AD_LIMITS, defaults: DEFAULT_CONFIG, public_url: "https://example.test/api/v1/android/config", cache_note: "Sample preview: nothing is sent to phones." });
const log = (action: string, target: string | null, summary: string | null) => audit.unshift({ id: audit.length + 10, at: now(), actor: me().email, role: role(), action, target, summary });
const me = () => ({ email: role() === "OWNER" ? "owner@example.test" : `${role().toLowerCase()}@example.test`, role: role(), permissions: PERMS[role()], environment: "preview (sample data)", logout_url: "/" });
const publish = (cfg: AndroidConfig, action: string, note: string | null) => {
  const v = validateConfig(cfg);
  if (!v.ok) throw new ApiError(400, "invalid_config", "Configuration is not valid.", { errors: v.errors });
  revision++; published = v.config; revJson.set(revision, published); draft = null; draftBy = null;
  revisions.unshift({ revision, action, based_on: revision - 1, note, created_at: now(), created_by: me().email });
  return revision;
};

export async function handle(method: string, path: string, body: any): Promise<unknown> {
  await delay();
  const url = new URL(path, "https://fixture.test");
  const p = url.pathname, q = url.searchParams;
  const is = (m: string, pat: RegExp) => method === m && pat.test(p);
  if (is("GET", /^\/me$/)) return me();
  if (is("GET", /^\/overview$/)) {
    const r = range(q), rows = inRange(r);
    const byDay = new Map<string, number>(); for (const m of rows) byDay.set(m.day, (byDay.get(m.day) || 0) + m.count);
    return { range: r, source: "Sample data", events_total: rows.reduce((s, m) => s + m.count, 0), activations: rows.filter((m) => m.event === "fb_mobile_activate_app").reduce((s, m) => s + m.count, 0), events_by_day: [...byDay].map(([day, n]) => ({ day, n })).sort((a, b) => a.day.localeCompare(b.day)), top_events: [], analytics_enabled_events: published.analytics_events.length, meta_enabled_events: published.meta_events.length, ads: published.ads, config: { revision, published_at: now() - 86400 * 2, published_by: "owner@example.test", has_draft: !!draft }, health: [{ integration: "meta", status: "not_checked", checked_at: now() - 86400, detail: "Sample" }], app: settings.app_info, credentials_set: [], capi_queue: [] };
  }
  if (is("GET", /^\/analytics$/)) { const r = range(q); return { range: r, source: "Sample data", rows: inRange(r).filter((m) => !q.get("event") || m.event === q.get("event")) }; }
  if (is("GET", /^\/live$/)) return { server_time: now(), last_5_minutes: 3, rows: [{ event: "fb_mobile_content_view", version_code: 18, event_time: now() - 40, received_at: now() - 38 }, { event: "fb_mobile_activate_app", version_code: 18, event_time: now() - 95, received_at: now() - 94 }], note: "Sample" };
  if (is("GET", /^\/events$/)) {
    const r = range(q), rows = inRange(r), w = draft || published;
    return { range: r, events: ANDROID_EVENTS.map((e) => ({ event: e, friendly_name: JOURNEYS.flatMap((j) => j.events).find((x) => x.event === e)!.name, description: "", category: "", min_version_code: 17, meta_standard: e.startsWith("fb_") ? 1 : 0, analytics_published: published.analytics_events.includes(e), meta_published: published.meta_events.includes(e), analytics_draft: w.analytics_events.includes(e), meta_draft: w.meta_events.includes(e), count: rows.filter((m) => m.event === e).reduce((s, m) => s + m.count, 0), last_received_day: metrics.find((m) => m.event === e)?.day ?? null })) };
  }
  if (is("GET", /^\/config$/)) return cfgState();
  if (is("GET", /^\/config\/revisions\/\d+$/)) { const n = Number(p.split("/").pop()); const j = revJson.get(n) || DEFAULT_CONFIG; return { ...revisions.find((r) => r.revision === n), json: j, diff_to_published: diffConfig(j, published) }; }
  if (is("PUT", /^\/config\/draft$/)) {
    const v = validateConfig(body.config); if (!v.ok) throw new ApiError(400, "invalid_config", "Configuration is not valid.", { errors: v.errors });
    if (JSON.stringify(v.config.ads) !== JSON.stringify((draft || published).ads)) need("config.edit");
    else if (!can("events.edit") && !can("marketing.edit")) throw new ApiError(403, "forbidden", "Your role cannot change event settings.");
    draft = v.config; draftBy = me().email; return { ok: true, draft, diff: diffConfig(published, draft) };
  }
  if (is("DELETE", /^\/config\/draft$/)) { draft = null; draftBy = null; return { ok: true }; }
  if (is("POST", /^\/config\/publish$/)) {
    need("config.publish"); if (!draft) throw new ApiError(400, "no_draft", "There is no draft to publish.");
    if (body.expected_revision !== undefined && body.expected_revision !== revision) throw new ApiError(409, "conflict", "Someone published a newer revision. Reload and review the draft.");
    const rv = publish(draft, "publish", body.note || null); log("config.published", `revision ${rv}`, null); return { ok: true, revision: rv };
  }
  if (is("POST", /^\/config\/rollback$/)) { need("config.publish"); const rv = publish(revJson.get(body.revision) || DEFAULT_CONFIG, "rollback", `Rollback to revision ${body.revision}`); return { ok: true, revision: rv }; }
  if (is("POST", /^\/config\/emergency-ads$/)) { need("config.publish"); const rv = publish({ ...published, ads: { ...published.ads, enabled: !!body.enabled } }, "publish", body.enabled ? "Ads switched back on" : "Emergency: all ads switched off"); return { ok: true, revision: rv }; }
  if (is("GET", /^\/settings\/[a-z_]+$/)) return { key: p.split("/").pop(), value: settings[p.split("/").pop()!] ?? {} };
  if (is("PUT", /^\/settings\/[a-z_]+$/)) { const k = p.split("/").pop()!; need(k === "admob_checklist" ? "admob.edit" : k === "app_info" ? "config.edit" : "*"); settings[k] = { ...settings[k], ...body.value }; log("settings.updated", k, null); return { ok: true, value: settings[k] }; }
  if (is("GET", /^\/credentials$/)) return { encryption_ready: true, key_id: "k1", previous_key_configured: false, credentials };
  if (/^\/credentials\//.test(p)) { need("*"); throw new ApiError(400, "preview", "Credentials can’t be changed in the sample preview."); }
  if (is("GET", /^\/meta$/)) return { config: metaCfg, updated_at: now() - 86400 * 4, updated_by: "owner@example.test", credentials: credentials.filter((c) => c.integration === "meta"), health: null, android: { meta_sdk_in_current_release: true, current_release: "2.5.1 (18)", explanation: "Sample.", meta_events_published: published.meta_events, activation_event_published: published.meta_events.includes("fb_mobile_activate_app") }, website_pixel: { installed: true, explanation: "Sample." }, capi: { production_allowed: false, production_blockers: ["Sample preview."], queue: [] }, test_event_names: ["PageView", "ViewContent"] };
  if (is("GET", /^\/meta\/diagnostics$/)) return { items: [{ name: "Android Meta SDK", status: "ok", detail: "Sample" }, { name: "Website Pixel", status: "unknown", detail: "Sample" }] };
  if (is("GET", /^\/meta\/deliveries$/)) return { deliveries: [], logs: [] };
  if (is("GET", /^\/meta\/campaigns$/)) return { range: range(q), status: "not_configured", message: "Sample preview: campaign reporting is not connected.", rows: [] };
  if (p.startsWith("/meta")) { need("marketing.test"); throw new ApiError(400, "preview", "Meta actions are switched off in the sample preview."); }
  if (is("GET", /^\/admob$/)) return { config: { publisher_id: "pub-0000000000000000", app_id: "ca-app-pub-0000000000000000~0000000000", ad_units: { native: "ca-app-pub-0000000000000000/1111111111", interstitial: "ca-app-pub-0000000000000000/2222222222", rewarded: "ca-app-pub-0000000000000000/3333333333" }, reporting_enabled: false, oauth_client_id: "" }, credentials: credentials.filter((c) => c.integration === "admob"), checklist: settings.admob_checklist, health: null, ads: published.ads, redirect_uri: "https://example.test/api/admin/admob/oauth/callback", test_ads_note: "Sample preview." };
  if (is("GET", /^\/admob\/report$/)) { need("reports.view"); return { range: range(q), status: "disabled", message: "Sample preview: AdMob reporting is not connected.", rows: [] }; }
  if (p.startsWith("/admob")) { need("*"); throw new ApiError(400, "preview", "AdMob connection is switched off in the sample preview."); }
  if (is("GET", /^\/content$/)) return { ...content, android_note: "Sample." };
  if (p.startsWith("/content")) { need("content.edit"); throw new ApiError(400, "preview", "Content editing is switched off in the sample preview."); }
  if (is("GET", /^\/tmdb\/search$/)) return { results: [] };
  if (is("GET", /^\/health$/)) return { integrations: [{ integration: "admob", status: "not_configured", checked_at: now() - 86400, detail: "Sample" }], history: health, usage: { raw_events_stored: 120, events_today: inRange(range(new URLSearchParams("range=today"))).reduce((s, m) => s + m.count, 0), daily_event_budget: 15000, audit_rows: audit.length, capi_queue_rows: 0, note: "Sample." } };
  if (is("POST", /^\/health\/run$/)) { for (const h of health) h.at = now(); return { checks: health.map((h) => ({ check: h.check_name, status: h.status, detail: "Sample check", latency_ms: h.latency_ms })) }; }
  if (is("GET", /^\/admins$/)) { need("*"); return { admins: adminsList, owner_emails: ["owner@example.test"], roles: Object.keys(PERMS), access_note: "Sample preview." }; }
  if (p.startsWith("/admins")) { need("*"); if (method === "DELETE") adminsList = adminsList.filter((a) => a.email !== decodeURIComponent(p.split("/").pop()!)); return { ok: true }; }
  if (is("GET", /^\/audit$/)) { need("system.view"); return { range: range(q), rows: audit }; }
  throw new ApiError(404, "not_found", "Not available in the sample preview.");
}
