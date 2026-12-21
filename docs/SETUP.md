# ReelHome setup guide

## 1. Get a build
Every push to `main` builds on GitHub Actions: Actions tab > latest "ReelHome build" >
Artifacts:
- `reelhome-debug-apk`: install on your phone (test ads only).
- `reelhome-release-apk`: release build.
- `reelhome-release-aab`: upload to Play Console (needs the upload key, see step 6).
- `unit-test-report`: test results.

Local build: install Android Studio, open the project folder, press Run. Or
`gradle testDebugUnitTest assembleDebug bundleRelease` with JDK 17 and Gradle 8.11.1.

## 2. Install on your phone
1. If an older ReelHome is your home app, switch back first:
   Settings > Apps > Choose default apps > Home app > One UI Home.
2. Uninstall older ReelHome / Launcher Lab builds.
3. Unzip `reelhome-debug-apk`, open `app-debug.apk` on the phone, allow "Install unknown apps".

## 3. Movie data (TMDB)
Configure TMDB_API_KEY as a secret on the deployed Cloudflare Worker. Check /health for keyConfigured and verify a catalog call. For a separate offline sample build, run gradle -PreelhomePreview=true assembleDebug.
Commercial use (an app with ads) needs TMDB's commercial terms.
Check this with TMDB before publishing.

## 4. AdMob
The app and unit IDs are in `gradle.properties`. Debug and preview builds use
[Google's demo units](https://developers.google.com/admob/android/test-ads).
The production build uses ReelHome's native, interstitial and rewarded units.

1. In [Privacy & messaging](https://admob.google.com/v2/privacymessaging/gdpr),
   select ReelHome (Android) for the European regulations message. Set the
   [privacy policy](https://reelhome-delta.vercel.app/privacy/), review the
   languages and consent choices, and [publish the message](https://support.google.com/admob/answer/10113207).
   A saved draft cannot be shown. A UMP `missing-form` error refers to this step.
2. For [app review](https://support.google.com/admob/answer/10037806), publish
   `com.reelhome.app` in a supported public store and link it to the existing
   ReelHome app in AdMob. GitHub downloads alone cannot qualify. List
   https://reelhome-delta.vercel.app/ as the developer website and verify
   [app-ads.txt](https://reelhome-delta.vercel.app/app-ads.txt) in AdMob.
   Check payment setup and app readiness. An ad load failure marked
   `app-not-approved` is independent of consent.
3. Android emulators are automatic test devices. For a physical phone use
   AdMob > Settings > Test devices. If testing programmatically in a local
   build, set `ADMOB_TEST_DEVICE_ID` to the SDK test ID from the
   `setTestDeviceIds` Logcat entry. Keep physical device IDs out of public
   releases. Never click a live ad to verify it.

In GitHub Actions run **ReelHome build** with **ad_check**. Leave **live**
off to test demo ads only. An optional **preview_run** can reuse an existing
preview APK from the same repository. With **live** on, the workflow builds
a fresh APK and also requests the configured units on a separate test emulator.
The production check requires a successful consent update and three load
callbacks. The demo check requires a native impression, an interstitial shown
after the fourth detail visit, and a rewarded ad that earns a reward. Inspect
`ad-test.txt` in the corresponding job artifacts for the individual outcomes.

## 5. Optional: public ad settings and admin dashboard (Supabase)
1. Create a Supabase project. Apply `backend/supabase/migrations/*.sql`.
2. Create a dashboard administrator as described in admin-dashboard/README.md. Android never signs in.
3. Secrets `SUPABASE_URL` and `SUPABASE_ANON_KEY` (Settings > API) on GitHub.
4. Dashboard: see `admin-dashboard/README.md` (deploys to Vercel).

## 6. Release signing (Play upload key)
Create once and keep the file and passwords somewhere safe (a password manager):
```
keytool -genkeypair -v -keystore upload.jks -alias reelhome -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 upload.jks > upload.b64
```
GitHub secrets: `KEYSTORE_BASE64` (contents of upload.b64), `KEYSTORE_PASSWORD`,
`KEY_ALIAS` (reelhome), `KEY_PASSWORD`. Enrol in Play App Signing when you upload.

## 7. Privacy policy
The deployed [privacy page](https://reelhome-delta.vercel.app/privacy/) comes
from `website-src/build.py`. Keep its URL consistent in the website, the app's
`PRIVACY_POLICY_URL`, the AdMob message and the store listing. The Markdown
draft in `docs/` is a separate reference.
