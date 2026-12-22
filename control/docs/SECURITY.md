# Security report

## Access

- `reelhome-admin` is protected twice: Cloudflare Access at the edge, and the Worker itself verifies the
  `Cf-Access-Jwt-Assertion` token on **every** request, including static files (`run_worker_first`): RS256
  signature against the team's JWKS, issuer `https://<team>.cloudflareaccess.com`, audience = AUD tag, expiry
  (60 s clock tolerance). Missing configuration fails closed (503); no or bad token → 401.
- Authorisation is server-side: `OWNER_EMAILS` → Owner; otherwise an active row in `admins`; otherwise 403.
  Every API route checks a permission (RBAC: Owner, Administrator, Marketing manager, Viewer).
- No administrator passwords exist. Sign-out uses Access logout.
- workers.dev preview URLs are disabled for both Workers. Direct calls to `reelhome-admin.*.workers.dev` without
  an Access token are refused by the Worker even if Access were misconfigured.
- `reelhome-control` (public) contains no admin route and no secret; it only reads published configuration and writes events.

## Request protection

- CSRF: state-changing admin calls require `x-reelhome-admin: 1`, `application/json`, and a same-origin `Origin`.
- Rate limits (Workers Rate Limiting binding): admin 120/min per admin; events 60/min and config 120/min per network address. Addresses are hashed with a salt in memory for the limiter only, never stored or logged.
- Daily event budget (default 15,000) returns 429 to protect the D1 write limit.
- Strict input validation everywhere; unknown fields rejected on the Android events API; config validated against the app's own ranges; banner links limited to `https://` and `reelhome://`; CSV cells starting with `= + - @` are neutralised.
- Headers: CSP (`default-src 'self'`, no inline scripts, `frame-ancestors 'none'`), HSTS, nosniff, `Referrer-Policy: no-referrer`, COOP, Permissions-Policy. Dashboard responses are `no-store` except hashed assets.

## Credentials

- Entered only through write-only dashboard forms (Owner only). Never accepted in chat, never in git.
- Encrypted with **AES-256-GCM** in the Worker. Key: Worker secret `CREDENTIALS_KEY` (32 random bytes, created by the deploy workflow, never printed). Fresh 96-bit random IV per write. The credential id is bound as additional authenticated data.
- D1 stores ciphertext, IV, key id and a mask (last 4 characters). Decryption happens only server-side when calling Meta or Google.
- Never returned in any API response, never in local/session storage, never in logs or audit entries (tested).
- Tokens are sent to Meta in the `Authorization` header, never in URLs. Error messages are scrubbed of tokens.
- Replace / Remove per credential; Meta Disconnect deletes all Meta tokens.
- **Key rotation**: set the new key as `CREDENTIALS_KEY` with a new `CREDENTIALS_KEY_ID` (var), put the old one in `CREDENTIALS_KEY_PREVIOUS` + `CREDENTIALS_KEY_PREVIOUS_ID`, deploy, press System → Integration Settings → Rotate encryption key, then remove the previous key.
- AdMob OAuth: `state` is single-use, bound to the signed-in admin, valid 10 minutes.

## Privacy

- First-party events carry no identifiers. Raw events are deleted after 48 h (configurable); only daily counts remain.
- Nothing from the app is forwarded to Meta. Conversions API is limited to administrator test events with a test event code.
- Remote settings cannot override consent: the app only sends when the user agreed.
- Live Activity shows event name, version and times only.

## Audit

Every change (config drafts, publish, rollback, emergency switch, settings, credentials, Meta/AdMob actions,
content, admins) is written to `audit_logs` with actor, role, target and a summary without secret values.
Kept 365 days by default. CSV export.

## Residual risks and recommendations

- Anyone in the Access policy with a valid email can reach the sign-in; keep the policy to named emails.
- Owners can see masked credential tails and replace tokens; protect the owner email account with 2FA.
- The isolate caches (30 s) mean a published change can take up to ~30 s to reach every Cloudflare instance.
- The CSP allows inline styles (needed by the chart library); scripts remain same-origin only.
- `jose` is the only runtime dependency of the Workers; keep it updated.
