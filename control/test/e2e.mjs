// Local end-to-end test: real workerd (wrangler dev), local D1, a test-only Access signing key,
// and a local mock standing in for graph.facebook.com / Google. Nothing here talks to production.
import { spawn, execSync } from "node:child_process";
import { createServer } from "node:http";
import { writeFileSync, rmSync, mkdirSync } from "node:fs";
import { randomUUID, randomBytes } from "node:crypto";
import { generateKeyPair, exportJWK, SignJWT } from "jose";

const ROOT = new URL("..", import.meta.url).pathname;
const PUB = "http://127.0.0.1:8787", ADM = "http://127.0.0.1:8788";
const TEAM = "reelhome-test.cloudflareaccess.com", AUD = "test-aud-123";
const results = [];
const record = (area, name, pass, detail = "") => { results.push({ area, name, pass, detail }); console.log(`${pass ? "PASS" : "FAIL"}  [${area}] ${name}${detail ? " — " + detail : ""}`); };
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

// ---- Mock Meta + Google ----------------------------------------------------------------------
const mockLog = [];
const mock = createServer(async (req, res) => {
  let body = ""; for await (const c of req) body += c;
  mockLog.push({ method: req.method, url: req.url, auth: req.headers.authorization || null, body });
  const send = (code, obj) => { res.writeHead(code, { "content-type": "application/json" }); res.end(JSON.stringify(obj)); };
  if (req.url.includes("/events") && req.method === "POST") {
    if (req.headers.authorization === "Bearer EXPIRED_TOKEN_000000") return send(400, { error: { message: "Error validating access token: Session has expired", code: 190 } });
    return send(200, { events_received: 1, fbtrace_id: "x" });
  }
  if (/\/v\d+\.0\/\d+\?/.test(req.url)) return send(200, { id: "123456789", name: "Test dataset", last_fired_time: null });
  if (req.url.includes("/insights")) return send(200, { data: [{ campaign_id: "1", campaign_name: "Open testing installs", objective: "OUTCOME_APP_PROMOTION", spend: "123.45", impressions: "10000", reach: "8000", clicks: "250", ctr: "2.5", cpc: "0.49", cpm: "12.3", account_currency: "INR", actions: [{ action_type: "link_click", value: "200" }, { action_type: "mobile_app_install", value: "12" }] }], paging: {} });
  if (req.url.includes("/act_")) return send(200, { id: "act_987654321", name: "ReelHome test", account_status: 1, currency: "INR", timezone_name: "Asia/Kolkata" });
  send(404, { error: { message: "mock: unknown" } });
});
await new Promise((r) => mock.listen(9999, "127.0.0.1", r));

// ---- Test Access key --------------------------------------------------------------------------
const { publicKey, privateKey } = await generateKeyPair("RS256");
const other = await generateKeyPair("RS256");
const jwk = { ...(await exportJWK(publicKey)), kid: "test", alg: "RS256", use: "sig" };
const sign = (email, opts = {}) => new SignJWT({ email }).setProtectedHeader({ alg: "RS256", kid: "test" }).setIssuer(opts.iss || `https://${TEAM}`).setAudience(opts.aud || AUD)
  .setIssuedAt().setExpirationTime(opts.exp || "1h").sign(opts.key || privateKey);

const credKey = randomBytes(32).toString("base64");
writeFileSync(ROOT + ".dev.vars", [
  `ENVIRONMENT="local"`, `ACCESS_TEAM_DOMAIN="${TEAM}"`, `ACCESS_AUD="${AUD}"`, `OWNER_EMAILS="owner@example.com"`,
  `ACCESS_TEST_JWKS='${JSON.stringify({ keys: [jwk] })}'`, `CREDENTIALS_KEY="${credKey}"`, `META_GRAPH_BASE="http://127.0.0.1:9999"`, `GOOGLE_OAUTH_BASE="http://127.0.0.1:9999"`,
].join("\n") + "\n");

rmSync(ROOT + ".wrangler/state", { recursive: true, force: true });
execSync("npx wrangler d1 migrations apply reelhome-admin-db -c wrangler.admin.jsonc --local --persist-to .wrangler/state", { cwd: ROOT, stdio: "pipe" });
record("backend", "D1 migrations apply cleanly to an empty database", true);

