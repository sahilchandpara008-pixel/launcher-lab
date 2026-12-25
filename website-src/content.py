"""Page content for the ReelHome website. Facts here were checked against the app source
(ReelHome 2.4.3): AndroidManifest.xml, monetization/AdsManager.kt, profile/ProfileScreen.kt,
data/library, data/preferences, launcher/data, notifications/, backend/tmdb-proxy/worker.js.
Update the matching text when the app changes."""
from build import (APP_VERSION, DEVELOPER, EFFECTIVE, EMAIL, INSTALL_URL, PACKAGE, PLAY_STORE_PUBLISHED,
                   PLAY_STORE_URL, RELEASE_STATE, SCREENSHOTS, SITE, doc_page, esc, icon,
                   mail, page, play_badge,
                   updated_line)

DESCRIPTION = ("Discover movies and TV shows, personalize your recommendations, build your watchlist and "
               "customize your Android home screen with ReelHome.")

# Links used across pages
L_PRIVACY = '<a href="/privacy/">Privacy Policy</a>'
L_ADS = '<a href="/advertising/">Advertising and Consent</a>'
L_DELETE = '<a href="/delete-account/">Data deletion</a>'
L_PERMS = '<a href="/permissions/">Permissions</a>'
L_ATTR = '<a href="/attribution/">Copyright and attribution</a>'
L_SUPPORT = '<a href="/support/">Support</a>'

GOOGLE_PRIVACY = '<a href="https://policies.google.com/privacy" rel="noopener">Google Privacy Policy</a>'
GOOGLE_PARTNERS = '<a href="https://policies.google.com/technologies/partner-sites" rel="noopener">How Google uses information from sites or apps that use its services</a>'
GOOGLE_ADS_SETTINGS = '<a href="https://adssettings.google.com/" rel="noopener">My Ad Center</a>'
TMDB_PRIVACY = '<a href="https://www.themoviedb.org/privacy-policy" rel="noopener">TMDB Privacy Policy</a>'
CLOUDFLARE_PRIVACY = '<a href="https://www.cloudflare.com/privacypolicy/" rel="noopener">Cloudflare Privacy Policy</a>'
VERCEL_PRIVACY = '<a href="https://vercel.com/legal/privacy-policy" rel="noopener">Vercel Privacy Policy</a>'
YOUTUBE_TERMS = '<a href="https://www.youtube.com/t/terms" rel="noopener">YouTube Terms of Service</a>'
JUSTWATCH = '<a href="https://www.justwatch.com/" rel="noopener">JustWatch</a>'


def p(*paras):
    return "".join(f"<p>{x}</p>" for x in paras)


def ul(*items):
    return "<ul>" + "".join(f"<li>{x}</li>" for x in items) + "</ul>"


def ol(*items):
    return "<ol>" + "".join(f"<li>{x}</li>" for x in items) + "</ol>"


def table(head, rows):
    th = "".join(f"<th scope=\"col\">{h}</th>" for h in head)
    tr = "".join("<tr>" + "".join(f"<td>{c}</td>" for c in r) + "</tr>" for r in rows)
    return f'<div class="table-wrap"><table><thead><tr>{th}</tr></thead><tbody>{tr}</tbody></table></div>'


def note(text):
    return f'<div class="note">{text}</div>'


def contact_card(subject, text="Email ReelHome Support"):
    return (f'<div class="contact-card"><p><strong>{text}</strong><br>{mail(subject)}</p>'
            f'<a class="btn btn-ghost btn-sm" href="mailto:{EMAIL}?subject={subject.replace(" ", "%20")}">{icon("mail")}Write an email</a></div>')


# --------------------------------------------------------------------------------------
# FAQ (shared by the homepage and /faq/)
# --------------------------------------------------------------------------------------
FAQ = [
    ("Is ReelHome free?",
     p("Yes. Every feature is free. There are no subscriptions, no in-app purchases and no premium tier, and ReelHome never asks for payment details. The app is supported by Google AdMob advertising.")),
    ("Do I need to create an account?",
     p("No. ReelHome has no sign-in, registration or user accounts. Your preferences and watchlist are stored on your phone.")),
    ("Can I watch full movies inside ReelHome?",
     p("No. ReelHome is a discovery app. It does not host, stream or distribute movies or episodes. It shows information about titles, and its trailer button opens the trailer on YouTube.")),
    ("Does ReelHome provide streaming subscriptions?",
     p("No. ReelHome shows where a title is available to stream, rent or buy, using availability data from JustWatch supplied through TMDB. Any subscription or rental is between you and that service, under its own terms and prices.")),
    ("Why does ReelHome show advertisements?",
     p("Ads keep ReelHome free. You may see a native ad between movie rows on the home feed, an occasional full-screen ad when you leave a title page, and, only if you choose it, a rewarded video. Ads never appear on the optional ReelHome home screen, when the app starts, or over other apps. Details are on the " + L_ADS + " page.")),
    ("Can I temporarily pause advertisements?",
     p("Yes. In <strong>Profile</strong>, tap <strong>Watch an ad to pause ads for 2 hours</strong>. After you finish the rewarded video, ReelHome stops showing ads for that period. Watching is always optional, and sometimes no rewarded ad is available.")),
    ("Is the Android launcher mandatory?",
     p("No. You can use every discovery feature with your current home screen. ReelHome only becomes your home screen if you choose it in Android's own home app dialog, and it will not ask again after you decline.")),
    ("How do I switch back to my original launcher?",
     p("In ReelHome, go to <strong>Profile</strong> and tap <strong>Change home app</strong>, or open Android <strong>Settings &gt; Apps &gt; Default apps &gt; Home app</strong> and pick your previous home screen. The exact menu names vary between phone makers. Your apps are not changed.")),
    ("Does ReelHome access my installed applications?",
     p("Only to run the optional home screen and app drawer. ReelHome reads the list of installed apps through Android's standard launcher interface so it can show and open them. The list and your home screen layout stay on your phone and are never uploaded.")),
    ("Where is my watchlist stored?",
     p("On your phone, in ReelHome's private app storage. ReelHome has no server-side copy, and it turns off Android cloud backup for its data, so your watchlist does not move to a new phone automatically.")),
    ("How can I delete my information?",
     p("Go to <strong>Profile &gt; Privacy &gt; Clear discovery data</strong>, or clear the app's storage in Android settings, or uninstall ReelHome. There is no account to delete. Step-by-step instructions are on the " + L_DELETE + " page.")),
    ("How can I change my advertising consent choices?",
     p("Where privacy choices apply to you, for example in the EEA, the UK or certain US states, an <strong>Ad privacy choices</strong> link appears in <strong>Profile</strong> and reopens Google's consent message. You can also reset or delete your advertising ID in Android settings.")),
    ("Does ReelHome require an internet connection?",
     p("Yes, to load movie information, images, trailers and ads. Your watchlist, preferences and home screen layout are stored on the phone, and some recently loaded movie information is kept in a short-term cache.")),
    ("Where does movie information come from?",
     p("Titles, descriptions, cast, images and trailers come from The Movie Database (TMDB). Streaming availability comes from JustWatch through TMDB. This product uses the TMDB API but is not endorsed or certified by TMDB.")),
    ("How can I contact support?",
     p("Email " + mail("ReelHome support") + ". The " + L_SUPPORT + " page also covers the most common problems.")),
    ("Where can I find ReelHome for Android?",
     p({"coming_soon": "Visit our <a href=\"/download/\">Android page</a> for compatibility and installation information.",
        "open_testing": "ReelHome is on Google Play in open testing. Use the Google Play button on the <a href=\"/download/\">download page</a>. It is available only in the countries or regions included in the test.",
        "production": "ReelHome is available on Google Play. Get it from the <a href=\"/download/\">download page</a>."}[RELEASE_STATE])),
]


def faq_html(items, center=False):
    rows = "".join(f'<details><summary>{esc(q)}</summary><div class="answer">{a}</div></details>' for q, a in items)
    return f'<div class="faq{" center" if center else ""}">{rows}</div>'


# --------------------------------------------------------------------------------------
# Homepage
# --------------------------------------------------------------------------------------
FEATURES = [
    ("spark", "Personalized recommendations", "Picks scored against the genres, languages, moods, actors and directors you choose, and refined by your likes, dislikes and watchlist."),
    ("trend", "Trending movies", "Trending, popular, top-rated and upcoming titles, with Indian release information by default."),
    ("tv", "TV series", "Popular series and web shows, with seasons and episodes on each series page."),
    ("search", "Movie and series search", "Live search for movies, series and people, with your recent searches kept on your phone."),
    ("filter", "Discovery filters", "Filter by genre, language, country, year, rating, runtime and streaming platform."),
    ("play", "Details and trailers", "Story, cast, director and ratings for every title, plus a trailer button that opens YouTube."),
    ("bookmark", "Watchlist and favourites", "Save titles for later, like or dislike them, and mark what you have watched."),
    ("user", "Taste profile", "A quick or detailed setup quiz builds a taste profile you can view, edit or restart any time."),
    ("cast", "Streaming availability", "See where a title is available to stream, rent or buy in India, from JustWatch via TMDB."),
    ("home", "Optional Android launcher", "Use ReelHome as your home screen, or keep the one you have. It is your choice."),
    ("grid", "App drawer and customization", "A searchable A to Z app drawer, a dock, up to five pages and adjustable grid sizes."),
    ("bell", "Optional notifications", "Turn on alerts for the topics you pick. At most one a day, and off by default."),
]

