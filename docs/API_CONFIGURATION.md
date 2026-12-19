# API configuration

| Service | Used for | Config | Where it's used in code |
|---|---|---|---|
| TMDB API v3 (`api.themoviedb.org/3`) | Titles, details, cast, trailers, images, search, discover, watch providers (region IN) | `TMDB_API_KEY` | `network/TmdbApi.kt`, `data/catalog/TmdbCatalogRepository.kt`, auth in `di/AppModule.kt` |
| JustWatch (via TMDB `watch/providers`) | Where-to-watch groups and the TMDB watch page link | none | `TmdbCatalogRepository.toAvailability()` |
| Supabase PostgREST | Read-only public ad policy | `SUPABASE_URL`, `SUPABASE_ANON_KEY` | `monetization/AdPolicyLoader.kt` |
| Google AdMob + UMP | Native, interstitial, rewarded ads; consent | `ADMOB_*` in gradle.properties | `monetization/AdsManager.kt`, `NativeAdCard.kt` |
| YouTube (links only) | Trailers open in YouTube/browser | none | `movies/DetailsScreen.kt` |

## Behaviour rules
- Normal builds use the Cloudflare Worker. Configure the TMDB key on the Worker. Use the explicit preview build to test with sample data.
- Region defaults to India (`IN`) for popular, upcoming and providers.
- Attribution ("This product uses the TMDB API but is not endorsed or certified by
  TMDB", JustWatch) is shown on Home and in Profile > About.
- Supabase is optional. Only public ad configuration is fetched. The Android app does not sign in or upload personal data.
