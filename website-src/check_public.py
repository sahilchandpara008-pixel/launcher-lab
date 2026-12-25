"""Pre-deployment check: stop personal identifiers from reaching the public site.

Runs at the end of build.py, or on its own: python3 website-src/check_public.py
This file lives outside website/, the only folder Vercel serves.
"""
import base64
import hashlib
import html
import pathlib
import re
import sys
import urllib.parse

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent
OUT = ROOT.parent / "website"
SUPPORT = "help.reelhome@gmail.com"
IMAGES = {".png", ".jpg", ".jpeg", ".webp", ".ico", ".gif"}
BINARY = IMAGES | {".woff", ".woff2"}
# Places, and the developer's first name in Hindi and Gujarati script.
EXTRA_TERMS = ["surat", "gujarat", "\u0938\u093e\u0939\u093f\u0932", "\u0ab8\u0abe\u0ab9\u0abf\u0ab2",
               "\u0938\u0942\u0930\u0924", "\u0ab8\u0ac1\u0ab0\u0aa4", "maximx",
               # Business and advertising asset names that must not be published.
               "khodal", "radha shringar", "shringar", "shopdeck"]
# Legally required disclosures: (file, exact text). Each is allowed once, in that file only.
# Privacy Policy section 2 identifies the data controller (GDPR art. 13(1)(a); IT Rules 2011, r. 5(3)).
ALLOWED = [("privacy/index.html", "Data controller (the person legally responsible): {developer}, India.")]
PATTERNS = {
    "personal credit": r"\b(?:developed|designed|created|built|authored|written)\s+(?:and\s+\w+\s+)?(?:by|in)\s+(?!(?:the\s+)?(?:reelhome|our)\b)\w+",
    "phone number": r"(?<![\w.])(?:\+91[\s-]?)?[6-9]\d{4}[\s-]?\d{5}(?![\w.])",
    "social profile": r"(?:linkedin\.com/in/|instagram\.com/[\w.]+|twitter\.com/\w+|//x\.com/\w+|facebook\.com/(?!privacy|tr\b|policies)[\w.]+)",
}


def decoded(text):
    """The text plus its common encoded forms: entities, percent, unicode escapes, base64."""
    plain = urllib.parse.unquote(html.unescape(text))
    plain = re.sub(r"\\u([0-9a-fA-F]{4})|\\x([0-9a-fA-F]{2})", lambda m: chr(int(m[1] or m[2], 16)), plain)
    plain = re.sub("[\u200b-\u200d\ufeff]", "", plain)
    extra = []
    for chunk in re.findall(r"[A-Za-z0-9+/]{16,}={0,2}", plain):
        try:
            extra.append(base64.b64decode(chunk + "=" * (-len(chunk) % 4)).decode("utf-8"))
        except ValueError:
            pass
    return plain + "\n" + "\n".join(extra)


def check(developer):
    terms = [t.lower() for t in developer.split()] + EXTRA_TERMS
    problems = []
    for path in sorted(p for p in OUT.rglob("*") if p.is_file()):
        rel = path.relative_to(OUT).as_posix()
        data = path.read_bytes()
        if path.suffix == ".map":
            problems.append(f"{rel}: source map must not be published")
        found = [t for t in terms if t in rel.lower()]
        if found:
            problems.append(f"{rel}: file name contains {found}")
        if path.suffix.lower() in IMAGES:
            im = Image.open(path)
            meta = [k for k in im.info if k.lower() in ("exif", "xmp", "comment", "author", "artist", "copyright")]
            if meta or len(im.getexif()) or b"<x:xmpmeta" in data or getattr(im, "text", None):
                problems.append(f"{rel}: image carries metadata {meta}")
        if path.suffix.lower() in BINARY:
            text = data.decode("latin-1")
            problems += [f"{rel}: contains '{t}'" for t in terms if len(t) > 5 and t in text.lower()]
            continue
        text = data.decode("utf-8", errors="replace")
        for file, allowed in ALLOWED:
            if rel == file:
                text = text.replace(allowed.format(developer=developer), "", 1)
        text = decoded(text)
        problems += [f"{rel}: contains '{t}'" for t in terms if t in text.lower()]
        problems += [f"{rel}: email address {e}" for e in set(re.findall(r"[\w.+-]+@[\w-]+\.[a-z]{2,}", text, re.I))
                     if e.lower() != SUPPORT]
        for label, pattern in PATTERNS.items():
            problems += [f"{rel}: {label}: {m.group(0)}" for m in re.finditer(pattern, text, re.I)]
        for name, version in re.findall(r"/assets/(style\.css|site\.js)\?v=(\w+)", text):
            actual = hashlib.sha256((OUT / "assets" / name).read_bytes()).hexdigest()[:10]
            if version != actual:
                problems.append(f"{rel}: stale version for {name}")
    return problems


def run(developer):
    problems = check(developer)
    if problems:
        sys.exit("Public site check FAILED:\n  " + "\n  ".join(problems))
    print("public site check passed")


if __name__ == "__main__":
    from build import DEVELOPER
    run(DEVELOPER)
