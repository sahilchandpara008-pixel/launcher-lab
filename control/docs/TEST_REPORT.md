# Test report

Run: 22 December 2026, in the build sandbox. **All results below are local or mocked. Nothing here is a verified live integration.**

| Suite | Where it ran | Result |
|---|---|---|
| TypeScript type-check (Workers + dashboard) | local | pass |
| Unit tests (`test/unit.test.ts`): config ranges and canonical JSON, 26 events, AES-GCM, masking, scrubbing | local (vitest) | 23/23 pass |
| End-to-end (`test/e2e.mjs`): both Workers in real workerd via `wrangler dev`, local D1, test-only Access signing key, local mock of Meta Graph API | local | 80/80 pass |
| Dashboard screenshots (`test/screens.mjs`): 8 pages desktop, mobile, light theme; no console errors | local, Chrome | pass |
| Deploy dry-run (`wrangler deploy --dry-run`) for both Workers | local | pass (admin 139 KiB, public 14 KiB) |

## End-to-end checks

### Backend

- ✅ D1 migrations apply cleanly to an empty database
- ✅ scheduled job (queue + cleanup) runs without error — 200

### Android API

- ✅ GET config returns 200 — 200
- ✅ GET config content-type is application/json — application/json; charset=utf-8
- ✅ GET config body equals the initial JSON byte for byte — 311 bytes
- ✅ GET config has no redirect, HTML or login
- ✅ booleans are JSON booleans and limits are integers
- ✅ POST to config is refused (405)
- ✅ event for a disabled event returns 403 — 403
- ✅ valid consented event returns 202 — 202
- ✅ same event_id again returns 204 (duplicate) — 204
- ✅ unexpected field returns 400
- ✅ missing field returns 400
- ✅ consent false returns 400
- ✅ unknown event returns 400
- ✅ bad event_id returns 400
- ✅ event time in the future returns 400
- ✅ string version_code returns 400
- ✅ version older than the minimum returns 403
- ✅ valid but not-enabled event returns 403
- ✅ body over 1 KB returns 413 — 413
- ✅ invalid JSON returns 400
- ✅ wrong content type returns 415

### Security

- ✅ public Worker exposes no admin routes — 404
- ✅ admin API without Access token returns 401 — 401
- ✅ dashboard HTML without Access token is refused — 401
- ✅ token signed by another key is rejected
- ✅ token with wrong audience is rejected
- ✅ token with wrong issuer is rejected
- ✅ expired token is rejected
- ✅ valid token for a non-admin email returns 403
- ✅ owner from OWNER_EMAILS gets OWNER role — OWNER
- ✅ dashboard sends CSP and frame-ancestors none
- ✅ state change without the dashboard header is blocked (CSRF)
- ✅ state change from another origin is blocked
- ✅ event rate limit returns 429 after 60 per minute per address — 84 of 130 limited

### Admin

- ✅ dashboard HTML is served to an authenticated owner
- ✅ owner can add administrators
- ✅ health check: D1 ok
- ✅ health check: service binding reaches the Android config — 200 JSON, 347 bytes, revision 2
- ✅ health check: encryption key loaded

### Roles (RBAC)

- ✅ viewer can read the overview
- ✅ viewer cannot publish
- ✅ marketing manager cannot store credentials
- ✅ administrator cannot manage admins
- ✅ viewer cannot read audit logs
- ✅ viewer cannot edit content

### Remote configuration

- ✅ draft outside the app's ranges is rejected
- ✅ administrator saves a valid draft
- ✅ draft is not visible to the app before publishing
- ✅ publishing over a stale revision returns 409
- ✅ publish creates revision 2 — 2
- ✅ app sees the published change within the 30 s cache window
- ✅ emergency ads-off publishes immediately
- ✅ rollback to revision 1 republishes the initial config — live revision 4

### Analytics

- ✅ overview counts accepted events once (duplicate ignored) — total=2 activations=1
- ✅ live activity lists events without ids or addresses
- ✅ analytics CSV export — 2 rows
- ✅ invalid custom range returns 400

### Credentials

- ✅ owner stores a token
- ✅ credential list never contains the token
- ✅ no API response contains the token
- ✅ D1 holds only ciphertext (no plaintext token)
- ✅ audit log records the change without the value
- ✅ malformed test event code is rejected

### Meta (mock Graph API)

- ✅ test event refused without a test event code
- ✅ fake conversion names (Purchase) are refused
- ✅ test event delivered through the Conversions API (mock) — Meta accepted 1 event(s).
- ✅ token sent in the Authorization header, not the URL
- ✅ payload has test_event_code, event_id, event_time, action_source
- ✅ expired token is detected and reported without the token — Token expired or revoked. Replace the Conversions API token.
- ✅ campaign insights read and normalised (mock)
- ✅ campaign reporting uses GET only (no writes)
- ✅ test connection reports dataset and ad account (mock)
- ✅ disconnect removes Meta tokens

### AdMob

- ✅ AdMob report shows not-connected instead of numbers — AdMob reporting is off. Connect AdMob with OAuth and turn it on.
- ✅ invalid OAuth client id rejected

### Content

- ✅ draft collection is not served to the app
- ✅ published collection is served with its titles
- ✅ banner link must be https:// or reelhome://

## Not verified (needs your accounts or production)

| Item | Status | Why |
|---|---|---|
| Deployment to the help-raxmon Cloudflare account | **Not done** | Needs `CLOUDFLARE_API_TOKEN` / `CLOUDFLARE_ACCOUNT_ID` in GitHub; this session cannot reach that account |
| Cloudflare Access sign-in with real JWKS | **Not verified live** | Tested with a local signing key using the same verification code path |
| `reelhome-api` health and TMDB search from the dashboard | **Not verified** | The sandbox cannot reach workers.dev; code calls `/health` and `/3/search/multi` with `X-ReelHome: 1` |
| Meta Conversions API test event in Events Manager | **Not verified live** | Tested against a mock; needs your dataset, token and test code |
| Meta Marketing API campaign insights | **Not verified live** | Tested against a mock response |
| AdMob OAuth and Reporting API | **Not verified live** | Needs your Google OAuth client and the AdMob owner account |
| Rate limiting on Cloudflare's edge | **Not verified live** | Verified with the local simulator (83/130 limited) |
| Android app against the deployed endpoint | **Not verified** | Endpoint not deployed yet; contract matches `RemoteRules.kt`/`Usage.kt` byte for byte locally |

## After deployment, check

1. `curl -i https://reelhome-control.help-raxmon.workers.dev/api/v1/android/config` → 200, `application/json`, the initial JSON.
2. Open the admin URL in a private window → Access sign-in appears; `curl -i https://reelhome-admin.help-raxmon.workers.dev/api/admin/me` → not 200.
3. Dashboard → System → API Health → Run checks → all Working.
4. Meta → Test Events → Send Test Event → visible in Events Manager → Test events.
5. On a phone with 2.5.0: enable one event, publish, open the app, agree to share counts, trigger it → appears in Live Activity.
