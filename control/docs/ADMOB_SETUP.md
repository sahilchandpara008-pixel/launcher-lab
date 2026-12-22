# AdMob setup

## IDs (read-only in the dashboard; changing them needs a new Android build)

| | ID |
|---|---|
| Publisher | `pub-2912525931713146` |
| App | `ca-app-pub-2912525931713146~4309411406` |
| Native | `ca-app-pub-2912525931713146/4178704414` |
| Interstitial | `ca-app-pub-2912525931713146/3033143700` |
| Rewarded | `ca-app-pub-2912525931713146/7431553719` |
| app-ads.txt | `google.com, pub-2912525931713146, DIRECT, f08c47fec0942fa0` |

Debug builds always use Google test units; these IDs are release-only.

## Remote ad settings

Monetisation → **Ad Frequency** / Application → **Remote Configuration** edit the `ads` block of the Android
config. **Emergency: all ads off** publishes `ads.enabled = false` immediately (type `ADS OFF` to confirm).
The dashboard never puts ads on the home screen, at startup or over other apps; those are fixed in the app.

## Connect reporting (official AdMob API, read only)

Use the Google account that owns `pub-2912525931713146` (not the other AdMob account in your browser).

1. Google Cloud Console → create or pick a project → APIs & Services → Library → **AdMob API** → Enable.
2. OAuth consent screen → External (or Internal for Workspace) → add your email as a test user → **Publish app**. In Testing mode Google expires refresh tokens after 7 days.
3. Credentials → Create credentials → OAuth client ID → **Web application**. Authorised redirect URI: copy it from Dashboard → AdMob Overview (it is `https://reelhome-admin.help-raxmon.workers.dev/api/admin/admob/oauth/callback`).
4. Dashboard → AdMob Overview: paste the **client ID** → Save. Secure credentials → **Google OAuth client secret** → Add.
5. **Connect AdMob** → sign in with the AdMob owner account → allow read access. You return to the dashboard; the refresh token is stored encrypted.
6. Turn on **Reporting**. Earnings, requests, match rate, impressions, show rate, CTR and eCPM appear per day and ad unit, with CSV export. Reports are cached 30 minutes.

## Diagnostics checklist (Monetisation → Ad Diagnostics)

A manual record of what you confirmed in AdMob. The dashboard does not publish consent messages or change Google settings.

- **UMP error 3** ("no form"): AdMob → Privacy & messaging → create and **publish** European regulations and US state regulations messages for ReelHome.
- **Limited ad serving / Requires review**: normal for new apps. Link the Play listing in AdMob (App settings → Add store) once it is public; serving improves after review.
- **Native "app not approved"**: same cause as above.
- **Interstitial / rewarded "no fill"**: normal with low traffic and before approval. Do not click your own ads.
- **app-ads.txt**: AdMob reads it from the developer website listed on Google Play. The website already serves the line above at `/app-ads.txt`.
