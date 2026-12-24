# Lugarly for Android

Read `docs/PLAN.md` first. iOS is the spec: read it at `git -C ../loci-ios show origin/main:<path>`, because the local checkout is often behind. Port the iOS tests before the code.

## Rules that break the app if missed

- **Never parse or show stream tokens.** Use the structured events. Deduplicate on event id + payload case + stop index.
- **Send the capabilities** (`HOTEL_COMPARISON`, `TRIP_EDIT`) and the header `Loci-Features: multi-city`, or answers are silently reduced.
- **Never resume without a token**: it runs the search again and charges for it. Resend trip-only turns with the same request id, and never automatically after 10 minutes.
- **Streams:** set the timeouts explicitly (the library's default is 10 s), no read timeout, an HTTP/2 ping, a 10-minute deadline. Let go in the background; resume on return or on the "finished" push.
- **One token refresh at a time.** Refresh rotates, so two at once sign the user out.
- **Trip edits send `baseVersion`.** On a stale one, adopt the returned trip. Day ids change on every save, so find days by number.
- **Trip dates are UTC calendar dates.** An older reply never overwrites a newer cached trip.
- **Unimplemented means the feature is off**, not an error. Quota comes from metadata, never from message text. Leave out empty optional fields.
- **Explicit sign-out:** unregister push, clean up, then call Logout.
- **Every session end**, a dead token or a deleted account included: end the walk, end the trip day, clear the cache and pending visits, reset entitlements, assistant and analytics, delete the FCM token.

## Modules

- `:app` holds the shell and the routes. A feature is one module, `:feature:<name>` with `id("loci.feature")`, and never depends on another feature.
- Features never reach `:core:network` or `:core:storage`: they ask `:core:data`. `assertModuleGraph` fails any other edge; change its list only with `docs/PLAN.md`.
- Rules ported from iOS go in `:core:domain`, plain Kotlin.
- `:core:proto` uses none of the convention plugins, because `spikes/` builds it too.

## Session

- Read the signed-in account from `Sessions.phase`. Only `:core:session` touches tokens.
- Inject `ProtocolClientInterface` for calls that need the session, and `@Bare ProtocolClientInterface` for the public ones (sign-in, reset): on those `UNAUTHENTICATED` means a wrong password, not a dead session.
- Turn a reply into a result with `toResult()`, and show `serverMessage` before a sentence of ours.

## Code

- ktfmt at 120 columns, detekt with zero issues and no baseline, lint warnings are errors.
- No `!!`. No text in code: `stringResource`. English only, as on iOS.
- Time and zone come from an injected `Clock`, never `now()` or `ZoneId.systemDefault()` in a feature.
- State in a `@Singleton` implements `SessionEndCleaner`, so nothing of an account survives it.
- Colours, type and motion come from `LociTheme`; the values are iOS's, through `loci-client/docs/NATIVE_DESIGN.md`. Bright coral (`accent`) is never text.
- Every screen has screenshots light, dark, at font scale 2 and on a tablet. Draw them with `ScreenshotHarness`, one `show` per test.
- Icons are Material Symbols Rounded, from Google's `material-design-icons`, without their `android:tint` line.
- Brand drawables are written by `tools/brand_to_vector.py`. Never edit them.
- Versions live only in `gradle/libs.versions.toml`. Changing one also needs new checksums and a new lockfile: see Dependencies in `README.md`.
- After changing a detekt rule, build once in a new Gradle process: detekt keeps the old rules loaded in the running one. That process may be shared with another project on this Mac, so check before stopping it.

## Protos

Never edit `core/proto/src/main/proto`: `tools/sync-proto.sh` writes it. Generated code is not committed.

## Release builds

Test API changes on a minified build too: protobuf and connect-kotlin find things by name, and R8 removes what it cannot see. The keep rules are in `core/proto/src/main/resources/META-INF/proguard/`.

## No secrets in git

This repo is public. Tokens go in `secrets.properties`, which is ignored.