HOW = [
    ("Open ReelHome", "No sign-up and no account. The app opens straight into setup."),
    ("Choose your taste or skip", "Pick favourite titles, languages and genres in a quick or detailed quiz, or skip it."),
    ("Discover your picks", "Your home feed fills with recommendations and trending titles that fit you."),
    ("Save to your watchlist", "Keep titles for later, like or dislike them and mark what you have watched."),
    ("Customize your home screen", "If you want, make ReelHome your Android home screen. You can switch back any time."),
]


def home():
    feature_cards = "".join(
        f'<div class="card reveal"><div class="icon">{icon(i)}</div><h3>{t}</h3><p>{d}</p></div>' for i, t, d in FEATURES)
    shots = "".join(
        f'<figure class="shot" data-full="/assets/img/{slug}-1080.webp" data-caption="{esc(cap)}">'
        f'<button type="button" aria-label="Open {esc(name)} screenshot full screen">'
        f'<img src="/assets/img/{slug}-540.webp" width="540" height="960" loading="lazy" decoding="async" '
        f'alt="ReelHome {esc(name.lower())} screen: {esc(cap)}"></button>'
        f'<figcaption><strong>{esc(name)}</strong>{esc(cap)}</figcaption></figure>'
        for slug, name, cap in SCREENSHOTS)
    steps = "".join(f"<li><h3>{t}</h3><p>{d}</p></li>" for t, d in HOW)

    def tick_list(items):
        return '<ul class="ticks">' + "".join(f"<li>{icon('check')}<span>{x}</span></li>" for x in items) + "</ul>"

    def showcase(slug, alt, eyebrow, title, text, ticks, flip=False, feature="", event="FeatureView"):
        return (f'<div class="showcase{" flip" if flip else ""} reveal"><div class="showcase-media">'
                f'<img src="/assets/img/{slug}-540.webp" width="540" height="960" loading="lazy" decoding="async" alt="{esc(alt)}"></div>'
                f'<div><span class="eyebrow">{eyebrow}</span><h3>{title}</h3><p>{text}</p>{tick_list(ticks)}'
                f'<button type="button" class="btn btn-ghost btn-sm see-screen" data-feature="{feature}" data-event="{event}" data-full="/assets/img/{slug}-1080.webp" data-alt="{esc(alt)}">See this screen</button></div></div>')

    body = f"""
<section class="hero" aria-labelledby="hero-title"><div class="wrap hero-grid">
<div>
<img class="hero-icon rise" src="/assets/img/reelhome-icon-144.webp" srcset="/assets/img/reelhome-icon-144.webp 1x, /assets/img/reelhome-icon-288.webp 2x" width="76" height="76" alt="ReelHome app icon">
<h1 id="hero-title" class="rise">Find your next <span class="grad-text">favourite movie.</span></h1>
<p class="lead rise">Discover movies and series that match your taste, build your watchlist and make your Android home screen your own.</p>
<div class="hero-actions rise">
{play_badge("hero")}
<a class="btn btn-ghost" href="#screenshots">View screenshots</a>
</div>
<p class="small muted rise">Free on Google Play, currently in open testing. <a href="#features">Explore features</a></p>
<div class="rise">
<ul class="chips" aria-label="At a glance">
<li>{icon("gift")}Free to use</li><li>{icon("lock")}No account required</li><li>{icon("home")}Optional home screen</li>
</ul></div>
</div>
<div class="hero-art" aria-hidden="false">
<div class="glow" aria-hidden="true"></div>
<img class="phone phone-back" src="/assets/img/phone-08-launcher-372.webp" srcset="/assets/img/phone-08-launcher-372.webp 372w, /assets/img/phone-08-launcher-620.webp 620w" sizes="(max-width: 960px) 200px, 250px" width="372" height="778" alt="The optional ReelHome home screen with apps and a dock" fetchpriority="low">
<img class="phone phone-main" src="/assets/img/phone-01-discovery-372.webp" srcset="/assets/img/phone-01-discovery-372.webp 372w, /assets/img/phone-01-discovery-620.webp 620w" sizes="(max-width: 960px) 240px, 300px" width="372" height="778" alt="The ReelHome discovery feed with a spotlight title and recommended rows" fetchpriority="high">
</div>
</div></section>

<section class="block" id="features" aria-labelledby="features-title"><div class="wrap">
<div class="section-head reveal"><span class="eyebrow">Features</span>
<h2 id="features-title">Everything you need to decide what to watch.</h2>
<p class="lead">ReelHome brings trending titles, personal picks, details and availability into one place, and can also be your phone's home screen.</p></div>
{showcase("01-discovery", "ReelHome discovery feed", "Personal picks", "Recommendations shaped by your taste.",
          "Tell ReelHome what you love once. Every like, dislike and saved title then sharpens what it suggests, with a short reason for each pick.",
          ["Quick setup in a few taps, or a detailed quiz", "Learns from likes, dislikes and your watchlist", "Avoids repeating titles you have already seen in your picks"], feature="personal_picks")}
{showcase("02-details", "A ReelHome title details page", "Details", "Cast, trailers and where to watch.",
          "Every title page brings together the story, cast, director, ratings and seasons, with the platforms where it is available in India.",
          ["Watch the trailer on YouTube", "Save, like, dislike, mark watched or share", "Similar and recommended titles"], flip=True, feature="title_details")}
{showcase("08-launcher", "The optional ReelHome home screen", "Optional home screen", "Make your home screen your own, if you want.",
          "ReelHome can replace your Android home screen with your apps, a dock, an app drawer and movie night one tap away. Keeping your current home screen is just as fine.",
          ["You choose it in Android's own dialog", "Your app list never leaves your phone", "No ads on the home screen, ever"], feature="launcher", event="LauncherInfoView")}
<div class="grid grid-4 u-mt72" aria-label="All features">{feature_cards}</div>
<div class="section-cta">{play_badge("features")}</div>
</div></section>

<section class="block band" id="screenshots" aria-labelledby="screens-title"><div class="wrap">
<div class="section-head reveal"><span class="eyebrow">Screenshots</span>
<h2 id="screens-title">See ReelHome in action.</h2>
<p class="lead">Swipe or use the arrows to browse. Select a screenshot to view it full screen.</p></div>
<div class="gallery reveal">
<div class="gallery-track" tabindex="0" role="region" aria-label="ReelHome screenshots. Use the left and right arrow keys to scroll.">{shots}</div>
<div class="gallery-controls"><button class="round-btn prev" type="button" aria-label="Previous screenshots">{icon("left")}</button><button class="round-btn next" type="button" aria-label="Next screenshots">{icon("right")}</button></div>
</div>
<dialog class="lightbox" id="lightbox" aria-label="Screenshot preview"><div class="lightbox-inner">
<button class="round-btn close" type="button" aria-label="Close preview">{icon("close")}</button>
<button class="round-btn prev" type="button" aria-label="Previous screenshot">{icon("left")}</button>
<figure><img src="/assets/img/01-discovery-1080.webp" width="1080" height="1920" alt=""><figcaption></figcaption></figure>
<button class="round-btn next" type="button" aria-label="Next screenshot">{icon("right")}</button>
</div></dialog>
</div></section>

<section class="block" id="how-it-works" aria-labelledby="how-title"><div class="wrap">
<div class="section-head reveal"><span class="eyebrow">How it works</span><h2 id="how-title">Up and running in a minute.</h2></div>
<ol class="steps reveal">{steps}</ol>
</div></section>

<section class="block tight" aria-label="Pricing and privacy"><div class="wrap split">
<div class="panel accent reveal" id="free"><span class="eyebrow">Free</span><h2>Free, with no strings attached.</h2>
<p class="muted">ReelHome is supported by Google AdMob ads, so there is nothing to buy.</p>
{tick_list(["No subscription and no in-app purchases", "No account and no payment information", "The optional home screen stays ad-free", "Rewarded ads are optional: watch one only if you want a break from ads"])}
<p><a href="/advertising/">How advertising works in ReelHome</a></p></div>
<div class="panel reveal" id="privacy"><span class="eyebrow">Privacy</span><h2>Your lists live on your phone.</h2>
<p class="muted">ReelHome needs the internet to load movie information and ads, and some data does leave your device for that. Here is what stays in your hands:</p>
{tick_list(["No mandatory account", "Preferences, watchlist and history stored locally", "Ad privacy choices where they apply to you", "Notifications are optional and off by default", "You decide whether ReelHome is your home screen", "Clear your ReelHome data at any time"])}
<p><a href="/privacy/">Read the full Privacy Policy</a></p></div>
</div></section>

<section class="block" id="faq" aria-labelledby="faq-title"><div class="wrap">
<div class="section-head center reveal"><span class="eyebrow">FAQ</span><h2 id="faq-title">Questions, answered.</h2></div>
{faq_html(FAQ, center=True)}
</div></section>

<section class="block tight" aria-labelledby="get-title"><div class="wrap">
<div class="cta reveal"><h2 id="get-title">Get ReelHome for Android.</h2>
<p class="lead u-mxauto">Free and ad-supported, with no account needed. Now in open testing on Google Play.</p>
<div class="btns">{play_badge("bottom_cta")}<a class="btn btn-ghost" href="#screenshots">View screenshots</a></div>
</div></div></section>

<section class="block tight" id="support" aria-labelledby="support-title"><div class="wrap">
<div class="cta reveal"><h2 id="support-title">Need help or have feedback?</h2>
<p class="lead u-mxauto">Write to ReelHome Support at {mail("ReelHome support")}. Troubleshooting tips are on the support page.</p>
<div class="btns"><a class="btn btn-primary" href="mailto:{EMAIL}?subject=ReelHome%20support">{icon("mail")}Email support</a><a class="btn btn-ghost" href="/support/">Visit support</a></div>
</div></div></section>
"""
    jsonld = [
        {"@context": "https://schema.org", "@type": "MobileApplication", "name": "ReelHome",
         "operatingSystem": "Android", "applicationCategory": "EntertainmentApplication",
         "description": DESCRIPTION, "url": SITE + "/", "image": SITE + "/icon-512.png",
         "screenshot": [SITE + f"/assets/img/{s}-1080.webp" for s, _, _ in SCREENSHOTS],
         "softwareVersion": APP_VERSION,
         "offers": {"@type": "Offer", "price": "0", "priceCurrency": "INR"},
         "author": {"@type": "Organization", "name": "ReelHome", "email": EMAIL},
         "publisher": {"@type": "Organization", "name": "ReelHome", "url": SITE},
         **({"installUrl": PLAY_STORE_URL} if PLAY_STORE_PUBLISHED else {})},
        {"@context": "https://schema.org", "@type": "WebSite", "name": "ReelHome", "url": SITE + "/"},
    ]
    page("/", "ReelHome – Discover Movies & TV Shows", DESCRIPTION, body, current="/", priority="1.0", jsonld=jsonld)


