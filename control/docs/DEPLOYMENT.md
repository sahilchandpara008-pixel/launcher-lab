# Deployment

## Pipeline

`.github/workflows/control-deploy.yml`, started by hand only (Actions → ReelHome control (Cloudflare) → Run workflow).

1. **test** job: `npm ci`, type-check, unit tests, dashboard build, local end-to-end tests (real workerd + local D1, test Access key, mock Meta). Results uploaded as the `e2e-results` artifact.
2. **deploy** job (only if tests pass), in GitHub environment `preview` or `production`:
   - checks secrets/variables, `wrangler whoami`
   - creates `reelhome-admin-db[-preview]` if missing, generates configs (`scripts/prepare-config.mjs`)
   - applies D1 migrations (additive; existing data is kept)
   - deploys `reelhome-control[-preview]`, then `reelhome-admin[-preview]` with Access variables
   - creates `CREDENTIALS_KEY` if missing
   - smoke test: Android config must be 200 JSON with schema 1; admin API must **not** answer 200 without sign-in

Always run **preview** first, check it, then **production**. You can add required reviewers to the
`production` environment in GitHub → Settings → Environments for an extra approval step.

The workflow does not build the Android app, touch Android files or signing, or change the public website.
Pushes to `main` do not deploy anything here.

## Rollback

- **Configuration** (ads, events): Dashboard → Remote Configuration → Revisions → Roll back. Takes effect within about a minute.
- **Emergency**: Remote Configuration → "Emergency: all ads off" publishes `ads.enabled = false` immediately.
- **Code**: Cloudflare dashboard → Workers & Pages → the Worker → Deployments → pick the previous version → Rollback. Or re-run the workflow from an older commit.
- **Database**: D1 Time Travel (free, 7 days on the Free plan): `npx wrangler d1 time-travel restore reelhome-admin-db --timestamp=<ISO time>`.

## Local development

```bash
cd control
npm ci
npm run build:dashboard
npm run migrate:local
npm test                 # unit tests
node test/e2e.mjs        # end-to-end against local Workers
node test/screens.mjs    # screenshots into test/.tmp (uses local test data)
```

`test/e2e.mjs` writes a temporary `.dev.vars` with a test-only Access key and removes it afterwards. Never commit `.dev.vars`.

## Status at handover

Not yet deployed to Cloudflare: the Claude session's Cloudflare connection reaches a different account
(`reelhome` workers.dev subdomain), not `help-raxmon`, and its network cannot reach the Cloudflare API.
Deployment needs the token and variables in CLOUDFLARE_SETUP.md; then the workflow does the rest.
