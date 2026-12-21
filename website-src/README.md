# ReelHome website source

The public site at https://reelhome-delta.vercel.app is generated from this folder into `../website/`,
which the Vercel project `reelhome` serves as static files (root directory `website`, no build step).
Vercel deploys automatically on every push to `main`.

## Edit and publish
1. Change `build.py` (site settings, layout, assets), `content.py` (page text) or `static/` (CSS, JS, fonts).
2. Run `python3 website-src/build.py` from the repository root (needs Pillow).
3. Commit both `website-src/` and the regenerated `website/`, then push to `main`.

Don't edit files in `website/` by hand: the next build replaces them.

## Release state (install buttons on every page)
All install links come from three settings near the top of `build.py`:

| Setting | Values |
|---|---|
| `RELEASE_STATE` | `"coming_soon"` (default, button inactive), `"open_testing"`, or `"production"` |
| `OPEN_TESTING_URL` | The exact opt-in link from Play Console > Test and release > Testing > Open testing. Only used in `open_testing`. Leave `""` until the track is live. |
| `PLAY_STORE_URL` | `https://play.google.com/store/apps/details?id=com.reelhome.app` (production) |

**Activate Early Access (one time, once the open test is live):**
1. In `build.py` set `RELEASE_STATE = "open_testing"` and paste the link into `OPEN_TESTING_URL = "..."`.
2. Run `python3 website-src/build.py`, commit `website-src/` and `website/`, push to `main`.

The build stops with an error if `open_testing` is chosen without a `https://play.google.com/` link.
Links are used exactly as written: the site never adds campaign parameters to them.

**After the public listing is live:** set `RELEASE_STATE = "production"`, rebuild, commit, push.
Optional: save Google's official "Get it on Google Play" badge as `website-src/static/google-play-badge.png`
(from Google's Partner Marketing Hub) to use it in the header instead of a text button.

**Preview a state locally without changing the file:**
`REELHOME_OUT=/tmp/preview REELHOME_RELEASE_STATE=production python3 website-src/build.py`

## Campaign links
Paid traffic should land on `/download/` with ordinary UTM parameters, for example
`https://reelhome-delta.vercel.app/download/?utm_source=meta&utm_medium=paid_social&utm_campaign=reelhome_early_access`.
The page keeps the canonical URL `/download/`, sets no cookies, and its scripts never read the query string.
Do not add Meta Pixel, Conversions API or other tracking without first updating the Privacy and Cookie policies
and the app's Play Data safety form.

## Facts to keep in sync with the app
The policies describe ReelHome 2.4.1. Update `content.py` when the app changes permissions, SDKs,
ad placements or limits (`monetization/AdsManager.kt`), Profile labels, or the Worker's cache times
(`backend/tmdb-proxy/worker.js`). `app-ads.txt` is generated from `ADMOB_PUBLISHER` in `build.py`.