# --------------------------------------------------------------------------------------
# Privacy Policy
# --------------------------------------------------------------------------------------
def privacy():
    s = []
    s.append(("summary", "Summary", ul(
        "ReelHome has <strong>no accounts</strong>. We do not ask for your name, email address or phone number in the app.",
        "Your taste profile, watchlist, likes, history and home screen layout are <strong>stored on your phone</strong>.",
        "The list of apps installed on your phone is used <strong>only on your phone</strong> for the optional home screen. It is never uploaded.",
        "To show movies, the app sends requests, including your <strong>search words</strong> and the titles you open, to our Cloudflare Worker, which forwards them to <strong>TMDB</strong>.",
        "The app shows ads through <strong>Google AdMob</strong>, which collects device identifiers, IP address, ad interactions and diagnostics, subject to your consent choices.",
        "In versions with the optional Meta ad measurement control, you can choose to share app events and device identifiers with Meta. The default is off. See section 13.",
        "Our website uses the Meta Pixel only if you allow it. Visit Cookie choices in the footer to change your decision. Website measurement and in-app measurement are separate choices.",
        "We do not sell your personal information.")))
    s.append(("scope", "1. Introduction and scope", p(
        f"This policy explains how the ReelHome Android app (package <code>{PACKAGE}</code>) and the website at {SITE} handle information. It describes ReelHome {APP_VERSION} and later versions until this page is updated.",
        "Section 13 covers the website. Everything else covers the Android app. The services we rely on, such as Google, TMDB and Cloudflare, also handle data under their own policies, which we link below.")))
    s.append(("developer", "2. Who we are", p(
        f"ReelHome is responsible for handling your information as described in this Privacy Policy. For privacy-related questions or requests, contact {mail('ReelHome privacy request')}.",
        f"Data controller (the person legally responsible): {DEVELOPER}, India.")))
    s.append(("you-provide", "3. Information you provide in the app", p(
        "ReelHome does not have sign-in or registration. Inside the app you can choose to provide:") + ul(
        "<strong>Movie preference questionnaire:</strong> your answers in the quick or detailed setup, such as favourite titles, genres, languages, regions, eras, moods, actors, directors and notification topics.",
        "<strong>Watchlist and reactions:</strong> titles you save, like, dislike or mark as watched.",
        "<strong>Search terms:</strong> words you type into search.",
        "<strong>Home screen choices:</strong> your layout, dock, pages and grid size if you use the optional launcher.") + p(
        "These are stored on your phone. Search terms and the titles you open are also sent over the internet to load results, as described in section 6.")))
    s.append(("local", "4. Information processed only on your phone", table(
        ["Information", "Why ReelHome uses it", "Where it is kept"],
        [["Taste profile and setup answers", "To personalise recommendations", "Private app storage on your phone"],
         ["Watchlist, likes, dislikes and watched marks", "To run those features and improve recommendations", "Private app database on your phone"],
         ["Recently viewed titles and search history", "To show recent items and improve recommendations", "Private app database on your phone"],
         ["Recommendations already shown", "To avoid repeating the same picks", "Private app database on your phone"],
         ["Installed apps list", "To show and open your apps on the optional home screen and app drawer", "Read from Android when needed, never uploaded"],
         ["Home screen layout, dock and grid settings", "To run the optional home screen", "Private app storage on your phone"],
         ["Short-term movie information cache", "To load screens faster and reduce repeated requests", "Private app database on your phone"],
         ["Ad pause time and ad frequency counters", "To respect the rewarded ad-free period and ad limits", "Private app storage on your phone"]]) + p(
        "ReelHome turns off Android cloud backup for its data (<code>allowBackup=\"false\"</code>), so this information is not copied to your Google backup. We cannot see it, and it is not linked to your identity.")))
    s.append(("automatic", "5. Information collected automatically", p(
        "Some information is sent automatically when the app connects to the internet:") + ul(
        "<strong>IP address and basic request information</strong> (such as time and app version in standard network headers) reach every server the app contacts: our Cloudflare Worker, Google's ad servers and, for trailers or watch links you open, YouTube and other websites.",
        "<strong>Approximate location derived from your IP address</strong> may be estimated by Google for ads. ReelHome does not request Android location permissions and does not use GPS.",
        "<strong>Advertising identifiers:</strong> the Google Mobile Ads SDK can read your Android advertising ID and app set ID.",
        "<strong>Device information:</strong> such as device model, operating system version, language and screen size, collected by the Google Mobile Ads SDK.",
        "<strong>Advertising interactions:</strong> ad impressions, taps and video views, collected by Google AdMob.",
        "<strong>Diagnostic information:</strong> such as crash logs, app launch time, hang rate and energy usage, which Google documents the Mobile Ads SDK may collect.") + p(
        "See section 13 for the separate, optional Meta measurement feature in supported versions.")))
    s.append(("movie-data", "6. Movie searches and title requests", p(
        "To show titles, images, cast, trailers and availability, the app requests data from <strong>The Movie Database (TMDB)</strong>. These requests go first to a <strong>ReelHome Cloudflare Worker</strong>, a small server we run on Cloudflare, which adds our TMDB API key and forwards the request to TMDB.",
        "Requests contain the search words you type, the IDs of titles and people you open, filter choices and the region and language settings used for results. They do not contain your name, contact details, advertising ID, watchlist or taste profile.",
        "Our Worker code does not write request logs. To speed up the app, Cloudflare's network caches responses for the same request address: <strong>movie data for up to 30 minutes</strong> and <strong>images for up to 30 days</strong>. Because a search request's address includes the search words, a search term can remain in that cache for up to 30 minutes. Cached entries are not linked to you. Cloudflare and TMDB process the IP address of each connection under their own policies: " + CLOUDFLARE_PRIVACY + " and " + TMDB_PRIVACY + ".")))
    s.append(("ads", "7. Advertising, identifiers and consent", p(
        "ReelHome is free and funded by ads from <strong>Google AdMob</strong>. The Google Mobile Ads SDK in the app collects and shares the information listed in section 5 with Google to deliver ads, measure them, limit how often you see them, prevent fraud and, where allowed, personalise them.",
        "<strong>Personalised and non-personalised ads.</strong> Personalised ads use information such as your advertising ID and past activity to choose ads. Non-personalised ads rely on context and approximate location instead. Which you see depends on your consent choices, your Android settings and Google's policies.",
        "<strong>Consent.</strong> The app uses Google's User Messaging Platform (UMP). Each time the app starts, it checks with Google whether a consent or privacy message applies to you, for example under European data protection rules (EEA, UK, Switzerland) or certain US state privacy laws, and shows Google's message when one is required. Ads are requested only when Google's consent check allows it.",
        "<strong>Changing your choice.</strong> Where privacy choices apply, an <strong>Ad privacy choices</strong> link appears in <strong>Profile</strong>. It reopens Google's message so you can change or withdraw consent at any time. You can also reset or delete your advertising ID, or opt out of ads personalisation, in Android settings (usually <strong>Settings &gt; Privacy &gt; Ads</strong>, or <strong>Settings &gt; Google &gt; Ads</strong>).") + p(
        "Google's use of this information is described in " + GOOGLE_PARTNERS + " and the " + GOOGLE_PRIVACY + ". More about ad placements is on the " + L_ADS + " page.")))
    s.append(("purposes", "8. Why we use information", table(
        ["Purpose", "Information used"],
        [["Showing movies, series, search results and availability", "Search words, title requests, region and language settings, IP address"],
         ["Personal recommendations", "Taste profile, watchlist, reactions and history, processed on your phone"],
         ["Running the optional home screen", "Installed apps list and layout, processed on your phone"],
         ["Optional daily alerts", "Your chosen notification topics, processed on your phone, plus movie data requests"],
         ["Showing ads and keeping the app free", "Advertising ID, device information, IP address, ad interactions and diagnostics, handled by Google AdMob"],
         ["Respecting your privacy choices", "Consent status stored on your phone by Google's UMP SDK"],
         ["Answering your emails", "Your email address and anything you write to us"]])))
    s.append(("sharing", "9. Third parties and data sharing", p(
        "We do not sell personal information. Information reaches these third parties only as described:") + table(
        ["Service", "What it receives", "Policy"],
        [["Google AdMob, Google Mobile Ads SDK and User Messaging Platform (Google Play services)", "Advertising ID, app set ID, device information, IP address, ad interactions, diagnostics, consent status", GOOGLE_PRIVACY],
         ["Meta (optional)", "With separate permission, website pages, clicks, browser identifiers and device information, or Android app installs and activity, advertising ID and technical details", '<a href="https://www.facebook.com/privacy/policy/" rel="noopener">Meta Privacy Policy</a>'],
         ["Cloudflare (our Workers)", "Movie requests including search words, configuration requests, optional usage events and your IP address", CLOUDFLARE_PRIVACY],
         ["The Movie Database (TMDB)", "Movie data requests forwarded by our Worker", TMDB_PRIVACY],
         ["JustWatch (through TMDB)", "Nothing from the app directly. Watch-option pages you open in your browser are run by TMDB and JustWatch", '<a href="https://www.justwatch.com/in/privacy-policy" rel="noopener">JustWatch Privacy Policy</a>'],
         ["YouTube", "Only when you tap Watch trailer, which opens YouTube outside ReelHome", GOOGLE_PRIVACY],
         ["Android share sheet and apps you choose", "Only when you share a title, the app or contact you pick receives the shared text", "Policy of the app you choose"]]) + p(
        "We may disclose information if required by law. ReelHome does not use cloud sync or any other ReelHome account service in version " + APP_VERSION + ".")))
    s.append(("retention", "10. Data retention", ul(
        "<strong>On your phone:</strong> until you remove it in the app, clear ReelHome's storage, or uninstall the app.",
        "<strong>Cloudflare cache:</strong> movie data up to 30 minutes and images up to 30 days, as described in section 6.",
        "<strong>Google, Cloudflare, TMDB and, if enabled, Meta:</strong> under their own retention policies, linked above.",
        "<strong>Emails to us:</strong> kept as long as needed to answer you and for our records, then deleted on request where the law allows.")))
    s.append(("security", "11. Security", p(
        "Connections from the app to our Worker, TMDB and Google use encrypted HTTPS (TLS). Information on your phone is kept in ReelHome's private app storage, which other apps cannot read under Android's normal security model. Our TMDB API key is held on the Worker, not in the app. No method of storage or transmission is completely secure, but we keep what we hold to a minimum.")))
    s.append(("international", "12. International processing", p(
        "ReelHome uses third-party service providers, including Google, Cloudflare, TMDB, Vercel and Meta, that may process information in countries other than your country of residence, including the United States. These providers process information in accordance with their applicable privacy policies and legal obligations.")))
    s.append(("website", "13. Information processed when you visit this website", p(
        "This website is a static site hosted by Vercel. When you open a page, your browser sends an ordinary web request containing your IP address, your browser and device type, your language settings, the address of the page, including any parameters in the link you followed (such as <code>utm_source</code> or <code>fbclid</code> when you arrive from an ad), and, if your browser shares it, the site that referred you. Vercel receives this information to deliver the pages and to keep the service secure. See the " + VERCEL_PRIVACY + ". We have not enabled Vercel Web Analytics or Speed Insights for this website.",
        "<strong>Website advertising measurement.</strong> Only if you choose Allow, this website loads the Meta Pixel. It sends page views on our home, download, about, FAQ, support and contact pages, a view of our download page, clicks on our Google Play buttons (with where the button was), and which screenshot, feature or home-screen information you open. Meta may also receive the page address including campaign parameters, referrer, IP address, browser and device information and cookie identifiers, and may associate these events with your account. The Meta dataset that receives these events is managed through a business account that is also used for other online store services, so those who manage that account can see them. A Google Play click is not an installation. Declining has no effect on access. See the <a href='/cookies/'>Cookie Policy</a>.",
        "<strong>Google Play badge and links.</strong> The Google Play badge image is loaded from Google's servers when a page opens, so Google receives your IP address and ordinary browser information, whatever your measurement choice. We ask your browser not to send the page address with that request. When you open Google Play, Google handles your visit under its own policy.",
        "<strong>Campaign tag.</strong> If you arrive from our launcher campaign link (<code>utm_source=meta</code> and <code>utm_campaign=reelhome_launcher</code>), we keep those two values in the addresses of pages you move to and add them to the Google Play link as its referrer. They name a campaign, not a person, and we do this without cookies or browser storage. Google Play may pass the referrer to the installed app, which reads it on your phone through the Google Play Install Referrer service only to decide whether to introduce the optional home screen. Google Play does not guarantee that the referrer is kept. The app reads the install referrer on your phone during first setup, however you installed, and does not send it anywhere.",
        "<strong>Ads for ReelHome on Facebook and Instagram.</strong> We may promote ReelHome with paid ads on Facebook and Instagram. When you see or tap one of these ads, Meta processes that activity on its own platforms under the <a href=\"https://www.facebook.com/privacy/policy/\" rel=\"noopener\">Meta Privacy Policy</a>. In app versions without a Meta ad measurement control, ReelHome does not send app events to Meta. This paid promotion is separate from the Google AdMob ads shown inside the ReelHome app, described in section 7.",
        "<strong>Optional usage statistics.</strong> Where offered, use Profile &gt; Privacy to choose whether to send ReelHome action names, app version, event time, a random ID for each event, package, schema version and consent flag to our Cloudflare service. This helps us improve features. These counters are separate from Meta and omit search text, titles and persistent user IDs. You can turn them off at any time. Cloudflare handles the network request including your IP address.",
        "<strong>Optional in-app measurement.</strong> Where available, you can allow the Meta SDK to report installs, app opens and actions to measure and improve our campaigns. Examples include completing setup, opening a tab, performing a search, viewing a title, tapping a trailer or provider link, changing a watchlist, opening an alert or earning a reward. We send event names without the search text, title names, movie IDs, installed app list or quiz answers. Meta may receive the advertising ID, app and device identifiers, IP address, timestamps and technical information and associate activity with your Meta account.",
        "Measurement is off by default. To turn it on or off, use <strong>Profile &gt; Privacy &gt; Meta ad measurement</strong> if shown. Switching it off stops new events. It does not erase earlier events or cancel transfers already queued. See the Meta Privacy Policy above for data retention, controls and rights. You can use ReelHome without opting in. AdMob choices are separate.",
        "If you email us from a link on this site, we receive your email address and message.")))
    s.append(("children", "14. Children's privacy", p(
        "ReelHome is intended for adults aged 18 and over. We do not direct the app to children. Movie information comes from TMDB with adult titles excluded from results. If you believe a child has sent us personal information, email us and we will delete it.")))
    s.append(("rights", "15. Your choices and rights", p(
        "Depending on where you live, you may have rights to access, correct or delete personal information, to object to or restrict some processing, to opt out of targeted advertising, and to withdraw consent. Because ReelHome keeps your app data on your phone and has no accounts, most of these choices are in your hands directly:") + ul(
        "Delete your ReelHome data: see " + L_DELETE + ".",
        "Change or withdraw ad consent: <strong>Profile &gt; Ad privacy choices</strong>, where shown.",
        "Limit ad tracking: reset or delete your advertising ID in Android settings.",
        "Notifications: turn them off in <strong>Profile</strong> or in Android settings.") + p(
        f"For any other request, email {mail('ReelHome privacy request')}. We do not hold your app data, so we may be unable to identify information that relates to you, but we will explain what we can do. For data held by Google, Cloudflare or TMDB, you can also contact them directly.")))
    s.append(("deletion", "16. Deleting your information and withdrawing consent", p(
        "In the app, go to <strong>Profile &gt; Privacy &gt; Clear discovery data</strong> to remove your taste profile, watchlist, reactions, viewing and search history and turn off alerts. To remove everything, including the home screen layout and consent status, clear ReelHome's storage in Android settings or uninstall the app. To withdraw ad consent, use <strong>Ad privacy choices</strong> in <strong>Profile</strong>. Full steps: " + L_DELETE + ".")))
    s.append(("changes", "17. Changes to this policy", p(
        "We will update this page when the app or our practices change, and change the date at the top. For significant changes, we will also note them in the app's release notes on Google Play.")))
    s.append(("contact", "18. Contact", p("ReelHome Team") + contact_card("ReelHome privacy request", "Privacy questions and requests")))
    doc_page("/privacy/", "Privacy Policy – ReelHome",
             "How the ReelHome Android app and website handle information: local storage, TMDB and Cloudflare requests, Google AdMob ads and consent.",
             "Privacy Policy", updated_line(), s, priority="0.8", eyebrow="Legal")


