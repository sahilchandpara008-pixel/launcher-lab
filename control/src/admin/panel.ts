import { AuthError, resolveAdmin } from "./auth";
import type { AdminEnv } from "./env";
import { sha256Hex } from "../shared/crypto";
import { now } from "../shared/http";
import { loginPage } from "./signin";

const cookie = "__Host-rhpanel";
const ttl = 8 * 3600;
type RecordEntry = {email:string; salt:string; digest:string};
function records(env:AdminEnv):RecordEntry[] {
  return JSON.parse(env.PANEL_VERIFIERS || "[]");
}
async function sessionHash(request:Request) {
  const value = request.headers.get("cookie")?.split(/; */).find(v=>v.startsWith(cookie+"="))?.slice(cookie.length+1);
  return value && /^[a-f0-9]{64}$/.test(value) ? sha256Hex(value) : "";
}
function redirect(token:string) {
  return new Response(null,{status:303,headers:{
    location:token ? "/" : "/login",
    "set-cookie":cookie+"="+token+"; Path=/; HttpOnly; Secure; SameSite=Strict; Max-Age="+(token ? ttl : 0),
    "cache-control":"no-store"
  }});
}
export async function panelSession(request:Request,env:AdminEnv) {
  const hash=await sessionHash(request);
  const row=hash && await env.DB.prepare("SELECT email,generation FROM panel_sessions WHERE token_hash=? AND expires>?")
    .bind(hash,now()).first<{email:string;generation:string}>();
  if (!row || !records(env).some(v=>v.email===row.email && v.salt===row.generation))
    throw new AuthError(401,"expired","Sign in again");
  return resolveAdmin(row.email,env);
}
export async function panelLogin(request:Request,env:AdminEnv):Promise<Response|null> {
  const url=new URL(request.url);
  if (url.pathname==="/panel-icon.png") return env.ASSETS.fetch(new URL("/icon-192.png",url).href);
  if (!["/login","/logout"].includes(url.pathname)) return null;
  const logout=url.pathname==="/logout";
  if (request.method==="GET") return loginPage(logout);
  if (request.method!=="POST" || request.headers.get("origin")!==url.origin ||
      request.headers.get("content-type")?.split(";")[0]!=="application/x-www-form-urlencoded")
    return new Response("Request blocked",{status:403});
  if (logout) {
    const hash=await sessionHash(request);
    if (hash) await env.DB.prepare("DELETE FROM panel_sessions WHERE token_hash=?").bind(hash).run();
    return redirect("");
  }
  const length=Number(request.headers.get("content-length"));
  if (!length || length>2048) return new Response("Invalid request",{status:400});
  const form=new URLSearchParams(await request.text());
  const email=(form.get("email") || "").trim().toLowerCase();
  const password=form.get("password") || "";
  const account=records(env).find(v=>v.email===email);
  // Only provisioned, random 256-bit passwords. No user-supplied password creation.
  const enc=new TextEncoder();
  const key=await crypto.subtle.importKey("raw",enc.encode(password),"PBKDF2",false,["deriveBits"]);
  const digest=await crypto.subtle.deriveBits({name:"PBKDF2",hash:"SHA-256",salt:enc.encode(account?.salt || "0".repeat(32)),iterations:100000},key,256);
  const expected=Uint8Array.from(atob(account?.digest || "A".repeat(43)+"="),c=>c.charCodeAt(0));
  if (!crypto.subtle.timingSafeEqual(digest,expected) || !account || !/^[A-Za-z0-9_-]{43}$/.test(password))
    return loginPage(false,true);
  await resolveAdmin(email,env);
  const token=Array.from(crypto.getRandomValues(new Uint8Array(32)),n=>n.toString(16).padStart(2,"0")).join("");
  await env.DB.batch([
    env.DB.prepare("DELETE FROM panel_sessions WHERE expires<=?").bind(now()),
    env.DB.prepare("INSERT INTO panel_sessions(token_hash,email,generation,expires) VALUES(?,?,?,?)").bind(await sha256Hex(token),email,account.salt,now()+ttl)
  ]);
  return redirect(token);
}
