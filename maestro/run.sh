#!/usr/bin/env bash
# Runs every flow against the app already installed on one emulator, with an account made on the way.
set -euo pipefail
cd "$(dirname "$0")/.."

app=com.fernandocorreia.loci.minified
password="Aa1-$(openssl rand -hex 8)"
flow() {
  maestro test "maestro/$1.yaml" -e USERNAME=ana -e EMAIL=ana@example.com -e PASSWORD="$password" --test-output-dir out
}

flow sign-in
flow tabs-and-links
flow settings

# Android hands us a lociai.fyi link only once the site names the app (slice 1G). Until then, hand it over.
adb shell am start -W -n "$app/com.fernandocorreia.loci.MainActivity" \
  -a android.intent.action.VIEW -d "https://lociai.fyi/friends?tab=leaderboard"
flow web-link