# --------------------------------------------------------------------------------------
# Terms and Conditions
# --------------------------------------------------------------------------------------
def terms():
    s = [
        ("acceptance", "1. Acceptance of these terms", p(
            f"These terms apply to the ReelHome Android app and this website, provided by the operator of ReelHome named in our <a href=\"/privacy/#developer\">Privacy Policy</a> (\"we\"). By installing or using ReelHome you agree to them. If you do not agree, please do not use the app.")),
        ("scope", "2. What ReelHome is", p(
            "ReelHome helps you discover movies and TV series, get personal recommendations, keep a watchlist and, if you choose, use a movie-themed Android home screen. ReelHome is a discovery app. It does not host, stream, sell or distribute movies or episodes.")),
        ("eligibility", "3. Eligibility", p(
            "ReelHome is intended for adults aged 18 and over.")),
        ("free", "4. Free, advertising-supported service", p(
            "ReelHome is free. There is no subscription, no in-app purchase and no payment of any kind to us. The app is supported by Google AdMob advertising shown inside the discovery experience, as described on the " + L_ADS + " page.",
            "<strong>Rewarded ads are optional.</strong> You may choose to watch a rewarded ad to pause other ads for a limited period. Rewarded ads are not always available, and the pause has no cash value.")),
        ("launcher", "5. The optional Android launcher", p(
            "You can choose to set ReelHome as your Android home screen through Android's own home app dialog. This is optional. You can return to another home screen at any time in Android settings. ReelHome does not change, remove or uninstall apps without your action, and uninstall requests always show Android's own confirmation.")),
        ("permitted", "6. Permitted use", p(
            "We grant you a personal, non-exclusive, non-transferable, revocable licence to use ReelHome for your own non-commercial purposes, in line with these terms and the Google Play terms that apply to your download.")),
        ("prohibited", "7. Acceptable use and prohibited activities", p("You agree not to:") + ul(
            "copy, modify, resell or redistribute the app, its content or its data;",
            "decompile, reverse engineer or extract the app's code or API keys except as the law allows;",
            "scrape, bulk-download or automate requests to ReelHome's servers or the data sources behind them;",
            "interfere with, overload or try to break the app's security or the services it uses;",
            "generate fake ad impressions or clicks, or otherwise abuse the advertising;",
            "use ReelHome in a way that breaks the law or infringes anyone's rights.")),
        ("responsibility", "8. Your responsibilities", p(
            "You are responsible for your device, your internet connection and any data charges, for the apps you choose to open or uninstall from the ReelHome home screen, and for checking a title's suitability before watching it elsewhere.")),
        ("content", "9. Movie information and accuracy", p(
            "Titles, descriptions, images, cast, ratings and trailers come from The Movie Database (TMDB). Streaming availability comes from JustWatch through TMDB. This product uses the TMDB API but is not endorsed or certified by TMDB. This information is supplied by third parties and may be incomplete, out of date or incorrect, and availability can differ from what a streaming service actually offers. Recommendations are suggestions only.")),
        ("providers", "10. External streaming providers and third-party subscriptions", p(
            "ReelHome may show and link to streaming, rental or purchase services. We are not affiliated with them unless we say so. Any account, subscription, rental or purchase you make there is between you and that provider, under its own terms, prices and policies.")),
        ("ip", "11. Intellectual property and trademarks", p(
            "The ReelHome name, icon, design and code belong to ReelHome. Movie titles, posters, images and trailers belong to their respective rights holders. Third-party names, logos and trademarks, including those of streaming services, Google, YouTube, TMDB and JustWatch, belong to their owners and are used only to identify them. See " + L_ATTR + ".")),
        ("third-party", "12. Third-party services and external links", p(
            "ReelHome relies on services we do not control, including Google AdMob, Google Play services, TMDB, Cloudflare and YouTube. Their terms and privacy policies apply when you use them. Links to external websites are provided for convenience, and we are not responsible for their content.")),
        ("availability", "13. Service availability, updates and changes", p(
            "We try to keep ReelHome working, but we do not guarantee that it will always be available, error-free or compatible with every device. Movie data and ads depend on third-party services and may be unavailable at times. We may update, change, add or remove features, and we may stop providing the app. Updates may be required to keep using it.")),
        ("disclaimer", "14. Disclaimer", p(
            "ReelHome is provided \"as is\" and \"as available\". To the fullest extent permitted by applicable law, we make no warranties of any kind about the app, its content or the information it shows. Also see our <a href=\"/disclaimer/\">Disclaimer</a>.")),
        ("liability", "15. Limitation of liability", p(
            "To the extent permitted by applicable law, we are not liable for any indirect, incidental, special or consequential loss, or for loss of data, arising from your use of ReelHome, third-party content or services, or decisions you make based on the information shown. Nothing in these terms limits liability that cannot be limited under applicable law, or your rights as a consumer.")),
        ("changes", "16. Changes to these terms", p(
            "We may update these terms. The date at the top shows the latest version. Continuing to use ReelHome after a change means you accept the updated terms.")),
        ("contact", "17. Contact", p("ReelHome Team") + contact_card("ReelHome terms question", "Questions about these terms")),
    ]
    doc_page("/terms/", "Terms and Conditions – ReelHome",
             "Terms for using ReelHome, the free, ad-supported movie discovery app for Android with an optional home screen.",
             "Terms and Conditions", updated_line(), s, priority="0.6", eyebrow="Legal")


