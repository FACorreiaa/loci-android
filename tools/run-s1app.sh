#!/bin/zsh
# Builds the R8 spike, runs it on a headless emulator and prints what it logged.
# Fails unless all four checks passed.
set -eu
: "${ANDROID_HOME:?set ANDROID_HOME}"
avd=${1:-loci37}
port=5592
out=$(mktemp -d)
root=${0:A:h}/../spikes
d() { "$ANDROID_HOME/platform-tools/adb" -s "emulator-$port" "$@"; }
if "$ANDROID_HOME/platform-tools/adb" devices | grep -q "emulator-$port"; then
    echo "port $port already has an emulator, and this script would shut it down"
    exit 1
fi

(cd "$root" && ./gradlew :s1app:assembleRelease --console=plain -q)
apk=$root/s1app/build/outputs/apk/release/s1app-release.apk
echo "apk: $(wc -c <"$apk" | tr -d ' ') bytes"

"$ANDROID_HOME/emulator/emulator" -avd "$avd" -port $port -no-window -no-audio -no-boot-anim -no-snapshot-save >"$out/emulator.log" 2>&1 &
trap 'd emu kill >/dev/null 2>&1 || true' EXIT
for _ in {1..90}; do
    [[ "$(d shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]] && break
    sleep 1
done

d install -r "$apk" | tail -1
d logcat -c
d shell am start -W -n com.fernandocorreia.loci.spike.s1/s1app.MainActivity >/dev/null
for _ in {1..40}; do
    d logcat -d -s S1R8 | grep -q finished && break
    sleep 1
done
d logcat -d -s S1R8 AndroidRuntime:E >"$out/run.log"
grep -E " ok: |FAILED|Exception|Caused by" "$out/run.log" | cut -c 1-240 || true
d uninstall com.fernandocorreia.loci.spike.s1 >/dev/null
[[ $(grep -c " ok: " "$out/run.log") == 4 ]] && echo "S1 R8: pass"
