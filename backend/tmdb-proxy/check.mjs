// Node 22+. No tokens, request URLs, raw upstream errors or headers are logged.
import assert from "node:assert/strict";
import worker from "./worker.js";

const offline = process.argv.includes("--local");
const base = "https://reelhome-api.help-raxmon.workers.dev";
const env = offline ? { TMDB_API_KEY: process.env.TMDB_API_KEY?.trim() } : {};
if (offline) {
  // Exercise the actual fetch handler with real TMDB requests and no persistent cache.
  globalThis.caches = { default: { match: async () => undefined, put: async () => {} } };
}

async function request(path, authorized = true) {
  const req = new Request(base + path, {
    headers: authorized ? { "X-ReelHome": "1" } : {},
    signal: AbortSignal.timeout(20000)
  });
  for (let attempt = 0; ; attempt++) {
    const response = offline ? await worker.fetch(req, env, { waitUntil() {} }) : await fetch(req);
    if (response.status !== 429 || attempt >= 2) return response;
    const seconds = Number(response.headers.get("Retry-After") ?? (attempt + 1));
    if (!Number.isInteger(seconds) || seconds < 0 || seconds > 5) return response;
    await response.body?.cancel();
    await new Promise(resolve => setTimeout(resolve, seconds * 1000 + 250));
  }
}

async function data(path) {
  const res = await request(path);
  if (!res.ok) throw new Error("HTTP " + res.status);
  return res.json();
}

let step = "Worker configuration";
try {
  const health = await data("/health");
  assert(health.ok && health.keyConfigured);
  step = "missing app header";
  assert.equal((await request("/3/movie/157336", false)).status, 403);
  step = "movie details";
  const film = await data("/3/movie/157336?language=en-US&append_to_response=credits,videos,similar,recommendations,watch/providers");
  assert(film.title === "Interstellar" && film.release_date.startsWith("2014"));
  assert(film.credits.cast.length && film.videos.results.length && film.recommendations.results.length);
  console.log("Interstellar (2014), credits, videos and recommendations passed");
  step = "movie search";
  const matches = await data("/3/search/multi?query=Interstellar&page=1");
  assert(matches.results.some(item => item.media_type === "movie" && item.id === film.id));
  for (const route of ["trending/all/day", "movie/popular?region=IN", "movie/top_rated?region=IN",
    "movie/upcoming?region=IN", "tv/popular", "discover/movie", "discover/tv", "person/popular",
    "search/person?query=Christopher%20Nolan", "watch/providers/movie?watch_region=IN"]) {
    step = route.split("?")[0];
    const result = await data("/3/" + route);
    assert(result.results.length > 0);
    console.log(step, result.results.length, "results");
  }
  step = "series details and episodes";
  assert((await data("/3/tv/1396")).name === "Breaking Bad");
  assert((await data("/3/tv/1396/season/1")).episodes.length > 0);
  for (const path of [film.poster_path, film.backdrop_path]) {
    step = "artwork";
    assert(path);
    const image = await request("/t/p/w500" + path);
    assert(image.ok && image.headers.get("content-type")?.startsWith("image/"));
    const bytes = new Uint8Array(await image.arrayBuffer());
    assert(bytes.length > 5000 && bytes[0] === 255 && bytes[1] === 216);
    console.log("JPEG artwork verified", bytes.length, "bytes");
  }
  console.log(offline ? "Local Worker passed with live TMDB" : "Production Worker passed");
} catch (error) {
  const code = /^HTTP \d{3}$/.test(error.message) ? error.message : "check failed";
  console.error(step, code);
  process.exitCode = 1;
}
