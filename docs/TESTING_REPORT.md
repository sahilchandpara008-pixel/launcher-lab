# Testing notes for 2.4.0

ReferenceFlowTest checks the 37 minimum selections, the three ticket grids,
the artwork references and the empty catalogue path. LayoutOpsTest checks
158 shortcuts plus four dock items and grid capacity. These are JVM tests.

On a device, check cold start and fast-forward, Home picker acceptance and
cancellation, process restart during setup and on the summary, heart and ticket
animations, and the fixed Next button with large text. Choose Start swiping
with and without ReelHome as Home. Check the wallpaper, horizontal paging,
dragging a shortcut, the dock, swipe up, app search and letter navigation.
Use a fresh install to check default layouts. Updates preserve existing layouts.

Use the preview APK to test without the live Worker. Verify both quiz lengths, skip and restart,
the four chapters, clearing only history, and the A–Z index. In the live build verify movies,
series, discovery, alerts and AdMob consent with a test device. The dashboard login is admin-only.
No user session or purchase should be requested in Android.

## Previous testing report (18 Dec 2026)

## Automated (runs in GitHub Actions on every push)
| Suite | Tests | Result |
|---|---|---|
| RecommendationEngineTest | weights sum to 1; preferred genre/language ranks first with "Because you like" reason; watched + disliked excluded; all components normalised 0..1; recently shown deprioritised | Pass |
| LayoutOpsTest | drag swaps cells; add-to-home uses first free slot and adds a page; dock capped at 4; uninstall cleans home and dock; pages can't drop below used | Pass |
| OnboardingStepsTest | 27 steps + profile screen; unique ids; quick mode 5-8 steps incl. notifications; min selections never exceed options | Pass |
| Build | debug APK, release APK, release AAB (target API 36) | Pass |
| Admin dashboard | Next.js 16 production build + type check; `npm audit` 0 known vulnerabilities | Pass |
| SQL migration | parsed with the PostgreSQL parser (76 statements) | Pass (not yet applied to a live project) |

## Manual tests: NOT yet run
Nobody has installed the app on a phone or emulator yet. Run these before closed testing:

| # | Scenario | Expected | Result |
|---|---|---|---|
| 1 | Fresh install, open app | Splash → launcher intro, no ad at start | |
| 2 | Set as Home → accept | Android's own dialog; Home key shows ReelHome home | |
| 3 | Set as Home → refuse | Message shown; never asked again automatically | |
| 4 | Restore previous launcher | Settings > Default apps > Home works; Profile shows status | |
| 5 | Launch apps from home, drawer, dock | Apps open | |
| 6 | Install / uninstall an app | Drawer updates; uninstalled icon disappears | |
| 7 | App search in drawer | Filters; Enter opens first match | |
| 8 | Drag icon, long-press menu | Moves/swaps; info and uninstall open system screens | |
| 9 | Airplane mode on home screen | Launcher fully works | |
| 10 | Quick and full quiz, back, skip, kill app mid-quiz | Progress resumes | |
| 11 | Skip onboarding | Lands in app | |
| 12 | Preview build | Sample data labelled | |
| 13 | With TMDB key, airplane mode | Cached rows or error + Retry, never fake data | |
| 14 | Search, filters, paging, people | Results load, history saved | |
| 15 | Details: trailer, providers, seasons, share | All open | |
| 16 | Watchlist / like / watched persist after restart | Persist | |
| 17 | Recommendations change after likes/dislikes | Picks shift | |
| 18 | Notifications refused | Alerts stay off, no crash | |
| 19 | Ads fail to load (airplane) | No empty boxes, no crash | |
| 20 | Rotation, "Don't keep activities", low memory | State restored | |
| 21 | Clear discovery data | Library and taste data cleared, launcher layout preserved | |

Test on an emulator first, then a spare phone, before using ReelHome as a main home screen.
