"""Builds the static ReelHome website into ../website. Run: python3 website-src/build.py"""
import pathlib, html
OUT = pathlib.Path(__file__).resolve().parent.parent / "website"
EMAIL = ""  # support/privacy email; set before Play submission
UPDATED = "19 December 2026"
PUBLISHER = "Sahil Bharatbhai Chandpara, Surat, Gujarat, India"

def contact():
    if EMAIL:
        return f'<a href="mailto:{EMAIL}">{EMAIL}</a>'
    return "a support email that will be listed here before ReelHome is released"

def page(title, desc, body, path):
    doc = f"""<!doctype html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>{html.escape(title)}</title><meta name="description" content="{html.escape(desc)}">
<link rel="icon" href="/icon.svg" type="image/svg+xml"><link rel="stylesheet" href="/style.css">
<meta name="theme-color" content="#0d0b0f"></head><body>
<header><div class="wrap"><a class="brand" href="/"><img src="/icon.svg" alt="">ReelHome</a>
<nav><a href="/privacy/">Privacy</a><a href="/terms/">Terms</a><a href="/delete-account/">Delete data</a></nav></div></header>
<main class="wrap">{body}</main>
<footer><div class="wrap"><span>&copy; 2026 ReelHome &middot; {PUBLISHER}</span>
<span>This product uses the TMDB API but is not endorsed or certified by TMDB.</span></div></footer>
</body></html>"""
    p = OUT / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(doc, encoding="utf-8")

page("ReelHome: find what to watch next", "ReelHome is an Android app for discovering movies and series, with picks shaped by your taste and an optional cinema-style home screen.", """
<section class="hero"><div>
<h1>Find what to watch, faster.</h1>
<p>ReelHome is an Android app for discovering movies and series. Answer a short taste quiz and get picks that fit you, keep a watchlist, and see where a title is available in India. If you like, you can also use it as a cinema-style home screen.</p>
<span class="badge">Coming soon to Google Play</span>
</div><img class="art" src="/icon.svg" alt="ReelHome app icon"></section>
<section class="grid">
<div class="card"><h3>Picks that fit you</h3><p>A quick taste quiz shapes your recommendations. Likes, dislikes and your watchlist refine them over time.</p></div>
<div class="card"><h3>Watchlist and search</h3><p>Save titles, mark what you have watched, and search movies, series and people.</p></div>
<div class="card"><h3>Optional home screen</h3><p>Turn ReelHome into your home screen only if you choose it in Android's own settings. Your app list never leaves your phone.</p></div>
</section>""", "index.html")

page("Privacy Policy | ReelHome", "How ReelHome handles your data.", f"""
<article class="doc"><h1>Privacy Policy</h1><p class="date">Last updated: {UPDATED}</p>
<p>ReelHome ("the app") is published by {PUBLISHER}. Contact: {contact()}.</p>
<h2>Summary</h2><ul>
<li>Your taste answers, watchlist, history and home-screen layout are stored <strong>on your phone</strong>.</li>
<li>The list of apps installed on your phone is used only on your phone to show your home screen and app drawer. It is <strong>never uploaded</strong>.</li>
<li>The free version shows ads through Google AdMob, which collects device data for advertising, subject to your consent choices.</li>
<li>Cloud sync is optional. If you use it, your taste profile and watchlist are kept in a private guest account with no name, email or phone number.</li>
<li>You can delete everything from <em>Profile &gt; Privacy &gt; Delete my account and data</em>. See <a href="/delete-account/">Delete your data</a>.</li></ul>
<h2>What stays on your phone</h2><table><tr><th>Data</th><th>Why</th></tr>
<tr><td>Taste-quiz answers and favourite titles, actors and directors</td><td>To personalise recommendations</td></tr>
<tr><td>Watchlist, likes and dislikes, watched marks, recently viewed, search history</td><td>To run those features and improve recommendations</td></tr>
<tr><td>Home-screen layout, dock and grid settings</td><td>To run the optional home screen</td></tr>
<tr><td>List of installed apps</td><td>To show your apps on the home screen and in the app drawer</td></tr></table>
<h2>Data sent to others</h2>
<p><strong>Movie information (TMDB).</strong> To show movies and series, the app requests data from The Movie Database (TMDB), either directly or through a ReelHome server that forwards the request. These requests include search words you type and the titles you open, and they carry your IP address as any internet request does. ReelHome does not send TMDB your name or account details. TMDB's policy: <a href="https://www.themoviedb.org/privacy-policy">themoviedb.org/privacy-policy</a>.</p>
<p><strong>Advertising (Google AdMob).</strong> The free version shows ads between movie rows and occasionally when you leave a title page. Google may collect your device's advertising ID, approximate location derived from your IP address, device information and how you interact with ads, to deliver, measure and personalise ads and prevent fraud. Where required (for example in the EEA and UK) you are asked for consent first, and you can change your choice in <em>Profile &gt; Ads and Premium &gt; Ad privacy choices</em>. Ads are never shown on your home screen. You can reset or delete your advertising ID in Android settings. Google's policy: <a href="https://policies.google.com/technologies/partner-sites">policies.google.com/technologies/partner-sites</a>.</p>
<p><strong>Purchases (Google Play).</strong> Premium is processed by Google Play. ReelHome receives confirmation of your purchase status, not your payment details.</p>
<p><strong>Optional cloud sync (Supabase).</strong> Only if you use sync: the app creates an anonymous guest account and stores your taste-quiz answers and watchlist in it so they can be restored. Data is sent over HTTPS and protected so only your account can read it.</p>
<p><strong>Notifications.</strong> If you turn alerts on, the app checks for new releases or picks about once a day and shows a notification. Nothing about you is sent for this beyond the normal movie-data requests above.</p>
<p>We do not sell your personal data.</p>
<h2>Permissions</h2><ul>
<li><strong>Internet:</strong> to load movie data and ads.</li>
<li><strong>Notifications:</strong> only requested if you choose alerts.</li>
<li><strong>Request to delete packages:</strong> lets you start uninstalling an app from the home screen; Android always asks you to confirm.</li>
<li><strong>Home app:</strong> only if you choose ReelHome as your home screen in Android's own settings.</li></ul>
<h2>Retention and deletion</h2>
<p>On-phone data stays until you delete it in the app, clear the app's data, or uninstall. Synced data stays until you choose <em>Delete my account and data</em>, which deletes the guest account and everything linked to it. Ad data held by Google follows Google's retention policies.</p>
<h2>Children</h2><p>ReelHome is not directed at children under 13 and does not knowingly collect their data.</p>
<h2>Changes</h2><p>We will update this page and the date above when this policy changes.</p>
<h2>Contact</h2><p>{contact()}</p></article>""", "privacy/index.html")

