"""Exercise the preview or signed release on a fresh Android test emulator."""
from pathlib import Path
import os
import re
import sys
import subprocess
import time
import xml.etree.ElementTree as ET

OUT = Path("checks")
LIVE = "--live" in sys.argv
APP = "com.reelhome.app" if LIVE else "com.reelhome.app.preview"


def adb(*args):
    return subprocess.check_output(["adb", *map(str, args)], timeout=45)


def screen(name):
    time.sleep(1)
    (OUT / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))


def find(label):
    for _ in range(6):
        time.sleep(.6)
        dump = adb("shell", "uiautomator", "dump", "/data/local/tmp/reelhome-window.xml")
        if b"ERROR" in dump:
            continue
        raw = adb("exec-out", "cat", "/data/local/tmp/reelhome-window.xml")
        try:
            nodes = list(ET.fromstring(raw).iter("node"))
        except ET.ParseError:
            # The emulator may still be attaching the first activity.
            continue
        (OUT / "last.xml").write_bytes(raw)
        nodes.sort(key=lambda n: n.get("text", "").casefold() != label.casefold())
        for node in nodes:
            values = [node.get(k, "") for k in ("text", "content-desc")]
            if any(label.casefold() in value.casefold() for value in values):
                return node
    raise AssertionError("Missing UI element " + label)


