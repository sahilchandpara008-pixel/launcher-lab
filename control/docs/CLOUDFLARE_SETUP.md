# Cloudflare setup (one time)

Everything runs on the **Workers Free** plan in your existing Cloudflare account whose workers.dev
subdomain is `help-raxmon` (the account that already runs `reelhome-api`). Do not create a new account.
Nothing in this setup needs a paid plan, a domain purchase or a payment.

| Resource | Name | Purpose |
|---|---|---|
| Worker | `reelhome-control` | Public Android API (`/api/v1/android/*`). Name is baked into the app. |
| Worker | `reelhome-admin` | Private dashboard + admin API, behind Cloudflare Access |
| D1 database | `reelhome-admin-db` | Shared by both Workers |
| Preview | `reelhome-control-preview`, `reelhome-admin-preview`, `reelhome-admin-db-preview` | Same code, separate data |
| Existing Worker | `reelhome-api` (TMDB proxy) | **Not touched.** The dashboard only calls it for title search. |

## 1. API token for GitHub Actions

Cloudflare dashboard (help-raxmon account) → My Profile → API Tokens → Create Token → **Edit Cloudflare Workers** template, then add:

- Account → **D1** → Edit
- Account → Account Settings → Read
- Account Resources: only the help-raxmon account. Zone resources: none needed.

Copy the token once. In GitHub → repository → Settings → Secrets and variables → Actions:

| Kind | Name | Value |
|---|---|---|
| Secret | `CLOUDFLARE_API_TOKEN` | the token |
| Secret | `CLOUDFLARE_ACCOUNT_ID` | Account ID (Workers & Pages overview, right side) |
| Variable | `OWNER_EMAILS` | your sign-in email, comma separated if more than one |
| Variable | `WORKERS_SUBDOMAIN` | `help-raxmon` (optional; that is the default) |

Do not paste the token into chat or into any file in the repository.

## 2. First deploy (locked)

GitHub → Actions → **ReelHome control (Cloudflare)** → Run workflow → target **preview**, then again with **production**.
Without Access settings the admin Worker deploys **locked**: every request gets "Cloudflare Access is not configured".
The Android API works straight away and serves revision 1 (the initial JSON).

The workflow also creates the D1 database (if missing), applies migrations, and creates the
`CREDENTIALS_KEY` secret (32 random bytes) if it does not exist. The key is generated inside the runner and never printed.

## 3. Cloudflare Access (Zero Trust Free)

1. Cloudflare dashboard → **Zero Trust**. If it is your first time, pick a team name and the **Free** plan (up to 50 users, $0). If Cloudflare asks for a card for the free plan, that is your decision; nothing in this project needs a paid plan.
2. Workers & Pages → **reelhome-admin** → Settings → Domains & Routes → workers.dev → **Enable Cloudflare Access**. Also turn off "Preview URLs" if it shows as on.
3. Open **Manage Cloudflare Access** for that application. Check the policy: **Include → Emails → your email only** (add other administrators here later). Remove "Everyone" or wide rules if present.
4. Copy from the application page: **Application Audience (AUD) tag**. Copy from Zero Trust → Settings → Custom pages (or the login URL): your **team domain**, e.g. `yourteam.cloudflareaccess.com`.
5. GitHub → Settings → Environments → **production** → Environment variables: `ACCESS_AUD` = the AUD tag, `ACCESS_TEAM_DOMAIN` = the team domain. Repeat steps 2–5 for **reelhome-admin-preview** in the **preview** environment (its AUD is different).
6. Run the workflow again for that target. Open `https://reelhome-admin.help-raxmon.workers.dev`, sign in with the one-time PIN Access emails you, and you are in as Owner.

The Worker verifies the Access token itself on every request (signature, issuer, audience, expiry). If Access were
turned off by mistake, requests would still be refused because they would carry no valid token.

## 4. Things to leave alone

- Do not enable Access on `reelhome-control`: the app must reach it without a login.
- Do not rename either Worker.
- Do not delete `reelhome-api`.

## Free-tier usage estimate

Assumptions: the app reads the config ~4 times per daily user; 40 % of users opt in to usage counts; with the
recommended 7 events an opted-in user sends ~5 events/day (all 26 events: ~30/day). Each accepted event writes
3 D1 rows (insert, daily count, later delete).

| Daily users | reelhome-control requests/day (7 events / all 26) | D1 rows written/day (7 / all 26) | Fits free? |
|---|---|---|---|
| 1,000 | 6,000 / 16,000 | 6,000 / 36,000 | Yes |
| 5,000 | 30,000 / 80,000 | 30,000 / 45,000 (capped by the 15,000-event daily budget) | control alone: yes |
| 10,000 | 60,000 / 160,000 | 60,000 / 45,000 (capped) | 7 events: yes; all 26: no (request limit) |

Free limits: 100,000 Worker requests/day **for the whole account**, D1 5 M rows read and 100 k rows written/day.
The admin dashboard itself uses a few thousand requests a day at most.

**Important:** the existing `reelhome-api` TMDB proxy shares the same 100,000 requests/day. A browsing session
makes many movie API calls, so somewhere around 2,000–5,000 daily users the account as a whole is likely to hit
the request limit before `reelhome-control` does. When that happens Cloudflare returns errors for the rest of the
UTC day; it does not charge you. Moving to Workers Paid ($5/month) is your decision and is never done automatically.
The daily event budget (General Settings) returns 429 once reached, protecting the D1 write limit.