page("Terms of Use | ReelHome", "Terms for using ReelHome.", f"""
<article class="doc"><h1>Terms of Use</h1><p class="date">Last updated: {UPDATED}</p>
<p>By using ReelHome you agree to these terms. If you do not agree, please do not use the app.</p>
<h2>What ReelHome is</h2><p>ReelHome helps you discover movies and series and keep a watchlist. It does not host or stream films or shows. Where-to-watch information points to services you may already use; their own terms apply.</p>
<h2>Movie data</h2><p>Titles, images and details come from The Movie Database (TMDB). This product uses the TMDB API but is not endorsed or certified by TMDB. Information may be incomplete or change without notice.</p>
<h2>Premium</h2><p>Premium is sold through Google Play and follows Google Play's billing and refund terms. Subscriptions renew until you cancel them in Google Play.</p>
<h2>Fair use</h2><p>Do not misuse the app, try to break its security, or use it to break the law.</p>
<h2>No warranty</h2><p>The app is provided as it is. To the extent the law allows, we are not liable for indirect losses from using it.</p>
<h2>Changes</h2><p>We may update these terms; the date above shows the latest version.</p>
<h2>Contact</h2><p>{PUBLISHER}. Contact: {contact()}.</p></article>""", "terms/index.html")

page("Delete your data | ReelHome", "How to delete your ReelHome account and data.", f"""
<article class="doc"><h1>Delete your ReelHome data</h1><p class="date">Last updated: {UPDATED}</p>
<p>ReelHome does not ask for your name, email or phone number. Most of your data lives only on your phone.</p>
<h2>Delete inside the app</h2><ol>
<li>Open ReelHome.</li><li>Go to <strong>Profile &gt; Privacy</strong>.</li>
<li>Tap <strong>Delete my account and data</strong> and confirm.</li></ol>
<p>This removes your taste profile, watchlist and history from your phone and, if you used cloud sync, deletes your guest account and everything stored with it on our server straight away.</p>
<h2>If you no longer have the app</h2><p>Uninstalling removes all data stored on your phone. If you had used cloud sync and can't reach the app, contact {contact()} and we will delete the synced data within 30 days.</p>
<h2>What is deleted and what is kept</h2><ul>
<li><strong>Deleted:</strong> taste-quiz answers, favourites, watchlist, likes, watched marks, search history and the guest sync account.</li>
<li><strong>Not held by ReelHome:</strong> purchase records are kept by Google Play, and ad data by Google, under their own policies.</li></ul>
<p class="note">The list of apps on your phone and your home-screen layout never leave your phone, so there is nothing to delete on our side for them.</p></article>""", "delete-account/index.html")
print("built", OUT)
