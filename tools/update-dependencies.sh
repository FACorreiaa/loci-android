#!/usr/bin/env bash
# CI runs it for a branch named deps/<anything>: see .github/workflows/update-dependencies.yml.
# After changing a version in gradle/libs.versions.toml: records what the app ships (app/gradle.lockfile) and the
# checksum of every file the build downloads, then checks vulnerabilities and licences.
# Read the diff before committing it: a new checksum is trusted the first time it is seen.
set -euo pipefail
cd "$(dirname "$0")/.."

# An empty Gradle home: what is cached already is not downloaded, so it would get no checksum, and the build would then
# stop on any other machine.
export GRADLE_USER_HOME="$PWD/build/update-dependencies"
rm -rf "$GRADLE_USER_HOME"
clean_up() {
    ./gradlew --stop >/dev/null || true
    # Gradle lets go of its files a moment after it stops.
    for _ in 1 2 3 4 5; do rm -rf "$GRADLE_USER_HOME" 2>/dev/null && return; sleep 2; done
    echo "left behind: $GRADLE_USER_HOME" >&2
}
trap clean_up EXIT

# Start from no checksums, so that packages no longer used do not stay trusted.
metadata=gradle/verification-metadata.xml
python3 - "$metadata" <<'PY'
import pathlib, re, sys

path = pathlib.Path(sys.argv[1])
path.write_text(re.sub(r"<components>.*</components>", "<components/>", path.read_text(), flags=re.S))
PY

run() { ./gradlew --no-configuration-cache --no-build-cache --max-workers=4 -I tools/resolve-all.init.gradle.kts "$@"; }

everything() {
    run "$@" --write-locks --write-verification-metadata sha256 \
        resolveEverything spotlessApply detekt lint test verifyRoborazziDebug \
        :app:assembleRelease :app:assembleMinified :app:assembleDebug
}
# Maven Central can answer 429 for minutes. What is downloaded and recorded so far is kept, so carry on from there.
if ! everything --rerun-tasks; then
    for pause in 60 120 240; do
        echo "failed: trying again in $pause s" >&2
        sleep "$pause"
        if everything; then pause=; break; fi
    done
    [[ -z "$pause" ]] || exit 1
fi

version() { sed -nE "s/.*name=\"$1\" version=\"([^\"]+)\".*/\1/p" "$metadata" | head -1; }
run -Paapt2="$(version aapt2)" -Pprotoc="$(version protoc)" \
    --write-verification-metadata sha256 :app:resolveOtherSystems

python3 tools/check_dependencies.py
