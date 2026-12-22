"""Builds the static ReelHome website into ../website.

Run from the repository root:  python3 website-src/build.py
Requires Pillow (pip install pillow). Vercel serves the generated ../website folder as-is,
so always rebuild and commit ../website after editing anything in website-src/.
"""
import datetime
import html
import json
import pathlib
import shutil

from PIL import Image, ImageDraw

# --------------------------------------------------------------------------------------
# Site configuration. This block is the only place facts about the developer live.
# --------------------------------------------------------------------------------------
SITE = "https://reelhome-delta.vercel.app"
APP_NAME = "ReelHome"
PACKAGE = "com.reelhome.app"
APP_VERSION = "2.5.1"
EMAIL = "help.reelhome@gmail.com"
DEVELOPER = "Sahil Bharatbhai Chandpara"
LOCATION = "Surat, Gujarat, India"
EFFECTIVE = "22 December 2026"          # policies' effective and last-updated date
ADMOB_PUBLISHER = "pub-2912525931713146"

# --------------------------------------------------------------------------------------
# Release state: the ONE setting that controls every install link on the site
# (header, homepage, /download/, FAQ, support, structured data, web manifest).
#
#   "coming_soon"   Pre-release message. The install button is shown but inactive.
#   "open_testing"  "Join the Google Play Early Access test". Needs OPEN_TESTING_URL:
#                   paste the exact opt-in link from Play Console > Testing > Open testing
#                   (only once that track is live). The build refuses to run without it.
#   "production"    Links straight to the public Google Play listing (PLAY_STORE_URL).
#
# Links are used exactly as written here. The site never adds campaign parameters to them.
# --------------------------------------------------------------------------------------
RELEASE_STATE = "coming_soon"
OPEN_TESTING_URL = ""
PLAY_STORE_URL = f"https://play.google.com/store/apps/details?id={PACKAGE}"

# Local previews only: REELHOME_RELEASE_STATE / REELHOME_OPEN_TESTING_URL / REELHOME_OUT override
# the values above without editing this file. Never set them in Vercel.
import os as _os
RELEASE_STATE = _os.environ.get("REELHOME_RELEASE_STATE", RELEASE_STATE)
OPEN_TESTING_URL = _os.environ.get("REELHOME_OPEN_TESTING_URL", OPEN_TESTING_URL)

if RELEASE_STATE not in ("coming_soon", "open_testing", "production"):
    raise SystemExit(f"RELEASE_STATE must be coming_soon, open_testing or production, not {RELEASE_STATE!r}")
if RELEASE_STATE == "open_testing" and not OPEN_TESTING_URL.startswith("https://play.google.com/"):
    raise SystemExit("open_testing needs OPEN_TESTING_URL: the exact https://play.google.com/... opt-in link from Play Console")

# Destination of every install button in the current state ("" while coming soon)
INSTALL_URL = {"coming_soon": "", "open_testing": OPEN_TESTING_URL, "production": PLAY_STORE_URL}[RELEASE_STATE]
PLAY_STORE_PUBLISHED = RELEASE_STATE == "production"   # public listing is live

ROOT = pathlib.Path(__file__).resolve().parent
REPO = ROOT.parent
OUT = pathlib.Path(_os.environ["REELHOME_OUT"]).resolve() if _os.environ.get("REELHOME_OUT") else REPO / "website"
ASSETS = OUT / "assets"
PLAY = REPO / "play-store"
YEAR = datetime.date.today().year

