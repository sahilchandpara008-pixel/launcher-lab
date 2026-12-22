# Event inventory

The 26 events in ReelHome 2.5.0 (`analytics/Campaign.kt`, enum `Action`). Names are exact and case-sensitive.

Two independent switches per event, both stored in the remote configuration and both overridden by the user's consent in the app:

- **ReelHome analytics** (`analytics_events`): the app sends the event to `POST /api/v1/android/events` if the user opted in. Counted in D1 only.
- **Meta** (`meta_events`): the app passes the event to the Meta SDK if the build has one and the user opted in. **Version 17 has no active Meta SDK**, so this list has no effect there. An `fb_` prefix does not mean an event reached Meta.

All 26 start disabled in both lists. Turning on the first analytics event makes the app ask users once whether to share usage counts.

| # | Event | Name in dashboard | Category | Meta standard name | What it means |
|---|---|---|---|---|---|
| 1 | `fb_mobile_activate_app` | App activation | lifecycle | yes | The app reached the foreground for the first time in a process, after consent. An app open, not an install. |
| 2 | `home_intro_complete` | Home intro completed | lifecycle |  | Finished the optional home screen introduction. |
| 3 | `fb_mobile_tutorial_completion` | Setup completed | lifecycle | yes | Finished the taste setup quiz. |
| 4 | `setup_skipped` | Setup skipped | lifecycle |  | Skipped the taste setup quiz. |
| 5 | `discovery_started` | Discovery started | lifecycle |  | Reached the discovery feed after setup. |
| 6 | `preferences_updated` | Preferences updated | lifecycle |  | Saved changes to taste preferences. |
| 7 | `home_tab` | Home tab | navigation |  | Opened the Home tab. |
| 8 | `explore_tab` | Explore tab | navigation |  | Opened the Explore tab. |
| 9 | `search_tab` | Search tab | navigation |  | Opened the Search tab. |
| 10 | `watchlist_tab` | Watchlist tab | navigation |  | Opened the Watchlist tab. |
| 11 | `profile_tab` | Profile tab | navigation |  | Opened the Profile tab. |
| 12 | `fb_mobile_search` | Search | search | yes | Ran a search. The search text is never sent. |
| 13 | `search_filter_changed` | Search filter changed | search |  | Changed a search or explore filter. |
| 14 | `fb_mobile_content_view` | Title viewed | content | yes | Opened a movie or series details page. The title is never sent. |
| 15 | `trailer_tap` | Trailer tapped | content |  | Tapped Watch trailer. |
| 16 | `provider_tap` | Streaming provider tapped | content |  | Tapped a where-to-watch provider. |
| 17 | `fb_mobile_add_to_wishlist` | Added to watchlist | watchlist | yes | Saved a title to the watchlist. |
| 18 | `watchlist_remove` | Removed from watchlist | watchlist |  | Removed a title from the watchlist. |
| 19 | `title_like` | Liked title | reactions |  | Liked a title. |
| 20 | `title_dislike` | Disliked title | reactions |  | Disliked a title. |
| 21 | `reaction_removed` | Reaction removed | reactions |  | Cleared a like or dislike. |
| 22 | `marked_watched` | Marked watched | reactions |  | Marked a title as watched. |
| 23 | `unmarked_watched` | Unmarked watched | reactions |  | Removed a watched mark. |
| 24 | `share_tap` | Share tapped | content |  | Opened the Android share sheet for a title. |
| 25 | `notification_open` | Notification opened | engagement |  | Opened the app from a ReelHome alert. |
| 26 | `ad_break_earned` | Ad break earned | monetisation |  | Completed a rewarded video and earned ad-free time. |

## Not tracked

- `fb_mobile_activate_app` is an app open after consent, not an install. The dashboard never treats it as an installation.
- No unique users, retention or session length are calculated: there is no user id.
- No search text, title ids, watchlist contents, installed apps or launcher layout are ever sent.

## Recommended starting set

For open testing, enable only what you will look at, to save the free-tier write budget: `fb_mobile_activate_app`, `fb_mobile_tutorial_completion`, `setup_skipped`, `fb_mobile_content_view`, `trailer_tap`, `fb_mobile_add_to_wishlist`, `ad_break_earned`.
