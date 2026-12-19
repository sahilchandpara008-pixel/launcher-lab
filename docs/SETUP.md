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
Without a key the app runs in demo mode with clearly labelled sample titles.
1. Create an account at themoviedb.org > Settings > API > request an API key.
2. GitHub repo > Settings > Secrets and variables > Actions > New secret
   `TMDB_API_KEY` = your v3 key (or v4 read-access token).
3. Push any change (or re-run the workflow). The new APK shows real movies.
Commercial use (an app with ads or subscriptions) needs TMDB's commercial terms.
Check this with TMDB before publishing.

## 4. AdMob
App and ad unit IDs are in `gradle.properties`. Debug builds always use Google's
test units; release builds use yours.
1. AdMob > Settings > Test devices > add your phone's advertising ID.
2. Add the same ID as GitHub secret `ADMOB_TEST_DEVICE_ID`.
3. Fill in AdMob payments, and after publishing link the app to its Play listing
   and host `app-ads.txt` on your developer website.

## 5. Optional: cloud sync and admin dashboard (Supabase)
1. Create a Supabase project. Apply `backend/supabase/migrations/*.sql`.
2. Authentication > Providers > enable anonymous sign-ins.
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

## 7. Premium subscription
Play Console > Monetise > Subscriptions > create `reelhome_premium` with a base plan.
Until it exists the app shows "Premium isn't available yet."

## 8. Privacy policy
Publish `docs/PRIVACY_POLICY.md` (after filling in the bracketed details) at
https://reelhome-delta.vercel.app/privacy/, or set `PRIVACY_POLICY_URL` to wherever you host it.
