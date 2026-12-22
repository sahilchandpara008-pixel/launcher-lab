// AES-256-GCM for credentials typed into the dashboard. The key never leaves Worker secrets.
// Every write uses a fresh random 96-bit IV. The credential id is bound as additional data,
// so a ciphertext copied onto another row will not decrypt.

const enc = new TextEncoder();
const dec = new TextDecoder();

export function b64(bytes: ArrayBuffer | Uint8Array): string {
  const u = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  let s = "";
  for (let i = 0; i < u.length; i++) s += String.fromCharCode(u[i]);
  return btoa(s);
}

export function unb64(s: string): Uint8Array {
  const bin = atob(s);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

const keyCache = new Map<string, Promise<CryptoKey>>();

export function importKey(base64Key: string): Promise<CryptoKey> {
  let p = keyCache.get(base64Key);
  if (!p) {
    const raw = unb64(base64Key.trim());
    if (raw.length !== 32) throw new Error("CREDENTIALS_KEY must be 32 random bytes, base64 encoded.");
    p = crypto.subtle.importKey("raw", raw, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
    keyCache.set(base64Key, p);
  }
  return p;
}

export async function encryptSecret(key: CryptoKey, plaintext: string, aad: string): Promise<{ ciphertext: string; iv: string }> {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const ct = await crypto.subtle.encrypt({ name: "AES-GCM", iv, additionalData: enc.encode(aad) }, key, enc.encode(plaintext));
  return { ciphertext: b64(ct), iv: b64(iv) };
}

export async function decryptSecret(key: CryptoKey, ciphertext: string, iv: string, aad: string): Promise<string> {
  const pt = await crypto.subtle.decrypt({ name: "AES-GCM", iv: unb64(iv), additionalData: enc.encode(aad) }, key, unb64(ciphertext));
  return dec.decode(pt);
}

export function maskSecret(value: string): string {
  const tail = value.length >= 12 ? value.slice(-4) : "";
  return `••••••••${tail}`;
}

export async function sha256Hex(input: string): Promise<string> {
  const d = await crypto.subtle.digest("SHA-256", enc.encode(input));
  return [...new Uint8Array(d)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

/** Removes anything that looks like a credential from text before it is logged or shown. */
export function scrub(text: string, secrets: string[] = []): string {
  let out = text;
  for (const s of secrets) if (s && s.length >= 6) out = out.split(s).join("[redacted]");
  out = out.replace(/(access_token|client_secret|refresh_token|token|appsecret_proof)=([^&\s"']+)/gi, "$1=[redacted]");
  out = out.replace(/\b(EAA[A-Za-z0-9]{20,}|ya29\.[A-Za-z0-9._-]{20,}|1\/\/[A-Za-z0-9._-]{20,})/g, "[redacted]");
  return out.slice(0, 500);
}
