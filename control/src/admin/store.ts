import type { Admin, AdminEnv } from "./env";
import { now } from "../shared/http";
import { decryptSecret, encryptSecret, importKey, maskSecret } from "../shared/crypto";

export async function audit(env: AdminEnv, actor: Admin | { email: string; role: string }, action: string, target: string | null, summary: string | null) {
  await env.DB.prepare("INSERT INTO audit_logs(at, actor, role, action, target, summary) VALUES (?, ?, ?, ?, ?, ?)")
    .bind(now(), actor.email, actor.role, action, target, summary ? summary.slice(0, 1000) : null).run();
}

export async function getSetting<T = Record<string, unknown>>(env: AdminEnv, key: string): Promise<T | null> {
  const r = await env.DB.prepare("SELECT value_json FROM settings WHERE key = ?").bind(key).first<{ value_json: string }>();
  return r ? (JSON.parse(r.value_json) as T) : null;
}

export async function putSetting(env: AdminEnv, key: string, value: unknown, by: string) {
  await env.DB.prepare("INSERT INTO settings(key, value_json, updated_at, updated_by) VALUES (?1, ?2, ?3, ?4) ON CONFLICT(key) DO UPDATE SET value_json = ?2, updated_at = ?3, updated_by = ?4")
    .bind(key, JSON.stringify(value), now(), by).run();
}

export async function getIntegration<T = Record<string, unknown>>(env: AdminEnv, name: string): Promise<{ config: T; enabled: boolean; updated_at: number; updated_by: string } | null> {
  const r = await env.DB.prepare("SELECT config_json, enabled, updated_at, updated_by FROM integration_settings WHERE integration = ?").bind(name).first<{ config_json: string; enabled: number; updated_at: number; updated_by: string }>();
  return r ? { config: JSON.parse(r.config_json) as T, enabled: !!r.enabled, updated_at: r.updated_at, updated_by: r.updated_by } : null;
}

export async function putIntegration(env: AdminEnv, name: string, config: unknown, enabled: boolean, by: string) {
  await env.DB.prepare("INSERT INTO integration_settings(integration, config_json, enabled, updated_at, updated_by) VALUES (?1, ?2, ?3, ?4, ?5) ON CONFLICT(integration) DO UPDATE SET config_json = ?2, enabled = ?3, updated_at = ?4, updated_by = ?5")
    .bind(name, JSON.stringify(config), enabled ? 1 : 0, now(), by).run();
}

export async function setHealth(env: AdminEnv, integration: string, status: string, detail: string | null) {
  await env.DB.prepare("INSERT INTO integration_health(integration, status, checked_at, detail) VALUES (?1, ?2, ?3, ?4) ON CONFLICT(integration) DO UPDATE SET status = ?2, checked_at = ?3, detail = ?4")
    .bind(integration, status, now(), detail).run();
}

// ---- Encrypted credentials ----------------------------------------------------------------

/** Credential ids that may be stored, with who may set them. Values are write-only. */
export const CREDENTIALS: Record<string, { integration: string; label: string; help: string }> = {
  "meta.capi_access_token": { integration: "meta", label: "Conversions API access token", help: "Generated in Events Manager → your dataset → Settings → Conversions API → Generate access token." },
  "meta.marketing_access_token": { integration: "meta", label: "Marketing API token (read only)", help: "System user token with ads_read, from Business Settings → System users. Used only to read campaign insights." },
  "meta.test_event_code": { integration: "meta", label: "Test event code", help: "Events Manager → your dataset → Test events. Looks like TEST12345." },
  "admob.oauth_client_secret": { integration: "admob", label: "Google OAuth client secret", help: "Google Cloud Console → APIs & Services → Credentials → your Web OAuth client." },
  "admob.refresh_token": { integration: "admob", label: "AdMob refresh token", help: "Saved automatically when you finish Connect AdMob. You cannot type it." },
};

export const USER_SETTABLE = new Set(["meta.capi_access_token", "meta.marketing_access_token", "meta.test_event_code", "admob.oauth_client_secret"]);

