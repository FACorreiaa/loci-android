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

## Protos

Never edit `core/proto/src/main/proto`: `tools/sync-proto.sh` writes it. Generated code is not committed.

## Release builds

Test API changes on a minified build too: protobuf and connect-kotlin find things by name, and R8 removes what it cannot see. The keep rules are in `core/proto/src/main/resources/META-INF/proguard/`.

## No secrets in git

This repo is public. Tokens go in `secrets.properties`, which is ignored.
