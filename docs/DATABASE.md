# Database reference

## On the phone
| Store | Contents |
|---|---|
| Room `reelhome.db` | `watchlist`, `interactions` (viewed/liked/disliked/watched), `search_history`, `cache` (last feed responses), `shown_recommendations` |
| DataStore `reelhome_prefs` | setup flags, taste profile (JSON), quiz progress, notification switch, premium flag, ad-free-until, notified titles |
| DataStore `launcher_layout` | grid size, pages, icon positions, dock, movie widget switch |
| DataStore `reelhome_sync` | Supabase session, last sync time |

## Supabase (`backend/supabase/migrations/20261218000000_init.sql`)
| Table | Purpose | Access (RLS) |
|---|---|---|
| admins | Dashboard admins | own row; admins read all; rows added by hand |
| profiles | One per auth user (auto-created) | owner; admins read |
| user_preferences | Taste profile JSON (`answers`) | owner only |
| favourite_movies / favourite_actors / favourite_directors | Normalised favourites | owner only |
| watchlists | Saved titles (`title` JSON) | owner only |
| viewing_history | Views | owner only |
| movie_ratings | like/dislike, watched | owner only |
| recommendations | Stored picks with reason | owner only |
| notification_preferences | Alert switch + topics | owner only |
| subscriptions | Verified Play purchases | owner reads; service role writes |
| movie_cache / tv_series_cache / provider_availability | Shared caches | everyone reads; admins write |
| banners / featured_collections | Curated content | active rows public; admins manage |
| app_configuration | Key/value JSON (`ad_policy` is public) | public keys readable; admins manage |
| admin_notifications | Drafted alerts | admins only |

Functions: `is_admin()`, `delete_my_account()` (deletes the auth user; everything
cascades), `admin_stats()` (aggregate counts, admins only), trigger `handle_new_user`.

Currently synced by the app: `user_preferences`, `watchlists`, and reads `app_configuration.ad_policy`.
The other user tables are ready for future sync.
