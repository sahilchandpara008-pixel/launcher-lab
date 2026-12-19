// ReelHome TMDB proxy (Cloudflare Worker).
// Some Indian networks block TMDB, so the app talks to this Worker instead:
//   GET /3/...   -> https://api.themoviedb.org/3/...   (key added here, never shipped in the app)
//   GET /t/p/... -> https://image.tmdb.org/t/p/...     (posters and backdrops)
// Secret: TMDB_API_KEY (v3 key or v4 read token), set in the Cloudflare dashboard.
// Only forwards what the app reads; no user data is stored.

const API = "https://api.themoviedb.org";
const IMG = "https://image.tmdb.org";

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (request.method !== "GET" && request.method !== "HEAD") {
      return new Response("Method not allowed", { status: 405 });
    }
    if (url.pathname === "/" || url.pathname === "/health") {
      return json({ ok: true, keyConfigured: Boolean(env.TMDB_API_KEY) });
    }
    if (url.pathname.startsWith("/t/p/")) {
      return cached(request, ctx, IMG + url.pathname, {}, 60 * 60 * 24 * 30);
    }
    if (url.pathname.startsWith("/3/")) {
      if (request.headers.get("X-ReelHome") !== "1") {
        return new Response("Forbidden", { status: 403 });
      }
      const key = env.TMDB_API_KEY;
      if (!key) return json({ status_message: "Server not configured" }, 503);
      const target = new URL(API + url.pathname + url.search);
      target.searchParams.delete("api_key");
      const headers = { Accept: "application/json" };
      if (key.startsWith("eyJ")) headers.Authorization = "Bearer " + key;
      else target.searchParams.set("api_key", key);
      // Cache key leaves the TMDB key out.
      const cacheUrl = new URL(url.pathname + url.search, "https://cache.reelhome");
      return cached(request, ctx, target.toString(), headers, 60 * 30, cacheUrl.toString());
    }
    return new Response("Not found", { status: 404 });
  },
};

async function cached(request, ctx, target, headers, ttl, cacheKey = target) {
  const cache = caches.default;
  const keyReq = new Request(cacheKey, { method: "GET" });
  const hit = await cache.match(keyReq);
  if (hit) return hit;
  const upstream = await fetch(target, { headers, cf: { cacheTtl: ttl, cacheEverything: true } });
  const res = new Response(upstream.body, upstream);
  res.headers.delete("set-cookie");
  if (upstream.ok) {
    res.headers.set("Cache-Control", `public, max-age=${ttl}`);
    ctx.waitUntil(cache.put(keyReq, res.clone()));
  }
  return res;
}

function json(body, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}
