# CineHome

Movie and series discovery app that can also work as an optional Android home
screen. Native Kotlin, Jetpack Compose, Material 3.

Package: `com.cinehome.entertainment.launcher`

## Build status by phase

| Phase | Scope | Status |
|---|---|---|
| 1 | Project, theme, design system, splash, navigation | In progress |
| 2 | Launcher (HomeActivity, RoleManager, app drawer, dock, pages) | Not started |
| 3 | 28-screen onboarding engine | Not started |
| 4 | Discovery home + TMDB (with offline demo mode) | Not started |
| 5 | Details, search, watchlist | Not started |
| 6 | Recommendation engine | Not started |
| 7 | Supabase sync, guest mode, sign-in | Not started |
| 8 | AdMob (test IDs), premium, notifications | Not started |
| 9 | Next.js admin dashboard | Not started |
| 10 | Tests, release config, docs | Not started |

## Get the APK

Every push to the `cinehome` branch builds a debug APK on GitHub Actions.
Open the Actions tab, pick the latest "CineHome build" run and download
`cinehome-debug-apk` under Artifacts.

## Ground rules this project follows

- The launcher is optional. It is set only through Android's own chooser,
  never re-requested after a refusal, and the app explains how to switch back.
- No ads on the home screen, over other apps, at startup or tied to the
  launcher choice. Ads only at natural breaks inside the discovery app.
- Movie data comes from licensed APIs (TMDB, with attribution). No scraping,
  no DRM bypass, playback only for authorised content.
- No secrets in source code. The installed-app list never leaves the device.
