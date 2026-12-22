// Screenshots of the dashboard against local Workers (test-only Access key). Writes test/.tmp/*.png
import { spawn, execSync } from "node:child_process";
import { writeFileSync, rmSync, mkdirSync } from "node:fs";
import { randomUUID, randomBytes } from "node:crypto";
import { generateKeyPair, exportJWK, SignJWT } from "jose";
import puppeteer from "puppeteer-core";
const ROOT = new URL("..", import.meta.url).pathname;
const TEAM = "t.cloudflareaccess.com", AUD = "aud";
const { publicKey, privateKey } = await generateKeyPair("RS256");
const jwk = { ...(await exportJWK(publicKey)), kid: "k", alg: "RS256" };
writeFileSync(ROOT + ".dev.vars", `ENVIRONMENT="local"\nACCESS_TEAM_DOMAIN="${TEAM}"\nACCESS_AUD="${AUD}"\nOWNER_EMAILS="owner@example.com"\nACCESS_TEST_JWKS='${JSON.stringify({ keys: [jwk] })}'\nCREDENTIALS_KEY="${randomBytes(32).toString("base64")}"\n`);
rmSync(ROOT + ".wrangler/state", { recursive: true, force: true });
execSync("npx wrangler d1 migrations apply reelhome-admin-db -c wrangler.admin.jsonc --local --persist-to .wrangler/state", { cwd: ROOT, stdio: "pipe" });
// Seed clearly-labelled local test data so charts render (local database only).
const days = [...Array(14)].map((_, i) => new Date(Date.now() - i * 864e5).toISOString().slice(0, 10));
const ev = ["fb_mobile_activate_app", "home_tab", "fb_mobile_content_view", "fb_mobile_search", "trailer_tap", "share_tap", "fb_mobile_add_to_wishlist"];
const sql = days.flatMap((d, i) => ev.map((e, j) => `INSERT INTO event_daily_metrics VALUES ('${d}','${e}',17,${Math.round((40 - j * 5) * (1 + Math.sin(i)) + 10)});`)).join("") +
  `UPDATE application_configuration SET published_json='${JSON.stringify({ schema: 1, package: "com.reelhome.app", ads: { enabled: true, native: true, interstitial: true, rewarded: true, native_every_rows: 4, interstitial_every_details: 4, interstitial_min_interval_seconds: 240, max_interstitials_per_session: 3, rewarded_ad_free_minutes: 120 }, analytics_events: ev, meta_events: [] })}' WHERE id=1;` +
  ev.map((e) => `INSERT INTO event_ingestion VALUES ('${randomUUID()}','${e}',17,${Math.floor(Date.now() / 1000) - 60},${Math.floor(Date.now() / 1000) - 50},'android');`).join("");
writeFileSync(ROOT + "test/.tmp-seed.sql", sql);
execSync("npx wrangler d1 execute reelhome-admin-db -c wrangler.admin.jsonc --local --persist-to .wrangler/state --file test/.tmp-seed.sql", { cwd: ROOT, stdio: "pipe" });
rmSync(ROOT + "test/.tmp-seed.sql");
const p = spawn("npx", ["wrangler", "dev", "-c", "wrangler.admin.jsonc", "--local", "--persist-to", ".wrangler/state", "--port", "8788", "--ip", "127.0.0.1", "--inspector-port", "9788", "--show-interactive-dev-session=false"], { cwd: ROOT, detached: true, stdio: "ignore", env: { ...process.env, WRANGLER_SEND_METRICS: "false" } });
for (let i = 0; i < 90; i++) { try { await fetch("http://127.0.0.1:8788/"); break; } catch { await new Promise((r) => setTimeout(r, 1000)); } }
const tok = await new SignJWT({ email: "owner@example.com" }).setProtectedHeader({ alg: "RS256", kid: "k" }).setIssuer(`https://${TEAM}`).setAudience(AUD).setExpirationTime("1h").sign(privateKey);
const b = await puppeteer.launch({ executablePath: "/usr/bin/google-chrome", args: ["--no-sandbox", "--no-proxy-server"] });
const page = await b.newPage();
await page.setExtraHTTPHeaders({ "cf-access-jwt-assertion": tok });
await page.setViewport({ width: 1440, height: 900, deviceScaleFactor: 1 });
mkdirSync(ROOT + "test/.tmp", { recursive: true });
const errors = [];
page.on("pageerror", (e) => errors.push(String(e)));
page.on("console", (m) => m.type() === "error" && errors.push(m.text()));
for (const [name, path] of [["dashboard", "/"], ["meta", "/marketing/meta"], ["events", "/marketing/events"], ["config", "/app/config"], ["admob", "/monetisation/overview"], ["health", "/system/health"], ["integrations", "/system/integrations"], ["live", "/live"]]) {
  await page.goto("http://127.0.0.1:8788" + path, { waitUntil: "networkidle0" });
  await new Promise((r) => setTimeout(r, 600));
  await page.screenshot({ path: ROOT + `test/.tmp/${name}.png` });
}
await page.setViewport({ width: 390, height: 844, deviceScaleFactor: 2 });
await page.goto("http://127.0.0.1:8788/", { waitUntil: "networkidle0" });
await page.screenshot({ path: ROOT + "test/.tmp/mobile.png" });
await page.evaluate(() => localStorage.setItem("rh-theme", "light"));
await page.setViewport({ width: 1440, height: 900 });
await page.goto("http://127.0.0.1:8788/app/config", { waitUntil: "networkidle0" });
await page.screenshot({ path: ROOT + "test/.tmp/light.png" });
console.log("console errors:", JSON.stringify(errors.filter((e) => !/reelhome-api|ERR_|Failed to load resource/.test(e))));
await b.close(); try { process.kill(-p.pid, "SIGTERM"); } catch {} rmSync(ROOT + ".dev.vars", { force: true });
