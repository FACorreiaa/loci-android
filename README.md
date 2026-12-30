# Lugarly for Android

Native Kotlin and Jetpack Compose, one to one with the iOS app (`loci-ios`), on the same API.

- Plan: [docs/PLAN.md](docs/PLAN.md)
- What is done: [docs/PARITY.md](docs/PARITY.md)
- Spike results: [docs/spikes](docs/spikes)

**State:** paused on 2026-12-30 in Wave 1; [docs/PARITY.md](docs/PARITY.md) says where to start again. Signing in with email works, and so do the five tabs, every `loci://` link, the Profile hub and most of Settings. The other pages still say "Coming in the next update." The map, walk, Google/Apple sign-in and visit spikes are not done.

## Build

JDK 21 and the Android SDK (platform 37.1), with `ANDROID_HOME` set.

```sh
git config core.hooksPath .githooks     # once: formats and checks what you commit
./gradlew check :app:assembleRelease    # everything CI runs
./gradlew recordRoborazziDebug          # after an intended visual change
tools/run-app.sh loci37                 # the release code on a headless emulator
```

`:app:assembleRelease` is unsigned unless `secrets.properties` (ignored by git) names the upload key: `UPLOAD_KEYSTORE`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD`.

### Against a server on this computer

```sh
./gradlew :app:assembleMinified -Ploci.api=http://10.0.2.2:8000   # 10.0.2.2 is this computer, seen from the emulator
```

Works for `debug` and `minified`. A `release` build always uses production.

### End to end

Push to a branch named `e2e/<anything>`, or start the "End to end" workflow by hand: it builds the API from `loci-connect-api`, starts it on an empty database and runs `maestro/run.sh` against the released code on Android 9 and 16. Screenshots and the API's log are in its artifacts. No account is made on production.

## Dependencies

Every file the build downloads must match a checksum in `gradle/verification-metadata.xml`, and `app/gradle.lockfile` lists what ships. After changing a version, push the change to a branch named `deps/<anything>`: the "Update dependencies" workflow records both and writes `docs/DEPENDENCIES.md` (known vulnerabilities, licences). Download its `dependencies` artifact, copy the files over the ones here, read the diff and commit. `tools/update-dependencies.sh` does the same on this computer, slowly.

## API types

`core/proto` holds the `.proto` files from the `loci-connect-proto` tag in `PROTO_VERSION`. Kotlin is generated when you build.

```sh
tools/sync-proto.sh v5.66.0   # move to a newer tag
```
