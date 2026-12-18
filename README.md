# ReelHome

Movie and series discovery app that can also work as an optional Android home
screen. Native Kotlin, Jetpack Compose, Material 3, Hilt, Navigation Compose,
DataStore.

Package: `com.reelhome.app`

## Build status by phase

| Phase | Scope | Status |
|---|---|---|
| 1 | Project, theme, design system, splash, navigation | Done |
| 2 | Launcher (HomeActivity, RoleManager, app drawer, dock, pages) | Core done; system widgets (AppWidgetHost) pending |
| 3 | 28-screen onboarding engine | Not started |
| 4 | Discovery home + TMDB (with offline demo mode) | Not started |
| 5 | Details, search, watchlist | Not started |
| 6 | Recommendation engine | Not started |
| 7 | Supabase sync, guest mode, sign-in | Not started |
| 8 | AdMob, premium, notifications | Not started |
| 9 | Next.js admin dashboard | Not started |
| 10 | Tests, release config, docs | Not started |

## Get the APK and AAB

Every push to `main` builds on GitHub Actions. Open the Actions tab, pick the
latest "ReelHome build" run and download under Artifacts:

- `reelhome-debug-apk`: install this on your phone.
- `reelhome-release-aab`: Play Console format (debug-signed until a release key is added).

## Ground rules this project follows

- The launcher is optional. It is set only through Android's own chooser,
  never re-requested after a refusal, and the app explains how to switch back.
- No ads on the home screen, over other apps, at startup or tied to the
  launcher choice. Ads only at natural breaks inside the discovery app.
- Movie data comes from licensed APIs (TMDB, with attribution). No scraping,
  no DRM bypass, playback only for authorised content.
- No secrets in source code. The installed-app list never leaves the device.