# --------------------------------------------------------------------------------------
# Icons (24px stroke icons drawn for this site)
# --------------------------------------------------------------------------------------
_ICON_PATHS = {
    "spark": '<path d="M12 3v3M12 18v3M3 12h3M18 12h3M5.6 5.6l2.1 2.1M16.3 16.3l2.1 2.1M5.6 18.4l2.1-2.1M16.3 7.7l2.1-2.1"/><circle cx="12" cy="12" r="3.2"/>',
    "trend": '<path d="M3 17l6-6 4 4 8-8"/><path d="M15 7h6v6"/>',
    "tv": '<rect x="3" y="5" width="18" height="12" rx="2.5"/><path d="M8 21h8M12 17v4"/>',
    "search": '<circle cx="11" cy="11" r="6.5"/><path d="M20 20l-4.2-4.2"/>',
    "filter": '<path d="M4 6h16M7 12h10M10 18h4"/>',
    "play": '<rect x="3" y="4" width="18" height="16" rx="3"/><path d="M10 9.2v5.6l4.8-2.8z"/>',
    "bookmark": '<path d="M7 3.5h10a1 1 0 0 1 1 1V21l-6-4-6 4V4.5a1 1 0 0 1 1-1z"/>',
    "user": '<circle cx="12" cy="8" r="4"/><path d="M4 21c1.3-4 4.4-6 8-6s6.7 2 8 6"/>',
    "cast": '<path d="M3 8V6a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-6"/><path d="M3 12a8 8 0 0 1 8 8M3 16a4 4 0 0 1 4 4"/><circle cx="3.5" cy="20" r=".6"/>',
    "home": '<path d="M4 11l8-7 8 7v8.5a1.5 1.5 0 0 1-1.5 1.5H5.5A1.5 1.5 0 0 1 4 19.5z"/><path d="M9.5 21v-6h5v6"/>',
    "grid": '<rect x="4" y="4" width="6" height="6" rx="1.5"/><rect x="14" y="4" width="6" height="6" rx="1.5"/><rect x="4" y="14" width="6" height="6" rx="1.5"/><rect x="14" y="14" width="6" height="6" rx="1.5"/>',
    "bell": '<path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z"/><path d="M10 20.5a2 2 0 0 0 4 0"/>',
    "check": '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
    "shield": '<path d="M12 3l7.5 3v5.5c0 4.6-3.2 8.3-7.5 9.5-4.3-1.2-7.5-4.9-7.5-9.5V6z"/><path d="M8.8 12l2.2 2.2 4.2-4.4"/>',
    "mail": '<rect x="3" y="5" width="18" height="14" rx="2.5"/><path d="M4 7l8 6 8-6"/>',
    "left": '<path d="M15 5l-7 7 7 7"/>',
    "right": '<path d="M9 5l7 7-7 7"/>',
    "close": '<path d="M6 6l12 12M18 6L6 18"/>',
    "menu": '<path d="M4 7h16M4 12h16M4 17h16"/>',
    "gift": '<rect x="3.5" y="9" width="17" height="11.5" rx="2"/><path d="M12 9v11.5M3.5 13h17"/><path d="M12 9c-2.5 0-4.5-1-4.5-2.8C7.5 4.6 9 4 10 4.6 11.2 5.3 12 7.4 12 9zM12 9c2.5 0 4.5-1 4.5-2.8 0-1.6-1.5-2.2-2.5-1.6C12.8 5.3 12 7.4 12 9z"/>',
    "lock": '<rect x="5" y="10.5" width="14" height="10" rx="2.2"/><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5"/>',
    "heart": '<path d="M12 20s-7.5-4.4-7.5-10.2A4.3 4.3 0 0 1 12 7a4.3 4.3 0 0 1 7.5 2.8C19.5 15.6 12 20 12 20z"/>',
    "film": '<rect x="3" y="4" width="18" height="16" rx="2.5"/><path d="M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4"/>',
    "help": '<circle cx="12" cy="12" r="9"/><path d="M9.6 9.3a2.5 2.5 0 0 1 4.8.9c0 1.7-2.4 2.2-2.4 3.8"/><circle cx="12" cy="17.3" r=".6"/>',
    "trash": '<path d="M4 7h16M9 7V4.5h6V7M6.5 7l1 13h9l1-13"/>',
    "download": '<path d="M12 4v11M7 10.5l5 5 5-5M5 20h14"/>',
    "external": '<path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>',
}


def icon(name, cls=""):
    c = f' class="{cls}"' if cls else ""
    return (f'<svg{c} viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" '
            f'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">{_ICON_PATHS[name]}</svg>')


def esc(text):
    return html.escape(text, quote=True)


