export class ApiError extends Error {
  constructor(public status: number, public code: string, message: string, public details: Record<string, unknown> = {}) { super(message); }
}
/** The network failed (offline, timeout). The session is still valid; retry later. */
export class NetworkError extends Error {
  constructor() { super("Couldn’t reach the server. Check your connection and try again."); }
}

export const FIXTURES = import.meta.env.VITE_FIXTURES === "1";
export const SESSION_EVENT = "rh:session-expired";

async function live<T>(method: string, path: string, body?: unknown): Promise<T> {
  let res: Response;
  try {
    res = await fetch(`/api/admin${path}`, {
      method,
      credentials: "same-origin",
      cache: "no-store",
      headers: method !== "GET" ? { "content-type": "application/json", "x-reelhome-admin": "1" } : {},
      body: body !== undefined ? JSON.stringify(body) : method !== "GET" ? "{}" : undefined,
    });
  } catch {
    throw new NetworkError();
  }
  // A redirect to a sign-in page (Access or /login) means the session ended.
  if (res.status === 401 || (res.redirected && !new URL(res.url).pathname.startsWith("/api/admin"))) {
    window.dispatchEvent(new Event(SESSION_EVENT));
    throw new ApiError(401, "unauthenticated", "Your session ended. Sign in again.");
  }
  const type = res.headers.get("content-type") || "";
  let data: any = null;
  if (type.includes("json")) { try { data = await res.json(); } catch { data = null; } }
  if (!res.ok) {
    const e = data?.error || {};
    const { code, message, ...rest } = e;
    throw new ApiError(res.status, code || "error", message || `Request failed (${res.status}).`, rest);
  }
  if (!type.includes("json")) throw new ApiError(502, "unexpected", "The server sent an unexpected reply. Try again.");
  return data as T;
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  if (FIXTURES) {
    // Preview build only: answers come from clearly labelled sample data in the bundle. Never used in production builds.
    const m = await import("./fixtures");
    return m.handle(method, path, body) as Promise<T>;
  }
  return live<T>(method, path, body);
}

export const api = {
  get: <T = any>(p: string) => request<T>("GET", p),
  post: <T = any>(p: string, b?: unknown) => request<T>("POST", p, b ?? {}),
  put: <T = any>(p: string, b?: unknown) => request<T>("PUT", p, b ?? {}),
  patch: <T = any>(p: string, b?: unknown) => request<T>("PATCH", p, b ?? {}),
  del: <T = any>(p: string) => request<T>("DELETE", p),
};

export function errorText(e: unknown) {
  if (e instanceof NetworkError) return e.message;
  if (e instanceof ApiError) {
    const list = Array.isArray(e.details.errors) ? " " + (e.details.errors as string[]).join(" ") : "";
    return e.message + list;
  }
  return "Something went wrong.";
}