def press(node):
    left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
    adb("shell", "input", "tap", (left + right) // 2, (top + bottom) // 2)
    time.sleep(.25)


def tap(label):
    press(find(label))
    print("Tapped", label, flush=True)
    time.sleep(.65)


def start(activity):
    adb("shell", "am", "start", "-n", APP + "/com.reelhome.app." + activity)


def ad_log():
    events = adb("logcat", "-d", "-s", "ReelTestAds:I", "*:S").decode(errors="replace")
    (OUT / "ad-test.txt").write_text(events)
    return events


def check_ads():
    # Never tap an ad. Scroll the feed just far enough to compose the native card.
    width, height = map(int, re.findall(rb"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
    for _ in range(10):
        if "native loaded" in ad_log():
            break
        adb("shell", "input", "swipe", width // 2, int(height * .77),
            width // 2, int(height * .32), 520)
        time.sleep(2)
        for _ in range(8):
            events = ad_log()
            if events.count("native requested") <= events.count("native failed") + events.count("native loaded"):
                break
            time.sleep(1)
    if "native loaded" in ad_log():
        # Scroll only if the successfully loaded ad was prefetched off screen.
        for _ in range(3):
            adb("shell", "uiautomator", "dump", "/data/local/tmp/reelhome-window.xml")
            if b'Sponsored' in adb("exec-out", "cat", "/data/local/tmp/reelhome-window.xml"):
                break
            adb("shell", "input", "swipe", width // 2, int(height * .74),
                width // 2, int(height * .49), 480)
    screen("native-ad")
    events = ad_log()
    print(events, flush=True)
    return events


def assert_ad_loads(events):
    if not LIVE:
        return
    assert "SDK ready" in events, "AdMob did not initialize on the test device"
    missing = []
    consent = re.search(r"consent (?:update|form) error (\d+) ([\w-]+)", events)
    if consent:
        print(f"::warning title=AdMob consent::UMP error {consent[1]} ({consent[2]})")
    for unit in ("interstitial", "rewarded", "native"):
        if unit + " loaded" in events:
            print(unit, "test ad loaded")
        elif unit + " failed 3" in events and os.getenv("LOCAL_WORKER") != "true":
            # Production inventory can be limited while an app awaits store review.
            # Keep inventory visible separately from app or SDK errors.
            reason = re.search(rf"{unit} failed 3 ([\w-]+)", events)
            detail = reason[1] if reason else "unspecified"
            print(f"::warning title=AdMob {unit}::Google returned code 3 ({detail}). No ad was displayed.")
            missing.append(f"{unit} ({detail})")
        else:
            raise AssertionError("AdMob test load failed or callback missing: " + unit)
    (OUT / "ad-inventory.txt").write_text(
        "Not loaded: " + ", ".join(missing) if missing else "All three formats loaded on the test device"
    )


def full_quiz():
    # The CI emulator is disposable and contains only our app's test data.
    adb("shell", "input", "keyevent", "HOME")
    time.sleep(1)
    adb("shell", "pm", "clear", APP)
    time.sleep(1)
    start("MainActivity")
    time.sleep(3)
    if not LIVE:
        find("Choose Home app")
        screen("launcher-invitation")
        tap("Continue to movies")
    find("Tap the movies")
    two_picks = {1, 2, 4, 7, 9, 16, 18, 37}
    source = Path("app/src/main/java/com/reelhome/app/onboarding/OnboardingSteps.kt")
    questions = re.findall(r'OnboardingStep\(StepIds\.\w+, \d+, "([^"]+)"', source.read_text())
    assert len(questions) == 37
    for i, title in enumerate(questions, 1):
        find(title)
        nodes = list(ET.parse(OUT / "last.xml").iter("node"))
        words = [n.get("text", "") for n in nodes]
        next_button = next(n for n in nodes if n.get("text") == "Next")
        lower_edge = int(re.findall(r"\d+", next_button.get("bounds"))[1])
        print("Question", i, title, flush=True)
        # Press the first visible cards, independent of the display density.
        choices = [n for n in nodes if n.get("clickable") == "true"
                   and n.get("package") == APP and n.get("enabled") == "true"
                   and n.get("text", "") not in ("Next", "Skip")
                   and .15 * lower_edge < int(re.findall(r"\d+", n.get("bounds"))[1]) < lower_edge]
        count = 2 if i in two_picks else 1
        assert len(choices) >= count, (i, words)
        for choice in choices[:count]:
            press(choice)
        if i in (1, 2, 3, 9, 11, 37):
            screen(f"quiz-{i:02d}")
        press(next_button)
        time.sleep(.75)
    find("Your taste profile is ready")
    screen("summary")
    tap("Start swiping")
    find("Spotlight")
    print("Completed all 37 questions and opened discovery", flush=True)


if __name__ == "__main__":
    try:
        start("MainActivity")
        if not LIVE:
            find("Choose Home app")
            screen("launcher-invitation")
            tap("Preview app drawer")
            find("All apps")
            screen("launcher-preview-drawer")
            tap("Preview Home")
            tap("Choose Home app")
            time.sleep(1)
            screen("launcher-system-picker")
            tap("Cancel")
            find("Try again")
            screen("launcher-cancelled")
            tap("Continue to movies")
        find("Tap the movies")
        screen("02-favourites")
        tap("Skip")
        tap("Skip setup")
        find("Spotlight")
        if LIVE:
            assert 'text="Preview"' not in (OUT / "last.xml").read_text()
        screen("03-feed")
        tap("View details")
        try:
            find("Watchlist")
        except AssertionError:
            if not LIVE or 'text="Try again"' not in (OUT / "last.xml").read_text():
                raise
            screen("live-detail-retry")
            tap("Try again")
            find("Watchlist")
        screen("04-details")
        tap("Watchlist")
        adb("shell", "input", "keyevent", "BACK")
        time.sleep(1)
        find("Spotlight")
        test_events = check_ads()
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
        if LIVE:
            tap("Movies, series, people")
            adb("shell", "input", "text", "Interstellar")
            adb("shell", "input", "keyevent", "ENTER")
            time.sleep(4)
            find("Interstellar")
            nodes = ET.parse(OUT / "last.xml").iter("node")
            result = next(n for n in nodes if n.get("class") != "android.widget.EditText"
                          and "Interstellar" in (n.get("text", "") + n.get("content-desc", "")))
            screen("live-search")
            press(result)
            find("Watchlist")
            find("2014")
            find("Watch trailer")
            screen("live-interstellar")
        # Exercise the actual Home role on a disposable emulator only.
        assert any(adb("shell", "getprop", p).strip() == b"1" for p in ("ro.kernel.qemu", "ro.boot.qemu"))
        def home_package():
            return adb("shell", "cmd", "package", "resolve-activity", "--brief", "-a",
                       "android.intent.action.MAIN", "-c", "android.intent.category.HOME").decode().strip().splitlines()[-1].split("/")[0]
        old_home = home_package()
        assert old_home != APP and ("." in old_home or old_home == "android"), old_home
        adb("shell", "cmd", "role", "add-role-holder", "android.app.role.HOME", APP)
        assert home_package() == APP
        adb("shell", "input", "keyevent", "HOME")
        find("Swipe up for all apps")
        screen("09-home")
        tap("Swipe up for all apps")
        find("Search ")
        screen("10-apps")
        if old_home == "android":
            adb("shell", "cmd", "role", "remove-role-holder", "android.app.role.HOME", APP)
        else:
            adb("shell", "cmd", "role", "add-role-holder", "android.app.role.HOME", old_home)
        assert home_package() != APP
        full_quiz()
        crashes = adb("logcat", "-b", "crash", "-d")
        assert APP.encode() not in crashes, "App process crashed"
        assert_ad_loads(test_events)
    finally:
        ad_log()
        screen("last")
        (OUT / "crashes.txt").write_bytes(adb("logcat", "-b", "crash", "-d"))