const procs = [];
const start = (cfg, port) => { const p = spawn("npx", ["wrangler", "dev", "-c", cfg, "--inspector-port", String(port + 1000), "--local", "--persist-to", ".wrangler/state", "--port", String(port), "--ip", "127.0.0.1", "--show-interactive-dev-session=false"], { cwd: ROOT, detached: true, stdio: ["ignore", "pipe", "pipe"], env: { ...process.env, WRANGLER_SEND_METRICS: "false", NO_PROXY: "127.0.0.1,localhost", no_proxy: "127.0.0.1,localhost" } }); let log = ""; p.stdout.on("data", (d) => (log += d)); p.stderr.on("data", (d) => (log += d)); p.log = () => log; procs.push(p); return p; };
const pub = start("wrangler.public.jsonc", 8787);
const adm = start("wrangler.admin.jsonc", 8788);
const cleanup = () => { for (const p of procs) { try { process.kill(-p.pid, "SIGTERM"); } catch {} } mock.close(); rmSync(ROOT + ".dev.vars", { force: true }); };
process.on("exit", cleanup);
for (let i = 0; i < 120; i++) { try { await fetch(PUB + "/health"); await fetch(ADM + "/api/admin/me"); break; } catch { await sleep(1000); } }
await sleep(1500);

try {
  const owner = await sign("owner@example.com");
  const H = (tok, extra = {}) => ({ "cf-access-jwt-assertion": tok, ...extra });
  const M = (tok) => H(tok, { "content-type": "application/json", "x-reelhome-admin": "1" });
  const admin = (path, tok = owner, init = {}) => fetch(ADM + "/api/admin" + path, { ...init, headers: init.method && init.method !== "GET" ? M(tok) : H(tok), redirect: "manual" });

  // ---- Android config ----
  const INITIAL = '{"schema":1,"package":"com.reelhome.app","ads":{"enabled":true,"native":true,"native_details":true,"native_search":true,"search_after_rows":2,"interstitial":true,"rewarded":true,"native_every_rows":4,"interstitial_every_details":4,"interstitial_min_interval_seconds":240,"max_interstitials_per_session":3,"rewarded_ad_free_minutes":120},"analytics_events":[],"meta_events":[]}';
  let r = await fetch(PUB + "/api/v1/android/config", { redirect: "manual" });
  let text = await r.text();
  record("android", "GET config returns 200", r.status === 200, String(r.status));
  record("android", "GET config content-type is application/json", (r.headers.get("content-type") || "").startsWith("application/json"), r.headers.get("content-type"));
  record("android", "GET config body equals the initial JSON byte for byte", text === INITIAL, `${text.length} bytes`);
  record("android", "GET config has no redirect, HTML or login", r.status === 200 && !text.includes("<") && !r.headers.get("location"));
  const parsed = JSON.parse(text);
  record("android", "booleans are JSON booleans and limits are integers", typeof parsed.ads.enabled === "boolean" && Number.isInteger(parsed.ads.native_every_rows));
  r = await fetch(PUB + "/api/v1/android/config", { method: "POST" });
  record("android", "POST to config is refused (405)", r.status === 405);
  r = await fetch(PUB + "/api/admin/me");
  record("security", "public Worker exposes no admin routes", r.status === 404, String(r.status));

  // ---- Events while disabled ----
  const ev = (over = {}) => ({ schema: 1, package: "com.reelhome.app", version_code: 17, event: "share_tap", event_id: randomUUID(), event_time: Math.floor(Date.now() / 1000), consent: true, ...over });
  const post = (b, headers = { "content-type": "application/json" }) => fetch(PUB + "/api/v1/android/events", { method: "POST", headers, body: typeof b === "string" ? b : JSON.stringify(b) });
  r = await post(ev());
  record("android", "event for a disabled event returns 403", r.status === 403, String(r.status));

  // ---- Admin auth ----
  r = await fetch(ADM + "/api/admin/me");
  record("security", "admin API without Access token returns 401", r.status === 401, String(r.status));
  r = await fetch(ADM + "/");
  record("security", "dashboard HTML without Access token is refused", r.status === 401 && !(await r.text()).includes("/assets/"), String(r.status));
  r = await admin("/me", await sign("owner@example.com", { key: other.privateKey }));
  record("security", "token signed by another key is rejected", r.status === 401);
  r = await admin("/me", await sign("owner@example.com", { aud: "wrong" }));
  record("security", "token with wrong audience is rejected", r.status === 401);
  r = await admin("/me", await sign("owner@example.com", { iss: "https://evil.cloudflareaccess.com" }));
  record("security", "token with wrong issuer is rejected", r.status === 401);
  r = await admin("/me", await sign("owner@example.com", { exp: Math.floor(Date.now() / 1000) - 3600 }));
  record("security", "expired token is rejected", r.status === 401);
  r = await admin("/me", await sign("stranger@example.com"));
  record("security", "valid token for a non-admin email returns 403", r.status === 403);
  r = await admin("/me");
  const me = await r.json();
  record("security", "owner from OWNER_EMAILS gets OWNER role", r.status === 200 && me.role === "OWNER", me.role);
  r = await fetch(ADM + "/", { headers: H(owner) });
  const html = await r.text();
  record("admin", "dashboard HTML is served to an authenticated owner", r.status === 200 && html.includes('id="root"'));
  record("security", "dashboard sends CSP and frame-ancestors none", (r.headers.get("content-security-policy") || "").includes("frame-ancestors 'none'"));
  r = await fetch(ADM + "/api/admin/config/emergency-ads", { method: "POST", headers: H(owner, { "content-type": "application/json" }), body: '{"enabled":false}' });
  record("security", "state change without the dashboard header is blocked (CSRF)", r.status === 403);
  r = await fetch(ADM + "/api/admin/config/emergency-ads", { method: "POST", headers: { ...M(owner), origin: "https://evil.example" }, body: '{"enabled":false}' });
  record("security", "state change from another origin is blocked", r.status === 403);

  // ---- RBAC ----
  r = await admin("/admins", owner, { method: "POST", body: JSON.stringify({ email: "viewer@example.com", role: "VIEWER" }) });
  await admin("/admins", owner, { method: "POST", body: JSON.stringify({ email: "mkt@example.com", role: "MARKETING_MANAGER" }) });
  await admin("/admins", owner, { method: "POST", body: JSON.stringify({ email: "ops@example.com", role: "ADMINISTRATOR" }) });
  record("admin", "owner can add administrators", r.status === 200);
  const viewer = await sign("viewer@example.com"), mkt = await sign("mkt@example.com"), ops = await sign("ops@example.com");
  r = await admin("/overview?range=7d", viewer);
  record("rbac", "viewer can read the overview", r.status === 200);
  r = await admin("/config/emergency-ads", viewer, { method: "POST", body: '{"enabled":false}' });
  record("rbac", "viewer cannot publish", r.status === 403);
  r = await admin("/credentials/meta.capi_access_token", mkt, { method: "PUT", body: '{"value":"EAAtesttoken1234567"}' });
  record("rbac", "marketing manager cannot store credentials", r.status === 403);
  r = await admin("/admins", ops);
  record("rbac", "administrator cannot manage admins", r.status === 403);
  r = await admin("/audit?range=7d", viewer);
  record("rbac", "viewer cannot read audit logs", r.status === 403);

  // ---- Config draft / publish / rollback ----
  const cfg0 = await (await admin("/config")).json();
  const bad = { ...cfg0.published, ads: { ...cfg0.published.ads, native_every_rows: 2 } };
  r = await admin("/config/draft", ops, { method: "PUT", body: JSON.stringify({ config: bad }) });
  record("config", "draft outside the app's ranges is rejected", r.status === 400);
  const draft = { ...cfg0.published, ads: { ...cfg0.published.ads, native_every_rows: 6 }, analytics_events: ["fb_mobile_activate_app", "share_tap"] };
  r = await admin("/config/draft", ops, { method: "PUT", body: JSON.stringify({ config: draft }) });
  record("config", "administrator saves a valid draft", r.status === 200);
  text = await (await fetch(PUB + "/api/v1/android/config")).text();
  record("config", "draft is not visible to the app before publishing", text === INITIAL);
  r = await admin("/config/publish", ops, { method: "POST", body: JSON.stringify({ expected_revision: 99 }) });
  record("config", "publishing over a stale revision returns 409", r.status === 409);
  r = await admin("/config/publish", ops, { method: "POST", body: JSON.stringify({ expected_revision: cfg0.published_revision, note: "e2e" }) });
  const pubRev = (await r.json()).revision;
  record("config", "publish creates revision 2", r.status === 200 && pubRev === 2, String(pubRev));
  await sleep(31000); // isolate cache TTL
  text = await (await fetch(PUB + "/api/v1/android/config")).text();
  record("config", "app sees the published change within the 30 s cache window", JSON.parse(text).ads.native_every_rows === 6 && JSON.parse(text).analytics_events.length === 2);

  // ---- Events ----
  const okEv = ev();
  r = await post(okEv);
  record("android", "valid consented event returns 202", r.status === 202, String(r.status));
  r = await post(okEv);
  record("android", "same event_id again returns 204 (duplicate)", r.status === 204, String(r.status));
  r = await post({ ...ev(), extra: 1 });
  record("android", "unexpected field returns 400", r.status === 400);
  const { consent, ...noConsent } = ev();
  r = await post(noConsent);
  record("android", "missing field returns 400", r.status === 400);
  r = await post(ev({ consent: false }));
  record("android", "consent false returns 400", r.status === 400);
  r = await post(ev({ event: "made_up_event" }));
  record("android", "unknown event returns 400", r.status === 400);
  r = await post(ev({ event_id: "not-a-uuid" }));
  record("android", "bad event_id returns 400", r.status === 400);
  r = await post(ev({ event_time: Math.floor(Date.now() / 1000) + 3600 }));
  record("android", "event time in the future returns 400", r.status === 400);
  r = await post(ev({ version_code: "17" }));
  record("android", "string version_code returns 400", r.status === 400);
  r = await post(ev({ version_code: 16 }));
  record("android", "version older than the minimum returns 403", r.status === 403);
  r = await post(ev({ event: "trailer_tap" }));
  record("android", "valid but not-enabled event returns 403", r.status === 403);
  r = await post(JSON.stringify(ev()) + " ".repeat(1200));
  record("android", "body over 1 KB returns 413", r.status === 413, String(r.status));
  r = await post("{not json");
  record("android", "invalid JSON returns 400", r.status === 400);
  r = await post(ev(), { "content-type": "text/plain" });
  record("android", "wrong content type returns 415", r.status === 415);
  await post(ev({ event: "fb_mobile_activate_app" }));
  await sleep(500);
  const ov = await (await admin("/overview?range=today")).json();
  record("analytics", "overview counts accepted events once (duplicate ignored)", ov.events_total === 2 && ov.activations === 1, `total=${ov.events_total} activations=${ov.activations}`);
  const live = await (await admin("/live?since=0")).json();
  record("analytics", "live activity lists events without ids or addresses", live.rows.length === 2 && !("event_id" in live.rows[0]) && !JSON.stringify(live).match(/127\.0\.0\.1/));
  r = await admin("/analytics?range=today&format=csv");
  const csvText = await r.text();
  record("analytics", "analytics CSV export", r.status === 200 && csvText.startsWith("day_utc,event,version_code,count"), csvText.split("\r\n").length - 2 + " rows");
  r = await admin("/analytics?range=custom&from=2026-12-10&to=2026-01-01");
  record("analytics", "invalid custom range returns 400", r.status === 400);
  let limited = 0;
  for (let i = 0; i < 130; i++) { const x = await post(ev()); if (x.status === 429) limited++; }
  record("security", "event rate limit returns 429 after 60 per minute per address", limited > 0, `${limited} of 130 limited`);
  r = await fetch(ADM + "/cdn-cgi/handler/scheduled?cron=*%2F15+*+*+*+*");
  record("backend", "scheduled job (queue + cleanup) runs without error", r.status === 200, String(r.status));

  // ---- Emergency + rollback ----
  r = await admin("/config/emergency-ads", ops, { method: "POST", body: '{"enabled":false}' });
  record("config", "emergency ads-off publishes immediately", r.status === 200);
  r = await admin("/config/rollback", ops, { method: "POST", body: JSON.stringify({ revision: 1 }) });
  const rb = await (await admin("/config")).json();
  record("config", "rollback to revision 1 republishes the initial config", r.status === 200 && JSON.stringify(rb.published) === INITIAL, `live revision ${rb.published_revision}`);

  // ---- Credentials ----
  r = await admin("/credentials/meta.capi_access_token", owner, { method: "PUT", body: JSON.stringify({ value: "EAAtestsecret_ABCDEFGHIJK_9876" }) });
  record("credentials", "owner stores a token", r.status === 200);
  const creds = await (await admin("/credentials")).text();
  record("credentials", "credential list never contains the token", !creds.includes("EAAtestsecret") && creds.includes("••••••••9876"));
  const all = await Promise.all(["/meta", "/overview?range=7d", "/config", "/health", "/audit?range=7d"].map(async (p) => (await admin(p)).text()));
  record("credentials", "no API response contains the token", all.every((t) => !t.includes("EAAtestsecret")));
  const dbDump = execSync("npx wrangler d1 execute reelhome-admin-db -c wrangler.admin.jsonc --local --persist-to .wrangler/state --json --command \"SELECT ciphertext, iv, masked FROM encrypted_credentials\"", { cwd: ROOT }).toString();
  record("credentials", "D1 holds only ciphertext (no plaintext token)", !dbDump.includes("EAAtestsecret") && dbDump.includes("ciphertext"));
  const auditDump = execSync("npx wrangler d1 execute reelhome-admin-db -c wrangler.admin.jsonc --local --persist-to .wrangler/state --json --command \"SELECT * FROM audit_logs\"", { cwd: ROOT }).toString();
  record("credentials", "audit log records the change without the value", auditDump.includes("credential.replaced") && !auditDump.includes("EAAtestsecret"));
  r = await admin("/credentials/meta.test_event_code", owner, { method: "PUT", body: '{"value":"not a code"}' });
  record("credentials", "malformed test event code is rejected", r.status === 400);

  // ---- Meta (mocked Graph API) ----
  await admin("/meta", mkt, { method: "PUT", body: JSON.stringify({ dataset_id: "123456789", ad_account_id: "act_987654321", switches: { integration: true, conversions_api: true, campaign_reporting: true } }) });
  r = await admin("/meta/test-event", mkt, { method: "POST", body: '{"event_name":"ViewContent"}' });
  record("meta", "test event refused without a test event code", r.status === 400);
  await admin("/credentials/meta.test_event_code", owner, { method: "PUT", body: '{"value":"TEST12345"}' });
  r = await admin("/meta/test-event", mkt, { method: "POST", body: '{"event_name":"Purchase"}' });
  record("meta", "fake conversion names (Purchase) are refused", r.status === 400);
  r = await admin("/meta/test-event", mkt, { method: "POST", body: '{"event_name":"ViewContent"}' });
  const te = await r.json();
  const sent = mockLog.filter((x) => x.url.includes("/events")).pop();
  record("meta", "test event delivered through the Conversions API (mock)", te.outcome === "delivered", te.detail);
  record("meta", "token sent in the Authorization header, not the URL", sent && sent.auth === "Bearer EAAtestsecret_ABCDEFGHIJK_9876" && !sent.url.includes("EAA"));
  const sb = JSON.parse(sent.body);
  record("meta", "payload has test_event_code, event_id, event_time, action_source", sb.test_event_code === "TEST12345" && sb.data[0].event_id && Number.isInteger(sb.data[0].event_time) && sb.data[0].action_source === "website");
  await admin("/credentials/meta.capi_access_token", owner, { method: "PUT", body: JSON.stringify({ value: "EXPIRED_TOKEN_000000" }) });
  r = await admin("/meta/test-event", mkt, { method: "POST", body: '{"event_name":"Search"}' });
  const exp = await r.json();
  record("meta", "expired token is detected and reported without the token", exp.outcome === "failed" && /expired/i.test(exp.detail) && !JSON.stringify(exp).includes("EXPIRED_TOKEN"), exp.detail);
  await admin("/credentials/meta.marketing_access_token", owner, { method: "PUT", body: JSON.stringify({ value: "EAAmarketing_readonly_5555" }) });
  r = await admin("/meta/campaigns?range=30d");
  const camp = await r.json();
  record("meta", "campaign insights read and normalised (mock)", camp.status === "ok" && camp.rows[0].spend === 123.45 && camp.rows[0].meta_reported_installs === 12);
  const ins = mockLog.filter((x) => x.url.includes("/insights")).pop();
  record("meta", "campaign reporting uses GET only (no writes)", mockLog.every((x) => x.method === "GET" || x.url.includes("/events")) && ins.method === "GET");
  r = await admin("/meta/test-connection", mkt, { method: "POST" });
  const tc = await r.json();
  record("meta", "test connection reports dataset and ad account (mock)", tc.checks.find((c) => c.name === "Ad account")?.status === "ok");
  r = await admin("/meta/disconnect", owner, { method: "POST" });
  const credsAfter = await (await admin("/credentials")).json();
  record("meta", "disconnect removes Meta tokens", r.status === 200 && credsAfter.credentials.filter((c) => c.integration === "meta").every((c) => !c.set));

  // ---- AdMob ----
  r = await admin("/admob/report?range=7d");
  const am = await r.json();
  record("admob", "AdMob report shows not-connected instead of numbers", am.status === "disabled" && am.rows.length === 0, am.message);
  r = await admin("/admob", ops, { method: "PUT", body: '{"oauth_client_id":"bad"}' });
  record("admob", "invalid OAuth client id rejected", r.status === 400);

  // ---- Content ----
  r = await admin("/content/collections", ops, { method: "POST", body: JSON.stringify({ kind: "featured_movies", title: "Weekend picks" }) });
  const colId = (await r.json()).id;
  await admin(`/content/collections/${colId}/items`, ops, { method: "POST", body: JSON.stringify({ tmdb_id: 27205, media_type: "movie", title: "Inception", poster_path: "/abc.jpg" }) });
  let content = await (await fetch(PUB + "/api/v1/android/content")).json();
  record("content", "draft collection is not served to the app", content.collections.length === 0);
  await admin(`/content/collections/${colId}`, ops, { method: "PATCH", body: '{"status":"published"}' });
  content = await (await fetch(PUB + "/api/v1/android/content")).json();
  record("content", "published collection is served with its titles", content.collections[0]?.items[0]?.tmdb_id === 27205);
  r = await admin("/content/banners", ops, { method: "POST", body: JSON.stringify({ title: "x", action_url: "javascript:alert(1)" }) });
  record("content", "banner link must be https:// or reelhome://", r.status === 400);
  r = await admin("/content/collections", viewer, { method: "POST", body: JSON.stringify({ kind: "collection", title: "nope" }) });
  record("rbac", "viewer cannot edit content", r.status === 403);

  // ---- Health ----
  r = await admin("/health/run", owner, { method: "POST" });
  const hc = await r.json();
  const byName = Object.fromEntries(hc.checks.map((c) => [c.check, c]));
  record("admin", "health check: D1 ok", byName["D1 database"].status === "ok");
  record("admin", "health check: service binding reaches the Android config", byName["Android config endpoint"].status === "ok", byName["Android config endpoint"].detail);
  record("admin", "health check: encryption key loaded", byName["Credential encryption"].status === "ok");
  console.log("note: Movie API check →", byName["Movie API (reelhome-api)"].status, byName["Movie API (reelhome-api)"].detail, "(sandbox cannot reach workers.dev)");
} catch (e) {
  record("harness", "unexpected error", false, String(e && e.stack || e));
  console.log(pub.log().slice(-3000)); console.log(adm.log().slice(-3000));
}

mkdirSync(ROOT + "test/.tmp", { recursive: true });
writeFileSync(ROOT + "test/.tmp/e2e-results.json", JSON.stringify(results, null, 2));
const failed = results.filter((x) => !x.pass);
console.log(`\n${results.length - failed.length}/${results.length} passed`);
cleanup();
process.exit(failed.length ? 1 : 0);
