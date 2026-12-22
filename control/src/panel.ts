// No credentials or database bindings on the public front end.
export default {
  async fetch(request: Request, env: { DASHBOARD: Fetcher; LOGIN_RL: RateLimit }) {
    const url = new URL(request.url);
    if (url.pathname === "/login" && request.method === "POST") {
      const {success} = await env.LOGIN_RL.limit({key:request.headers.get("cf-connecting-ip") || "unknown"});
      if (!success) return new Response("Too many attempts. Try again in one minute.", {status:429, headers:{"retry-after":"60","cache-control":"no-store"}});
    }
    return env.DASHBOARD.fetch(request);
  }
};