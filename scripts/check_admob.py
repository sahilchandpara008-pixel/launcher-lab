"""Check each ad format independently. Only run on a fresh Android emulator."""
import os
import time
import android_smoke as ui

ui.LIVE = os.environ["LIVE"] == "true"
ui.APP = "com.reelhome.app" if ui.LIVE else "com.reelhome.app.preview"


def wait_for(event, seconds):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        if event in ui.ad_log():
            return True
        time.sleep(1)
    return False


def back():
    ui.adb("shell", "input", "keyevent", "BACK")
    time.sleep(1)


def fullscreen():
    # Only Google's published demo units may be shown by automation.
    if "interstitial loaded" in ui.ad_log():
        for n in range(4):
            ui.tap("View details")
            ui.find("Watchlist")
            back()
            if n < 3:
                assert "interstitial shown" not in ui.ad_log()
                ui.find("Spotlight")
        if wait_for("interstitial shown", 8):
            ui.screen("interstitial")
            time.sleep(8)
            back()
            if not wait_for("interstitial dismissed", 4):
                # Leave the creative untouched. Return to discovery on a fresh launch.
                ui.adb("shell", "am", "force-stop", ui.APP)
                ui.start("MainActivity")
                ui.find("Spotlight")
                wait_for("rewarded loaded", 20)
    if "rewarded loaded" in ui.ad_log():
        ui.tap("Profile")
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
    ui.tap("Keep my current Home")
    ui.tap("Skip")
    ui.tap("Skip setup")
    ui.find("Spotlight")
    assert wait_for("SDK ready", 35), "No SDK start on a verified test device"
    ui.check_ads()
    if not ui.LIVE:
        # Return the scrolling feed to its top before the detail checks.
        for _ in range(7):
            ui.adb("shell", "input", "swipe", 500, 500, 500, 1800, 330)
        ui.find("Spotlight")
        fullscreen()
finally:
    ui.screen("last")
    events = ui.ad_log()
    print(events, flush=True)
    for ad in ("native", "interstitial", "rewarded"):
        result = "loaded" if ad + " loaded" in events else "not loaded"
        print(ad, result, flush=True)
    (ui.OUT / "crashes.txt").write_bytes(ui.adb("logcat", "-b", "crash", "-d"))

assert b"FATAL EXCEPTION" not in (ui.OUT / "crashes.txt").read_bytes()
required = ["native impression", "interstitial shown", "rewarded earned"] if not ui.LIVE else [
    "native loaded", "interstitial loaded", "rewarded loaded"]
missing = [event for event in required if event not in events]
if "consent update error" in events or "consent form error" in events:
    missing.append("successful consent update")
assert not missing, "Unverified: " + ", ".join(missing)
