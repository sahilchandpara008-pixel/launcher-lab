# ReelHome 2.4.0

The Android app is free, with local watchlists and preferences. It uses AdMob only.
The optional Supabase client reads the public ad policy. Sign-in belongs to the separate admin dashboard.
Use the README for current build instructions. No database migration or deletion is required for this update.
Before rollout, review any historical cloud records from earlier installations separately.
The live catalog requires a configured TMDB_API_KEY on the Cloudflare Worker.

## Archived handoff for 2.1.0 (18 Dec 2026)

The notes below describe the earlier version. The previous monetization and sync plans are retired.

## What this is
ReelHome is a movie/series discovery app (inspired by the structure of MovMate:
https://play.google.com/store/apps/details?id=com.dobedo.pixelapp.pmovie01) that can
also be the phone's home screen. The full spec the owner wrote lives in the original
chat; its sections are mirrored in the phase table below.

## Status by phase

| Phase | Scope | Status |
|---|---|---|
| 1 | Project, theme, design system, splash, navigation | Done |
| 2 | Launcher: HomeActivity (CATEGORY_HOME), RoleManager setup screen, app drawer A-Z + search, dock (4), up to 5 pages, drag to move within a page, long-press menu (remove, dock, app info, uninstall), clock/date/calendar, movie widget, wallpaper, home settings (grid 4/5 x 5/6, pages) | Done. Missing: AppWidgetHost (system widgets), dragging icons across pages |
| 3 | Onboarding engine: 27 data-driven steps + taste profile (screen 28), quick mode (7 steps), back/skip/progress, saved progress, min/max rules, comparisons, notification step asks permission only if chosen | Done |
| 4 | Home feed (carousel, 11 rows, recommended row, recently viewed), Explore with filters + paging, TMDB integration (region IN) with offline cache, demo mode when no key | Done |
| 5 | Details (backdrop, meta, cast, director, trailer, watchlist, like/dislike, watched, share, where-to-watch grouped by type, seasons + episodes, similar, recommended), Search (live, history, tabs, people, all filters, paging), Watchlist (Room) | Done |
| 6 | Recommendation engine (weights 25/20/15/15/10/5/5/5, normalised, explanations, avoids repeats, learns from likes/dislikes/views/watchlist) | Done, unit-tested |
| 7 | Supabase: guest (anonymous) sync of taste profile + watchlist over REST, account deletion RPC, remote ad policy; full migration with RLS in `backend/supabase/migrations` | Done (migration parsed, not yet applied to a live project). NOT done: Google sign-in |
| 8 | AdMob native rows + interstitial on leaving details (frequency caps) + optional rewarded (2 h ad-free), UMP consent, Play Billing premium (`reelhome_premium`), WorkManager daily alert | Done. FCM push NOT done (needs Firebase project) |
| 9 | Next.js 16 admin dashboard in `admin-dashboard/` (login, stats, active users, API health, banners, collections, ad frequency, config, notification drafts), server-side admin checks + RLS | Done, builds clean, 0 npm vulnerabilities |
| 10 | Unit tests in CI, release signing via secrets, docs/ (SETUP, API_CONFIGURATION, DATABASE, TESTING_REPORT, PRIVACY_POLICY draft, PLAY_RELEASE_CHECKLIST incl. Data safety + listing), .env.template | Done except: privacy policy not published, manual device tests not run. Release AAB is signed with the real upload key |

Last green build: https://github.com/sahilchandpara008-pixel/launcher-lab/actions (run 50302630709).
Nobody has run the app on a real phone yet. First on-device test is still outstanding.

## Where things are
```
app/src/main/java/com/reelhome/app/
  core/            models (Title, Person...), genres/languages/countries, utils, deep links
  data/catalog/    CatalogRepository, TmdbCatalogRepository, DemoCatalogRepository, DemoData
  data/preferences TasteProfile, StepIds, UserPreferencesRepository (DataStore)
  data/library/    LibraryRepository (watchlist, interactions, search history)
  database/        Room (watchlist, interactions, search_history, cache, shown_recommendations)
  network/         TmdbApi + DTOs
  di/              AppModule (OkHttp, Retrofit, Room, catalog choice)
  onboarding/      OnboardingSteps (all 27), ViewModel, screens, TasteProfileScreen
  discovery/       MainScreen (5 tabs), HomeFeed, Explore
  movies/          Details
  search/ watchlist/ profile/
  recommendations/ RecommendationEngine
  monetization/    AdsManager, NativeAdCard, PremiumRepository
  notifications/   NotificationScheduler + DailyAlertWorker
  sync/            SyncRepository (Supabase REST)
  launcher/        HomeActivity, HomeRole, intro screen, home/ (grid, drawer, dock, settings), data/
  navigation/      Routes, ReelHomeNavHost, AppFlowViewModel
  splash/
app/src/test/      RecommendationEngineTest, LayoutOpsTest, OnboardingStepsTest
```

## Configuration (none of it committed except AdMob IDs)
| Name | Where | Notes |
|---|---|---|
| ADMOB_APP_ID, ADMOB_NATIVE_ID, ADMOB_INTERSTITIAL_ID, ADMOB_REWARDED_ID | gradle.properties | Set (account ca-app-pub-2912525931713146). Release only; debug uses test units |
| ADMOB_TEST_DEVICE_ID | GitHub secret | The owner should register their phone in AdMob first |
| TMDB_API_KEY | GitHub secret | v3 key or v4 token. Without it the app runs in demo mode. Commercial use of TMDB needs their commercial terms |
| SUPABASE_URL, SUPABASE_ANON_KEY | GitHub secrets | Optional. Needs anonymous sign-ins enabled and the migrations (to write) |
| KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD | GitHub secrets | Set 19 Dec 2026. Upload key alias `reelhome`, SHA-256 CE:3A:8F:8D:C1:2B:32:FA:53:51:E6:E3:F1:71:66:7A:A0:12:1D:A5:26:31:F8:5A:67:99:2D:B2:B3:2C:A3:13. Sahil holds the only copy |
| TMDB_PROXY_URL | gradle prop / env | Defaults to https://reelhome-api.help-raxmon.workers.dev/ (Cloudflare Worker in backend/tmdb-proxy, holds the TMDB key as a Worker secret). Empty = call TMDB directly with TMDB_API_KEY |
| PRIVACY_POLICY_URL | gradle prop / env | Defaults to https://reelhome-delta.vercel.app/privacy/ (live on Vercel, source in website-src/build.py) |
| PREMIUM_PRODUCT_ID | gradle prop / env | Default `reelhome_premium`; must be created as a subscription in Play Console |

## Next steps, in order (items 2-4 below are now done; see docs/)
1. Install the debug APK on a real phone; fix whatever breaks (launcher, quiz, feed, ads).
2. Phase 7 backend: `backend/supabase/migrations/*.sql` for profiles, user_preferences
   (user_id unique, answers jsonb), watchlists (user_id, title_key, title jsonb),
   viewing_history, movie_ratings, favourite_*, movie_cache, tv_series_cache,
   provider_availability, recommendations, notification_preferences, banners,
   featured_collections, subscriptions, app_configuration (key text pk, value jsonb;
   public read for key 'ad_policy'), admins. RLS: owner-only on user tables.
   Function `delete_my_account()` (security definer, deletes auth.users row for auth.uid()).
   The app already calls these exact names.
3. Phase 9: `admin-dashboard/` Next.js app (Supabase auth, admins table check server-side,
   stats, banners, collections, ad policy editor writing app_configuration 'ad_policy'
   with keys native_every_rows, interstitial_every_details, interstitial_min_interval_seconds,
   max_interstitials_per_session, rewarded_ad_free_minutes).
4. Phase 10: privacy policy (must match AdMob + optional sync + notifications), Play Data
   safety answers, store listing text (say plainly it can replace the home screen,
   optional), release signing key, testing report, Play release checklist
   (personal accounts: 12 testers x 14 days closed test).
5. Optional: Google sign-in (Credential Manager + Supabase id_token), FCM, AppWidgetHost,
   cross-page drag, Inter font in res/font.
