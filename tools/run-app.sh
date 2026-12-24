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
d logcat -c
d shell input keyevent KEYCODE_WAKEUP
d shell wm dismiss-keyguard
d shell am start -W -n $app/com.fernandocorreia.loci.MainActivity | grep -E "Status|TotalTime"
sleep 5
d logcat -d -s AndroidRuntime:E >"$out/crash.log"
[[ -n "$shot" ]] && d exec-out screencap -p >"$shot"
if grep -q "FATAL EXCEPTION" "$out/crash.log" || [[ -z "$(d shell pidof $app)" ]]; then
    head -40 "$out/crash.log"
    echo "$avd: FAILED"
    exit 1
fi
echo "$avd: pass"
