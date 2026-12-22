// Exact Android event names (app/src/main/java/com/reelhome/app/analytics/Usage.kt, enum Action).
export const ANDROID_EVENTS = [
  "fb_mobile_activate_app",
  "home_intro_complete",
  "fb_mobile_tutorial_completion",
  "setup_skipped",
  "discovery_started",
  "preferences_updated",
  "home_tab",
  "explore_tab",
  "search_tab",
  "watchlist_tab",
  "profile_tab",
  "fb_mobile_search",
  "search_filter_changed",
  "fb_mobile_content_view",
  "trailer_tap",
  "provider_tap",
  "fb_mobile_add_to_wishlist",
  "watchlist_remove",
  "title_like",
  "title_dislike",
  "reaction_removed",
  "marked_watched",
  "unmarked_watched",
  "share_tap",
  "notification_open",
  "ad_break_earned"
] as const;
export type AndroidEvent = (typeof ANDROID_EVENTS)[number];
export const ANDROID_EVENT_SET: ReadonlySet<string> = new Set(ANDROID_EVENTS);
export const META_ACTIVATION_EVENT = "fb_mobile_activate_app";