# --------------------------------------------------------------------------------------
# Data deletion (two URLs)
# --------------------------------------------------------------------------------------
def deletion_sections():
    return [
        ("no-account", "There is no ReelHome account", p(
            "<strong>ReelHome does not require account registration or login. There is no ReelHome account to delete.</strong> Your ReelHome data is stored on your phone, and the steps below remove it. We do not hold a copy on our servers.")),
        ("discovery", "Clear discovery data in the app", ol(
            "Open ReelHome and tap <strong>Profile</strong>.",
            "In the <strong>Privacy</strong> section, tap <strong>Clear discovery data</strong>.",
            "Tap <strong>Delete</strong> to confirm.") + p(
            "This removes your taste profile and setup answers, watchlist, likes, dislikes, watched marks, viewing and search history and the list of recommendations already shown, and turns off alerts. Your home screen layout stays as it is.")),
        ("history", "Clear only viewing and search history", p(
            "In <strong>Profile &gt; Privacy</strong>, tap <strong>Clear watch history and searches</strong>. This removes recently viewed titles, watched marks and search history, and keeps your watchlist and preferences.")),
        ("preferences", "Change or reset your movie preferences", p(
            "In <strong>Profile</strong>, tap <strong>Edit preferences</strong> to change your answers, or <strong>Restart setup</strong> to go through setup again. <strong>Clear discovery data</strong> removes the taste profile completely.")),
        ("watchlist", "Remove watchlist entries", p(
            "Open the <strong>Watchlist</strong> tab and tap the remove icon next to a title, or open a title and tap <strong>Saved</strong> to remove it.")),
        ("launcher", "Reset the home screen layout and stop using the launcher", p(
            "To stop using ReelHome as your home screen, go to <strong>Profile</strong> and tap <strong>Change home app</strong>, or open Android <strong>Settings &gt; Apps &gt; Default apps &gt; Home app</strong> and choose another home screen. The layout itself (pages, dock and grid) is removed when you clear ReelHome's storage or uninstall the app. Menu names vary between phone makers.")),
        ("storage", "Remove everything: clear storage or uninstall", ol(
            "Open Android <strong>Settings &gt; Apps &gt; ReelHome &gt; Storage</strong>.",
            "Tap <strong>Clear storage</strong> (sometimes <strong>Clear data</strong>) and confirm.") + p(
            "This deletes all ReelHome data on the phone, including the home screen layout, cached movie information and your saved consent choices. Uninstalling ReelHome does the same. Deleted data cannot be recovered.")),
        ("ads", "Advertising ID and ad consent", ul(
            "To change or withdraw ad consent, tap <strong>Ad privacy choices</strong> in <strong>Profile</strong>, where it appears.",
            "To reset or delete your advertising ID, open Android settings, usually <strong>Settings &gt; Privacy &gt; Ads</strong> or <strong>Settings &gt; Google &gt; Ads</strong>.",
            "Manage Google ad personalisation at " + GOOGLE_ADS_SETTINGS + ".")),
        ("third-parties", "Data held by other services", p(
            "Deleting ReelHome data on your phone does not delete information that Google, Cloudflare or TMDB hold independently, such as advertising data or network logs. Those services keep it under their own policies: " + GOOGLE_PRIVACY + ", " + CLOUDFLARE_PRIVACY + ", " + TMDB_PRIVACY + ".")),
        ("contact", "Privacy requests", p(
            "If you have a question or request about your information, email us. We will reply and explain what we can do. Because we do not hold your app data, we cannot delete data on your phone for you.") + contact_card("ReelHome data deletion request", "Contact ReelHome Support")),
    ]


def deletion():
    intro = updated_line()
    doc_page("/delete-account/", "Delete Your Data – ReelHome",
             "How to delete your ReelHome data. ReelHome has no accounts: clear discovery data in the app, clear storage or uninstall.",
             "Delete your ReelHome data", intro, deletion_sections(), priority="0.7", eyebrow="Your data")
    doc_page("/delete-data/", "Delete Your Data – ReelHome",
             "How to delete your ReelHome data. ReelHome has no accounts: clear discovery data in the app, clear storage or uninstall.",
             "Delete your ReelHome data", intro, deletion_sections(), canonical="/delete-account/",
             include_in_sitemap=False, eyebrow="Your data")


