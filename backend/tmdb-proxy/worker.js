// ReelHome TMDB proxy (Cloudflare Worker).
// Some Indian networks block TMDB, so the app talks to this Worker instead:
//   GET /3/...   -> https://api.themoviedb.org/3/...   (key added here, never shipped in the app)
//   GET /t/p/... -> https://image.tmdb.org/t/p/...     (posters and backdrops)
// Secret: TMDB_API_KEY (v3 key or v4 read token), set in the Cloudflare dashboard.
// Only forwards what the app reads; no user data is stored.

const API = "https://api.themoviedb.org";
const IMG = "https://image.tmdb.org";

// Only the catalog endpoints consumed by TmdbApi.kt may use the Worker credential.
const catalog = /^\/3\/(?:trending\/all\/day|movie\/(?:popular|top_rated|upcoming|\d+)|tv\/(?:popular|\d+(?:\/season\/\d+)?)|discover\/(?:movie|tv)|search\/(?:multi|person)|person\/popular|watch\/providers\/movie)$/;

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (request.method !== "GET" && request.method !== "HEAD") {
      return new Response("Method not allowed", { status: 405 });
    }
    const key = env.TMDB_API_KEY?.trim();
    if (url.pathname === "/" || url.pathname === "/health") {
      return json({ ok: true, keyConfigured: Boolean(key) });
    }
    if (/^\/t\/p\/(?:w\d+|h\d+|original)\/[a-zA-Z0-9_-]+\.(?:jpg|jpeg|png|webp)$/i.test(url.pathname)) {
      return cached(request, ctx, IMG + url.pathname, {}, 60 * 60 * 24 * 30);
    }
    if (catalog.test(url.pathname)) {
      if (request.headers.get("X-ReelHome") !== "1") {
        return new Response("Forbidden", { status: 403 });
      }
      if (!key) return json({ status_message: "Server not configured" }, 503);
      const target = new URL(API + url.pathname + url.search);
      if (target.searchParams.has("api_key")) return new Response("Bad request", { status: 400 });
      const headers = { Accept: "application/json" };
      if (key.startsWith("eyJ")) headers.Authorization = "Bearer " + key;
      else target.searchParams.set("api_key", key);
      // Cache key leaves the TMDB key out.
      const cacheUrl = new URL(request.url);
      return cached(request, ctx, target.toString(), headers, 60 * 30, cacheUrl.toString());
    }
    return new Response("Not found", { status: 404 });
  },
};

async function cached(request, ctx, target, headers, ttl, cacheKey = target) {
  const cache = caches.default;
  const cacheAddress = new URL(cacheKey);
  if (cacheAddress.pathname === "/3/watch/providers/movie") cacheAddress.searchParams.set("_rh", "2");
  const keyReq = new Request(cacheAddress, { method: "GET" });
  const hit = await cache.match(keyReq);
  if (hit) return hit;
  const upstream = await fetch(target, { headers, redirect: "manual" });
  if (upstream.status >= 300 && upstream.status < 400) return new Response("Upstream redirect", { status: 502 });
  const url = new URL(request.url);
  const region = url.searchParams.get("watch_region")?.toUpperCase();
  if (upstream.ok && url.pathname === "/3/watch/providers/movie" && /^[A-Z]{2}$/.test(region || "")) {
    const data = await upstream.clone().json();
    if (data.results?.length === 0) {
      // Some regions return an empty list even when the global list has local priorities.
      const all = new URL(target);
      all.searchParams.delete("watch_region");
      const fallback = await fetch(all, { headers, redirect: "manual" });
      if (fallback.ok) {
        const results = (await fallback.json()).results
          .filter(p => Number.isInteger(p.display_priorities?.[region]))
          .map(p => ({ ...p, display_priority: p.display_priorities[region] }))
          .sort((a, b) => a.display_priority - b.display_priority);
        const regional = json({ results });
        regional.headers.set("Cache-Control", "public, max-age=" + ttl);
        ctx.waitUntil(cache.put(keyReq, regional.clone()));
        return regional;
      }
    }
  }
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
