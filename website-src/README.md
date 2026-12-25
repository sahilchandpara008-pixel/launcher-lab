# ReelHome website source

The public site at https://reelhome-delta.vercel.app is generated from this folder into `../website/`,
which the Vercel project `reelhome` serves as static files (root directory `website`, no build step).
Vercel deploys automatically on every push to `main`.

## Edit and publish
1. Change `build.py` (site settings, layout, assets), `content.py` (page text) or `static/` (CSS, JS, fonts).
2. Run `python3 website-src/build.py` from the repository root (needs Pillow).
3. Commit both `website-src/` and the regenerated `website/`, then push to `main`.

Don't edit files in `website/` by hand: the next build replaces them.

## Google Play buttons and release state

The app is in open testing and every button points to
`https://play.google.com/store/apps/details?id=com.reelhome.app` (`RELEASE_STATE = "open_testing"` in `build.py`).
Set `"production"` after the full release. The official badge is embedded from Google's badge address (`BADGE_SRC`).
Each button carries `data-play="<location>"`, which becomes the `button_location` event parameter.

## Campaign links and measurement

Only the exact pair `utm_source=meta&utm_campaign=reelhome_launcher` changes the Play link: `static/site.js`
adds it as the encoded `referrer` and keeps it on internal links. No other parameter is forwarded.
Example: `https://reelhome-delta.vercel.app/?utm_source=meta&utm_campaign=reelhome_launcher`.

The Meta Pixel loads only after Allow, only on the production host, and never with Global Privacy Control.
Events: PageView, ViewContent (download page), GooglePlayRedirect, ScreenshotView, FeatureView, LauncherInfoView.

## Facts to keep in sync with the app
The policies describe ReelHome 2.5.1. Update `content.py` when the app changes permissions, SDKs,
ad placements or limits (`monetization/AdsManager.kt`), Profile labels, or the Worker's cache times
(`backend/tmdb-proxy/worker.js`). `app-ads.txt` is generated from `ADMOB_PUBLISHER` in `build.py`.
- Personal-information check: `build.py` runs `check_public.py` and fails if a personal identifier would be published. The same checks apply to the privacy notice and all other pages.
