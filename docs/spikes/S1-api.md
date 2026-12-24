# S1: the API from Kotlin

**Status: go (2026-12-24).**

connect-kotlin 0.10.0, protobuf javalite 4.37.1 and OkHttp 5.5.1, binary protobuf, against `https://api.lociai.fyi`. Run it with `./gradlew :s1:test` in `spikes/`, and `tools/run-s1app.sh` for the shrunk build.

| Question | Answer |
|---|---|
| Does the server take binary? iOS and web send JSON | Yes, over HTTP/2 |
| Do errors keep their code? | Yes: `UNAUTHENTICATED` decodes |
| Do streams arrive event by event? | Yes: 330 ms, then 30.3 s |
| Does the validation library end up in the app? | No. Its options only appear in comments |
| Does refresh rotate the token? | Yes. Using the old one again gives `UNAUTHENTICATED` |
| Does resume work after a dropped connection? | Yes. Dropped after 6 events, resumed with the last event id: 833 more, none repeated, ending in `COMPLETE` for the same session |
| Quota metadata on errors | To do: needs an account that has hit a limit |
| Does a shrunk release build work? | Yes, with two keep rules (see 8). APK 2.0 MB; Android 17 emulator |

## What we learned

1. **Every call times out after 10 seconds by default, streams included.** A search runs for minutes. Set `simpleTimeouts(unaryTimeout = 30.seconds, streamTimeout = 10.minutes)`.
2. **Generated code is 28 MB of Java and 7.6 MB of Kotlin**, against 4.3 MB of Swift. So the `.proto` files are committed (628 KB) and code is generated at build time. A first build of `core:proto` takes about two minutes.
3. **Outer class names must be explicit.** `apikey.proto` makes `Apikey.java`, which overwrites the message `ApiKey.java` on a Mac's disk. Linux would not have shown it.
4. **The protobuf Gradle plugin cannot fetch Connect's generator.** It adds an OS name to the file it looks for, and Connect publishes a plain jar. `core/proto/build.gradle.kts` starts the jar itself.
5. **Validation runs before the sign-in check**, so a bad request reports `INVALID_ARGUMENT` even when signed out.
6. **Most of a search is tokens**: 836 of 839 events. The app ignores them, so drop them before they reach the main thread.
7. **Deleting an account failed on production** once it had a chat (a foreign key without a delete rule). Fix: loci-connect-api, branch `fix/delete-account-cascade`. Until it is deployed, do not run `SignedInTest`: it leaves its account behind.
8. **A release build compiles and then fails on every call** unless R8 keeps two things that are found by name at run time: message fields (protobuf) and `getDefaultInstance()` (connect-kotlin). The rules ship inside `core:proto`, so every app that uses it gets them.
9. **R8 drops the types we do not use**: 35 MB of generated source ends up in a 2 MB APK here. The real app will use more of them.
