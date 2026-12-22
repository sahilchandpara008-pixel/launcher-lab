# Admin setup and daily use

URL (after deployment): `https://reelhome-admin.help-raxmon.workers.dev`
Preview: `https://reelhome-admin-preview.help-raxmon.workers.dev`

## Signing in

1. Open the URL. Cloudflare Access shows its sign-in page.
2. Enter your email (it must be in the Access policy). Access emails a one-time PIN. Enter it.
3. Emails in `OWNER_EMAILS` become **Owner** automatically.
4. **Sign out** (top right) ends the Access session (`/cdn-cgi/access/logout`).

There is no dashboard password. If a page says "This account is not allowed", the email passed Access but is
not an administrator: an Owner adds it under System → Admin Users.

## Roles

| Role | Can |
|---|---|
| Owner | Everything: credentials, admins, privacy checklist, general settings, Meta environment, AdMob OAuth |
| Administrator | Remote configuration and publishing, events, content, AdMob settings, audit logs |
| Marketing manager | Meta settings, Meta tests, event marks, campaign reports (no credential values) |
| Viewer | Read-only dashboards and reports |

To add someone: (1) add their email to the Access policy in Cloudflare, (2) System → Admin Users → Add administrator.

## First things to do

1. **System → API Health → Run checks.** All five should be "Working".
2. **Marketing → Event Manager.** Turn on the events you want counted (start with the recommended set in EVENT_INVENTORY.md) → Review and publish. This makes version 17 ask users once whether to share usage counts.
3. **System → Privacy and Consent.** Tick the items you have actually done. See PRIVACY_POLICY_UPDATES.md first.
4. **Meta Ads Integration** and **AdMob Overview** when you are ready: see META_ADS_SETUP.md and ADMOB_SETUP.md.

## How changes reach phones

Edit → **Save draft** → **Review and publish** (shows a field-by-field diff) → phones pick it up on the next
foreground, at most once a minute. Every publish is a revision you can roll back. The emergency switch skips the draft.

## What the numbers mean

- Dashboard and Analytics count **events from users who opted in**, for **enabled** events. They are not users and not installs.
- An app activation (`fb_mobile_activate_app`) is an app open after consent.
- Campaign Performance and AdMob figures come straight from Meta's and Google's APIs, labelled with their source, and appear only after you connect them. Nothing is estimated or filled in.