function currentKey(env: AdminEnv) {
  if (!env.CREDENTIALS_KEY) throw new Error("CREDENTIALS_KEY secret is not set on the Worker.");
  return { id: env.CREDENTIALS_KEY_ID || "k1", key: env.CREDENTIALS_KEY };
}

export function encryptionReady(env: AdminEnv) {
  return !!env.CREDENTIALS_KEY;
}

export async function storeCredential(env: AdminEnv, id: string, value: string, by: string) {
  const def = CREDENTIALS[id];
  if (!def) throw new Error("Unknown credential.");
  const k = currentKey(env);
  const { ciphertext, iv } = await encryptSecret(await importKey(k.key), value, id);
  await env.DB.prepare(
    "INSERT INTO encrypted_credentials(id, integration, ciphertext, iv, key_id, masked, created_at, created_by, rotated_at) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, NULL) ON CONFLICT(id) DO UPDATE SET ciphertext = ?3, iv = ?4, key_id = ?5, masked = ?6, created_at = ?7, created_by = ?8, rotated_at = NULL",
  ).bind(id, def.integration, ciphertext, iv, k.id, maskSecret(value), now(), by).run();
}

/** Server-side only. Never return the result in a response. */
export async function readCredential(env: AdminEnv, id: string): Promise<string | null> {
  const r = await env.DB.prepare("SELECT ciphertext, iv, key_id FROM encrypted_credentials WHERE id = ?").bind(id).first<{ ciphertext: string; iv: string; key_id: string }>();
  if (!r) return null;
  const cur = currentKey(env);
  let keyB64: string | undefined;
  if (r.key_id === cur.id) keyB64 = cur.key;
  else if (env.CREDENTIALS_KEY_PREVIOUS && r.key_id === (env.CREDENTIALS_KEY_PREVIOUS_ID || "")) keyB64 = env.CREDENTIALS_KEY_PREVIOUS;
  if (!keyB64) throw new Error(`Credential ${id} was encrypted with key "${r.key_id}", which is not configured.`);
  return decryptSecret(await importKey(keyB64), r.ciphertext, r.iv, id);
}

export async function deleteCredential(env: AdminEnv, id: string) {
  await env.DB.prepare("DELETE FROM encrypted_credentials WHERE id = ?").bind(id).run();
}

export async function listCredentials(env: AdminEnv) {
  const rows = await env.DB.prepare("SELECT id, integration, key_id, masked, created_at, created_by, rotated_at FROM encrypted_credentials").all<Record<string, unknown>>();
  const byId = new Map(rows.results.map((r) => [r.id as string, r]));
  const cur = env.CREDENTIALS_KEY_ID || "k1";
  return Object.entries(CREDENTIALS).map(([id, def]) => {
    const r = byId.get(id);
    return {
      id, ...def, user_settable: USER_SETTABLE.has(id),
      set: !!r, masked: r?.masked ?? null, updated_at: r?.created_at ?? null, updated_by: r?.created_by ?? null,
      rotated_at: r?.rotated_at ?? null, key_id: r?.key_id ?? null, needs_rotation: !!r && r.key_id !== cur,
    };
  });
}

/** Re-encrypts every credential with the current key. */
export async function rotateCredentials(env: AdminEnv) {
  const rows = await env.DB.prepare("SELECT id FROM encrypted_credentials").all<{ id: string }>();
  const k = currentKey(env);
  const key = await importKey(k.key);
  let rotated = 0;
  for (const { id } of rows.results) {
    const value = await readCredential(env, id);
    if (value === null) continue;
    const { ciphertext, iv } = await encryptSecret(key, value, id);
    await env.DB.prepare("UPDATE encrypted_credentials SET ciphertext = ?, iv = ?, key_id = ?, rotated_at = ? WHERE id = ?").bind(ciphertext, iv, k.id, now(), id).run();
    rotated++;
  }
  return rotated;
}