def mail(subject=None, label=None):
    href = f"mailto:{EMAIL}"
    if subject:
        href += "?subject=" + subject.replace(" ", "%20")
    return f'<a href="{href}">{esc(label or EMAIL)}</a>'


# --------------------------------------------------------------------------------------
# Assets
# --------------------------------------------------------------------------------------
SCREENSHOTS = [
    ("01-discovery", "Discovery", "Your home feed: a spotlight carousel, rows of trending titles and picks recommended for you."),
    ("02-details", "Title details", "Cast, director, ratings, a trailer button, and quick actions to save, like, dislike, mark watched or share."),
    ("03-explore", "Explore", "Browse movies or series by genre, with more filters one tap away."),
    ("04-favourites", "Favourites", "Setup starts by asking which movies and shows you love, so your first picks already fit."),
    ("05-languages", "Languages", "Choose the languages you watch in, from Hindi and Tamil to English, Korean and many more."),
    ("06-taste-profile", "Taste profile", "A summary of the genres, languages, regions and eras ReelHome uses for your recommendations."),
    ("07-watchlist", "Watchlist", "Titles you save for later, kept on your phone."),
    ("08-launcher", "Optional home screen", "ReelHome can also be your Android home screen, with your apps, dock and app drawer. It is entirely optional."),
]


def build_assets():
    (ASSETS / "img").mkdir(parents=True, exist_ok=True)
    (ASSETS / "fonts").mkdir(parents=True, exist_ok=True)
    for f in (ROOT / "static" / "fonts").iterdir():
        shutil.copy2(f, ASSETS / "fonts" / f.name)
    shutil.copy2(ROOT / "static" / "style.css", ASSETS / "style.css")
    shutil.copy2(ROOT / "static" / "site.js", ASSETS / "site.js")
    for name in ("google-play-badge.png",):  # optional, see README
        if (ROOT / "static" / name).exists():
            shutil.copy2(ROOT / "static" / name, ASSETS / "img" / name)

    icon_src = Image.open(PLAY / "icon-512.png").convert("RGBA")
    def save_icon(size, path, mode="RGBA"):
        im = icon_src.resize((size, size), Image.LANCZOS)
        if mode == "RGB":
            im = im.convert("RGB")
        im.save(path, optimize=False)
    for size in (16, 32, 48):
        save_icon(size, OUT / f"favicon-{size}x{size}.png")
    save_icon(180, OUT / "apple-touch-icon.png", "RGB")
    save_icon(192, OUT / "icon-192.png")
    save_icon(512, OUT / "icon-512.png")
    icon_src.resize((256, 256), Image.LANCZOS).save(OUT / "favicon.ico", sizes=[(16, 16), (32, 32), (48, 48)])
    icon_src.resize((144, 144), Image.LANCZOS).save(ASSETS / "img" / "reelhome-icon-144.webp", quality=90, method=6)
    icon_src.resize((288, 288), Image.LANCZOS).save(ASSETS / "img" / "reelhome-icon-288.webp", quality=90, method=6)
    icon_src.resize((72, 72), Image.LANCZOS).save(ASSETS / "img" / "reelhome-icon-72.webp", quality=90, method=6)

    feature = Image.open(PLAY / "feature-graphic.png").convert("RGB")
    feature.save(ASSETS / "img" / "feature-graphic.webp", quality=84, method=6)
    feature.resize((512, 250), Image.LANCZOS).save(ASSETS / "img" / "feature-graphic-512.webp", quality=84, method=6)

    # 1200x630 social card: the feature graphic on a matching dark field
    og = Image.new("RGB", (1200, 630), feature.getpixel((4, 4)))
    scaled = feature.resize((1200, 586), Image.LANCZOS)
    og.paste(scaled, (0, 22))
    top, bottom = feature.getpixel((600, 2)), feature.getpixel((600, 497))
    d = ImageDraw.Draw(og)
    d.rectangle([0, 0, 1200, 21], fill=top)
    d.rectangle([0, 608, 1200, 630], fill=bottom)
    og.save(OUT / "og-image.png", optimize=True)

    for slug, _, _ in SCREENSHOTS:
        im = Image.open(PLAY / "phone" / f"{slug}.png").convert("RGB")
        im.resize((540, 960), Image.LANCZOS).save(ASSETS / "img" / f"{slug}-540.webp", quality=80, method=6)
        im.save(ASSETS / "img" / f"{slug}-1080.webp", quality=82, method=6)

    # Hero phones: the device area of two official screenshots, with its rounded corners kept
    for slug in ("01-discovery", "08-launcher"):
        im = Image.open(PLAY / "phone" / f"{slug}.png").convert("RGB")
        phone = im.crop((168, 338, 912, 1894)).convert("RGBA")
        mask = Image.new("L", phone.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, phone.size[0] - 1, phone.size[1] - 1], radius=74, fill=255)
        phone.putalpha(mask)
        phone.resize((372, 778), Image.LANCZOS).save(ASSETS / "img" / f"phone-{slug}-372.webp", quality=84, method=6)
        phone.resize((620, 1297), Image.LANCZOS).save(ASSETS / "img" / f"phone-{slug}-620.webp", quality=84, method=6)


