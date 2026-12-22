// Default entry point requires Access. The separate service binding validates a panel session.
import { WorkerEntrypoint } from "cloudflare:workers";
import { panelLogin, panelSession } from "./panel";
import type { Admin } from "./env";

import type { AdminEnv } from "./env";
import { authenticate, AuthError } from "./auth";
import { route, HttpError, runHealth } from "./routes";
import { errorJson, now } from "../shared/http";
import { processQueue } from "./meta";
import { getSetting } from "./store";

const SECURITY_HEADERS: Record<string, string> = {
  "content-security-policy": "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: https://reelhome-api.help-raxmon.workers.dev https://image.tmdb.org; connect-src 'self'; font-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'; object-src 'none'",
  "x-frame-options": "DENY",
  "x-content-type-options": "nosniff",
  "referrer-policy": "no-referrer",
  "permissions-policy": "camera=(), microphone=(), geolocation=(), payment=()",
  "strict-transport-security": "max-age=31536000",
  "cross-origin-opener-policy": "same-origin",
};

function withHeaders(res: Response, extra: Record<string, string> = {}) {
  const out = new Response(res.body, res);
  for (const [k, v] of Object.entries({ ...SECURITY_HEADERS, ...extra })) out.headers.set(k, v);
  return out;
}

function deniedPage(status: number, message: string) {
  const html = `<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>ReelHome admin</title><link rel="icon" href="/favicon.ico"><style>body{font-family:system-ui,sans-serif;background:#0b0b10;color:#eee;display:grid;place-items:center;min-height:100vh;margin:0}main{max-width:420px;padding:32px;border:1px solid #2a2a35;border-radius:16px;background:#14141c}h1{font-size:18px;margin:0 0 8px}p{color:#aaa;line-height:1.5}a{color:#ff7a59}</style></head><body><main><img src="/logo-144.webp" alt="" width="48" height="48" style="border-radius:12px;margin-bottom:12px"><h1>ReelHome admin</h1><p>${message}</p><p><a href="/cdn-cgi/access/logout">Sign out</a></p></main></body></html>`;
  return withHeaders(new Response(html, { status, headers: { "content-type": "text/html; charset=utf-8", "cache-control": "no-store" } }));
}

export class PasswordPanel extends WorkerEntrypoint<AdminEnv> {
  async fetch(request: Request) {
    const url = new URL(request.url);
    if (this.env.ENVIRONMENT !== "production" || url.origin !== "https://reelhome-panel.help-raxmon.workers.dev" || !this.env.PANEL_VERIFIERS) {
      return new Response("Unavailable", {status: 503});
    }
    try {
      const reply = await panelLogin(request, this.env);
      // Browser POSTs need their same-origin Origin header for CSRF checks.
      if (reply) return withHeaders(reply, {"cache-control":"no-store","referrer-policy":"same-origin"});
      const admin = await panelSession(request, this.env);
      return serve(request, this.env, this.ctx, admin);
    } catch (e) {
      const status = e instanceof AuthError ? e.status : 503;
      if (status === 401 && !url.pathname.startsWith("/api/") && request.method === "GET") {
        return withHeaders(new Response(null, {status:303,headers:{location:"/login"}}), {"cache-control":"no-store"});
      }
      return withHeaders(errorJson(status, "unauthenticated", "Sign in again or contact the dashboard owner."), {"cache-control":"no-store"});
    }
  }
}

async function serve(request: Request, env: AdminEnv, ctx: ExecutionContext, session?: Admin) {
    const url = new URL(request.url);
    const isApi = url.pathname.startsWith("/api/");
    let admin;
    try {
      admin = session ?? await authenticate(request, env);
    } catch (e) {
      const err = e instanceof AuthError ? e : new AuthError(500, "auth_error", "Sign-in check failed.");
      return isApi ? withHeaders(errorJson(err.status, err.code, err.message)) : deniedPage(err.status, err.message);
    }

    if (!isApi) {
      const res = await env.ASSETS.fetch(request);
      const cache = /\/assets\//.test(url.pathname) ? "private, max-age=31536000, immutable" : "no-store";
      return withHeaders(res, { "cache-control": cache });
    }

    if (!url.pathname.startsWith("/api/admin/")) return withHeaders(errorJson(404, "not_found", "Unknown API route."));
    if (env.ADMIN_RL) {
      const { success } = await env.ADMIN_RL.limit({ key: admin.email });
      if (!success) return withHeaders(errorJson(429, "rate_limited", "Too many requests. Wait a minute."));
    }
    const m = request.method;
    const isCallback = m === "GET" && url.pathname === "/api/admin/admob/oauth/callback";
    if (m !== "GET" && m !== "HEAD") {
      // CSRF: state-changing calls must come from the dashboard itself.
      const origin = request.headers.get("origin");
      if (request.headers.get("x-reelhome-admin") !== "1" || (origin && origin !== url.origin)) return withHeaders(errorJson(403, "csrf", "Request blocked."));
      if (!/^application\/json\b/i.test(request.headers.get("content-type") || "")) return withHeaders(errorJson(415, "unsupported_media_type", "Send application/json."));
    }
    try {
      const res = await route({ request, env, admin, url, exec: ctx }, url.pathname.slice("/api/admin".length) || "/");
      return isCallback ? res : withHeaders(res);
    } catch (e) {
      if (e instanceof HttpError) return withHeaders(errorJson(e.status, e.code, e.message, e.extra));
      console.error("admin api error", url.pathname, (e as Error).name);
      return withHeaders(errorJson(500, "server_error", "Something went wrong. The action was not completed."));
    }
}

export default {
  fetch: (request:Request, env:AdminEnv, ctx:ExecutionContext) => serve(request,env,ctx),
  async scheduled(event: ScheduledController, env: AdminEnv, ctx: ExecutionContext) {
    ctx.waitUntil((async () => {
      await processQueue(env, 20).catch(() => 0);
      const d = new Date(event.scheduledTime);
      if (d.getUTCMinutes() < 15) {
        // Hourly cleanup.
        const g = (await getSetting<Record<string, number>>(env, "general")) || {};
        const t = now();
        await env.DB.batch([
          env.DB.prepare("DELETE FROM event_ingestion WHERE received_at < ?").bind(t - (g.event_retention_hours ?? 48) * 3600),
          env.DB.prepare("DELETE FROM event_delivery_logs WHERE at < ?").bind(t - (g.delivery_log_retention_days ?? 30) * 86400),
          env.DB.prepare("DELETE FROM event_delivery_queue WHERE status IN ('delivered','cancelled','failed') AND created_at < ?").bind(t - (g.delivery_log_retention_days ?? 30) * 86400),
          env.DB.prepare("DELETE FROM system_health_logs WHERE at < ?").bind(t - (g.health_log_retention_days ?? 30) * 86400),
          env.DB.prepare("DELETE FROM audit_logs WHERE at < ?").bind(t - (g.audit_retention_days ?? 365) * 86400),
          env.DB.prepare("DELETE FROM oauth_states WHERE created_at < ?").bind(t - 900),
          env.DB.prepare("DELETE FROM campaign_reports WHERE fetched_at < ?").bind(t - 7 * 86400),
          env.DB.prepare("DELETE FROM admob_reports WHERE fetched_at < ?").bind(t - 7 * 86400),
          env.DB.prepare("DELETE FROM event_daily_metrics WHERE day < ?").bind(new Date((t - 400 * 86400) * 1000).toISOString().slice(0, 10)),
        ]);
        if (d.getUTCHours() === 3) await runHealth(env).catch(() => null);
      }
    })());
  },
} satisfies ExportedHandler<AdminEnv>;
