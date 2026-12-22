import type { AdminEnv } from "./env";
import { getIntegration, readCredential, setHealth } from "./store";
import { now } from "../shared/http";
import { scrub, sha256Hex } from "../shared/crypto";

export interface MetaConfig {
  integration_name: string;
  business_portfolio_id: string;
  ad_account_id: string;
  app_id: string;
  pixel_id: string;
  dataset_id: string;
  api_version: string;
  environment: "test" | "production";
  attribution_window: string;
  switches: { integration: boolean; website_pixel: boolean; conversions_api: boolean; android_measurement: boolean; campaign_reporting: boolean; test_mode: boolean };
}

export const META_TEST_EVENT_NAMES = ["PageView", "ViewContent", "Search", "AddToWishlist", "ReelHomeTestEvent"];
const ID = /^\d{5,25}$/;

export function validateMetaConfig(input: Record<string, unknown>, current: MetaConfig): { ok: true; config: MetaConfig } | { ok: false; errors: string[] } {
  const errors: string[] = [];
  const str = (k: keyof MetaConfig, max = 120) => {
    const v = input[k] ?? current[k];
    if (typeof v !== "string" || v.length > max) { errors.push(`${k} must be text up to ${max} characters.`); return ""; }
    return v.trim();
  };
  const out: MetaConfig = {
    integration_name: str("integration_name"),
    business_portfolio_id: str("business_portfolio_id"),
    ad_account_id: str("ad_account_id").replace(/^act_/, ""),
    app_id: str("app_id"),
    pixel_id: str("pixel_id"),
    dataset_id: str("dataset_id"),
    api_version: str("api_version", 10),
    environment: (input.environment ?? current.environment) as MetaConfig["environment"],
    attribution_window: str("attribution_window", 40),
    switches: { ...current.switches },
  };
  for (const k of ["business_portfolio_id", "ad_account_id", "app_id", "pixel_id", "dataset_id"] as const) {
    if (out[k] && !ID.test(out[k])) errors.push(`${k} must contain digits only.`);
  }
  if (!/^v\d{2}\.0$/.test(out.api_version)) errors.push("api_version must look like v26.0.");
  if (out.environment !== "test" && out.environment !== "production") errors.push("environment must be test or production.");
  const sw = input.switches;
  if (sw !== undefined) {
    if (typeof sw !== "object" || sw === null) errors.push("switches must be an object.");
    else for (const [k, v] of Object.entries(sw)) {
      if (!(k in out.switches)) errors.push(`Unknown switch ${k}.`);
      else if (typeof v !== "boolean") errors.push(`Switch ${k} must be true or false.`);
      else (out.switches as Record<string, boolean>)[k] = v;
    }
  }
  return errors.length ? { ok: false, errors } : { ok: true, config: out };
}

function graphBase(env: AdminEnv, version: string) {
  return `${env.ENVIRONMENT === "local" && env.META_GRAPH_BASE ? env.META_GRAPH_BASE : "https://graph.facebook.com"}/${version}`;
}

export interface GraphResult { ok: boolean; status: number; data: any; error?: { message: string; code?: number; subcode?: number; type?: string } }

/** Calls the Graph API with the token in the Authorization header, never in the URL. */
export async function graph(env: AdminEnv, version: string, path: string, token: string, init: { method?: string; params?: Record<string, string>; body?: unknown } = {}): Promise<GraphResult> {
  const url = new URL(`${graphBase(env, version)}/${path.replace(/^\//, "")}`);
  for (const [k, v] of Object.entries(init.params || {})) url.searchParams.set(k, v);
  let res: Response;
  try {
    res = await fetch(url, {
      method: init.method || "GET",
      headers: { authorization: `Bearer ${token}`, ...(init.body ? { "content-type": "application/json" } : {}) },
      body: init.body ? JSON.stringify(init.body) : undefined,
    });
  } catch (e) {
    return { ok: false, status: 0, data: null, error: { message: "Network error reaching Meta." } };
  }
  let data: any = null;
  try { data = await res.json(); } catch { /* non-JSON */ }
  if (!res.ok || data?.error) {
    const err = data?.error || {};
    return { ok: false, status: res.status, data: null, error: { message: scrub(String(err.message || `HTTP ${res.status}`), [token]), code: err.code, subcode: err.error_subcode, type: err.type } };
  }
  return { ok: true, status: res.status, data };
}

export async function loadMeta(env: AdminEnv) {
  const row = await getIntegration<MetaConfig>(env, "meta");
  if (!row) throw new Error("Meta settings row missing.");
  return row.config;
}

export function tokenExpired(r: GraphResult) {
  return r.error?.code === 190;
}

