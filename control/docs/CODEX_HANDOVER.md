# Handover for Codex (Android)

No credentials are included here. Do not add any to the app or the repository.

## Backend that now exists (no Android change required)

- `reelhome-control` Worker at `https://reelhome-control.help-raxmon.workers.dev` implements exactly the
  contract the app already uses (`RemoteRules.kt`, `AdPolicyLoader.kt`, `Usage.kt`). Details: `control/docs/ANDROID_API_CONTRACT.md`.
  - `GET /api/v1/android/config`: 200 JSON, ≤ 16 KB, same keys/types/ranges as `parseRules`. Never redirects. Returns 503 JSON (not a made-up config) if storage fails, so keep the cached copy on non-200.
  - `POST /api/v1/android/events`: the 7-key body from `eventBody()`. 202 accepted, 204 duplicate event_id, 400 invalid, 403 event disabled or version below `min_event_version_code` (17 by default; the owner raises it in Release Information), 413, 415, 429. Do not retry 4xx. Not forwarded to Meta.
  - Admin publishes new revisions; the server caches up to 30 s.
- Event names are the 26 in `Action` (see `control/docs/EVENT_INVENTORY.md`). If you add, rename or remove an event, tell the owner: the server rejects unknown names with 400, and `control/src/shared/events.ts` plus `migrations/` must be updated in the same release.
- Do not change `API_ROOT`, the Worker name or the paths.

## Optional new endpoint for a future build

`GET /api/v1/android/content` returns published featured movie/TV rows, collections and banners
(TMDB references only). Suggested adoption, behind a remote flag or a version check:

1. Fetch on Home load at most every 15 minutes, `callTimeout` 6 s, no redirects, require 200 + JSON.
2. Parse leniently: ignore unknown fields; skip items with missing `tmdb_id`/`media_type`.
3. Load images through `https://reelhome-api.help-raxmon.workers.dev/t/p/<size><path>`.
4. Open titles with the existing details route; allow `action_url` only for `reelhome://` and `https://`.
5. On any failure show the normal TMDB rows. No ads inside banners.
6. If you add a feature flag for this, tell the owner first: a new key in the config file would be rejected by
   both the current app (strict parser) and the server validator, so it needs a coordinated `schema` change.

## Meta SDK

The dashboard shows version 17 as having no active Meta SDK. Your 2.5.1 (18) work enables the SDK when
`META_APP_ID` and `META_CLIENT_TOKEN` are provided at build time. When you ship that build:

- Take the App ID and Client Token from GitHub secrets only. The dashboard stores the App ID for reference but never sends it to the app.
- `meta_events` from the config and the user's consent gate sending, as implemented in `Campaign.kt`.
- Tell the owner the versionCode, so the dashboard's Meta pages can be updated from "not in v17" to the real status. I did not verify 2.5.1.

## What I did not touch

Android sources, Gradle files, signing, `build.yml`, `catalog.yml`, `ad-formats.yml`, releases and the website.
The old Next.js/Supabase dashboard moved to `archive/` and its workflow was removed.
