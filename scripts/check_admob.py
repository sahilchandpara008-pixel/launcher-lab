"""Check each ad format independently. Only run on a fresh Android emulator."""
import os
import time
import android_smoke as ui

ui.LIVE = os.environ["LIVE"] == "true"
ui.APP = "com.reelhome.app" if ui.LIVE else "com.reelhome.app.preview"


def wait_for(event, seconds, previous=0):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        if ui.ad_log().count(event) > previous:
            return True
        time.sleep(1)
    return False


def back():
    ui.adb("shell", "input", "keyevent", "BACK")
    time.sleep(1)


def fullscreen():
    # Only Google's published demo units may be shown by automation.
    previous_rewards = 0
    if "interstitial loaded" in ui.ad_log():
        for n in range(4):
            ui.tap("View details")
            ui.find("Watchlist")
            back()
            if n < 3:
                assert "interstitial shown" not in ui.ad_log()
                ui.find("View details")
        if wait_for("interstitial shown", 8):
            ui.screen("interstitial")
            time.sleep(8)
            back()
            if not wait_for("interstitial dismissed", 4):
                # Leave the creative untouched. Return to discovery on a fresh launch.
                ui.adb("shell", "am", "force-stop", ui.APP)
                previous_rewards = ui.ad_log().count("rewarded loaded")
                ui.start("MainActivity")
                ui.find("View details")
    if wait_for("rewarded loaded", 25, previous_rewards):
        ui.tap("Profile")
        ui.find("View taste profile")
        ui.adb("shell", "input", "swipe", 500, 1640, 500, 990, 460)
        ui.tap("Watch an ad to pause")
        if wait_for("rewarded shown", 10):
            ui.screen("rewarded")
            if wait_for("rewarded earned", 65):
                back()
                if wait_for("rewarded dismissed", 5):
                    ui.find("Ads paused until")
                    ui.screen("reward")


try:
    assert any(ui.adb("shell", "getprop", name).strip() == b"1" for name in ("ro.kernel.qemu", "ro.boot.qemu"))
    ui.start("MainActivity")
    if not ui.LIVE:
        ui.find("Choose Home app")
        ui.screen("launcher-invitation")
        ui.tap("Continue to movies")
    ui.find("Tap the movies")
    ui.tap("Skip")
    ui.tap("Skip setup")
    ui.find("View details")
    assert wait_for("SDK ready", 35), "No SDK start on a verified test device"
    ui.check_ads()
    if not ui.LIVE:
        # A failed native request collapses its row, changing the scroll distance.
        for _ in range(12):
            ui.adb("shell", "input", "swipe", 500, 470, 500, 1900, 290)
        ui.find("View details")
        fullscreen()
finally:
    ui.screen("last")
    events = ui.ad_log()
    print(events, flush=True)
    for ad in ("native", "interstitial", "rewarded"):
        result = "loaded" if ad + " loaded" in events else "not loaded"
        print(ad, result, flush=True)
    if not ui.LIVE:
        # Keep SDK diagnostics anonymous. Do not save raw logcat or ad responses.
        warnings = ui.adb("logcat", "-d", "-s", "Ads:W", "*:S").lower()
        import re
        for line in set(warnings.splitlines()):
            if any(word in line for word in [b"http", b"download", b"native", b"error"]):
                codes = re.findall(rb"\b[45]\d{2}\b",line)
                kinds = [key for key in ("timeout", "native","failed", "download", "asset", "request", "http", "googleads", "doubleclick", "cleartext", "forbidden", "ssl", "certificate", "image", "internal", "gstatic", "googlesyndication", "dns", "exception") if key.encode() in line]
                print("Google demo diagnostics",sorted(set(codes)),kinds,flush=True)
        for pattern in ("image", "timeout", "network", "javascript", "ssl", "certificate",
                        "webview", "internal error", "failed to load", "adapter", "video", "internal", "asset", "download", "unified", "render", "unable to", "could not", "http", "mediation", "offline", "dns"):
            if pattern.encode() in warnings:
                print("Ads warning category", pattern, flush=True)
    (ui.OUT / "crashes.txt").write_bytes(ui.adb("logcat", "-b", "crash", "-d"))

assert b"FATAL EXCEPTION" not in (ui.OUT / "crashes.txt").read_bytes()
required = ["native impression", "interstitial shown", "rewarded earned"] if not ui.LIVE else [
    "native loaded", "interstitial loaded", "rewarded loaded"]
missing = [event for event in required if event not in events]
if "consent update error" in events or "consent form error" in events:
    missing.append("successful consent update")
assert not missing, "Unverified: " + ", ".join(missing)