# --------------------------------------------------------------------------------------
# Advertising and consent
# --------------------------------------------------------------------------------------
def advertising():
    s = [
        ("funding", "How ReelHome is funded", p(
            "ReelHome is free and has no purchases or subscriptions. It is funded by ads served by Google AdMob, Google's mobile advertising platform. ReelHome does not sell your data, and this website itself shows no ads.")),
        ("placements", "Where ads appear", table(
            ["Format", "Where and when", "Default limits"],
            [["Native ad", "A card labelled <strong>Sponsored</strong> between rows on the discovery home feed", "After every 4 rows"],
             ["Interstitial (full-screen)", "Sometimes, when you leave a title page, a natural break", "At most every 4th title page, at least 4 minutes apart, no more than 3 per session"],
             ["Rewarded video", "Only when you tap <strong>Watch an ad to pause ads for 2 hours</strong> in <strong>Profile</strong>", "Always your choice"]]) + p(
            "Ads <strong>never</strong> appear on the optional ReelHome home screen, when the app starts, over other apps, or as a condition of choosing (or not choosing) the launcher. The limits above are the app's defaults and are designed to keep ads light.")),
        ("rewarded", "Rewarded ads and ad-free time", p(
            "If you finish a rewarded video, ReelHome pauses native and interstitial ads for 2 hours and shows when ads resume in <strong>Profile</strong>. If you close the video early, or no rewarded ad is available, nothing is unlocked and nothing else changes. Rewarded ads are never required to use any feature.")),
        ("data", "What information ads use", p(
            "The Google Mobile Ads SDK in the app collects and shares the following with Google for advertising, measurement, analytics and fraud prevention:") + ul(
            "your Android <strong>advertising ID</strong> and <strong>app set ID</strong>;",
            "your <strong>IP address</strong>, which can be used to estimate your general location;",
            "<strong>device information</strong> such as model, operating system and language;",
            "<strong>ad interactions</strong> such as impressions, taps and video views;",
            "<strong>diagnostic information</strong> such as crash logs and app performance.") + p(
            "This information is encrypted in transit. ReelHome itself does not receive your individual ad data. See " + GOOGLE_PARTNERS + ".")),
        ("personalised", "Personalised and non-personalised ads", p(
            "Personalised ads are chosen using information such as your advertising ID and past activity. Non-personalised ads are chosen from context, like the app you are using and your approximate location, rather than your past behaviour, although Google may still use data to measure ads and prevent fraud. Which you see depends on your consent choices, your Android ad settings and the law where you live.")),
        ("consent", "Consent with Google's User Messaging Platform", p(
            "ReelHome uses Google's User Messaging Platform (UMP) SDK, a Google-certified consent tool. Each time the app starts, it asks Google whether a privacy message applies to you:") + ul(
            "<strong>Europe:</strong> in the EEA, the UK and Switzerland, Google's consent message asks for your choices under the GDPR and related rules before personalised ads are used.",
            "<strong>United States:</strong> in states with applicable privacy laws, Google's message can let you opt out of the sale or sharing of personal information for targeted advertising.",
            "<strong>Elsewhere:</strong> a message is shown only if Google determines one is required.") + p(
            "The app requests ads only when Google's consent check allows it. The wording and choices in the message are Google's and are configured in our AdMob account.") + note(
            p("The consent message runs inside the Android app. This website shows no ads and does not replace your in-app consent. Its optional Meta Pixel has a separate choice, described in the <a href=\"/cookies/\">Cookie Policy</a>."))),
        ("change", "Changing your consent decisions", ol(
            "Open ReelHome and tap <strong>Profile</strong>.",
            "Tap <strong>Ad privacy choices</strong>. This link appears only where privacy choices apply to you.",
            "Update your choices in Google's message and close it.") + p(
            "If you uninstall the app or clear its storage, your choices are reset and the message may appear again next time.")),
        ("android", "Managing ads in Android settings", ul(
            "<strong>Reset or delete your advertising ID:</strong> usually <strong>Settings &gt; Privacy &gt; Ads</strong> or <strong>Settings &gt; Google &gt; Ads</strong>. When the ID is deleted, apps receive a string of zeros instead.",
            "<strong>Ad personalisation across Google:</strong> manage it at " + GOOGLE_ADS_SETTINGS + ".") + p(
            "Menu names vary between phone makers and Android versions.")),
        ("promotion", "Our own ads on Facebook and Instagram", p(
            "ReelHome may also be promoted with paid ads on Facebook and Instagram. That promotion is separate from the AdMob ads inside the app: Meta shows our ads on its own platforms. The optional website Pixel measures visits and Google Play clicks only with your permission. Manage it in Cookie choices. If your app offers Meta ad measurement, you may opt in to sending install and activity events, identifiers and device information. It is off by default. Change it in Profile &gt; Privacy at any time. See section 13 of the " + L_PRIVACY + ".")),
        ("links", "Google policies", ul(
            GOOGLE_PARTNERS,
            GOOGLE_PRIVACY,
            '<a href="https://policies.google.com/technologies/ads" rel="noopener">How Google uses advertising</a>',
            '<a href="https://support.google.com/googleplay/android-developer/answer/6048248" rel="noopener">About the Android advertising ID</a>')),
        ("contact", "Questions", contact_card("ReelHome advertising question", "Questions about ads or consent")),
    ]
    doc_page("/advertising/", "Advertising and Consent – ReelHome",
             "How ReelHome uses Google AdMob ads, what data ads use, and how to change consent and Android ad settings.",
             "Advertising and Consent", updated_line(), s, priority="0.6", eyebrow="Legal")


# --------------------------------------------------------------------------------------
# Permissions
# --------------------------------------------------------------------------------------
def permissions():
    s = [
        ("overview", "Overview", p(
            "This page lists what ReelHome " + APP_VERSION + " asks Android for, and why. It is based on the app's AndroidManifest.xml. The only permission Android will ask you about directly is notifications, and only if you turn alerts on.")),
        ("declared", "Permissions ReelHome declares", table(
            ["Permission", "What it lets ReelHome do", "When it is used"],
            [["Internet access<br><code>INTERNET</code>", "Load movie information, images and ads", "Whenever the app needs data"],
             ["Network state<br><code>ACCESS_NETWORK_STATE</code>", "Check whether you are online before loading data or scheduling alerts", "In the background of normal use"],
             ["Notifications<br><code>POST_NOTIFICATIONS</code>", "Show the optional daily alert", "Requested only when you turn alerts on in Profile (Android 13 and later)"],
             ["Request to uninstall apps<br><code>REQUEST_DELETE_PACKAGES</code>", "Start uninstalling an app from the ReelHome home screen", "Only when you choose Uninstall. Android always shows its own confirmation, and nothing is removed without it"]])),
        ("launcher", "Home screen and installed apps", p(
            "To work as an optional home screen, ReelHome declares a home screen entry so it appears in Android's list of home apps. Android shows ReelHome as your home screen only if you pick it. You can keep your existing home screen, and switch back at any time in <strong>Settings &gt; Apps &gt; Default apps &gt; Home app</strong>.",
            "To show your apps, ReelHome uses Android's package visibility rules and the standard LauncherApps interface to list apps that have a launcher icon, and to find your phone, messages, browser and camera apps for the dock. It uses this only to display and open apps. The app list and your layout stay on your phone and are never uploaded. ReelHome does not read call logs, messages, photos or anything inside other apps.")),
        ("library", "Permissions added by Google libraries", p(
            "Android combines the permissions of the libraries an app uses with its own. Three matter here:") + ul(
            "<strong>Advertising ID</strong> (<code>com.google.android.gms.permission.AD_ID</code>): the Google Mobile Ads SDK declares this so ads can use your advertising ID. In versions with optional Meta ad measurement, the Meta SDK may also use it after you opt in. You can reset or delete the ID in Android settings.",
            "<strong>Play Install Referrer</strong>: Google's referrer library lets the app read, on your phone, which link led to the install, so it can decide whether to introduce the optional home screen.",
            "<strong>Background work</strong>: Android's WorkManager, which runs the optional once-a-day alert check, uses permissions such as <code>RECEIVE_BOOT_COMPLETED</code> and <code>WAKE_LOCK</code> to reschedule the check after a restart and finish it reliably. The check runs only if you turn alerts on, and only with a network connection.") + p(
            "The complete merged list appears on the app's Google Play page under <strong>App permissions</strong>.")),
        ("not-used", "What ReelHome does not request", p(
            "ReelHome does not request permission to access your location (precise or approximate), camera, microphone, contacts, call log, SMS, photos and media, files, or body sensors. Approximate location for ads is estimated by Google from your IP address, not from your phone's location services.")),
        ("contact", "Questions", contact_card("ReelHome permissions question", "Questions about permissions")),
    ]
    doc_page("/permissions/", "App Permissions – ReelHome",
             "Every Android permission ReelHome uses and why: internet, notifications, uninstall requests, home screen and advertising ID.",
             "App permissions", updated_line(), s, priority="0.5", eyebrow="Your data")


# --------------------------------------------------------------------------------------
# Attribution, cookies, disclaimer
# --------------------------------------------------------------------------------------
def attribution():
    s = [
        ("tmdb", "The Movie Database (TMDB)", p(
            "<strong>This product uses the TMDB API but is not endorsed or certified by TMDB.</strong>",
            "Movie and TV information, images and trailer references in ReelHome come from <a href=\"https://www.themoviedb.org/\" rel=\"noopener\">The Movie Database (TMDB)</a>. The same notice appears in the app's About section and at the foot of the home feed.")),
        ("justwatch", "JustWatch", p(
            "Streaming, rental and purchase availability in ReelHome is provided by " + JUSTWATCH + " through TMDB. Watch-option pages you open from the app are run by TMDB and JustWatch.")),
        ("rights", "Rights in titles, images and marks", ul(
            "Movie and series titles, posters, backdrops, stills and trailers belong to their respective studios, distributors and other rights holders.",
            "Names and logos of streaming services, and the Google, Google Play, YouTube, TMDB and JustWatch names and logos, are trademarks of their owners.",
            "The screenshots on this website show ReelHome displaying third-party artwork supplied through TMDB. That artwork belongs to its rights holders and is shown only to illustrate how the app works.",
            "ReelHome is an independent discovery app. It is not affiliated with, sponsored by or endorsed by any studio or streaming service, and it has no partnerships with them.") + p(
            "ReelHome does not host, stream or distribute copyrighted movies or episodes.")),
        ("reelhome", "ReelHome's own materials", p(
            f"The ReelHome name, icon, illustrations and app design are &copy; <span data-year>{__import__('datetime').date.today().year}</span> ReelHome. The website uses the Plus Jakarta Sans typeface under the SIL Open Font License 1.1.")),
        ("concerns", "Copyright concerns", p(
            "If you believe content in ReelHome or on this website infringes your rights, email us with the title or page concerned, what you own, and how to reach you. We will review it promptly. Because movie data and images come from TMDB, we may also refer you to TMDB, who can correct or remove material at its source.") + contact_card("ReelHome copyright concern", "Report a copyright concern")),
    ]
    doc_page("/attribution/", "Copyright and Attribution – ReelHome",
             "TMDB and JustWatch attribution, third-party rights and how to report a copyright concern about ReelHome.",
             "Copyright and attribution", updated_line(), s, priority="0.4", eyebrow="Legal")


