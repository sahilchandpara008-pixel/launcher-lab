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
# Keep blocked terms out of public source and build logs.
BLOCKED = {
    "508c5f6ed04a79f0a05564daf0d2174b99ffae2378675d53669b433cff9312e8",
    "bde3f0d20316602c105e496b13dd694b468e354c7dece59c2f486fe04cd1548e",
    "866e67fdbbb6917de9705c897bea62ab2f34d252f9ab7d0c34a701006838566d",
    "464a3561eba654576363fd1ad5e912191730bdb03838f1db3cd04f3bea074e2b",
    "0834a86cf3b0ef7e84ebec6054c2ff2151112f1df9adc635c4f3be0e5a0d53e5",
    "99c17f96b805164a80c807261e50c6920a1b5d08dc0e228fcf6ff426583ec041",
    "c0b1eac6bb604a5648a2b165f824467e3d1b04f8e682a8a75fef7f833a6190f0",
    "1fc1602dbf207eae5faa872b75790bc3a6ccc27116afa46332c49192421c78dc",
    "04d9f7f9fa7f94c2027a80b778a9d0349d89a7fa27624f6f4a04fc0bf5857356",
    "a1fd1c5acabce4936b3e3fa2b2b11f3b15c2240956c89271c1ec36986c76fb1b",
    "654629b125c1d8f68efedf7910dbab502a44c50ed95f26a048d986dc3dccf386",
    "1e778c70a1fb6ce80d1eade282d938bb03e35fd07d54a2b9e1fecdfd32849a42",
    "5704a2870d4c5eebc95bb02ae058f856bc2116ba22091f1deca3ad59be492453",
    "5306ee880e9677278161c59280cb4861a672a3283a168afa5fe8a5a86e3ed167",
}


def has_identifier(value):
    words = re.findall(r"[a-z]+|[\u0900-\u097f\u0a80-\u0aff]+", value.casefold())
    return any(hashlib.sha256(word.encode()).hexdigest() in BLOCKED for word in set(words))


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


def check():
    problems = []
    for path in sorted(p for p in OUT.rglob("*") if p.is_file()):
        rel = path.relative_to(OUT).as_posix()
        data = path.read_bytes()
        if path.suffix == ".map":
            problems.append(f"{rel}: source map must not be published")
        if has_identifier(rel):
            problems.append(f"{rel}: file name contains a restricted identifier")
        if path.suffix.lower() in IMAGES:
            im = Image.open(path)
            meta = [k for k in im.info if k.lower() in ("exif", "xmp", "comment", "author", "artist", "copyright")]
            if meta or len(im.getexif()) or b"<x:xmpmeta" in data or getattr(im, "text", None):
                problems.append(f"{rel}: image carries metadata {meta}")
        if path.suffix.lower() in BINARY:
            text = data.decode("latin-1")
            if has_identifier(text):
                problems.append(f"{rel}: restricted metadata")
            continue
        text = decoded(data.decode("utf-8", errors="replace"))
        if has_identifier(text):
            problems.append(f"{rel}: restricted identifier")
        if rel.endswith(".html") and re.search(r"(?<!\d)\d{14,17}(?!\d)", text):
            problems.append(f"{rel}: review numeric asset identifier")
        problems += [f"{rel}: email address {e}" for e in set(re.findall(r"[\w.+-]+@[\w-]+\.[a-z]{2,}", text, re.I))
                     if e.lower() != SUPPORT]
        for label, pattern in PATTERNS.items():
            problems += [f"{rel}: {label}: {m.group(0)}" for m in re.finditer(pattern, text, re.I)]
        for name, version in re.findall(r"/assets/(style\.css|site\.js)\?v=(\w+)", text):
            actual = hashlib.sha256((OUT / "assets" / name).read_bytes()).hexdigest()[:10]
            if version != actual:
                problems.append(f"{rel}: stale version for {name}")
    return problems


def run():
    problems = check()
    if problems:
        sys.exit("Public site check FAILED:\n  " + "\n  ".join(problems))
    print("public site check passed")


if __name__ == "__main__":
    run()
