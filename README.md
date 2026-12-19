# ReelHome

Movie and series discovery app that can also work as an optional Android home
screen. Native Kotlin, Jetpack Compose, Material 3, Hilt, Navigation Compose,
DataStore.

Package: `com.reelhome.app`

ReelHome 2.4.0 is free and supported by AdMob. All features work without an account.
The optional launcher uses Android's Home chooser. An animated introduction leads
to 37 questions across four chapters and a local taste profile. Back from the
first question opens setup options, including the short quiz. Skip opens discovery.
Start swiping opens the selected ReelHome launcher or discovery if the user kept
another launcher. Watchlists and answers stay on the phone.

Fresh Home layouts use four columns, five rows, alphabetical pages and a four-app dock.
Swipe up for the indexed app drawer. Long-press the hint or an empty cell for settings.
The clock and movie widget can be enabled there. Existing layouts are preserved.

Run gradle testDebugUnitTest assembleDebug for a live build. Run
gradle -PreelhomePreview=true assembleDebug for a separate sample-data preview.
Debug builds and the separate ReelHome Preview use test ads. Set TMDB_API_KEY on the Cloudflare Worker for live data.

## Build status by phase

| Phase | Scope | Status |
|---|---|---|
| 1 | Project, theme, design system, splash, navigation | Done |
| 2 | Launcher | Done (system widgets pending) |
| 3 | 37 questions and taste profile | Done |
| 4 | Discovery + TMDB / demo mode | Done |
| 5 | Details, search, watchlist | Done |
| 6 | Recommendation engine | Done |
| 7 | Optional public ad configuration | Done |
| 8 | AdMob and local notifications | Done (FCM pending) |
| 9 | Admin dashboard (admin-dashboard/) | Done |
| 10 | Release config and docs (docs/) | Done; upload key and device tests pending |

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
