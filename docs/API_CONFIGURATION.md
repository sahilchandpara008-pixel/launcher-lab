# API configuration

| Service | Used for | Config | Where it's used in code |
|---|---|---|---|
| TMDB API v3 (`api.themoviedb.org/3`) | Titles, details, cast, trailers, images, search, discover, watch providers (region IN) | `TMDB_API_KEY` | `network/TmdbApi.kt`, `data/catalog/TmdbCatalogRepository.kt`, auth in `di/AppModule.kt` |
| JustWatch (via TMDB `watch/providers`) | Where-to-watch groups and the TMDB watch page link | none | `TmdbCatalogRepository.toAvailability()` |
| Supabase Auth + PostgREST | Guest sync, account deletion, remote ad policy | `SUPABASE_URL`, `SUPABASE_ANON_KEY` | `sync/SyncRepository.kt` |
| Google AdMob + UMP | Native, interstitial, rewarded ads; consent | `ADMOB_*` in gradle.properties | `monetization/AdsManager.kt`, `NativeAdCard.kt` |
| Google Play Billing 7 | Premium subscription | `PREMIUM_PRODUCT_ID` | `monetization/PremiumRepository.kt` |
| YouTube (links only) | Trailers open in YouTube/browser | none | `movies/DetailsScreen.kt` |

## Behaviour rules
- No key = demo mode. Network errors show an error with Retry, or the last cached
  feed; results are never invented.
- The TMDB key ships inside the APK (BuildConfig), as is normal for client keys. For
  stronger protection, proxy TMDB through a Supabase Edge Function later.
- Region defaults to India (`IN`) for popular, upcoming and providers.
- Attribution ("This product uses the TMDB API but is not endorsed or certified by
  TMDB", JustWatch) is shown on Home and in Profile > About.
- Supabase: only `user_preferences` (taste profile) and `watchlists` are uploaded,
  only after the person uses sync. Installed apps and launcher layout never leave the phone.
