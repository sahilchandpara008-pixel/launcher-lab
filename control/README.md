# ReelHome control

Admin dashboard and backend for ReelHome – Movies & TV Picks (`com.reelhome.app`), on the Cloudflare Workers
Free plan. No Supabase.

| Part | Path | Deployed as |
|---|---|---|
| Public Android API | `src/public/` | Worker `reelhome-control` |
| Admin API + dashboard host | `src/admin/` | Worker `reelhome-admin` (behind Cloudflare Access) |
| Dashboard (React, TypeScript, Tailwind, Recharts, Lucide) | `dashboard/` | static assets of `reelhome-admin` |
| Shared validation and crypto | `src/shared/` | |
| D1 schema and seed | `migrations/` | database `reelhome-admin-db` |
| Tests | `test/` | |
| Deploy | `../.github/workflows/control-deploy.yml` | manual GitHub Action |

Docs: [ADMIN_SETUP](docs/ADMIN_SETUP.md) · [CLOUDFLARE_SETUP](docs/CLOUDFLARE_SETUP.md) · [META_ADS_SETUP](docs/META_ADS_SETUP.md) ·
[ADMOB_SETUP](docs/ADMOB_SETUP.md) · [ANDROID_API_CONTRACT](docs/ANDROID_API_CONTRACT.md) · [EVENT_INVENTORY](docs/EVENT_INVENTORY.md) ·
[SECURITY](docs/SECURITY.md) · [DEPLOYMENT](docs/DEPLOYMENT.md) · [TEST_REPORT](docs/TEST_REPORT.md) ·
[PRIVACY_POLICY_UPDATES](docs/PRIVACY_POLICY_UPDATES.md) · [CODEX_HANDOVER](docs/CODEX_HANDOVER.md)

## Admin API (all under `/api/admin`, Access token required)

`GET /me` · `GET /overview` · `GET /analytics` (`format=csv`) · `GET /live` · `GET /events` ·
`GET /config` · `GET /config/revisions/:rev` · `PUT|DELETE /config/draft` · `POST /config/publish` · `POST /config/rollback` · `POST /config/emergency-ads` ·
`GET|PUT /settings/:key` (general, app_info, admob_checklist, privacy) ·
`GET /credentials` · `PUT|DELETE /credentials/:id` · `POST /credentials/rotate` ·
`GET|PUT /meta` · `POST /meta/test-connection|validate|test-event|disconnect` · `GET /meta/deliveries` · `POST /meta/deliveries/:id/retry|cancel` · `GET /meta/campaigns` · `GET /meta/diagnostics` ·
`GET|PUT /admob` · `POST /admob/oauth/start` · `GET /admob/oauth/callback` · `POST /admob/disconnect` · `GET /admob/report` ·
`GET /content` · `POST /content/collections` · `PATCH|DELETE /content/collections/:id` · `POST /content/collections/:id/items` · `PUT /content/collections/:id/order` · `DELETE /content/items/:id` · `POST /content/banners` · `PATCH|DELETE /content/banners/:id` · `GET /tmdb/search` ·
`GET /health` · `POST /health/run` · `GET|POST /admins` · `PATCH|DELETE /admins/:email` · `GET /audit` (`format=csv`)

Date filters: `range=today|yesterday|7d|30d|90d|custom&from=YYYY-MM-DD&to=YYYY-MM-DD` (UTC).
