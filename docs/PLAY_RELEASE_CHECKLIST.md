# Google Play release checklist

## Before uploading
- [ ] All manual tests in TESTING_REPORT.md pass on a real phone
- [ ] TMDB key added (or ship clearly as demo, which will likely be rejected as low-value)
- [ ] TMDB commercial-use terms agreed (the app has ads and subscriptions)
- [x] Upload key created, GitHub secrets set, AAB built signed with it (19 Dec 2026)
- [ ] Privacy policy published at a public URL; same URL in `PRIVACY_POLICY_URL`
- [ ] AdMob: payment details completed; your phone registered as a test device
- [ ] Target API 36: done (Play requires it for new apps from 31 Aug 2026)
- [ ] Package `com.reelhome.app` is unique on Play (check when creating the app)

## Play Console setup
- [ ] Create app: name ReelHome, default language English (India), app, free
- [ ] App access: no login required
- [ ] Ads: Yes, contains ads
- [ ] Content rating questionnaire (movie posters/trailers; adult titles are excluded from TMDB results)
- [ ] Target audience: 13+ or 18+ (not children; avoids Families ad rules)
- [ ] News app: No
- [ ] Data safety: see answers below
- [ ] Government app / financial features / health: No
- [ ] Premium: Monetise > Subscriptions > `reelhome_premium` with a base plan
- [ ] Store listing (text below), 512x512 icon, 1024x500 feature graphic, 4-8 phone screenshots

## Personal developer accounts (created after 13 Nov 2023)
- [ ] Closed testing track with at least 12 testers opted in for 14 days in a row
- [ ] Testers install from the Play testing link (sideloaded APKs don't count)
- [ ] Then apply for production access

## Data safety: suggested answers (verify against Google's current AdMob guidance)
| Data type | Collected | Shared | Purpose | Optional | Notes |
|---|---|---|---|---|---|
| Device or other IDs (advertising ID) | Yes | Yes (Google AdMob) | Advertising, fraud prevention | No (ads) | Consent via UMP where required |
| Approximate location (IP-derived) | Yes | Yes (Google AdMob) | Advertising | No | Not from GPS; app has no location permission |
| App interactions / diagnostics | Yes | Yes (Google AdMob) | Advertising, analytics | No | Ad interaction data |
| App activity: other user-generated content (watchlist) | Yes, only if sync used | No | App functionality | Yes | Encrypted in transit; deletable in app |
| App info and performance / preferences (taste answers) | Yes, only if sync used | No | Personalisation | Yes | Linked to anonymous guest ID |
| Installed apps | **Not collected** | - | - | - | Used on-device only, never transmitted |
| Search history | Not collected by you | - | - | - | Stays on device; queries go to TMDB to fetch results |
- Data encrypted in transit: Yes. Users can request deletion: Yes (in-app).

## Store listing draft
**Short description (≤80):** Find movies & series picked for you, with an optional movie-ready home screen

**Full description:**
ReelHome helps you decide what to watch tonight.

• Personal picks: a quick taste quiz (or the full one) tunes recommendations to the genres,
languages, actors and moods you love.
• Everything in one place: trending titles, Bollywood, South Indian cinema, Hollywood, web series,
K-dramas and anime, with cast, trailers and where each title is streaming in India.
• Search and filters by genre, language, country, year, rating, runtime and platform.
• Watchlist, likes and "watched" marks that make your picks smarter.

Optional home screen
ReelHome can also be your phone's home screen: your apps, app drawer, search and dock, with movie
night one tap away. This is entirely optional: you choose it in Android's own dialog and can switch
back any time in Settings > Apps > Default apps > Home app. Your home screen never shows ads.

Free with ads between movie rows, or go Premium for no ads.

ReelHome is not affiliated with any streaming service. Movie data and images from TMDB; this product
uses the TMDB API but is not endorsed or certified by TMDB. Streaming availability from JustWatch.