def cookies():
    s = [
        ("choice", "Your choice", p(
            "You can browse ReelHome without accepting advertising cookies. We load Meta Pixel only after you select Allow. Use Cookie choices in the footer to decline or change your mind. A Global Privacy Control signal keeps the Pixel off.",
            "We remember your choice in your browser for up to 180 days using local storage named reelhome_pixel_v1. Clearing site data removes this preference. If storage is blocked, the choice may last only for the page.")),
        ("pixel", "What Meta receives", p(
            "If you allow measurement, the site sends these to the Meta Pixel (ID 2041004783112823): page views on the home, download, about, FAQ, support and contact pages; a view of the download page; clicks on our Google Play buttons; and screenshots, features or home-screen information you open. The Meta dataset that receives these events is managed through a business account that is also used for other online store services, so those who manage that account can see them. We label our events as ReelHome. A click does not tell us that you installed the app.",
            "Meta may receive the page address, campaign or click parameters, referrer, IP address, device and browser information and identifiers. Cookies such as _fbp and _fbc can help match activity to ads. We do not send your name, email address or phone number, and we have not turned on advanced matching. Meta may link activity to your account and process data outside your country. See the <a href='https://www.facebook.com/privacy/policy/' rel='noopener'>Meta Privacy Policy</a> for retention and controls.")),
        ("other", "Other things your browser does", p(
            "The Google Play badge image comes from Google's servers. Pages do not set Google cookies for it, and we ask your browser not to send the page address. A launcher campaign tag, if you arrived with one, is carried in page addresses and the Google Play link, not stored.")),
        ("withdraw", "Changing your choice", p(
            "Decline stops new website measurement, clears accessible first-party Meta cookies on this site and reloads an active measurement page. It cannot remove data already sent or cookies on other domains. Your browser settings can remove stored site data.")),
        ("hosting", "Hosting and the Android app", p(
            "Vercel receives ordinary network requests including page addresses and IP addresses to serve this website. Your website choice is separate from Android usage statistics, Meta app measurement and Google AdMob choices. Read our " + L_PRIVACY + " or email " + mail() + ".")),
    ]
    doc_page("/cookies/", "Cookie Policy – ReelHome", "Choose how ReelHome measures website visits with Meta Pixel.",
             "Cookie Policy", updated_line(), s, priority="0.3", eyebrow="Legal")


def disclaimer():
    s = [
        ("discovery", "A discovery app, not a streaming service", p(
            "ReelHome helps you find movies and series. It does not host, stream, sell or distribute any movie or episode, and it does not provide access to pirated content. To watch a title, use a service that offers it, under that service's terms.")),
        ("accuracy", "Information accuracy", p(
            "Movie details, ratings, images and trailers come from TMDB, and streaming availability from JustWatch through TMDB. We do not control this information, and it may be incomplete, out of date or wrong. Availability, prices and catalogues change often and can differ by region and device.")),
        ("recommendations", "Recommendations", p(
            "Recommendations are automated suggestions based on the preferences you give and how you use the app. They are not reviews or endorsements, and they may not suit everyone. Check ratings and content advice before watching.")),
        ("affiliation", "No affiliation", p(
            "ReelHome is independent and is not affiliated with, sponsored by or endorsed by TMDB, JustWatch, Google, YouTube, or any studio or streaming service.")),
        ("ads", "Advertising", p(
            "Ads in ReelHome are served by Google AdMob. We do not choose individual ads and are not responsible for advertisers' products or claims.")),
        ("launcher", "Optional launcher", p(
            "If you use ReelHome as your home screen, you remain responsible for the apps you open, move or choose to uninstall. Uninstalls always go through Android's confirmation.")),
        ("more", "More", p("See the <a href=\"/terms/\">Terms and Conditions</a> for the full terms, including limitation of liability.")),
    ]
    doc_page("/disclaimer/", "Disclaimer – ReelHome",
             "ReelHome is a movie discovery app, not a streaming service. Information comes from TMDB and JustWatch and may change.",
             "Disclaimer", updated_line(), s, priority="0.3", eyebrow="Legal")


# --------------------------------------------------------------------------------------
# About, contact, support, FAQ, download
# --------------------------------------------------------------------------------------
def about():
    s = [
        ("what", "What ReelHome is", p(
            "ReelHome is an Android app for discovering movies and TV series. It learns what you like through a short setup quiz and your reactions, recommends titles that fit, and shows trailers, cast and where each title is available in India.")),
        ("why", "Why it exists", p(
            "Choosing what to watch takes too long. ReelHome puts personal picks, trending titles and availability in one place, so you can decide quickly and get back to watching.")),
        ("launcher", "An optional home screen", p(
            "ReelHome can also be your phone's home screen, with your apps, a dock and an app drawer alongside your movie picks. It is entirely optional: you choose it in Android's own dialog, and you can switch back whenever you like. The home screen never shows ads.")),
        ("model", "Free and ad-supported", p(
            "ReelHome is free, with no subscription, purchases or account. Google AdMob ads inside the discovery experience keep it that way, and an optional rewarded video lets you pause ads for a while. More on the " + L_ADS + " page.")),
        ("privacy", "Privacy by default", p(
            "ReelHome does not ask who you are. Your preferences, watchlist and home screen layout are stored on your phone, and the list of apps on your phone never leaves it. Movie requests go through our own server so that our API key stays off your device. Read the " + L_PRIVACY + ".")),
        ("team", "Who we are", p(
            "ReelHome is built and published by the ReelHome Team. Movie information is provided by TMDB, and streaming availability by JustWatch.") + contact_card("Hello from the ReelHome website", "Get in touch")),
    ]
    doc_page("/about/", "About ReelHome – Movie Discovery for Android",
             "What ReelHome is, why it exists, how it stays free and who builds it.",
             "About ReelHome", '<p class="lead">Personal movie and series discovery for Android, with an optional home screen.</p>',
             s, toc=False, priority="0.7", eyebrow="About")


def contact():
    rows = [
        ("General inquiries", "ReelHome inquiry", "Questions about ReelHome or this website."),
        ("Technical support", "ReelHome support", "Something not working? Include your phone model, Android version and ReelHome version (Profile > About)."),
        ("Privacy requests", "ReelHome privacy request", "Questions about your information or our Privacy Policy."),
        ("Copyright concerns", "ReelHome copyright concern", "Tell us the title or page, what you own and how to reach you."),
        ("Feedback and suggestions", "ReelHome feedback", "Ideas, feature requests and anything you would like to see."),
    ]
    cards = "".join(
        f'<div class="card"><div class="icon">{icon("mail")}</div><h3>{t}</h3><p>{d}</p>'
        f'<p class="u-mt12"><a href="mailto:{EMAIL}?subject={sub.replace(" ", "%20")}">Email: {sub}</a></p></div>'
        for t, sub, d in rows)
    body = f"""<div class="page-hero"><div class="wrap"><span class="eyebrow">Contact</span><h1>Contact ReelHome</h1>
<p class="lead">The ReelHome Team is here to help. The best way to reach us is by email.</p>
<div class="contact-card u-mw720"><p><strong>Official support email</strong><br>{mail("ReelHome inquiry")}</p>
<a class="btn btn-primary btn-sm" href="mailto:{EMAIL}">{icon("mail")}Write an email</a></div></div></div>
<div class="wrap u-pb96"><div class="grid grid-3">{cards}</div>
<p class="muted u-mt28">We read every message. Replies are sent by email. For quick fixes to common problems, see <a href="/support/">Support</a>.</p></div>"""
    page("/contact/", "Contact – ReelHome", f"Contact ReelHome Support at {EMAIL} for support, privacy requests, copyright concerns and feedback.",
         body, priority="0.6")


