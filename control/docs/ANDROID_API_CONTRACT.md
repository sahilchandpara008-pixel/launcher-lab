# Android API contract (reelhome-control)

Base URL (baked into ReelHome 2.5.0 / versionCode 17):
`https://reelhome-control.help-raxmon.workers.dev/api/v1/android`

The Worker name `reelhome-control` and these routes must not change without updating the app.
This Worker serves only the routes below. It has no login, no admin routes, no HTML, no CAPTCHA and no redirects.

## GET /config

- `200`, `content-type: application/json; charset=utf-8`, `cache-control: public, max-age=60`, header `x-reelhome-revision`.
- Body is the published revision, canonical key order, at most 16384 bytes. Initial body (revision 1):

```json
{"schema":1,"package":"com.reelhome.app","ads":{"enabled":true,"native":true,"interstitial":true,"rewarded":true,"native_every_rows":4,"interstitial_every_details":4,"interstitial_min_interval_seconds":240,"max_interstitials_per_session":3,"rewarded_ad_free_minutes":120},"analytics_events":[],"meta_events":[]}
```

| Field | Type | Allowed |
|---|---|---|
| schema | number | exactly 1 |
| package | string | `com.reelhome.app` |
| ads.enabled / native / interstitial / rewarded | boolean | true/false (real JSON booleans) |
| ads.native_every_rows | integer | 3–100 |
| ads.interstitial_every_details | integer | 4–100 |
| ads.interstitial_min_interval_seconds | integer | 120–86400 |
| ads.max_interstitials_per_session | integer | 0–5 |
| ads.rewarded_ad_free_minutes | integer | 15–1440 |
| analytics_events | string[] | subset of the 26 event names, no duplicates |
| meta_events | string[] | subset of the 26 event names, no duplicates |

The dashboard refuses to save or publish anything outside these ranges, so the app never receives a file it would ignore.

- If the database is unavailable the Worker returns `503` JSON. It never invents a configuration; the app keeps its cached copy.
- Freshness: the Worker caches the published file for up to 30 s per server instance. The app checks on foreground at most once a minute and keeps ad settings for 24 hours.
- Rate limit: 120 requests/minute per network address (hashed in memory, never stored) → `429`.

## POST /events

Request (`content-type: application/json`, body ≤ 1024 bytes), exactly these 7 keys:

```json
{"schema":1,"package":"com.reelhome.app","version_code":17,"event":"share_tap","event_id":"<uuid>","event_time":1766400000,"consent":true}
```

| Check | Response |
|---|---|
| Accepted, new event_id | `202` (no body) |
| Same event_id seen before | `204` (no body, not counted again) |
| Not JSON, missing or extra key, wrong type, unknown event, bad UUID, event_time older than 7 days or more than 10 min ahead, consent not `true` | `400` JSON |
| Event not in the published `analytics_events`, or version_code below the minimum (default 17) | `403` JSON |
| Body over 1024 bytes | `413` JSON |
| Content type not JSON | `415` JSON |
| More than 60 events/minute from one address, or the daily event budget reached | `429` JSON |
| Database unavailable | `503` JSON |

What is stored: event name, version code, event time, receive time and the event_id (for de-duplication) for 48 hours by default, then deleted; plus a daily count per event and version. No IP address, device id, advertising id, user id or anything from the device is stored. These events are never forwarded to Meta.

Event names (exact, case-sensitive): see [EVENT_INVENTORY.md](EVENT_INVENTORY.md).

## GET /content (new, not used by 2.5.0)

Published featured rows, collections and banners, for a future build. Only items with `status = published` and inside their optional schedule are returned. `cache-control: public, max-age=300`.

```json
{
  "schema": 1,
  "package": "com.reelhome.app",
  "collections": [
    { "kind": "featured_movies", "slug": "weekend-picks", "title": "Weekend picks", "description": null,
      "items": [ { "tmdb_id": 27205, "media_type": "movie", "title": "Inception", "poster_path": "/abc.jpg" } ] }
  ],
  "banners": [
    { "title": "New this week", "subtitle": null, "tmdb_id": 1396, "media_type": "tv", "image_path": "/xyz.jpg", "action_url": "reelhome://title/tv/1396" }
  ]
}
```

`kind` is `featured_movies`, `featured_tv` or `collection`. Images are TMDB paths: load them through the existing proxy, e.g. `https://reelhome-api.help-raxmon.workers.dev/t/p/w342/abc.jpg`. `action_url` is `https://…` or `reelhome://…` or null. Treat unknown fields as additive (ignore them). See the Codex handover for how to adopt this.

## GET / and GET /health

`200 {"service":"reelhome-control","ok":true}`. Anything else is `404` JSON.

## Examples

```bash
curl -i https://reelhome-control.help-raxmon.workers.dev/api/v1/android/config

curl -i -X POST https://reelhome-control.help-raxmon.workers.dev/api/v1/android/events \
  -H 'content-type: application/json' \
  -d "{\"schema\":1,\"package\":\"com.reelhome.app\",\"version_code\":17,\"event\":\"share_tap\",\"event_id\":\"$(uuidgen | tr A-Z a-z)\",\"event_time\":$(date +%s),\"consent\":true}"
# 403 until share_tap is enabled and published in Event Manager
```
