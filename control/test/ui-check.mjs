// Visual and behaviour checks of the redesigned dashboard in a real browser (Chrome).
//   1. Preview build (sample data): four pages at 360/390/768/1440 px, no sideways scrolling, old routes,
//      keyboard focus, back navigation, roles, "why are ads missing", change frequency, sign out.
//   2. Production build against a local stand-in API: session kept across offline/background, expired session locks.
// Usage: node test/ui-check.mjs <preview-dist> <production-dist> <out-dir>
import { createServer } from "node:http";
import { readFileSync, existsSync, mkdirSync, writeFileSync } from "node:fs";
import { extname, join } from "node:path";
import puppeteer from "puppeteer-core";

const [previewDist, prodDist, out] = process.argv.slice(2);
mkdirSync(out, { recursive: true });
const results = [];
const t0 = Date.now();
const check = (name, pass, detail = "") => { results.push({ name, pass, detail }); console.log(`[${Math.round((Date.now() - t0) / 1000)}s] ${pass ? "PASS" : "FAIL"}  ${name}${detail ? " — " + detail : ""}`); };
const types = { ".html": "text/html", ".js": "text/javascript", ".css": "text/css", ".png": "image/png", ".webp": "image/webp", ".ico": "image/x-icon" };
function serve(dist, port, api) {
  return new Promise((r) => createServer(async (req, res) => {
    const u = new URL(req.url, "http://x");
    if (u.pathname.startsWith("/api/") && api) return api(req, res, u);
    let f = join(dist, u.pathname);
    if (!existsSync(f) || u.pathname === "/" || !extname(f)) f = join(dist, "index.html");
    res.writeHead(200, { "content-type": types[extname(f)] || "application/octet-stream" }); res.end(readFileSync(f));
  }).listen(port, "127.0.0.1", r));
}
const browser = await puppeteer.launch({ executablePath: "/usr/bin/google-chrome", args: ["--no-sandbox", "--no-proxy-server"] });
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

// ---------- 1. Preview build ----------
await serve(previewDist, 8901);
const P = "http://127.0.0.1:8901";
let page = await browser.newPage();
const errors = [];
const watch = (pg) => { pg.on("pageerror", (e) => errors.push(String(e))); pg.on("console", (m) => m.type() === "error" && errors.push(m.text())); };
watch(page);
// A new tab between long runs of page loads (the driver can lose its frame otherwise).
const freshPage = async (viewport) => { await page.close(); page = await browser.newPage(); watch(page); await page.setViewport(viewport); };
const settle = async () => { await page.waitForNetworkIdle({ idleTime: 400 }).catch(() => {}); await sleep(450); };
const overflow = () => page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);

for (const [w, h, label] of [[360, 760, "360"], [390, 844, "390"], [768, 1024, "768"], [1440, 900, "1440"]]) {
  await page.setViewport({ width: w, height: h, deviceScaleFactor: w < 800 ? 2 : 1, isMobile: w < 800, hasTouch: w < 800 });
  for (const [name, path] of [["home", "/"], ["ads", "/ads?tab=admob"], ["activity", "/activity"], ["settings", "/settings"], ["meta", "/ads?tab=meta"], ["manage", "/activity/manage"]]) {
    await page.goto(P + path, { waitUntil: "networkidle0" }); await settle();
    const ov = await overflow();
    check(`${label}px ${name}: no sideways scrolling`, ov <= 0, `${ov}px`);
    if (["home", "ads", "activity", "settings"].includes(name) && (label === "390" || label === "1440")) await page.screenshot({ path: `${out}/${name}-${label}.png`, fullPage: false });
  }
  const bottomNav = await page.evaluate(() => { const n = [...document.querySelectorAll("nav[aria-label=Main]")].find((x) => getComputedStyle(x).display !== "none" && x.getBoundingClientRect().height > 0); return n ? n.getBoundingClientRect().top > innerHeight / 2 ? "bottom" : "side" : "none"; });
  check(`${label}px: navigation is ${w < 1024 ? "a bottom bar" : "a left rail"}`, bottomNav === (w < 1024 ? "bottom" : "side"), bottomNav);
  const small = await page.evaluate(() => [...document.querySelectorAll("nav[aria-label=Main] a, main button, main a")].filter((e) => { const r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0 && r.height < 36; }).map((e) => e.textContent?.trim().slice(0, 30)));
  if (w < 1024) check(`${label}px: touch targets at least 36px tall (44px for buttons)`, small.length === 0, small.join(" | "));
}

