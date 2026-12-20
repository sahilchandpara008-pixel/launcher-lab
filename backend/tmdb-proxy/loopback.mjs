// CI-only adapter for an isolated Android emulator. Bind exclusively to loopback.
import http from "node:http";
import worker from "./worker.js";

const env = { TMDB_API_KEY: process.env.TMDB_API_KEY?.trim() };
const memory = new Map();
globalThis.caches = { default: {
  match: async req => memory.get(req.url)?.clone(),
  put: async (req, res) => {
    if (memory.size >= 120) memory.delete(memory.keys().next().value);
    memory.set(req.url, res);
  }
} };

http.createServer(async (req, res) => {
  try {
    if (req.method !== "GET" || !/^\/(health$|3\/|t\/p\/)/.test(req.url)) {
      res.writeHead(404).end();
      return;
    }
    const request = new Request("http://127.0.0.1:8765" + req.url, {
      headers: { "X-ReelHome": req.headers["x-reelhome"] ?? "" }
    });
    const result = await worker.fetch(request, env, { waitUntil() {} });
    const body = Buffer.from(await result.arrayBuffer());
    res.writeHead(result.status, { "Content-Type": result.headers.get("content-type") || "application/octet-stream" });
    res.end(body);
  } catch {
    res.writeHead(502).end();
  }
}).listen(8765, "127.0.0.1");
