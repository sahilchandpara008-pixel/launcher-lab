# Launcher Lab

A small Android launcher for learning how the "default home app" mechanism and
AdMob work. It is meant for your own device or the emulator.

## What it does

- Shows up as a home-screen option (HOME intent filter in the manifest).
- "Set as home app" opens Android's own "Set as default home app?" dialog (RoleManager).
- Lists your installed apps in a grid and opens them on tap.
- Shows a sample content feed (invented titles, placeholder cards).
- Three AdMob formats:
  - banner at the bottom of the home screen
  - interstitial on every 3rd feed-card tap
  - rewarded ad to unlock the two locked feed cards
- "Home settings" opens the system screen where you switch back.

## Get the APK without installing anything (GitHub Actions)

1. Open the repo on GitHub and go to the **Actions** tab.
2. Open the latest "Build APK and AAB" run (or press **Run workflow**).
3. When it is green, download the **apk** artifact (and **aab** if you need it).
4. Unzip it. Send `app-debug.apk` to your phone and install it
   (allow "Install unknown apps" for the app you open it with).

Files produced:

| File | Use |
|---|---|
| `app-debug.apk` | Install on your own phone. Easiest one to use. |
| `app-release.apk` | Same app, release build. |
| `app-release.aab` | Play Console upload format. It cannot be installed on a phone directly. |

## Connect your own AdMob account

Do these in order. Step 4 matters: it keeps your account safe.

1. Create an account at https://admob.google.com and finish the payment profile.
2. Apps > Add app > Android > "Is the app listed on a supported app store?" > **No**.
   Name it and copy the **App ID** (it contains a `~`).
3. Inside that app, create three ad units: **Banner**, **Interstitial**, **Rewarded**.
   Copy each **ad unit ID** (they contain a `/`).
4. Register your phone as a test device, so your own units show test ads on it:
   - AdMob > Settings > Test devices > Add test device, using your phone's
     advertising ID (Android Settings > Google > Ads), **or**
   - run the app once from Android Studio, find the Logcat line that says
     `setTestDeviceIds(Arrays.asList("..."))`, and copy that hash into
     `ADMOB_TEST_DEVICE_ID`.
5. Open `gradle.properties` (you can edit it on GitHub in the browser) and fill in:

   ```
   ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
   ADMOB_BANNER_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
   ADMOB_INTERSTITIAL_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
   ADMOB_REWARDED_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
   ADMOB_TEST_DEVICE_ID=
   ```

6. Commit. The build runs again and gives you a new APK wired to your account.

New ad units can take up to a few hours before they return ads.

Do not view or tap live ads from your own account on your own phone. AdMob
counts that as invalid traffic and suspends accounts for it. A registered test
device shows ads labelled "Test Ad", which are safe to tap.

## Release signing (only needed for a real release key)

Without a key, release builds are signed with a debug key. They install fine on
your phone, but the Play Console does not accept a debug-signed AAB.

Create a key once and keep the file and passwords safe:

```
keytool -genkeypair -v -keystore release.jks -alias launcherlab \
  -keyalg RSA -keysize 2048 -validity 10000
```

Local build: create `keystore.properties` next to `settings.gradle.kts`:

```
storeFile=release.jks
storePassword=...
keyAlias=launcherlab
keyPassword=...
```

GitHub build: add four repository secrets (Settings > Secrets and variables > Actions):
`KEYSTORE_BASE64` (output of `base64 -w0 release.jks`), `KEYSTORE_PASSWORD`,
`KEY_ALIAS`, `KEY_PASSWORD`.

## Build on your computer instead

1. Install Android Studio and open this folder.
2. Wait for the Gradle sync, then press Run.

## Switch back to your normal home screen

- In the app: tap "Home settings" and pick your usual home app.
- Samsung: Settings > Apps > Choose default apps > Home app > One UI Home.
- Pixel / stock: Settings > Apps > Default apps > Home app.
- Uninstalling Launcher Lab also restores the previous home app.

## Where to look in the code

| File | What to read it for |
|---|---|
| `app/src/main/AndroidManifest.xml` | HOME intent filter, `<queries>` block, AdMob app ID |
| `app/build.gradle.kts` | How the AdMob IDs and the signing key are wired in |
| `HomeActivity.kt` > `requestHomeRole()` | Requesting the home role |
| `HomeActivity.kt` > `loadApps()` / `launchApp()` | Listing and opening installed apps |
| `HomeActivity.kt` > `setUpAds()` and below | Banner, interstitial, rewarded |
| `res/layout/activity_home.xml` | Screen layout and the banner view |

## If this ever goes beyond your own phone

The store listing has to say plainly that the app is a launcher, the Data safety
form has to declare what the ads SDK collects, and the content has to be yours
or licensed.
