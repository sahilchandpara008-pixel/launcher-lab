export class ApiError extends Error {
  constructor(public status: number, public code: string, message: string, public details: Record<string, unknown> = {}) { super(message); }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const res = await fetch(`/api/admin${path}`, {
    method,
    credentials: "same-origin",
    headers: body !== undefined || method !== "GET" ? { "content-type": "application/json", "x-reelhome-admin": "1" } : {},
    body: body !== undefined ? JSON.stringify(body) : method !== "GET" ? "{}" : undefined,
  });
  if (res.status === 401 || (res.redirected && !res.url.includes("/api/admin"))) {
    throw new ApiError(401, "unauthenticated", "Your session ended. Reload the page to sign in again.");
  }
  const type = res.headers.get("content-type") || "";
  const data = type.includes("json") ? await res.json() : null;
  if (!res.ok) {
    const e = data?.error || {};
    const { code, message, ...rest } = e;
    throw new ApiError(res.status, code || "error", message || `Request failed (${res.status}).`, rest);
  }
  return data as T;
}

export const api = {
  get: <T = any>(p: string) => request<T>("GET", p),
  post: <T = any>(p: string, b?: unknown) => request<T>("POST", p, b ?? {}),
  put: <T = any>(p: string, b?: unknown) => request<T>("PUT", p, b ?? {}),
  patch: <T = any>(p: string, b?: unknown) => request<T>("PATCH", p, b ?? {}),
  del: <T = any>(p: string) => request<T>("DELETE", p),
};

export function errorText(e: unknown) {
  if (e instanceof ApiError) {
    const list = Array.isArray(e.details.errors) ? " " + (e.details.errors as string[]).join(" ") : "";
    return e.message + list;
  }
  return "Something went wrong.";
}
