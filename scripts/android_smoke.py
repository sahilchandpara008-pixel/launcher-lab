"""Smoke test the preview on a fresh Android emulator. No account or live ads."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

OUT = Path("checks")
APP = "com.reelhome.app.preview"


def adb(*args):
    return subprocess.check_output(["adb", *map(str, args)], timeout=45)


def screen(name):
    time.sleep(1)
    (OUT / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))


def find(label):
    for _ in range(6):
        time.sleep(.6)
        dump = adb("shell", "uiautomator", "dump", "/sdcard/window.xml")
        if b"ERROR" in dump:
            continue
        raw = adb("exec-out", "cat", "/sdcard/window.xml")
        (OUT / "last.xml").write_bytes(raw)
        nodes = list(ET.fromstring(raw).iter("node"))
        nodes.sort(key=lambda n: n.get("text", "").casefold() != label.casefold())
        for node in nodes:
            values = [node.get(k, "") for k in ("text", "content-desc")]
            if any(label.casefold() in value.casefold() for value in values):
                return node
    raise AssertionError("Missing UI element " + label)


def tap(label):
    node = find(label)
    left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
    adb("shell", "input", "tap", (left + right) // 2, (top + bottom) // 2)
    print("Tapped", label, flush=True)
    time.sleep(.65)


def start(activity):
    adb("shell", "am", "start", "-W", "-n", APP + "/com.reelhome.app." + activity)


try:
    start("MainActivity")
    time.sleep(3)
    screen("01-intro")
    tap("Keep my current Home")
    find("Tap the movies")
    screen("02-favourites")
    tap("Skip")
    tap("Skip setup")
    find("Spotlight")
    screen("03-feed")
    tap("View details")
    find("Watchlist")
    screen("04-details")
    tap("Watchlist")
    adb("shell", "input", "keyevent", "BACK")
    time.sleep(1)
    tap("Explore")
    find("All filters")
    screen("05-explore")
    tap("Watchlist")
    find("1 saved")
    screen("06-watchlist")
    tap("Profile")
    find("View taste profile")
    screen("07-profile")
    tap("Search")
    find("Movies, series, people")
    screen("08-search")
    start("launcher.HomeActivity")
    find("Swipe up for all apps")
    screen("09-home")
    tap("Swipe up for all apps")
    find("Search ")
    screen("10-apps")
    assert b"FATAL EXCEPTION" not in adb("logcat", "-b", "crash", "-d")
finally:
    screen("last")
    (OUT / "crashes.txt").write_bytes(adb("logcat", "-b", "crash", "-d"))
