import { ANDROID_EVENT_SET } from "./events";

export const PACKAGE = "com.reelhome.app";
export const MAX_CONFIG_BYTES = 16384;

export interface AdsConfig {
  enabled: boolean;
  native: boolean;
  native_details: boolean;
  native_search: boolean;
  search_after_rows: number;
  interstitial: boolean;
  rewarded: boolean;
  native_every_rows: number;
  interstitial_every_details: number;
  interstitial_min_interval_seconds: number;
  max_interstitials_per_session: number;
  rewarded_ad_free_minutes: number;
}

export interface AndroidConfig {
  schema: 1;
  package: typeof PACKAGE;
  ads: AdsConfig;
  analytics_events: string[];
  meta_events: string[];
}

export const DEFAULT_CONFIG: AndroidConfig = {
  schema: 1,
  package: PACKAGE,
  ads: {
    enabled: true,
    native: true,
    native_details: true,
    native_search: true,
    search_after_rows: 2,
    interstitial: true,
    rewarded: true,
    native_every_rows: 4,
    interstitial_every_details: 4,
    interstitial_min_interval_seconds: 240,
    max_interstitials_per_session: 3,
    rewarded_ad_free_minutes: 120,
  },
  analytics_events: [],
  meta_events: [],
};

/** Ranges the Android app (RemoteRules.kt) accepts. Outside them the app ignores the whole file. */
export const AD_LIMITS = {
  native_every_rows: [3, 100],
  search_after_rows: [2, 10],
  interstitial_every_details: [4, 100],
  interstitial_min_interval_seconds: [120, 86400],
  max_interstitials_per_session: [0, 5],
  rewarded_ad_free_minutes: [15, 1440],
} as const;

const BOOL_KEYS = ["enabled", "native", "native_details", "native_search", "interstitial", "rewarded"] as const;
const INT_KEYS = Object.keys(AD_LIMITS) as (keyof typeof AD_LIMITS)[];
const TOP_KEYS = ["schema", "package", "ads", "analytics_events", "meta_events"];

export type ValidationResult = { ok: true; config: AndroidConfig; json: string } | { ok: false; errors: string[] };

function isPlainObject(v: unknown): v is Record<string, unknown> {
  return typeof v === "object" && v !== null && !Array.isArray(v);
}

/** Validates and canonicalises a config. The returned JSON has a fixed key order. */
export function validateConfig(input: unknown): ValidationResult {
  const errors: string[] = [];
  if (!isPlainObject(input)) return { ok: false, errors: ["Configuration must be a JSON object."] };
  for (const k of Object.keys(input)) if (!TOP_KEYS.includes(k)) errors.push(`Unexpected field "${k}".`);
  if (input.schema !== 1) errors.push("schema must be the number 1.");
  if (input.package !== PACKAGE) errors.push(`package must be "${PACKAGE}".`);
  // Old published revisions lack placement fields. Respect their original native switch.
  const ads = isPlainObject(input.ads) ? Object.assign({
    native_details: input.ads.native, native_search: input.ads.native, search_after_rows: 2,
  }, input.ads) : input.ads;
  const outAds: Partial<AdsConfig> = {};
  if (!isPlainObject(ads)) errors.push("ads must be an object.");
  else {
    for (const k of Object.keys(ads)) {
      if (!(BOOL_KEYS as readonly string[]).includes(k) && !(INT_KEYS as readonly string[]).includes(k)) errors.push(`Unexpected field "ads.${k}".`);
    }
    for (const k of BOOL_KEYS) {
      if (typeof ads[k] !== "boolean") errors.push(`ads.${k} must be true or false.`);
      else outAds[k] = ads[k] as boolean;
    }
    for (const k of INT_KEYS) {
      const v = ads[k];
      const [min, max] = AD_LIMITS[k];
      if (typeof v !== "number" || !Number.isInteger(v)) errors.push(`ads.${k} must be a whole number.`);
      else if (v < min || v > max) errors.push(`ads.${k} must be between ${min} and ${max}.`);
      else outAds[k] = v;
    }
  }
  const lists: Record<"analytics_events" | "meta_events", string[]> = { analytics_events: [], meta_events: [] };
  for (const key of ["analytics_events", "meta_events"] as const) {
    const v = input[key];
    if (!Array.isArray(v)) { errors.push(`${key} must be an array.`); continue; }
    const seen = new Set<string>();
    for (const e of v) {
      if (typeof e !== "string" || !ANDROID_EVENT_SET.has(e)) errors.push(`${key} contains an unknown event: ${JSON.stringify(e)}.`);
      else if (seen.has(e)) errors.push(`${key} lists "${e}" twice.`);
      else { seen.add(e); lists[key].push(e); }
    }
  }
  if (errors.length) return { ok: false, errors };
  const config: AndroidConfig = {
    schema: 1,
    package: PACKAGE,
    ads: {
      enabled: outAds.enabled!, native: outAds.native!, native_details: outAds.native_details!,
      native_search: outAds.native_search!, search_after_rows: outAds.search_after_rows!, interstitial: outAds.interstitial!, rewarded: outAds.rewarded!,
      native_every_rows: outAds.native_every_rows!, interstitial_every_details: outAds.interstitial_every_details!,
      interstitial_min_interval_seconds: outAds.interstitial_min_interval_seconds!,
      max_interstitials_per_session: outAds.max_interstitials_per_session!, rewarded_ad_free_minutes: outAds.rewarded_ad_free_minutes!,
    },
    analytics_events: lists.analytics_events,
    meta_events: lists.meta_events,
  };
  const json = JSON.stringify(config);
  if (new TextEncoder().encode(json).length > MAX_CONFIG_BYTES) return { ok: false, errors: [`Configuration is larger than ${MAX_CONFIG_BYTES} bytes.`] };
  return { ok: true, config, json };
}

export interface DiffLine { path: string; from: unknown; to: unknown }

/** Field-level differences between two valid configs. */
export function diffConfig(a: AndroidConfig, b: AndroidConfig): DiffLine[] {
  const out: DiffLine[] = [];
  for (const k of [...BOOL_KEYS, ...INT_KEYS]) if (a.ads[k] !== b.ads[k]) out.push({ path: `ads.${k}`, from: a.ads[k], to: b.ads[k] });
  for (const key of ["analytics_events", "meta_events"] as const) {
    const added = b[key].filter((e) => !a[key].includes(e));
    const removed = a[key].filter((e) => !b[key].includes(e));
    for (const e of added) out.push({ path: `${key}`, from: null, to: e });
    for (const e of removed) out.push({ path: `${key}`, from: e, to: null });
  }
  return out;
}
