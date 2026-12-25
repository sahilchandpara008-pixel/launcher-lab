import { describe, it, expect } from "vitest";
import { DEFAULT_CONFIG, validateConfig, diffConfig } from "../src/shared/config";
import { ANDROID_EVENTS } from "../src/shared/events";
import { encryptSecret, decryptSecret, importKey, maskSecret, scrub, b64 } from "../src/shared/crypto";

const INITIAL = '{"schema":1,"package":"com.reelhome.app","ads":{"enabled":true,"native":true,"native_details":true,"native_search":true,"search_after_rows":2,"interstitial":true,"rewarded":true,"native_every_rows":4,"interstitial_every_details":4,"interstitial_min_interval_seconds":240,"max_interstitials_per_session":3,"rewarded_ad_free_minutes":120},"analytics_events":[],"meta_events":[]}';

describe("Android config", () => {
  it("default config serialises to the exact initial JSON from the brief", () => {
    const v = validateConfig(JSON.parse(INITIAL));
    expect(v.ok).toBe(true);
    if (v.ok) expect(v.json).toBe(INITIAL);
    expect(JSON.stringify(DEFAULT_CONFIG)).toBe(INITIAL);
  });
  it("preserves legacy opt-outs and independent switches", () => {
    const old = JSON.parse(INITIAL);
    delete old.ads.native_details; delete old.ads.native_search; delete old.ads.search_after_rows;
    old.ads.native = false;
    const v = validateConfig(old);
    expect(v.ok && v.config.ads).toMatchObject({native_details:false,native_search:false,search_after_rows:2});
    old.ads.native_search = true;
    const split = validateConfig(old);
    expect(split.ok && split.config.ads).toMatchObject({native:false,native_search:true,native_details:false});
  });
  it("has 26 unique event names", () => {
    expect(ANDROID_EVENTS.length).toBe(26);
    expect(new Set(ANDROID_EVENTS).size).toBe(26);
  });
  it.each([
    ["search_after_rows", 1], ["search_after_rows", 11], ["native_details", 1], ["native_search", "true"],
    ["native_every_rows", 2], ["native_every_rows", 101], ["interstitial_every_details", 3], ["interstitial_min_interval_seconds", 119],
    ["interstitial_min_interval_seconds", 86401], ["max_interstitials_per_session", 6], ["max_interstitials_per_session", -1],
    ["rewarded_ad_free_minutes", 14], ["rewarded_ad_free_minutes", 1441], ["native_every_rows", 4.5], ["native_every_rows", "4"],
  ])("rejects %s = %s", (k, v) => {
    const c = JSON.parse(INITIAL); c.ads[k] = v;
    expect(validateConfig(c).ok).toBe(false);
  });
  it.each([["native_every_rows", 3], ["native_every_rows", 100], ["max_interstitials_per_session", 0], ["rewarded_ad_free_minutes", 1440]])("accepts boundary %s = %s", (k, v) => {
    const c = JSON.parse(INITIAL); c.ads[k] = v;
    expect(validateConfig(c).ok).toBe(true);
  });
  it("rejects string booleans, unknown fields, unknown events, duplicates, wrong package/schema", () => {
    const bad = [
      (c: any) => (c.ads.enabled = "true"), (c: any) => (c.extra = 1), (c: any) => (c.ads.extra = 1), (c: any) => (c.analytics_events = ["nope"]),
      (c: any) => (c.analytics_events = ["share_tap", "share_tap"]), (c: any) => (c.package = "com.other"), (c: any) => (c.schema = "1"), (c: any) => (c.meta_events = "share_tap"),
    ];
    for (const f of bad) { const c = JSON.parse(INITIAL); f(c); expect(validateConfig(c).ok).toBe(false); }
  });
  it("all 26 events fit in 16 KB", () => {
    const c = JSON.parse(INITIAL); c.analytics_events = [...ANDROID_EVENTS]; c.meta_events = [...ANDROID_EVENTS];
    const v = validateConfig(c); expect(v.ok).toBe(true);
    if (v.ok) expect(v.json.length).toBeLessThan(16384);
  });
  it("diffs field changes", () => {
    const a = JSON.parse(INITIAL), b = JSON.parse(INITIAL); b.ads.native_every_rows = 6; b.analytics_events = ["share_tap"];
    expect(diffConfig(a, b)).toEqual([{ path: "ads.native_every_rows", from: 4, to: 6 }, { path: "analytics_events", from: null, to: "share_tap" }]);
  });
});

describe("credential crypto", () => {
  const keyB64 = b64(crypto.getRandomValues(new Uint8Array(32)));
  it("round-trips with a fresh IV each time and binds the id", async () => {
    const key = await importKey(keyB64);
    const a = await encryptSecret(key, "EAAsecretvalue1234567890", "meta.capi_access_token");
    const b = await encryptSecret(key, "EAAsecretvalue1234567890", "meta.capi_access_token");
    expect(a.iv).not.toBe(b.iv);
    expect(a.ciphertext).not.toContain("secret");
    expect(await decryptSecret(key, a.ciphertext, a.iv, "meta.capi_access_token")).toBe("EAAsecretvalue1234567890");
    await expect(decryptSecret(key, a.ciphertext, a.iv, "meta.test_event_code")).rejects.toThrow();
  });
  it("rejects a short key", async () => { await expect(async () => importKey(b64(new Uint8Array(16)))).rejects.toThrow(); });
  it("masks and scrubs", () => {
    expect(maskSecret("abcdefghijklmnop")).toBe("••••••••mnop");
    expect(maskSecret("short")).toBe("••••••••");
    expect(scrub("bad access_token=EAAB123 and EAABBBBBBBBBBBBBBBBBBBBBBBBBB", [])).not.toMatch(/EAAB123|EAABBBB/);
    expect(scrub("token is mysecretvalue", ["mysecretvalue"])).toBe("token is [redacted]");
  });
});
