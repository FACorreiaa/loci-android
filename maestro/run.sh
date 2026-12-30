#!/usr/bin/env bash
# Runs every flow against the app already installed on one emulator, with an account made on the way. The server's own
# database has to be at DATABASE_URL: seed.sql puts in what only a server with places and a model would have.
set -euo pipefail
cd "$(dirname "$0")/.."

app=com.fernandocorreia.loci.minified
password="Aa1-$(openssl rand -hex 8)"
new_password="Bb2-$(openssl rand -hex 8)"
flow() {
  maestro test "maestro/$1.yaml" -e USERNAME=ana -e EMAIL=ana@example.com -e PASSWORD="$password" \
    -e NEW_PASSWORD="$new_password" --test-output-dir out
}

flow sign-in
flow tabs-and-links
flow settings

# Android hands us a lociai.fyi link only once the site names the app (slice 1G). Until then, hand it over.
adb shell am start -W -n "$app/com.fernandocorreia.loci.MainActivity" \
  -a android.intent.action.VIEW -d "https://lociai.fyi/friends?tab=leaderboard"
flow web-link

flow planning

psql -q "${DATABASE_URL:-postgres://postgres:postgres@localhost:5432/loci}" -f maestro/seed.sql
flow personal

# Last: it deletes the account.
flow security
# The person's file, whole and where they put it.
adb shell cat /sdcard/Download/loci-data-export.json | python3 -m json.tool > /dev/null
