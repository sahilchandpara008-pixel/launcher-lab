// Plain-language names and rules shared by the redesigned pages. No network code here, so it is unit-tested.

export type Ads = {
  enabled: boolean; native: boolean; interstitial: boolean; rewarded: boolean;
  native_every_rows: number; interstitial_every_details: number; interstitial_min_interval_seconds: number;
  max_interstitials_per_session: number; rewarded_ad_free_minutes: number;
};

export const JOURNEYS: { id: string; title: string; events: { event: string; name: string }[] }[] = [
  { id: "start", title: "Getting started", events: [
    { event: "fb_mobile_activate_app", name: "App opened" },
    { event: "home_intro_complete", name: "Finished the home intro" },
    { event: "fb_mobile_tutorial_completion", name: "Finished taste setup" },
    { event: "setup_skipped", name: "Skipped taste setup" },
    { event: "discovery_started", name: "Started browsing" },
    { event: "preferences_updated", name: "Changed preferences" },
  ] },
  { id: "move", title: "Moving around", events: [
    { event: "home_tab", name: "Opened Home" },
    { event: "explore_tab", name: "Opened Explore" },
    { event: "search_tab", name: "Opened Search" },
    { event: "watchlist_tab", name: "Opened Watchlist" },
    { event: "profile_tab", name: "Opened Profile" },
  ] },
  { id: "find", title: "Finding something", events: [
    { event: "fb_mobile_search", name: "Searched" },
    { event: "search_filter_changed", name: "Changed a filter" },
  ] },
  { id: "title", title: "Looking at a movie or show", events: [
    { event: "fb_mobile_content_view", name: "Viewed a movie or show" },
    { event: "trailer_tap", name: "Played a trailer" },
    { event: "provider_tap", name: "Tapped where to watch" },
    { event: "share_tap", name: "Shared a title" },
  ] },
  { id: "save", title: "Saving and rating", events: [
    { event: "fb_mobile_add_to_wishlist", name: "Added to watchlist" },
    { event: "watchlist_remove", name: "Removed from watchlist" },
    { event: "title_like", name: "Liked a title" },
    { event: "title_dislike", name: "Disliked a title" },
    { event: "reaction_removed", name: "Removed a like or dislike" },
    { event: "marked_watched", name: "Marked as watched" },
    { event: "unmarked_watched", name: "Unmarked as watched" },
  ] },
  { id: "return", title: "Coming back", events: [{ event: "notification_open", name: "Opened a notification" }] },
  { id: "ads", title: "Ads", events: [{ event: "ad_break_earned", name: "Earned ad-free time" }] },
];

const NAMES = new Map(JOURNEYS.flatMap((j) => j.events.map((e) => [e.event, e.name] as const)));
export const friendlyName = (event: string) => NAMES.get(event) ?? event.replace(/_/g, " ");
export const journeyOf = (event: string) => JOURNEYS.find((j) => j.events.some((e) => e.event === event))?.title ?? "Other";

export const SUMMARY = [
  { event: "fb_mobile_activate_app", label: "App opens" },
  { event: "fb_mobile_content_view", label: "Movies viewed" },
  { event: "fb_mobile_add_to_wishlist", label: "Watchlist adds" },
] as const;