# --------------------------------------------------------------------------------------
# Layout
# --------------------------------------------------------------------------------------
NAV = [("Home", "/"), ("Features", "/#features"), ("Screenshots", "/#screenshots"),
       ("About", "/about/"), ("FAQ", "/faq/"), ("Support", "/support/")]

FOOTER = [
    ("Product", [("Home", "/"), ("Features", "/#features"), ("Screenshots", "/#screenshots"),
                 ("About", "/about/"), ("FAQ", "/faq/"), ("Availability", "/download/")]),
    ("Help", [("Contact", "/contact/"), ("Support", "/support/"), ("Data deletion", "/delete-account/"),
              ("Advertising and consent", "/advertising/"), ("Permissions", "/permissions/")]),
    ("Legal", [("Privacy Policy", "/privacy/"), ("Terms and Conditions", "/terms/"), ("Cookie Policy", "/cookies/"),
               ("Copyright and attribution", "/attribution/"), ("Disclaimer", "/disclaimer/")]),
]

PAGES = []  # (path, priority) for the sitemap


def install_label():
    return {"coming_soon": "Explore ReelHome",
            "open_testing": "Join the Google Play Early Access test",
            "production": "Get it on Google Play"}[RELEASE_STATE]


def availability_cta(size=""):
    """The install control used in the header and anywhere a compact link is needed."""
    cls = f" {size}" if size else ""
    if RELEASE_STATE == "production":
        badge = ASSETS / "img" / "google-play-badge.png"
        if badge.exists():
            return (f'<a class="play-badge" href="{PLAY_STORE_URL}" rel="noopener">'
                    f'<img src="/assets/img/google-play-badge.png" alt="Get it on Google Play" width="161" height="48"></a>')
        return f'<a class="btn btn-primary{cls}" href="{PLAY_STORE_URL}" rel="noopener">{icon("download")}Get it on Google Play</a>'
    if RELEASE_STATE == "open_testing":
        return f'<a class="btn btn-primary{cls}" href="/download/">{icon("download")}Join Early Access</a>'
    return f'<a class="status-pill" href="/download/"><span class="status-dot" aria-hidden="true"></span>Explore ReelHome</a>'


def install_button():
    """The large install button on /download/. Inactive while coming soon."""
    if RELEASE_STATE == "coming_soon":
        return '<a class="btn btn-primary btn-lg" href="/#screenshots">View screenshots</a>'
    return (f'<a class="btn btn-primary btn-lg" href="{esc(INSTALL_URL)}" rel="noopener" '
            f'data-release="{RELEASE_STATE}">{icon("download")}{install_label()}</a>')


def header(current):
    links = []
    for label, href in NAV:
        cur = ' aria-current="page"' if href == current else ""
        links.append(f'<a href="{href}"{cur}>{label}</a>')
    return f"""<header class="site-header"><div class="wrap">
<a class="brand" href="/" aria-label="ReelHome home"><img src="/assets/img/reelhome-icon-72.webp" alt="" width="36" height="36">ReelHome</a>
<button class="menu-btn" type="button" aria-expanded="false" aria-controls="site-nav" aria-label="Open menu">{icon("menu")}</button>
<nav class="nav" id="site-nav" aria-label="Main">{''.join(links)}<span class="header-cta">{availability_cta("btn-sm")}</span></nav>
</div></header>"""


