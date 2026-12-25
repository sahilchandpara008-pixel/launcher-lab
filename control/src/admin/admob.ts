import type { AdminEnv } from "./env";
import { getIntegration, readCredential, setHealth, storeCredential } from "./store";
import { now } from "../shared/http";
import { scrub } from "../shared/crypto";

export interface AdmobConfig {
  publisher_id: string;
  app_id: string;
  ad_units: { native: string; native_details: string; native_search: string; interstitial: string; rewarded: string };
  reporting_enabled: boolean;
  oauth_client_id: string;
}

const SCOPES = "https://www.googleapis.com/auth/admob.report https://www.googleapis.com/auth/admob.readonly";

function google(env: AdminEnv, prod: string) {
  return env.ENVIRONMENT === "local" && env.GOOGLE_OAUTH_BASE ? env.GOOGLE_OAUTH_BASE + new URL(prod).pathname : prod;
}

export async function loadAdmob(env: AdminEnv) {
  const r = await getIntegration<AdmobConfig>(env, "admob");
  if (!r) throw new Error("AdMob settings row missing.");
  return { ...r.config, ad_units: {
    ...r.config.ad_units,
    native_details: "ca-app-pub-2912525931713146/6430309724",
    native_search: "ca-app-pub-2912525931713146/9791658592",
  } };
}

export function redirectUri(request: Request) {
  return new URL("/api/admin/admob/oauth/callback", request.url).toString();
}

export async function startOAuth(env: AdminEnv, request: Request, actor: string) {
  const cfg = await loadAdmob(env);
  if (!cfg.oauth_client_id) throw new Error("Add the OAuth client ID first.");
  if (!(await readCredential(env, "admob.oauth_client_secret"))) throw new Error("Add the OAuth client secret first.");
  const state = crypto.randomUUID();
  await env.DB.prepare("INSERT INTO oauth_states(state, provider, actor, created_at) VALUES (?, 'admob', ?, ?)").bind(state, actor, now()).run();
  const u = new URL("https://accounts.google.com/o/oauth2/v2/auth");
  u.searchParams.set("client_id", cfg.oauth_client_id);
  u.searchParams.set("redirect_uri", redirectUri(request));
  u.searchParams.set("response_type", "code");
  u.searchParams.set("scope", SCOPES);
  u.searchParams.set("access_type", "offline");
  u.searchParams.set("prompt", "consent");
  u.searchParams.set("state", state);
  return u.toString();
}

export async function finishOAuth(env: AdminEnv, request: Request, actor: string) {
  const url = new URL(request.url);
  const state = url.searchParams.get("state") || "";
  const code = url.searchParams.get("code") || "";
  const row = await env.DB.prepare("SELECT actor, created_at FROM oauth_states WHERE state = ? AND provider = 'admob'").bind(state).first<{ actor: string; created_at: number }>();
  await env.DB.prepare("DELETE FROM oauth_states WHERE state = ?").bind(state).run();
  if (!row || row.actor !== actor || row.created_at < now() - 600) throw new Error("This sign-in link expired or belongs to another session. Start again.");
  if (url.searchParams.get("error")) throw new Error(`Google returned: ${scrub(url.searchParams.get("error")!)}`);
  const cfg = await loadAdmob(env);
  const secret = await readCredential(env, "admob.oauth_client_secret");
  const res = await fetch(google(env, "https://oauth2.googleapis.com/token"), {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ code, client_id: cfg.oauth_client_id, client_secret: secret || "", redirect_uri: redirectUri(request), grant_type: "authorization_code" }),
  });
  const data: any = await res.json().catch(() => ({}));
  if (!res.ok || !data.refresh_token) throw new Error(`Google did not return a refresh token (${scrub(data.error_description || data.error || String(res.status), [secret || ""])}).`);
  await storeCredential(env, "admob.refresh_token", data.refresh_token, actor);
  await setHealth(env, "admob", "ok", "Connected with OAuth");
}

async function accessToken(env: AdminEnv, cfg: AdmobConfig) {
  const [secret, refresh] = await Promise.all([readCredential(env, "admob.oauth_client_secret"), readCredential(env, "admob.refresh_token")]);
  if (!cfg.oauth_client_id || !secret || !refresh) return null;
  const res = await fetch(google(env, "https://oauth2.googleapis.com/token"), {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ client_id: cfg.oauth_client_id, client_secret: secret, refresh_token: refresh, grant_type: "refresh_token" }),
  });
  const data: any = await res.json().catch(() => ({}));
  if (!res.ok || !data.access_token) {
    const msg = data.error === "invalid_grant" ? "AdMob access expired or was revoked. Connect AdMob again." : `Token refresh failed (${scrub(String(data.error || res.status), [secret, refresh])}).`;
    await setHealth(env, "admob", "error", msg);
    throw new Error(msg);
  }
  return data.access_token as string;
}

