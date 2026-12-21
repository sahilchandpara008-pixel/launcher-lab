# ReelHome website source

The public site at https://reelhome-delta.vercel.app is generated from this folder into `../website/`,
which the Vercel project `reelhome` serves as static files (root directory `website`, no build step).
Vercel deploys automatically on every push to `main`.

## Edit and publish
1. Change `build.py` (site settings, layout, assets), `content.py` (page text) or `static/` (CSS, JS, fonts).
2. Run `python3 website-src/build.py` from the repository root (needs Pillow).
3. Commit both `website-src/` and the regenerated `website/`, then push to `main`.

Don't edit files in `website/` by hand: the next build replaces them.
Don't put `[skip ci]` in a commit message that should reach the website, because Vercel skips those commits.

## After the Google Play listing is live (the one change)
1. In `build.py`, set `PLAY_STORE_PUBLISHED = True`.
2. Optional: download the official "Get it on Google Play" badge from Google's Partner Marketing Hub
   and save it as `website-src/static/google-play-badge.png`. Without it, the site shows a text button.
3. Rebuild, commit and push. Every "Coming soon to Google Play" label becomes a link to
   https://play.google.com/store/apps/details?id=com.reelhome.app

## Facts to keep in sync with the app
The policies describe ReelHome 2.4.1. Update `content.py` when the app changes permissions, SDKs,
ad placements or limits (`monetization/AdsManager.kt`), Profile labels, or the Worker's cache times
(`backend/tmdb-proxy/worker.js`). `app-ads.txt` is generated from `ADMOB_PUBLISHER` in `build.py`.
