import { describe, expect, it } from "vitest";
import { JOURNEYS, adTiming, adChanges, topIssue, friendlyName, totals, type Ads } from "../dashboard/src/lib/labels";
import { ANDROID_EVENTS } from "../src/shared/events";

const ads: Ads = { enabled: true, native: true, interstitial: true, rewarded: true, native_every_rows: 4, interstitial_every_details: 4, interstitial_min_interval_seconds: 240, max_interstitials_per_session: 3, rewarded_ad_free_minutes: 120 };

describe("event names", () => {
  it("groups exactly the 26 Android events, each once", () => {
    const all = JOURNEYS.flatMap((j) => j.events.map((e) => e.event));
    expect(all.length).toBe(26);
    expect(new Set(all)).toEqual(new Set(ANDROID_EVENTS));
  });
  it("has a friendly name for every event", () => { for (const e of ANDROID_EVENTS) expect(friendlyName(e)).not.toContain("_"); });
});

describe("ad timing words", () => {
  it("describes the published values", () => {
    expect(adTiming(ads, "native")).toBe("One ad card after every 4 rows in lists");
    expect(adTiming(ads, "interstitial")).toBe("Full-screen ad after every 4 movie pages, at least 4 minutes apart, up to 3 per session");
    expect(adTiming(ads, "rewarded")).toBe("Only when the user chooses to watch. Gives 120 minutes without ads");
  });
  it("says Off when a format or all ads are off", () => {
    expect(adTiming({ ...ads, native: false }, "native")).toBe("Off");
    expect(adTiming({ ...ads, enabled: false }, "rewarded")).toBe("Off");
  });
  it("does not pretend interstitials show when the session limit is 0", () => {
    expect(adTiming({ ...ads, max_interstitials_per_session: 0 }, "interstitial")).toMatch(/none show/);
  });
  it("lists old and new values in words", () => {
    expect(adChanges(ads, { ...ads, native_every_rows: 6, interstitial_min_interval_seconds: 300 })).toEqual([
      { key: "native_every_rows", label: "Ad card every", from: "4 rows", to: "6 rows" },
      { key: "interstitial_min_interval_seconds", label: "Gap between full-screen ads", from: "4 minutes", to: "5 minutes" },
    ]);
  });
});

describe("home issue", () => {
  it("shows nothing when there is simply no data", () => { expect(topIssue({})).toBeNull(); });
  it("shows nothing for unknown or pending checks", () => {
    expect(topIssue({ ads, admobChecklist: { app_approval: { status: "pending" }, ad_units: { status: "warning" } } })).toBeNull();
  });
  it("prioritises the app not loading its settings", () => {
    const i = topIssue({ ads: { ...ads, enabled: false }, healthHistory: [{ check_name: "Android config endpoint", status: "error", at: 2 }] });
    expect(i?.text).toMatch(/can’t load its settings/);
  });
  it("uses the newest health result", () => {
    expect(topIssue({ healthHistory: [{ check_name: "Android config endpoint", status: "error", at: 1 }, { check_name: "Android config endpoint", status: "ok", at: 2 }] })).toBeNull();
  });
  it("points a missing privacy message to the ads checklist", () => {
    expect(topIssue({ ads, admobChecklist: { consent_message: { status: "error" } } })?.action.to).toBe("/ads?why=1");
  });
});

it("sums events", () => { expect(totals([{ event: "a", count: 2 }, { event: "a", count: 3 }]).get("a")).toBe(5); });
