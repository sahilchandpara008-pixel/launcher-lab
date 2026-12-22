import { createRemoteJWKSet, createLocalJWKSet, jwtVerify, type JWTVerifyGetKey } from "jose";
import type { Admin, AdminEnv, Role } from "./env";
import { PERMISSIONS } from "./env";
import { now } from "../shared/http";

let jwks: { team: string; get: JWTVerifyGetKey } | null = null;

export class AuthError extends Error {
  constructor(public status: number, public code: string, message: string) { super(message); }
}

function keySet(env: AdminEnv): JWTVerifyGetKey {
  if (env.ENVIRONMENT === "local" && env.ACCESS_TEST_JWKS) return createLocalJWKSet(JSON.parse(env.ACCESS_TEST_JWKS));
  const team = env.ACCESS_TEAM_DOMAIN!;
  if (!jwks || jwks.team !== team) jwks = { team, get: createRemoteJWKSet(new URL(`https://${team}/cdn-cgi/access/certs`)) };
  return jwks.get;
}

/** Verifies the Cloudflare Access token on every request. Fails closed if Access is not configured. */
export async function authenticate(request: Request, env: AdminEnv): Promise<Admin> {
  if (!env.ACCESS_TEAM_DOMAIN || !env.ACCESS_AUD) throw new AuthError(503, "access_not_configured", "Cloudflare Access is not configured for this dashboard yet.");
  const token = request.headers.get("cf-access-jwt-assertion");
  if (!token) throw new AuthError(401, "unauthenticated", "Sign in through Cloudflare Access.");
  let email: string;
  try {
    const { payload } = await jwtVerify(token, keySet(env), {
      issuer: `https://${env.ACCESS_TEAM_DOMAIN}`,
      audience: env.ACCESS_AUD,
      algorithms: ["RS256"],
      clockTolerance: 60,
    });
    if (typeof payload.email !== "string" || !payload.email.includes("@")) throw new Error("no email");
    email = payload.email.toLowerCase();
  } catch {
    throw new AuthError(401, "invalid_token", "Your sign-in could not be verified. Sign in again.");
  }
  return resolveAdmin(email, env);
}

export async function resolveAdmin(email: string, env: AdminEnv): Promise<Admin> {
  const owners = (env.OWNER_EMAILS || "").split(",").map((s) => s.trim().toLowerCase()).filter(Boolean);
  let role: Role | null = null;
  if (owners.includes(email)) {
    role = "OWNER";
    await env.DB.prepare(
      "INSERT INTO admins(email, role, status, created_at, created_by, last_seen_at) VALUES (?1, 'OWNER', 'active', ?2, 'OWNER_EMAILS', ?2) ON CONFLICT(email) DO UPDATE SET role = 'OWNER', status = 'active', last_seen_at = ?2",
    ).bind(email, now()).run();
  } else {
    const row = await env.DB.prepare("SELECT role, status FROM admins WHERE email = ?").bind(email).first<{ role: Role; status: string }>();
    if (row && row.status === "active") {
      role = row.role;
      await env.DB.prepare("UPDATE admins SET last_seen_at = ? WHERE email = ? AND (last_seen_at IS NULL OR last_seen_at < ?)").bind(now(), email, now() - 300).run();
    }
  }
  if (!role) throw new AuthError(403, "not_an_admin", "This account is not allowed to use the ReelHome dashboard.");
  return { email, role, permissions: PERMISSIONS[role] };
}