export async function testConnection(env: AdminEnv) {
  const cfg = await loadMeta(env);
  const [capi, marketing] = await Promise.all([readCredential(env, "meta.capi_access_token"), readCredential(env, "meta.marketing_access_token")]);
  const checks: { name: string; status: "ok" | "error" | "not_configured" | "not_checked"; detail: string }[] = [];
  if (!cfg.dataset_id) checks.push({ name: "Dataset", status: "not_configured", detail: "Add the Dataset ID." });
  else if (!capi) checks.push({ name: "Dataset", status: "not_configured", detail: "Add the Conversions API access token." });
  else {
    const r = await graph(env, cfg.api_version, cfg.dataset_id, capi, { params: { fields: "id,name,last_fired_time" } });
    checks.push(r.ok
      ? { name: "Dataset", status: "ok", detail: `${r.data.name || "Dataset"} (${r.data.id})${r.data.last_fired_time ? `, last event ${r.data.last_fired_time}` : ", no events received yet"}` }
      : { name: "Dataset", status: "error", detail: tokenExpired(r) ? "The Conversions API token has expired or was revoked. Replace it." : r.error!.message });
  }
  if (!cfg.ad_account_id) checks.push({ name: "Ad account", status: "not_configured", detail: "Add the Ad Account ID." });
  else if (!marketing) checks.push({ name: "Ad account", status: "not_configured", detail: "Add a read-only Marketing API token to read campaign results." });
  else {
    const r = await graph(env, cfg.api_version, `act_${cfg.ad_account_id}`, marketing, { params: { fields: "id,name,account_status,currency,timezone_name" } });
    checks.push(r.ok
      ? { name: "Ad account", status: "ok", detail: `${r.data.name} · ${r.data.currency} · status ${r.data.account_status}` }
      : { name: "Ad account", status: "error", detail: tokenExpired(r) ? "The Marketing API token has expired or was revoked. Replace it." : r.error!.message });
  }
  checks.push({ name: "Android app (SDK)", status: "not_checked", detail: "Version 17 has no active Meta SDK, so no app events reach Meta. Check the app in Events Manager once Codex ships an SDK build." });
  const worst = checks.some((c) => c.status === "error") ? "error" : checks.some((c) => c.status === "ok") ? "ok" : "not_configured";
  await setHealth(env, "meta", worst, checks.map((c) => `${c.name}: ${c.status}`).join("; "));
  return { checked_at: now(), checks };
}

const BACKOFF = [60, 300, 1800, 7200, 43200];

/** Builds a test-only Conversions API event. It is sent with the test event code, so Meta shows it
 *  in Test events and does not use it for attribution. */
export async function buildTestEvent(eventName: string, eventId: string, userAgent: string) {
  return {
    event_name: eventName,
    event_time: now(),
    event_id: eventId,
    action_source: "website",
    event_source_url: "https://reelhome-delta.vercel.app/",
    user_data: { client_user_agent: userAgent.slice(0, 400) || "ReelHome admin test", external_id: [await sha256Hex("reelhome-admin-test:" + eventId)] },
    custom_data: { test_source: "reelhome_admin_dashboard" },
  };
}

export async function deliver(env: AdminEnv, queueId: number): Promise<{ outcome: "delivered" | "retry" | "failed"; detail: string }> {
  const row = await env.DB.prepare("SELECT * FROM event_delivery_queue WHERE id = ?").bind(queueId).first<Record<string, any>>();
  if (!row || row.status !== "pending") return { outcome: "failed", detail: "Not pending." };
  const cfg = await loadMeta(env);
  const token = await readCredential(env, "meta.capi_access_token");
  const testCode = row.is_test ? await readCredential(env, "meta.test_event_code") : null;
  let outcome: "delivered" | "retry" | "failed";
  let detail: string;
  let status: number | null = null;
  if (!cfg.dataset_id || !token) { outcome = "failed"; detail = "Dataset ID or Conversions API token is missing."; }
  else if (row.is_test && !testCode) { outcome = "failed"; detail = "Test event code is missing."; }
  else if (!row.is_test) { outcome = "failed"; detail = "Production delivery is disabled: no authorised production source exists."; }
  else {
    const body = { data: [JSON.parse(row.payload_json)], test_event_code: testCode };
    const r = await graph(env, cfg.api_version, `${cfg.dataset_id}/events`, token, { method: "POST", body });
    status = r.status;
    if (r.ok) { outcome = "delivered"; detail = `Meta accepted ${r.data?.events_received ?? "?"} event(s).`; }
    else if (tokenExpired(r)) { outcome = "failed"; detail = "Token expired or revoked. Replace the Conversions API token."; await setHealth(env, "meta", "error", "Conversions API token expired"); }
    else if (r.status === 0 || r.status === 429 || r.status >= 500 || r.error?.code === 4 || r.error?.code === 17 || r.error?.code === 32) { outcome = "retry"; detail = r.error!.message; }
    else { outcome = "failed"; detail = r.error!.message; }
  }
  const attempts = (row.attempts as number) + 1;
  if (outcome === "retry" && attempts >= BACKOFF.length) outcome = "failed";
  const next = outcome === "retry" ? now() + BACKOFF[attempts - 1] : row.next_attempt_at;
  const newStatus = outcome === "delivered" ? "delivered" : outcome === "failed" ? "failed" : "pending";
  await env.DB.batch([
    env.DB.prepare("UPDATE event_delivery_queue SET status = ?, attempts = ?, next_attempt_at = ?, last_error = ? WHERE id = ?").bind(newStatus, attempts, next, outcome === "delivered" ? null : detail, queueId),
    env.DB.prepare("INSERT INTO event_delivery_logs(queue_id, at, outcome, http_status, detail) VALUES (?, ?, ?, ?, ?)").bind(queueId, now(), outcome, status, detail),
  ]);
  return { outcome, detail };
}

