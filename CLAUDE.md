# ReelHome: notes for Claude / Claude Code

Read HANDOFF.md first. It has the current status, what's left and the rules.

## Quick facts
- Android app, package `com.reelhome.app`, Kotlin + Jetpack Compose + Material 3, Hilt, Room,
  DataStore, Retrofit/OkHttp + kotlinx.serialization, Coil, Paging 3, WorkManager,
  AdMob + UMP consent. The Android app is free, with device-local data and no sign-in.
- AGP 8.10.1, Gradle 8.11.1, Kotlin 2.0.21, KSP 2.0.21-1.0.25, Hilt 2.56.2.
  compileSdk/targetSdk 36 (Play requires API 36 for new apps), minSdk 26.
- Build: GitHub Actions (`.github/workflows/build.yml`) runs unit tests and builds
  debug APK, release APK and release AAB on every push to `main`.
  Locally: `gradle testDebugUnitTest assembleDebug bundleRelease` (or open in Android Studio).
- Owner: Sahil (MaximX Digital, Surat). Prefers step-by-step guidance, one step at a time.

## Hard rules (from the product spec, keep them)
- Launcher is optional: only Android's own chooser (RoleManager / Home settings),
  never re-prompt after refusal, never imitate system dialogs.
- No ads on the home screen, at startup, over other apps, or tied to the launcher choice.
- Debug builds always use Google TEST ad units. Real IDs only in release.
- No made-up API responses. Demo mode uses invented titles and is labelled in the UI.
- No secrets in git. TMDB/Supabase keys come from GitHub secrets or ~/.gradle/gradle.properties.
- Installed-app list and launcher layout never leave the device.
