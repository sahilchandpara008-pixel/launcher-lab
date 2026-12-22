# Privacy policy updates (report only, website not changed)

The public website (`/privacy/`, `/terms/`, `/support/`, `/app-ads.txt`) was **not** modified. These are the
changes to consider **before** you enable the first analytics event in Event Manager, because that makes the
app ask users to share usage counts.

## Needed before enabling first-party usage counts

Add a section, for example "Optional usage counts":

- If you agree in the app, ReelHome sends a short message when you use certain features (for example opening a title page or saving to your watchlist).
- Each message contains only: the feature name, the app version, a random one-time id used to avoid counting the same message twice, the time, and the fact that you agreed.
- It does not contain your name, email, device id, advertising id, search words, the titles you look at, your watchlist, your installed apps or your home screen layout.
- Messages are processed by Cloudflare (our hosting provider) on our behalf. Individual messages are deleted after 48 hours; we keep only daily totals per feature.
- Network addresses are used briefly to prevent abuse and are not stored.
- You can say no, and change your choice at any time in Profile. If you say no, nothing is sent.
- These counts are not shared with advertisers or Meta.

Update the "last updated" date. Also check the **Play Console Data safety** form: "App activity → App interactions",
collected, not shared, optional, processed ephemerally / not linked to the user. Keep it consistent with the policy.

## Needed only if you later use Meta (not now)

Before any Meta SDK build (Codex), website Pixel or production Conversions API:

- Name Meta Platforms as a recipient; list the events shared and their purpose (measuring ad campaigns).
- Explain the separate in-app consent and how to withdraw it.
- For a website Pixel: cookie notice and consent banner that blocks the Pixel until agreed; update "we do not track visitors".
- Update Data safety ("shared with third parties" for the affected data types).

## Already true and worth keeping

- AdMob and Google's UMP consent for ads (keep the existing AdMob section).
- No account or sign-in; watchlist stays on the device.
- The admin dashboard is internal; it does not collect anything from app users beyond the above.

Then tick the matching items in Dashboard → System → Privacy and Consent.