def footer():
    cols = "".join(
        f'<div><h2>{title}</h2><ul>' + "".join(f'<li><a href="{h}">{l}</a></li>' for l, h in items) + "</ul></div>"
        for title, items in FOOTER)
    return f"""<footer class="site-footer"><div class="wrap">
<div class="footer-grid">
<div class="footer-brand"><a class="brand" href="/"><img src="/assets/img/reelhome-icon-72.webp" alt="" width="36" height="36" loading="lazy">ReelHome</a>
<p>Movie and series discovery for Android, with personal picks, a watchlist and an optional home screen. Free and supported by ads.</p>
<p>Support: {mail()}</p>
<button type="button" id="rh-choices" hidden>Cookie choices</button></div>
{cols}
</div>
<div class="footer-bottom"><span>&copy; {YEAR} ReelHome. Developed by {DEVELOPER}, {LOCATION}.</span>
<span>This product uses the TMDB API but is not endorsed or certified by TMDB.</span></div>
</div></footer>"""


def page(path, title, description, body, *, current=None, priority="0.6", canonical=None,
         jsonld=None, noindex=False, include_in_sitemap=True):
    url = SITE + path
    canon = SITE + (canonical or path)
    robots = '<meta name="robots" content="noindex, follow">' if noindex else '<meta name="robots" content="index, follow">'
    ld = ""
    if jsonld:
        ld = '<script type="application/ld+json">' + json.dumps(jsonld, ensure_ascii=False).replace("</", "<\\/") + "</script>"
    doc = f"""<!doctype html>
<html lang="en-IN" class="no-js">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>{esc(title)}</title>
<meta name="description" content="{esc(description)}">
{robots}
<link rel="canonical" href="{canon}">
<meta name="theme-color" content="#0c0b12">
<meta name="color-scheme" content="dark">
<link rel="icon" href="/favicon.ico" sizes="48x48">
<link rel="icon" type="image/png" sizes="32x32" href="/favicon-32x32.png">
<link rel="icon" type="image/png" sizes="16x16" href="/favicon-16x16.png">
<link rel="apple-touch-icon" href="/apple-touch-icon.png">
<link rel="manifest" href="/site.webmanifest">
<meta property="og:type" content="website">
<meta property="og:site_name" content="ReelHome">
<meta property="og:title" content="{esc(title)}">
<meta property="og:description" content="{esc(description)}">
<meta property="og:url" content="{url}">
<meta property="og:image" content="{SITE}/og-image.png">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:image:alt" content="ReelHome: movie and series discovery for Android">
<meta property="og:locale" content="en_IN">
<meta name="twitter:card" content="summary_large_image">
<meta name="twitter:title" content="{esc(title)}">
<meta name="twitter:description" content="{esc(description)}">
<meta name="twitter:image" content="{SITE}/og-image.png">
<meta name="twitter:image:alt" content="ReelHome: movie and series discovery for Android">
<link rel="preload" href="/assets/fonts/jakarta-latin.woff2" as="font" type="font/woff2" crossorigin>
<link rel="stylesheet" href="/assets/style.css">
<script src="/assets/site.js" defer></script>
{ld}
</head>
<body>
<a class="skip" href="#main">Skip to content</a>
{header(current)}
<main id="main">
{body}
</main>
{footer()}
<section id="rh-privacy" role="region" aria-labelledby="rh-label" hidden>
<strong id="rh-label">Allow ad measurement?</strong>
<p id="rh-note">With your permission, the Meta Pixel uses cookies and shares page views and Google Play link clicks with Meta to measure our ads. You can change this anytime in Cookie choices.</p>
<a href="/cookies/">Cookie policy</a>
<div><button id="rh-no" type="button">Decline</button><button id="rh-yes" type="button">Allow</button></div>
</section>
</body>
</html>
"""
    target = OUT / (path.strip("/") + "/index.html" if path != "/" else "index.html")
    if path.endswith(".html"):
        target = OUT / path.strip("/")
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(doc, encoding="utf-8")
    if include_in_sitemap and not noindex:
        PAGES.append((path, priority))


