#!/bin/zsh
# Builds the app as released (R8, shrunk) and opens it on a headless emulator. Fails if it does not start or crashes.
# Usage: run-app.sh [loci28|loci37] [screenshot.png]
set -eu
: "${ANDROID_HOME:?set ANDROID_HOME}"
avd=${1:-loci37}
shot=${2:-}
port=5590
app=com.fernandocorreia.loci.minified
root=${0:A:h}/..
out=$(mktemp -d)
d() { "$ANDROID_HOME/platform-tools/adb" -s "emulator-$port" "$@"; }
if "$ANDROID_HOME/platform-tools/adb" devices | grep -q "emulator-$port"; then
    echo "port $port already has an emulator, and this script would shut it down"
    exit 1
fi

(cd "$root" && ./gradlew :app:assembleMinified --console=plain -q)
apk=$root/app/build/outputs/apk/minified/app-minified.apk
echo "apk: $(wc -c <"$apk" | tr -d ' ') bytes"

"$ANDROID_HOME/emulator/emulator" -avd "$avd" -port $port -no-window -no-audio -no-boot-anim -no-snapshot >"$out/emulator.log" 2>&1 &
trap 'd emu kill >/dev/null 2>&1 || true' EXIT
for _ in {1..180}; do
    [[ "$(d shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]] && break
    sleep 1
done

d install -r "$apk" | tail -1
# On a first boot the launcher can hang, and its dialog covers the app.
d shell settings put global hide_error_dialogs 1
d logcat -c
d shell input keyevent KEYCODE_WAKEUP
d shell wm dismiss-keyguard
d shell am start -W -n $app/com.fernandocorreia.loci.MainActivity | grep -E "Status|TotalTime"
# A first boot on a busy machine is slow: give the window time to come to the front, then to draw.
front=
for _ in {1..60}; do
    front=$(d shell dumpsys window | grep -m1 "mCurrentFocus=Window" || true)
    [[ "$front" == *"$app/"* ]] && break
    sleep 1
done
sleep 5
front=$(d shell dumpsys window | grep -m1 "mCurrentFocus=Window" || true)
d logcat -d -s AndroidRuntime:E >"$out/crash.log"
[[ -n "$shot" ]] && d exec-out screencap -p >"$shot"
if grep -q "FATAL EXCEPTION" "$out/crash.log" || [[ "$front" != *"$app/"* ]]; then
    head -40 "$out/crash.log"
    echo "in front: $front"
    echo "$avd: FAILED"
    exit 1
fi
echo "$avd: pass"
