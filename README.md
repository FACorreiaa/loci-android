# Lugarly for Android

Native Kotlin and Jetpack Compose, one to one with the iOS app (`loci-ios`), on the same API.

- Plan: [docs/PLAN.md](docs/PLAN.md)
- What is done: [docs/PARITY.md](docs/PARITY.md)
- Spike results: [docs/spikes](docs/spikes)

**State:** Wave 0, spikes. There is no app to run yet.

## API types

`core/proto` holds the `.proto` files from the `loci-connect-proto` tag in `PROTO_VERSION`. Kotlin is generated when you build.

```sh
tools/sync-proto.sh v5.66.0   # move to a newer tag
```