def doc_page(path, title, description, h1, intro, sections, *, toc=True, priority="0.5", canonical=None,
             noindex=False, include_in_sitemap=True, eyebrow="ReelHome"):
    """A policy-style page. sections: list of (anchor, heading, html)."""
    toc_html = ""
    if toc and len(sections) > 3:
        items = "".join(f'<li><a href="#{a}">{esc(h)}</a></li>' for a, h, _ in sections)
        toc_html = f'<nav class="toc" aria-label="On this page"><strong>On this page</strong><ol>{items}</ol></nav>'
    body_sections = "".join(f'<section id="{a}" aria-labelledby="{a}-h"><h2 id="{a}-h">{esc(h)}</h2>{content}</section>'
                            for a, h, content in sections)
    layout_cls = "doc-layout" if toc_html else "doc-layout single"
    body = f"""<div class="page-hero"><div class="wrap">
<span class="eyebrow">{eyebrow}</span>
<h1>{esc(h1)}</h1>
{intro}
</div></div>
<div class="wrap"><div class="{layout_cls}">{toc_html}<article class="doc">{body_sections}</article></div></div>"""
    page(path, title, description, body, priority=priority, canonical=canonical, noindex=noindex,
         include_in_sitemap=include_in_sitemap)


def updated_line():
    return f'<p class="meta">Effective date and last updated: {EFFECTIVE} &middot; Applies to ReelHome {APP_VERSION} for Android</p>'


# --------------------------------------------------------------------------------------
# Static files
# --------------------------------------------------------------------------------------
def write_static():
    (OUT / "app-ads.txt").write_text(f"google.com, {ADMOB_PUBLISHER}, DIRECT, f08c47fec0942fa0\n", encoding="utf-8")
    (OUT / "robots.txt").write_text(
        "User-agent: *\nAllow: /\n\nSitemap: " + SITE + "/sitemap.xml\n", encoding="utf-8")
    manifest = {
        "name": "ReelHome", "short_name": "ReelHome",
        "description": "Movie and series discovery for Android, with an optional home screen.",
        "start_url": "/", "scope": "/", "display": "browser",
        "background_color": "#0c0b12", "theme_color": "#0c0b12", "lang": "en-IN",
        "icons": [
            {"src": "/icon-192.png", "sizes": "192x192", "type": "image/png", "purpose": "any"},
            {"src": "/icon-512.png", "sizes": "512x512", "type": "image/png", "purpose": "any"},
        ],
        "related_applications": [{"platform": "play", "url": PLAY_STORE_URL, "id": PACKAGE}] if PLAY_STORE_PUBLISHED else [],
    }
    (OUT / "site.webmanifest").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    today = datetime.date.today().isoformat()
    urls = "".join(f"<url><loc>{SITE}{p}</loc><lastmod>{today}</lastmod><priority>{pr}</priority></url>\n"
                   for p, pr in PAGES)
    (OUT / "sitemap.xml").write_text(
        '<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n'
        + urls + "</urlset>\n", encoding="utf-8")
    shutil.copy2(ROOT / "vercel.json", OUT / "vercel.json")


def clean_output():
    if OUT.exists():
        for child in OUT.iterdir():
            if child.is_dir():
                shutil.rmtree(child)
            else:
                child.unlink()
    OUT.mkdir(parents=True, exist_ok=True)


if __name__ == "__main__":
    # Import this file as a module so content.py and the sitemap share one page list.
    import sys
    sys.path.insert(0, str(ROOT))
    import build  # noqa: E402
    import content  # noqa: E402  (page bodies live in website-src/content.py)
    build.clean_output()
    build.build_assets()
    content.build_all()
    build.write_static()
    print("built", build.OUT, "pages in sitemap:", len(build.PAGES))
