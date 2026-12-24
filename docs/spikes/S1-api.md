# S1: the API from Kotlin

**Status: go for signed-out calls (2026-12-24). Signed-in streaming and R8 are still to do.**

connect-kotlin 0.10.0, protobuf javalite 4.37.1 and OkHttp 5.5.1, binary protobuf, against `https://api.lociai.fyi`. Run it with `./gradlew :s1:test` in `spikes/`.

| Question | Answer |
|---|---|
| Does the server take binary? iOS and web send JSON | Yes, over HTTP/2 |
| Do errors keep their code? | Yes: `UNAUTHENTICATED` decodes |
| Do streams arrive event by event? | Yes: 330 ms, then 30.3 s |
| Does the validation library end up in the app? | No. Its options only appear in comments |
| Resume, error details, quota metadata | To do, needs an account |
| R8 build | To do |

## What we learned

1. **Every call times out after 10 seconds by default, streams included.** A search runs for minutes. Set `simpleTimeouts(unaryTimeout = 30.seconds, streamTimeout = 10.minutes)`.
2. **Generated code is 28 MB of Java and 7.6 MB of Kotlin**, against 4.3 MB of Swift. So the `.proto` files are committed (628 KB) and code is generated at build time. A first build of `core:proto` takes about two minutes.
3. **Outer class names must be explicit.** `apikey.proto` makes `Apikey.java`, which overwrites the message `ApiKey.java` on a Mac's disk. Linux would not have shown it.
4. **The protobuf Gradle plugin cannot fetch Connect's generator.** It adds an OS name to the file it looks for, and Connect publishes a plain jar. `core/proto/build.gradle.kts` starts the jar itself.
5. **Validation runs before the sign-in check**, so a bad request reports `INVALID_ARGUMENT` even when signed out.
