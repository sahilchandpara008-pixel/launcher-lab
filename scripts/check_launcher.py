"""Check launcher opt-in on a fresh, disposable preview emulator without real Meta credentials."""
import time
import xml.etree.ElementTree as ET
import android_smoke as ui

assert ui.APP == "com.reelhome.app.preview"
assert any(ui.adb("shell", "getprop", k).strip() == b"1" for k in ("ro.kernel.qemu", "ro.boot.qemu"))

def default_home():
    return ui.adb("shell", "cmd", "package", "resolve-activity", "--brief", "-a",
                  "android.intent.action.MAIN", "-c", "android.intent.category.HOME").decode().strip().splitlines()[-1].split("/")[0]

original = default_home()
assert original != ui.APP and ("." in original or original == "android"), original
try:
    ui.start("MainActivity")
    ui.tap("Choose Home app")
    ui.screen("system-choice")
    ui.tap("ReelHome Preview")
    time.sleep(1)
    if default_home() != ui.APP:
        ui.screen("selected")
        ui.find("ReelHome Preview")
        nodes = ET.parse(ui.OUT / "last.xml").iter("node")
        confirm = next(n for n in nodes if n.get("text", "").lower() in
                       ("set as default", "always", "use as default", "set as default home app")
                       and n.get("enabled") == "true")
        ui.press(confirm)
    deadline = time.monotonic() + 25
    while default_home() != ui.APP and time.monotonic() < deadline:
        time.sleep(.5)
    assert default_home() == ui.APP
    print("Confirmed Android Home selection", flush=True)
    ui.adb("shell", "input", "keyevent", "HOME")
    ui.find("Swipe up for all apps")
    ui.screen("activated")
    ui.tap("Movie night")
    ui.find("Tap the movies")
    ui.screen("movie-setup")
    ui.tap("Skip")
    ui.tap("Skip setup")
    ui.find("Spotlight")
    ui.screen("launcher-discovery")
    assert ui.APP.encode() not in ui.adb("logcat", "-b", "crash", "-d")
    print("Launcher to discovery passed", flush=True)
finally:
    ui.screen("last")
    if default_home() == ui.APP:
        if original == "android":
            ui.adb("shell", "cmd", "role", "remove-role-holder", "android.app.role.HOME", ui.APP)
        else:
            ui.adb("shell", "cmd", "role", "add-role-holder", "android.app.role.HOME", original)
        assert default_home() != ui.APP