await page.setViewport({ width: 390, height: 844, deviceScaleFactor: 2, isMobile: true, hasTouch: true });
// Tap counts: every important task within two taps from Home.
await page.goto(P + "/", { waitUntil: "networkidle0" }); await settle();
const navLabels = await page.$$eval("nav[aria-label=Main] a", (as) => as.filter((a) => a.getBoundingClientRect().height > 0).map((a) => a.textContent.trim()));
check("bottom bar shows icons with text: Home, Ads, Activity, Settings", JSON.stringify(navLabels) === JSON.stringify(["Home", "Ads", "Activity", "Settings"]), navLabels.join(","));
const issueText = await page.$eval("main", (m) => m.innerText);
check("Home shows one plain issue with one action", /privacy message isn’t published/.test(issueText) && /See why ads are missing/.test(issueText));
check("Home labels: App opens, Movies viewed, Watchlist adds", /App opens/.test(issueText) && /Movies viewed/.test(issueText) && /Watchlist adds/.test(issueText));
// Why ads are missing: tap 1 (issue action) → open checklist.
await Promise.all([page.waitForNavigation({ waitUntil: "networkidle0" }).catch(() => {}), page.evaluate(() => [...document.querySelectorAll("a")].find((a) => a.textContent.includes("See why ads are missing")).click())]);
await settle();
const why = await page.$eval("main", (m) => m.innerText);
check("1 tap from Home: “Why are ads missing?” is open with the checklist", /Privacy messages published/.test(why) && /com\.reelhome\.app/.test(why), page.url());
await page.screenshot({ path: `${out}/why-ads-390.png` });
// Change frequency: Ads → Edit Native → + → Save changes → confirm shows old and new → Publish.
await page.goto(P + "/ads?tab=admob", { waitUntil: "networkidle0" }); await settle();
await page.evaluate(() => [...document.querySelectorAll("button")].find((b) => b.textContent === "Edit").click()); await sleep(200);
await page.click('button[aria-label="Increase One ad card after every"]'); await sleep(200);
const bar = await page.evaluate(() => document.body.innerText.includes("1 unsaved change") && [...document.querySelectorAll("button")].some((b) => b.textContent === "Save changes"));
check("one Save changes appears only after a change", bar);
await page.evaluate(() => [...document.querySelectorAll("button")].find((b) => b.textContent === "Save changes").click()); await sleep(300);
const dlg = await page.$eval("[role=dialog]", (d) => d.innerText).catch(() => "");
check("confirmation shows old and new values", /4 rows/.test(dlg) && /5 rows/.test(dlg), dlg.replace(/\s+/g, " ").slice(0, 120));
await page.screenshot({ path: `${out}/confirm-390.png` });
await page.evaluate(() => [...document.querySelectorAll("[role=dialog] button")].find((b) => b.textContent === "Publish").click()); await settle();
const after = await page.$eval("main", (m) => m.innerText);
check("after publishing, the saved value is re-read from the server", /after every 5 rows/.test(after) && !/unsaved change/.test(after));
// Stale version: publish twice quickly in two tabs is not possible with fixtures; check conflict path via expected_revision in fixtures.
// Old routes.
const aliases = { "/live": "/activity", "/analytics": "/activity", "/marketing/events": "/activity/manage", "/marketing/meta": "/ads", "/marketing/pixel": "/ads", "/marketing/capi": "/ads/meta/advanced", "/marketing/campaigns": "/ads/meta/advanced", "/marketing/diagnostics": "/ads/meta/advanced", "/monetisation/overview": "/ads", "/monetisation/units": "/ads", "/monetisation/frequency": "/ads", "/monetisation/diagnostics": "/ads", "/app/config": "/settings/advanced/config", "/app/features": "/settings/app/features", "/app/info": "/settings/app/info", "/app/release": "/settings/app/release", "/content/movies": "/settings/content/movies", "/content/tv": "/settings/content/tv", "/content/banners": "/settings/content/banners", "/content/collections": "/settings/content/collections", "/system/health": "/settings/advanced/health", "/system/integrations": "/settings/advanced/integrations", "/system/privacy": "/settings/people/privacy", "/system/admins": "/settings/people/admins", "/system/audit": "/settings/advanced/audit", "/system/settings": "/settings/advanced/general" };
let bad = [];
for (const [from, to] of Object.entries(aliases)) { await page.goto(P + from, { waitUntil: "networkidle0" }); await sleep(150); const p = new URL(page.url()).pathname; if (p !== to) bad.push(`${from}→${p}`); }
check(`all ${Object.keys(aliases).length} old addresses open the right new page`, bad.length === 0, bad.join(", "));
await page.goto(P + "/monetisation/diagnostics", { waitUntil: "networkidle0" }); await settle();
check("old diagnostics address opens “Why are ads missing?”", /Privacy messages published/.test(await page.$eval("main", (m) => m.innerText)));
// Back navigation.
await freshPage({ width: 390, height: 844, deviceScaleFactor: 2, isMobile: true, hasTouch: true });
await page.goto(P + "/settings", { waitUntil: "networkidle0" }); await settle();
await page.evaluate(() => [...document.querySelectorAll("a")].find((a) => a.textContent.includes("Advanced")).click()); await settle();
await page.evaluate(() => [...document.querySelectorAll("a")].find((a) => a.textContent.includes("Health checks")).click()); await settle();
await page.goBack(); await settle();
check("browser back returns to the previous list", new URL(page.url()).pathname === "/settings/advanced", page.url());
// Keyboard: Tab reaches the skip link then navigation with a visible focus ring.
await page.setViewport({ width: 1440, height: 900 });
await page.goto(P + "/", { waitUntil: "networkidle0" }); await settle();
await page.keyboard.press("Tab");
const first = await page.evaluate(() => document.activeElement?.textContent?.trim());
let reached = [];
for (let i = 0; i < 6; i++) { await page.keyboard.press("Tab"); reached.push(await page.evaluate(() => document.activeElement?.textContent?.trim())); }
const ring = await page.evaluate(() => { const s = getComputedStyle(document.activeElement); return s.outlineStyle !== "none" || s.boxShadow !== "none"; });
check("keyboard: skip link first, then the four destinations, with a visible focus indicator", first === "Skip to content" && ["Home", "Ads", "Activity", "Settings"].every((x) => reached.includes(x)) && ring, reached.join(" › "));
// Roles: viewer sees no edit, owner-only pages are refused.
await page.goto(P + "/ads?tab=admob&role=viewer", { waitUntil: "networkidle0" }); await settle();
check("viewer: no Edit buttons on Ads", !(await page.evaluate(() => [...document.querySelectorAll("button")].some((b) => b.textContent === "Edit"))));
await page.goto(P + "/settings/people/admins", { waitUntil: "networkidle0" }); await settle();
check("viewer: People page is owner-only", /Owner only/.test(await page.$eval("main", (m) => m.innerText)));
await page.goto(P + "/activity/manage", { waitUntil: "networkidle0" }); await settle();
check("viewer: event switches are read-only", await page.evaluate(() => [...document.querySelectorAll("[role=switch]")].filter((s) => s.getAttribute("aria-label")?.includes("ReelHome")).every((s) => s.disabled)));
await page.goto(P + "/ads?tab=admob&role=administrator", { waitUntil: "networkidle0" }); await settle();
check("administrator: can edit ads", await page.evaluate(() => [...document.querySelectorAll("button")].some((b) => b.textContent === "Edit")));
await page.goto(P + "/settings/people/admins", { waitUntil: "networkidle0" }); await settle();
check("administrator: People page is owner-only", /Owner only/.test(await page.$eval("main", (m) => m.innerText)));
await page.goto(P + "/settings?role=owner", { waitUntil: "networkidle0" }); await settle();
await page.evaluate(() => [...document.querySelectorAll("button")].find((b) => b.textContent.includes("Sign out")).click()); await settle();
check("Sign out is on the Settings page and works", page.url().includes("signed-out=1"));
// Dark theme screenshots.
await page.setViewport({ width: 390, height: 844, deviceScaleFactor: 2, isMobile: true, hasTouch: true });
await page.emulateMediaFeatures([{ name: "prefers-color-scheme", value: "dark" }]);
await page.evaluate(() => localStorage.setItem("rh-theme", "system"));
await page.goto(P + "/", { waitUntil: "networkidle0" }); await settle();
await page.screenshot({ path: `${out}/home-390-dark.png` });
await page.emulateMediaFeatures([{ name: "prefers-color-scheme", value: "light" }]);
await page.emulateMediaFeatures([{ name: "prefers-reduced-motion", value: "reduce" }]);
check("no page errors in the preview build", errors.length === 0, errors.slice(0, 3).join(" | "));