def support():
    s = [
        ("not-loading", "Movie information is not loading", ol(
            "Check that your phone is online, then tap <strong>Try again</strong>.",
            "If you use a VPN, private DNS or data saver, turn it off briefly and retry.",
            "Close ReelHome completely and open it again.",
            "If it still fails, update ReelHome and email us with your network (Wi-Fi or mobile and provider).")),
        ("connection", "Internet connection problems", p(
            "ReelHome needs the internet for movie data, images and ads. If you see <strong>Couldn't reach ReelHome. Check your internet connection and try again.</strong>, your phone could not reach our server. Try switching between Wi-Fi and mobile data. Your watchlist and settings stay safe on the phone.")),
        ("search", "Search issues", ul(
            "Check spelling, or try the original title or a shorter word.",
            "Use the tabs and filters to switch between movies, series and people.",
            "Recent searches are saved on your phone. Clear them in <strong>Profile &gt; Privacy &gt; Clear watch history and searches</strong>.")),
        ("watchlist", "Watchlist problems", p(
            "Tap <strong>Watchlist</strong> on a title page to save it, and <strong>Saved</strong> to remove it. The watchlist is stored on this phone only, so it does not appear on another device and is lost if you clear the app's storage or uninstall.")),
        ("preferences", "Changing your movie preferences", p(
            "Go to <strong>Profile</strong> and tap <strong>Edit preferences</strong>, or <strong>Restart setup</strong> to start again. <strong>View taste profile</strong> shows what ReelHome currently uses.")),
        ("launcher", "Changing the default launcher", ul(
            "<strong>To use ReelHome as your home screen:</strong> tap <strong>Set as home screen</strong> in Profile and choose ReelHome in Android's dialog.",
            "<strong>To switch back:</strong> tap <strong>Change home app</strong> in Profile, or open <strong>Settings &gt; Apps &gt; Default apps &gt; Home app</strong> and pick your previous home screen.",
            "Menu names vary between phone makers. Your apps are never changed by switching.")),
        ("notifications", "Notification permissions", p(
            "Turn alerts on in <strong>Profile &gt; Notifications</strong>. On Android 13 and later, allow notifications when Android asks. If you declined earlier, open <strong>Settings &gt; Apps &gt; ReelHome &gt; Notifications</strong> and turn them on. Alerts arrive at most once a day.")),
        ("consent", "Advertising consent", p(
            "To review or change your choices, tap <strong>Ad privacy choices</strong> in <strong>Profile</strong>. The link appears only where privacy choices apply, for example in the EEA, the UK or certain US states. More on the " + L_ADS + " page.")),
        ("rewarded", "Rewarded ad not available", p(
            "If you see <strong>Ad unavailable or skipped.</strong>, Google had no rewarded ad for you at that moment, or the video was closed before the end. Try again later. Ads may also be limited by your consent choices. Ad-free time starts only after a completed rewarded video.")),
        ("clear", "Clearing application data", p(
            "Use <strong>Profile &gt; Privacy &gt; Clear discovery data</strong>, or clear the app's storage in Android settings. Step-by-step instructions are on the " + L_DELETE + " page.")),
        ("update", "Updating ReelHome", p(
            {"production": "Update ReelHome from its <a href=\"" + PLAY_STORE_URL + "\" rel=\"noopener\">Google Play page</a>.",
             "open_testing": "Open-testing users receive updates through Google Play, like any other app.",
             "coming_soon": "Google Play manages updates for apps installed from its store."}[RELEASE_STATE] +
            " Your version number is in <strong>Profile &gt; About</strong>.")),
        ("bugs", "Reporting a bug", p(
            "Email " + mail("ReelHome bug report") + " with what happened, the steps to repeat it, your phone model, Android version and ReelHome version, and a screenshot if possible. Please do not include passwords or other sensitive details.")),
    ]
    doc_page("/support/", "Support – ReelHome",
             "Fix common ReelHome problems: loading, search, watchlist, launcher, notifications, ad consent and more.",
             "ReelHome support", f'<p class="lead">Quick fixes for common problems. Still stuck? Email {mail("ReelHome support")}.</p>',
             s, priority="0.6", eyebrow="Help")


def faq_page():
    body = f"""<div class="page-hero"><div class="wrap"><span class="eyebrow">FAQ</span><h1>Frequently asked questions</h1>
<p class="lead">Answers about ReelHome, ads, privacy and the optional home screen.</p></div></div>
<div class="wrap u-pb96">{faq_html(FAQ)}
<p class="muted u-mt28">Didn't find your answer? Email {mail("ReelHome question")}.</p></div>"""
    jsonld = {"@context": "https://schema.org", "@type": "FAQPage", "mainEntity": [
        {"@type": "Question", "name": q, "acceptedAnswer": {"@type": "Answer", "text": __import__("re").sub("<[^>]+>", "", a)}}
        for q, a in FAQ]}
    page("/faq/", "FAQ – ReelHome", "Answers to common questions about ReelHome: price, accounts, ads, the optional launcher, privacy and availability.",
         body, current="/faq/", priority="0.6", jsonld=jsonld)


LANDING_TITLE = "Get ReelHome for Android – Find your next favourite movie or series"
LANDING_DESC = ("ReelHome is a free Android app for discovering movies and TV series, with personal recommendations, "
                "a watchlist and an optional home screen. No account needed.")


def download():
    """/download/: the campaign landing page. Plain HTML that works without JavaScript and in in-app browsers."""
    features = [
        ("spark", "Picks that fit your taste", "A quick setup quiz and your likes and dislikes shape recommendations for movies and series."),
        ("film", "Movies and TV series", "Trending, popular and upcoming titles with cast, ratings, trailers and where to watch them."),
        ("bookmark", "Your watchlist", "Save titles for later and mark what you've watched. Your lists stay on your phone."),
        ("home", "Optional home screen", "Use ReelHome as your Android launcher, or keep your current one. It's your choice."),
    ]
    cards = "".join(f'<div class="card"><div class="icon">{icon(i)}</div><h3>{t}</h3><p>{d}</p></div>' for i, t, d in features)

    body = f"""
<section class="landing-hero" aria-labelledby="dl-title"><div class="wrap landing-grid">
<div class="landing-copy">
<img class="hero-icon" src="/assets/img/reelhome-icon-144.webp" srcset="/assets/img/reelhome-icon-144.webp 1x, /assets/img/reelhome-icon-288.webp 2x" width="76" height="76" alt="ReelHome app icon">
<span class="eyebrow">ReelHome for Android</span>
<h1 id="dl-title">Find your next favourite <span class="grad-text">movie or series.</span></h1>
<p class="lead">Discover movies and TV shows, get recommendations that fit your taste, keep a watchlist, and make ReelHome your Android home screen if you like.</p>
<ul class="chips" aria-label="At a glance"><li>{icon("gift")}Free</li><li>{icon("lock")}No account needed</li><li>{icon("home")}Android 8.0 and later</li></ul>
<div class="install-box" id="install">
<p class="install-status"><span class="status-dot" aria-hidden="true"></span><strong>Download ReelHome: open testing on Google Play</strong></p>
<p class="muted">Free for Android phones. Tap the button, then tap Install in Google Play.</p>
<div class="install-actions">{play_badge("download_page")}<a class="btn btn-ghost" href="/#screenshots">View screenshots</a></div>
<p class="small muted">If Google Play says the app isn\'t available, the test isn\'t open for your country or device. Install ReelHome only from Google Play.</p>
<p class="install-links"><a href="/support/">Support</a><span aria-hidden="true">&middot;</span><a href="/privacy/">Privacy Policy</a><span aria-hidden="true">&middot;</span><a href="/cookies/">Cookie Policy</a></p>
</div>
</div>
<div class="landing-art">
<img src="/assets/img/feature-graphic.webp" srcset="/assets/img/feature-graphic-512.webp 512w, /assets/img/feature-graphic.webp 1024w" sizes="(max-width: 960px) 92vw, 560px" width="1024" height="500" alt="ReelHome artwork: illustrated movie cards and a film reel" fetchpriority="high">
</div>
</div></section>

<section class="block tight" aria-labelledby="dl-what"><div class="wrap">
<h2 id="dl-what" class="landing-h2">What you get</h2>
<div class="grid grid-4">{cards}</div>
</div></section>

<section class="block tight" aria-labelledby="dl-free"><div class="wrap split">
<div class="panel accent"><span class="eyebrow">Pricing</span><h2 id="dl-free">ReelHome is free.</h2>
<ul class="ticks">
<li>{icon("check")}<span>No purchases, no subscription and no account.</span></li>
<li>{icon("check")}<span>Supported by Google AdMob ads inside the movie discovery screens.</span></li>
<li>{icon("check")}<span>No ads on the optional home screen.</span></li>
</ul><p class="small"><a href="/advertising/">How ads work in ReelHome</a></p></div>
<div class="panel"><span class="eyebrow">Streaming</span><h2>Watching is separate.</h2>
<p class="muted">ReelHome helps you find titles and shows where they're available. It doesn't stream movies or sell subscriptions. Watching a title may need a separate streaming service or subscription, at that service's own price.</p>
<p class="small"><a href="/disclaimer/">Disclaimer</a></p></div>
</div></section>

<section class="block tight" aria-labelledby="dl-launcher"><div class="wrap">
<div class="cta"><h2 id="dl-launcher">Your home screen, only if you want it.</h2>
<p class="lead u-mxauto">ReelHome works with your current Android home screen. You can switch to ReelHome's launcher in Android's own settings, and switch back any time. Your app list never leaves your phone.</p>
<div class="btns">{play_badge("bottom_cta")}<a class="btn btn-ghost" href="/faq/">Read the FAQ</a></div></div>
</div></section>

<nav class="wrap landing-legal" aria-label="Help and policies"><a href="/support/">Support</a><a href="mailto:{EMAIL}">{EMAIL}</a><a href="/privacy/">Privacy Policy</a><a href="/cookies/">Cookie Policy</a><a href="/delete-account/">Delete your data</a><a href="/terms/">Terms</a></nav>
"""
    page("/download/", LANDING_TITLE, LANDING_DESC, body, priority="0.9")


def not_found():
    body = f"""<div class="wrap notfound"><div><div class="code grad-text">404</div>
<h1>Page not found</h1><p class="lead u-mxauto24">This page doesn't exist or has moved.</p>
<div class="hero-actions u-center"><a class="btn btn-primary" href="/">Go to the homepage</a><a class="btn btn-ghost" href="/support/">Get support</a></div></div></div>"""
    page("/404.html", "Page not found – ReelHome", "This page could not be found.", body, noindex=True, include_in_sitemap=False)


def build_all():
    home()
    privacy()
    terms()
    deletion()
    advertising()
    permissions()
    attribution()
    cookies()
    disclaimer()
    about()
    contact()
    support()
    faq_page()
    download()
    not_found()