const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`;
export const minutesWords = (seconds: number) => (seconds % 60 === 0 ? plural(seconds / 60, "minute", "minutes") : plural(seconds, "second", "seconds"));

/** How each ad format behaves, in words, using only the published values the app reads. */
export function adTiming(ads: Ads, unit: "native" | "interstitial" | "rewarded"): string {
  if (!ads.enabled || !ads[unit]) return "Off";
  if (unit === "native") return `One ad card after every ${plural(ads.native_every_rows, "row", "rows")} in lists`;
  if (unit === "interstitial") {
    if (ads.max_interstitials_per_session === 0) return "Turned on, but limited to 0 per session, so none show";
    return `Full-screen ad after every ${plural(ads.interstitial_every_details, "movie page", "movie pages")}, at least ${minutesWords(ads.interstitial_min_interval_seconds)} apart, up to ${ads.max_interstitials_per_session} per session`;
  }
  return `Only when the user chooses to watch. Gives ${plural(ads.rewarded_ad_free_minutes, "minute", "minutes")} without ads`;
}

const FIELD_WORDS: Record<string, string> = {
  enabled: "All ads", native: "Ads in lists", interstitial: "Full-screen ads", rewarded: "Ads for ad-free time",
  native_every_rows: "Ad card every", interstitial_every_details: "Full-screen ad every", interstitial_min_interval_seconds: "Gap between full-screen ads",
  max_interstitials_per_session: "Full-screen ads per session", rewarded_ad_free_minutes: "Ad-free time after a reward",
};
export function fieldValueWords(key: string, v: unknown): string {
  if (typeof v === "boolean") return v ? "On" : "Off";
  const n = Number(v);
  switch (key) {
    case "native_every_rows": return plural(n, "row", "rows");
    case "interstitial_every_details": return plural(n, "movie page", "movie pages");
    case "interstitial_min_interval_seconds": return minutesWords(n);
    case "max_interstitials_per_session": return String(n);
    case "rewarded_ad_free_minutes": return plural(n, "minute", "minutes");
    default: return String(v);
  }
}
/** Old → new lines for the confirmation dialog. */
export function adChanges(before: Ads, after: Ads) {
  return (Object.keys(FIELD_WORDS) as (keyof Ads)[]).filter((k) => before[k] !== after[k])
    .map((k) => ({ key: k, label: FIELD_WORDS[k], from: fieldValueWords(k, before[k]), to: fieldValueWords(k, after[k]) }));
}

export type Issue = { text: string; action: { label: string; to: string } };
export type IssueInputs = {
  ads?: Ads | null;
  healthHistory?: { check_name: string; status: string; at: number }[];
  integrations?: { integration: string; status: string }[];
  admobChecklist?: Record<string, { status?: string } | null | number> | null;
};
/** The single highest-priority problem that a check has actually confirmed. Missing data is never an issue. */
export function topIssue(i: IssueInputs): Issue | null {
  const latest = new Map<string, string>();
  for (const h of [...(i.healthHistory || [])].sort((a, b) => b.at - a.at)) if (!latest.has(h.check_name)) latest.set(h.check_name, h.status);
  if (latest.get("Android config endpoint") === "error") return { text: "The app can’t load its settings right now, so ad changes won’t reach phones.", action: { label: "Open health checks", to: "/settings/advanced/health" } };
  if (i.ads && !i.ads.enabled) return { text: "All ads are switched off in the app.", action: { label: "Review ads", to: "/ads" } };
  const cl = i.admobChecklist || {};
  const bad = (k: string) => (cl[k] as any)?.status === "error";
  if (bad("consent_message")) return { text: "Some people can’t see ads because the AdMob privacy message isn’t published.", action: { label: "See why ads are missing", to: "/ads?why=1" } };
  if (bad("app_approval") || bad("ad_units") || bad("store_linked") || bad("app_ads_txt")) return { text: "AdMob reports a problem that can stop ads from showing.", action: { label: "See why ads are missing", to: "/ads?why=1" } };
  if (latest.get("Movie API (reelhome-api)") === "error") return { text: "The movie catalogue isn’t answering, so the app may show empty lists.", action: { label: "Open health checks", to: "/settings/advanced/health" } };
  const integ = new Map((i.integrations || []).map((x) => [x.integration, x.status]));
  if (integ.get("meta") === "error") return { text: "The Meta connection has a problem.", action: { label: "Open Meta", to: "/ads?tab=meta" } };
  if (integ.get("admob") === "error") return { text: "AdMob reports can’t be read right now.", action: { label: "Open AdMob", to: "/ads" } };
  return null;
}

/** Sums daily rows into per-event totals. */
export function totals(rows: { event: string; count: number }[]) {
  const m = new Map<string, number>();
  for (const r of rows) m.set(r.event, (m.get(r.event) || 0) + r.count);
  return m;
}

export const PLAY_URL = "https://play.google.com/store/apps/details?id=com.reelhome.app";
export const META_APP_ID = "2341938849713677";
export const SHARED_PIXEL_ID = "2041004783112823";