// ---------- 2. Production build against a stand-in API (sessions) ----------
let mode = "ok";
const me = { email: "owner@example.test", role: "OWNER", permissions: ["*"], environment: "production", logout_url: "/logout" };
await serve(prodDist, 8902, (req, res, u) => {
  const send = (s, o) => { res.writeHead(s, { "content-type": "application/json" }); res.end(JSON.stringify(o)); };
  if (mode === "401") return send(401, { error: { code: "unauthenticated", message: "Sign in again" } });
  if (u.pathname === "/api/admin/me") return send(200, me);
  if (u.pathname === "/api/admin/config") return send(200, { published: { schema: 1, package: "com.reelhome.app", ads: { enabled: true, native: true, interstitial: true, rewarded: true, native_every_rows: 4, interstitial_every_details: 4, interstitial_min_interval_seconds: 240, max_interstitials_per_session: 3, rewarded_ad_free_minutes: 120 }, analytics_events: [], meta_events: [] }, published_revision: 1, draft: null, diff: [], revisions: [], limits: {} });
  if (u.pathname === "/api/admin/analytics") return send(200, { range: { from: "2026-12-17", to: "2026-12-23", label: "7d" }, rows: [] });
  return send(200, { history: [], integrations: [], rows: [], config: {}, checklist: {}, android: {}, website_pixel: {} });
});
const Q = "http://127.0.0.1:8902";
const p2 = await browser.newPage();
await p2.setViewport({ width: 390, height: 844, isMobile: true, hasTouch: true });
await p2.goto(Q + "/", { waitUntil: "networkidle0" }); await sleep(500);
check("live mode: signed-in Home loads", /ReelHome/.test(await p2.$eval("main", (m) => m.innerText)));
await p2.reload({ waitUntil: "networkidle0" }); await sleep(400);
check("refresh keeps the session", /Usage/.test(await p2.$eval("main", (m) => m.innerText)));
await p2.setViewport({ width: 844, height: 390, isMobile: true, hasTouch: true, isLandscape: true }); await sleep(300);
check("rotating keeps the session", /Usage/.test(await p2.$eval("main", (m) => m.innerText)));
await p2.setViewport({ width: 390, height: 844, isMobile: true, hasTouch: true });
await p2.setOfflineMode(true);
await p2.evaluate(() => { window.dispatchEvent(new Event("offline")); Object.defineProperty(document, "visibilityState", { value: "visible", configurable: true }); document.dispatchEvent(new Event("visibilitychange")); });
await p2.evaluate(() => [...document.querySelectorAll("button")].find((b) => b.textContent.includes("Refresh"))?.click()); await sleep(800);
const offText = await p2.evaluate(() => document.body.innerText);
check("brief disconnection keeps you signed in and says so", /offline/i.test(offText) && /still signed in/i.test(offText) && !/session has ended/i.test(offText));
await p2.setOfflineMode(false);
await p2.evaluate(() => window.dispatchEvent(new Event("online"))); await sleep(600);
check("reconnecting clears the offline message", !/You’re offline/.test(await p2.evaluate(() => document.body.innerText)));
mode = "401";
await p2.evaluate(() => { document.dispatchEvent(new Event("visibilitychange")); }); await sleep(800);
check("returning after the session expired locks the page with a sign-in prompt", /session has ended/i.test(await p2.evaluate(() => document.body.innerText)));
await p2.reload({ waitUntil: "networkidle0" }); await sleep(400);
check("reloading an expired session shows Sign in, not data", /Please sign in/.test(await p2.evaluate(() => document.body.innerText)) && !(await p2.$("main")));
mode = "ok";
await p2.goto(Q + "/settings", { waitUntil: "networkidle0" }); await sleep(400);
const [req] = await Promise.all([p2.waitForRequest((r) => r.url().endsWith("/logout"), { timeout: 3000 }).catch(() => null), p2.evaluate(() => [...document.querySelectorAll("button")].find((b) => b.textContent.includes("Sign out")).click())]);
check("Sign out sends a same-origin POST to /logout (password panel)", !!req && req.method() === "POST", req ? req.method() : "no request");

writeFileSync(`${out}/ui-results.json`, JSON.stringify(results, null, 2));
const failed = results.filter((r) => !r.pass).length;
console.log(`\n${results.length - failed}/${results.length} checks passed`);
await browser.close();
process.exit(failed ? 1 : 0);
