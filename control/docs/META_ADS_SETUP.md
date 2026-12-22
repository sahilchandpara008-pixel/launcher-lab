# Meta Ads setup

Dashboard → Marketing → **Meta Ads Integration**. All IDs go in the form; all tokens go in the
**Secure credentials** fields (Owner only). Never paste a token into chat, email or GitHub.

## The pieces (and which ReelHome uses today)

| Piece | What it is | ReelHome today |
|---|---|---|
| Pixel | JavaScript on a website | **Not installed.** The website says it does not track visitors. |
| Dataset | Where Meta stores events from pixel, app and server | Create one for Conversions API tests |
| Meta App ID | Identifies a Meta app; needed by the Android SDK | Not built into version 17 |
| Client Token | Second value the Android SDK needs | Not built into version 17. Codex adds it from GitHub secrets, never via this dashboard |
| Android SDK | Sends app events from the phone | **Not active in version 17** |
| Conversions API | Server → dataset, with a dataset access token | Test events only, sent by an admin |
| Marketing API | Reads campaign results | Read-only, with a separate token |

## Step by step

1. **Business Portfolio ID**: Meta Business Suite → Settings → Business info.
2. **Ad Account ID**: Ads Manager URL `act=` number (digits only).
3. **Dataset ID**: Events Manager → Connect data sources → Web (or use an existing dataset) → the ID under its name. The **Pixel ID** is usually the same number.
4. **Conversions API access token**: Events Manager → the dataset → Settings → Conversions API → **Generate access token**. In the dashboard: Secure credentials → Conversions API access token → Add → paste → Save securely.
5. **Test event code**: Events Manager → the dataset → **Test events** → copy the code (e.g. `TEST12345`) → Secure credentials → Test event code.
6. **Marketing API token (read only)**: Business Settings → Users → System users → Add (Employee) → Assign assets: the ad account with **View performance** → Generate token with the **ads_read** permission only. Paste into Secure credentials → Marketing API token. Set an expiry you are comfortable with; replace it before it ends.
7. Turn on the **Meta integration**, **Conversions API** and **Campaign reporting** switches → **Save** → **Test Connection**.
8. Test Events tab → choose e.g. ViewContent → **Send Test Event** → it appears within seconds in Events Manager → Test events.
9. Campaign Reporting tab: pick a date range; Refresh from Meta; CSV export.

## What is deliberately impossible

- No public endpoint forwards events to your dataset. Only an administrator's test can reach it.
- Purchase, registration, subscription and install events cannot be sent.
- App usage events are never forwarded to Meta by the server.
- Production Conversions API delivery is blocked: it needs an authorised source (none exists) and the privacy checklist.
- The dashboard cannot create campaigns, ads or audiences, change budgets or spend money (it only uses GET for reporting).

## Errors you might see

- *Token expired or revoked*: Meta error 190. Generate a new token and Replace it.
- *Dataset ID or token is missing*: fill both, Save, retry.
- Rate limits / Meta outages are retried automatically: 1 min, 5 min, 30 min, 2 h, 12 h; then marked failed (Conversions API tab → Retry or Cancel).

## Graph API version

Default `v26.0` (released 29 July 2026). Meta released another version in November 2026; switch the
dropdown when you have checked it in Meta's changelog. Each version is supported for about two years.