export async function processQueue(env: AdminEnv, max = 20) {
  const due = await env.DB.prepare("SELECT id FROM event_delivery_queue WHERE status = 'pending' AND next_attempt_at <= ? ORDER BY next_attempt_at LIMIT ?").bind(now(), max).all<{ id: number }>();
  let n = 0;
  for (const { id } of due.results) { await deliver(env, id); n++; }
  return n;
}

export async function campaignInsights(env: AdminEnv, since: string, until: string, force = false) {
  const cfg = await loadMeta(env);
  if (!cfg.ad_account_id) return { status: "not_configured", message: "Add the Ad Account ID in Meta Ads Integration.", rows: [] };
  if (!cfg.switches.campaign_reporting) return { status: "disabled", message: "Turn on Campaign reporting in Meta Ads Integration.", rows: [] };
  const token = await readCredential(env, "meta.marketing_access_token");
  if (!token) return { status: "not_configured", message: "Add a read-only Marketing API token.", rows: [] };
  const key = `${cfg.ad_account_id}:${since}:${until}`;
  if (!force) {
    const cached = await env.DB.prepare("SELECT data_json, fetched_at FROM campaign_reports WHERE cache_key = ? AND fetched_at > ?").bind(key, now() - 900).first<{ data_json: string; fetched_at: number }>();
    if (cached) return { status: "ok", fetched_at: cached.fetched_at, cached: true, rows: JSON.parse(cached.data_json) };
  }
  const rows: any[] = [];
  let after: string | undefined;
  for (let page = 0; page < 5; page++) {
    const params: Record<string, string> = {
      level: "campaign",
      fields: "campaign_id,campaign_name,objective,spend,impressions,reach,clicks,ctr,cpc,cpm,actions,account_currency",
      time_range: JSON.stringify({ since, until }),
      limit: "100",
    };
    if (after) params.after = after;
    const r = await graph(env, cfg.api_version, `act_${cfg.ad_account_id}/insights`, token, { params });
    if (!r.ok) return { status: "error", message: tokenExpired(r) ? "The Marketing API token has expired. Replace it." : r.error!.message, rows: [] };
    for (const d of r.data.data || []) {
      const installs = (d.actions || []).find((a: any) => a.action_type === "mobile_app_install")?.value ?? null;
      const linkClicks = (d.actions || []).find((a: any) => a.action_type === "link_click")?.value ?? null;
      rows.push({
        campaign_id: d.campaign_id, campaign_name: d.campaign_name, objective: d.objective ?? null, currency: d.account_currency ?? null,
        spend: Number(d.spend || 0), impressions: Number(d.impressions || 0), reach: Number(d.reach || 0), clicks: Number(d.clicks || 0),
        ctr: Number(d.ctr || 0), cpc: d.cpc !== undefined ? Number(d.cpc) : null, cpm: d.cpm !== undefined ? Number(d.cpm) : null,
        link_clicks: linkClicks !== null ? Number(linkClicks) : null, meta_reported_installs: installs !== null ? Number(installs) : null,
      });
    }
    after = r.data.paging?.cursors?.after;
    if (!r.data.paging?.next) break;
  }
  await env.DB.prepare("INSERT INTO campaign_reports(cache_key, data_json, fetched_at) VALUES (?1, ?2, ?3) ON CONFLICT(cache_key) DO UPDATE SET data_json = ?2, fetched_at = ?3").bind(key, JSON.stringify(rows), now()).run();
  return { status: "ok", fetched_at: now(), cached: false, rows };
}
