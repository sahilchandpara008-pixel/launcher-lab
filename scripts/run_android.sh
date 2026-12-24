#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p checks "$ANDROID_AVD_HOME"
sudo chown "$USER" /dev/kvm
image="system-images;android-${EMULATOR_API:-34};google_apis;x86_64"
sdkmanager "platform-tools" "emulator" "$image"
echo no | avdmanager create avd -n ReelTest -k "$image" -d pixel_5
if [[ ! -f "$ANDROID_AVD_HOME/ReelTest.ini" ]]; then
  avd_file=$(find "$HOME" -name ReelTest.ini -print -quit)
  test -n "$avd_file"
  export ANDROID_AVD_HOME="$(dirname "$avd_file")"
fi
emulator -list-avds | grep -Fx ReelTest
emulator -avd ReelTest -no-window -memory 3072 -no-audio -no-snapshot -no-boot-anim -gpu swiftshader_indirect -camera-back none > checks/emulator.log 2>&1 &
trap 'adb logcat -d -s chromium:F chromium:E WebViewFactory:I | grep -E "FATAL|Check failed|Loading com.google.android.webview" | cut -c1-220 || true; adb emu kill || true' EXIT
emulator_pid=$!
sleep 4
kill -0 "$emulator_pid" || { cat checks/emulator.log; exit 1; }
timeout 130 adb wait-for-device
timeout 240 bash -c 'until adb shell getprop sys.boot_completed | grep -q 1; do sleep 2; done'
sleep 5
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
if [[ "${LOCAL_WORKER:-}" == "true" ]]; then
  adb reverse tcp:8765 tcp:8765
fi
adb install candidate/*.apk
adb logcat -c
if [[ "${LAUNCHER_CHECK:-}" == "true" ]]; then
  python3 scripts/check_launcher.py
elif [[ "${COLD_START_CHECK:-}" == "true" ]]; then
  python3 scripts/check_startup.py
elif [[ "${AD_CHECK:-}" == "true" ]]; then
  python3 scripts/check_admob.py
elif [[ "$LIVE" == "true" ]]; then
  python3 scripts/check_startup.py
  python3 scripts/android_smoke.py --live
else
  python3 scripts/android_smoke.py
fi