const d = (s: string) => { const [y, m, dd] = s.split("-").map(Number); return { year: y, month: m, day: dd }; };

export async function admobReport(env: AdminEnv, since: string, until: string, force = false) {
  const cfg = await loadAdmob(env);
  if (!cfg.reporting_enabled) return { status: "disabled", message: "AdMob reporting is off. Connect AdMob with OAuth and turn it on.", rows: [] };
  const key = `${cfg.publisher_id}:${since}:${until}`;
  if (!force) {
    const c = await env.DB.prepare("SELECT data_json, fetched_at FROM admob_reports WHERE cache_key = ? AND fetched_at > ?").bind(key, now() - 1800).first<{ data_json: string; fetched_at: number }>();
    if (c) return { status: "ok", cached: true, fetched_at: c.fetched_at, ...JSON.parse(c.data_json) };
  }
  const token = await accessToken(env, cfg);
  if (!token) return { status: "not_configured", message: "Connect AdMob with OAuth to read reports.", rows: [] };
  const base = env.ENVIRONMENT === "local" && env.GOOGLE_OAUTH_BASE ? env.GOOGLE_OAUTH_BASE : "https://admob.googleapis.com";
  const res = await fetch(`${base}/v1/accounts/${cfg.publisher_id}/networkReport:generate`, {
    method: "POST",
    headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
    body: JSON.stringify({
      reportSpec: {
        dateRange: { startDate: d(since), endDate: d(until) },
        dimensions: ["DATE", "AD_UNIT"],
        metrics: ["ESTIMATED_EARNINGS", "AD_REQUESTS", "MATCHED_REQUESTS", "MATCH_RATE", "IMPRESSIONS", "SHOW_RATE", "CLICKS", "IMPRESSION_CTR", "IMPRESSION_RPM"],
        dimensionFilters: [{ dimension: "APP", matchesAny: { values: [cfg.app_id] } }],
        localizationSettings: { currencyCode: "USD" },
      },
    }),
  });
  const body: any = await res.json().catch(() => null);
  if (!res.ok || !Array.isArray(body)) {
    const msg = scrub(body?.error?.message || `AdMob API returned ${res.status}`, [token]);
    await setHealth(env, "admob", "error", msg);
    return { status: "error", message: msg, rows: [] };
  }
  const val = (m: any) => (m ? (m.microsValue !== undefined ? Number(m.microsValue) / 1e6 : m.integerValue !== undefined ? Number(m.integerValue) : m.doubleValue !== undefined ? Number(m.doubleValue) : null) : null);
  const rows = body.filter((x) => x.row).map((x) => {
    const dv = x.row.dimensionValues, mv = x.row.metricValues;
    const date = dv.DATE?.value || "";
    return {
      date: date.length === 8 ? `${date.slice(0, 4)}-${date.slice(4, 6)}-${date.slice(6)}` : date,
      ad_unit: dv.AD_UNIT?.value || "", ad_unit_name: dv.AD_UNIT?.displayLabel || "",
      earnings: val(mv.ESTIMATED_EARNINGS), requests: val(mv.AD_REQUESTS), matched: val(mv.MATCHED_REQUESTS), match_rate: val(mv.MATCH_RATE),
      impressions: val(mv.IMPRESSIONS), show_rate: val(mv.SHOW_RATE), clicks: val(mv.CLICKS), ctr: val(mv.IMPRESSION_CTR), rpm: val(mv.IMPRESSION_RPM),
    };
  });
  const currency = body[0]?.header?.localizationSettings?.currencyCode || "USD";
  const payload = { currency, rows };
  await env.DB.prepare("INSERT INTO admob_reports(cache_key, data_json, fetched_at) VALUES (?1, ?2, ?3) ON CONFLICT(cache_key) DO UPDATE SET data_json = ?2, fetched_at = ?3").bind(key, JSON.stringify(payload), now()).run();
  await setHealth(env, "admob", "ok", `Report read ${new Date().toISOString()}`);
  return { status: "ok", cached: false, fetched_at: now(), ...payload };
}
