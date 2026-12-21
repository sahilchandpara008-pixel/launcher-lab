# TMDB proxy (Cloudflare Worker)

Live at `https://reelhome-api.help-raxmon.workers.dev`. Lets ReelHome load TMDB data and images on networks
that block TMDB (for example Jio), and keeps the TMDB key off the phone.

- `GET /health` shows whether the key secret is set.
- `GET /3/...` forwards only supported catalog routes to the TMDB API (requires header `X-ReelHome: 1`, which the app sends).
- `GET /t/p/...` forwards to TMDB images.

Secret: `TMDB_API_KEY` (Workers & Pages > reelhome-api > Settings > Variables and Secrets). Responses are
cached at Cloudflare's edge (30 min for data, 30 days for images).
