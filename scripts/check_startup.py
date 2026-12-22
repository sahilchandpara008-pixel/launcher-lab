"""Check the signed app startup on a disposable emulator, without tapping any ads."""
import subprocess
import time
import android_smoke as ui

assert ui.adb("shell", "getprop", "ro.kernel.qemu").strip() == b"1" or (
    ui.adb("shell", "getprop", "ro.boot.qemu").strip() == b"1"
)
package = "com.reelhome.app"
failures = []
for i in range(1, 6):
    ui.adb("shell", "am", "force-stop", package)
    ui.adb("logcat", "-b", "crash", "-c")
    try:
        ui.adb("shell", "am", "start", "-W", "-n", package + "/.MainActivity")
        ui.find("Keep my current Home")
        time.sleep(10)
        assert ui.adb("shell", "pidof", package).strip()
        ui.find("Keep my current Home")
        print("Startup", i, "passed", flush=True)
    except (AssertionError, subprocess.SubprocessError) as error:
        failures.append(i)
        print("Startup", i, "failed", error, flush=True)
    finally:
        trace = ui.adb("logcat", "-b", "crash", "-d")
        (ui.OUT / f"startup-{i}.txt").write_bytes(trace)
        if package.encode() in trace and i not in failures:
            failures.append(i)
        ui.screen(f"startup-{i}")
assert not failures, f"Startup failures: {failures}"
