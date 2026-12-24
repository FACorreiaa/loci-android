# Lugarly for Android

Native Kotlin and Jetpack Compose, one to one with the iOS app (`loci-ios`), on the same API.

- Plan: [docs/PLAN.md](docs/PLAN.md)
- What is done: [docs/PARITY.md](docs/PARITY.md)
- Spike results: [docs/spikes](docs/spikes)

**State:** Wave 0. The build, the theme and an empty app are in place; the map, walk, sign-in and visit spikes are not done.

## Build

JDK 21 and the Android SDK (platform 37.1), with `ANDROID_HOME` set.

```sh
git config core.hooksPath .githooks     # once: formats and checks what you commit
./gradlew check :app:assembleRelease    # everything CI runs
./gradlew recordRoborazziDebug          # after an intended visual change
tools/run-app.sh loci37                 # the release code on a headless emulator
```

`:app:assembleRelease` is unsigned unless `secrets.properties` (ignored by git) names the upload key: `UPLOAD_KEYSTORE`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD`.

## API types

`core/proto` holds the `.proto` files from the `loci-connect-proto` tag in `PROTO_VERSION`. Kotlin is generated when you build.

```sh
tools/sync-proto.sh v5.66.0   # move to a newer tag
```
