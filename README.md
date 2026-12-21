# ReelHome

Movie and series discovery app that can also work as an optional Android home
screen. Native Kotlin, Jetpack Compose, Material 3, Hilt, Navigation Compose,
DataStore.

Package: `com.reelhome.app`

[Android releases](https://github.com/sahilchandpara008-pixel/launcher-lab/releases) · [Google Play artwork and screenshots](play-store/README.md)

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
| 10 | Release config and docs (docs/) | Signed builds and emulator tests configured |

## Get the APK and AAB

Download the signed APK from [GitHub Releases](https://github.com/sahilchandpara008-pixel/launcher-lab/releases/latest) for installation on Android 8 or newer. The separate Preview uses sample movies and test ads.

The ReelHome build workflow also produces a release AAB for Play Console. A release requires the signing secrets configured in GitHub Actions. For production checks, dispatch the workflow with `live` enabled. It runs the catalog checks, installs the signed release APK on an emulator and records the navigation flow and AdMob test responses. A no-fill warning means Google received the request but supplied no ad.

## Ground rules this project follows

- The launcher is optional. It is set only through Android's own chooser,
  never re-requested after a refusal, and the app explains how to switch back.
- No ads on the home screen, over other apps, at startup or tied to the
  launcher choice. Ads only at natural breaks inside the discovery app.
- Movie data comes from licensed APIs (TMDB, with attribution). No scraping,
  no DRM bypass, playback only for authorised content.
- No secrets in source code. The installed-app list never leaves the device.
