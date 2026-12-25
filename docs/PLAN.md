# Lugarly for Android: native Kotlin, 1:1 with iOS

## Context

Lugarly (code name Loci) ships on iOS (1.5) and web. There is no Android app. Goal: a native Android app with the same features as iOS, on the same Go backend.

Decided by the owner on 2026-12-24:
- **Native Kotlin + Jetpack Compose**, Android only. I read "native kotlin" as replacing KMP from the first request.
- **Public launch only at full parity.** Builds go to a private testing track from the first wave.
- **Application ID `com.fernandocorreia.loci`** (permanent). Shown name: Lugarly.
- **No Google Play account yet**, so the plan assumes a new personal account and its "12 testers for 14 days" rule.
- **Fable** advises on the plan and the complex tasks. It reviewed this plan against the code; its findings are included.

Parity baseline: `loci-ios` `origin/main` at **`8584b9a8`** (v1.5, 2026-12-23): 33 feature areas, ~61.5k lines plus ~5k of core, ~1,950 tests, about 288 of 380 RPCs. The local iOS checkout is 66 commits behind, so always read `origin/main`.

One flag, once: launching only at parity delays the first signal from strangers. The hedge is Wave 4: recruit real strangers as the 12 testers, so the mandatory test also counts toward your 10.

## Approach

New repo `Loci/loci-android` (GitHub `FACorreiaa/loci-android`, public like its siblings, no secrets in git). Build and quality setup copied from Khepri (`apps/north/north-android-app`, `origin/main`). Behaviour ported from iOS tests first: the iOS tests are the spec.

### Stack

| Job | Choice | Why |
|---|---|---|
| Toolchain | Khepri's pins: Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21, KSP 2.3.14, JDK 21; compile 37.1, target 37, min 28 | Proven together on this machine. Play needs target 36+ |
| UI | Compose BOM 2026.11.01, Material 3 with Lugarly tokens, Navigation 3 | `loci-client/docs/NATIVE_DESIGN.md` already has the Android spec |
| DI | Hilt 2.60.1 | Same as Khepri |
| API | connect-kotlin 0.10.0 + OkHttp 5.5.1, protobuf **javalite**, binary | Supports server streaming. iOS and web use JSON, so Android is the first binary client: S1 must prove it |
| Map, globe, routes | Mapbox Maps 11.37.1 (`maps-compose-ndk27`, 16 KB pages) + Mapbox Directions | My pick: one provider for map, globe and walking routes, same as web. Free to 25,000 monthly users and 100,000 route requests. Google's flat map is free without limit, but its globe-style 3D and routes are billed separately |
| Local data | Files and DataStore, no database (see Storage) | Matches what iOS stores |
| Other | Coil 3, WorkManager, Firebase Messaging, PostHog (same event names), Sentry | iOS has no crash reporting; Android needs it |
| Tests | JUnit, Turbine, MockWebServer, Robolectric + Roborazzi, Maestro | Khepri's harness |

### Modules

iOS features are tangled: Trips, Search, LiveDay and Walk form a cycle, and 22 app-wide services are shared. So shared state gets its own layer and tightly coupled features share a module.

- `:app`: shell, navigation, links, Firebase service.
- **Plain JVM:** `:core:proto` (generated types) and `:core:domain` (ported rules, own geo-point type, no Android imports).
- **`:core:data`:** RPC wrappers, app-wide controllers (search session, assistant, stop walk), stores, outbox.
- **`:core:placeui`:** screens and views used by several features (place sheet, stop cards, map pieces).
- **Other core:** `network`, `session`, `storage`, `designsystem`, `map`, `location`, `notifications`, `analytics`, `testing`, `screenshot`.
- **Features:** `trip` (trips, live day, walk, stays, flights, journal, calendar), `search` (search, chat, assistant, saved, lists, recents), `discover` (discover, gastronomy, compare), `nearby`, `auth` (with first run), `settings`, `places` (reviews, contribute), `progress`, `social`, `boards`, `recap`, `globe`, `packs`.
- Features depend on core only and meet through routes in `:app`. `:core:designsystem` may use `:core:domain`, so that every feature words a failed call the same way. Khepri's `ModuleGraphPlugin` enforces this, but its rules are hard-wired to three modules per feature, so rewrite them.

### Generated types

Use the proto types directly, as iOS does (144 of 216 iOS UI files); add own types only where iOS has a struct. Android gets its own `buf.gen.yaml`: managed mode, package prefix, one class per file, lite options, from the pinned proto tag (now v5.65.0). Mark the generated package stable for Compose. Commit the output with a CI drift check, unless S1 shows it is far larger than Swift's 4.3 MB; then generate at build time.

### Storage

- **Disposable cache:** one mutex-guarded file cache with atomic writes, porting `LocalCache`.
- **Durable, one DataStore each:** tick outbox, pending visits, visit ledger, walk session. Every change goes through `updateData`.
- Both must work with no screen open (receivers, push service, WorkManager). A network-constrained worker flushes the outbox; iOS only flushes from screens.
- Tokens encrypted with a Keystore key.

### Copy from Khepri, rename packages

`build-logic/convention` (Quality, Screenshot, Shared), `build-logic/detekt-rules`, `config/`, `core/{screenshot,testing}`, `tools/check_api_level.py`, `.githooks/pre-commit`, `renovate.json`, `.github/workflows/ci.yml`, `core/navigation/ui/{TabHost,BottomSheetSceneStrategy}.kt`, `core/datastore/KeystoreTokenCipher.kt`. From Aaru's `feat/android-sign-in`: dependency lockfile and checksum scripts.

## Apple feature → Android

| iOS | Android |
|---|---|
| MapKit, globe, follow camera | Mapbox Standard, globe projection, follow viewport |
| MKDirections | Mapbox Directions, ported from web `src/lib/liveday/directions.ts`; per-leg cache, straight-line fallback |
| Walk Live Activity | Location foreground service + Live Update on Android 16+, plain ongoing notification below |
| Trip-day Live Activity | Ongoing notification updated by alarms and geofences. It follows the schedule, so no location service |
| Arrival checks during a walk | Computed inside the walk service; no background permission |
| Saved-place alerts, visit logging | Geofences and S5's method. Both opt-in, both need background location. Re-register after reboot |
| APNs | FCM, data-only; the app builds the notification with channels and groups |
| Local notifications with buttons ("How was it?", points, visits) | Channels, inexact alarms, receivers that queue work |
| Sign in with Apple / Google | Browser Auth Tab, returning on the existing `loci://oauth2redirect/apple` / Credential Manager |
| Contact matching | `READ_CONTACTS` with a clear disclosure; only hashes leave the phone |
| Background refresh, pedometer, dictation, spoken replies | WorkManager, step sensor, `MediaRecorder` AAC, `TextToSpeech` |
| App Intents, review prompt, EventKit, photo picker, iPad | App shortcuts, Play In-App Review, Calendar provider, photo picker, list-detail layouts |

**Exceptions to 1:1**, recorded in the ledger:
1. **Look Around:** Apple only. Omitted.
2. **Transit time estimate:** Mapbox has no transit. The row opens Google Maps instead.
3. **Off or dead on iOS** (Facebook friends row, plan gating, 3D mascot, unused code): not ported.
4. **Selling:** none, as on iOS. No pricing links, no Play Billing.

## Server and web work (small PRs, existing repos)

| # | Change | Where | By |
|---|---|---|---|
| B1 | Accept the web Google client ID as a token audience | `platform/infra/apps/loci/data/config.yaml` (`GOOGLE_IOS_CLIENT_IDS`) + `config-revision` | S4 |
| B2 | Apple POSTs its sign-in reply and nothing handles POST. Turn it into the GET the callback page already understands. Web Apple sign-in is probably broken by the same gap; test it first | `loci-client/worker.ts` | S4 |
| B3 | `assetlinks.json` with content type, both domains | `loci-client/public/.well-known/`, `public/_headers` | Wave 1 |
| B4 | FCM: `PUSH_PLATFORM_FCM = 3` and tag; migration for the `push_devices` CHECK; `push/fcm.go`; `platformOrder` in `push/notifier.go`; validation in `user_handler.go`; config; `watchPusher` wiring in `cmd/api/dependencies.go` ~1102–1147, now APNs-only | proto → server → infra SealedSecret and promote PR | Wave 1 |
| B5a | Report action for AI answers | proto + server | Before the closed test |
| B5b | Report action for board posts and for users. Neither exists today | proto + server | With Boards (Wave 5) |
| B6 | Terms of use page, accepted before a user posts anything; account-deletion page that works without the app (today's is inside signed-in Settings; check it qualifies) | `loci-client` | Before the closed test |

B5 and B6 come from Play's policies, checked 2026-12-24: user content needs accepted terms, in-app reporting and blocking; AI chat apps are covered by the AI-content policy.

## Waves

Each wave: detailed plan in `loci-android/docs/superpowers/plans/`, port rules with tests, build screens, goldens, emulator run against the real API, Fable review, merge, testing-track build.

**Wave 0: Foundations.** Throwaway spikes, each ending in a written go/no-go:
- **S1 API:** unary, streaming, resume, error details and quota metadata through production; R8 build; generated-code size; no validation library on the classpath; no name clashes (`List`, `Bundle`, `Review`).
- **S2 Map:** pins, sheet, tilted follow, globe arcs, APK size, and screenshots of screens containing a map.
- **S3 Walk:** Live Update and location service with the screen off, on a real phone.
- **S4 Sign-in:** Google and Apple end to end. Where Auth Tab is unavailable, any app could claim the `loci://` return, so the app must check `state` itself or Apple sign-in stays hidden there.
- **S5 Visits:** background visit detection without heavy battery use, on a real phone.

Then: repo, build logic, CI, theme, fonts, motion, mascot (iOS's motion-sync script and shared JSON fixtures), signing, internal track.

**Wave 1: Way in.** Auth with MFA and reset, token refresh, session end, five-tab shell, every link in `AppLink` and `SessionLink`, first run, Settings, push. Every screen resizes from the start: Android 17 has no large-screen opt-out.

**Wave 2: Ask and find.** Streaming search, multi-city, results, place sheet, assistant tab and voice overlay, dictation, Discover, gastronomy, compare, Recents, Saved, Lists, shared links.

**Wave 3: Plan.** Trips, editor, undo, AI edits, tick outbox, Fix my day, proposals, members, comments, checklists, stays, flights, Calendar, Packs, exports, offline cache.

**Wave 4: On the ground.** Live day, Walk, leftovers, Nearby, saved-place alerts, Journal, trip-day notification. Then the Play gate, since closed tracks are reviewed like production: B5a, B6, privacy policy link, data-safety form, content rating, reviewer login, background-location and foreground-service declarations. Then **start the closed test**.

**Wave 5: Together and after.** Reviews, Contribute, Progress, Achievements, Ranking, Social, Boards, Recap, Globe.

**Wave 6: Launch.** Close the ledger, polished two-pane tablet layouts, accessibility (font scale 2.0, TalkBack), baseline profile, store listing, refreshed Play forms, production application.

**Parity ledger:** `docs/PARITY.md`, one row per iOS capability with status and both source files. After each wave, diff `loci-ios` from the baseline and add rows for anything new. Launch gate: every row done or a recorded exception.

## Rules that break the app if missed

Go into `loci-android/CLAUDE.md`, covered by ported tests:
- **Never parse or show stream tokens**; use structured events. Deduplicate on event id + case + stop index.
- **Send the capabilities** (`HOTEL_COMPARISON`, `TRIP_EDIT`) and header `Loci-Features: multi-city`, or answers are silently reduced.
- **Never resume without a token** (it charges again). Resend trip-only turns with the same request id, never automatically after 10 minutes.
- **Streams:** no read timeout, an HTTP/2 ping, a 10-minute deadline. Let go in background; resume on return or on the "finished" push.
- **One token refresh at a time.** Refresh rotates, so two at once sign the user out.
- **Trip edits send `baseVersion`**; on a stale one, adopt the returned trip. Day ids change on each save.
- **Trip dates are UTC calendar dates.** An older reply never overwrites a newer cached trip.
- **Unimplemented means feature off.** Quota comes from metadata, never message text. Omit empty optional fields.
- **Explicit sign-out:** first unregister push, then clean up, then call Logout.
- **Every session end**, including a dead token or deleted account: end walk, end trip day, clear cache and pending visits, reset entitlements, assistant and analytics, delete the FCM token.

## Where Fable is used

- **Design before code:** stream controller (W2), trip editor and conflicts (W3), live day, walk and services (W4), map layer (S2), FCM (B4).
- **End of each wave:** review of the merged diff.
- Screens, mappers and settings do not need it.

## Setup

**Already installed** (`/Volumes/PortableSSD/DevTools`): JDK 21, SDK 37.0/37.1, build-tools 37, emulator, images for API 28 and 37, Gradle home, Maestro, buf. **To do:** emulators `loci28` and `loci37` from the existing images; `ANDROID_USER_HOME` on the SSD (26 GB free on the internal disk). Android Studio is not installed and not required.

**Only you can do:**

| Task | Blocks |
|---|---|
| Google Play developer account: fee and identity check. Start now | Testing track, signing fingerprints for B3 |
| A physical Android phone | S3, S5, Wave 4 |
| A separate Mapbox token for Android | S2 |
| Android OAuth clients in the existing Google Cloud project | S4 |
| Firebase project and service account | B4 |
| Back up the upload key | First upload |
| 12+ testers, ideally strangers | Closed test |

## Verification

- **Every PR:** `./gradlew check :app:assembleRelease` (format, detekt, lint, module graph, unit tests, goldens) plus proto drift.
- **Rules:** each ported file names its iOS test file; every case is ported or marked not applicable.
- **Contract:** debug build against the real API with a throwaway account: sign in, search, cut the network mid-stream, resume, edit one trip on web and Android at once.
- **Minified build:** Maestro smoke flow on API 28 and 37.
- **Links:** `adb shell pm get-app-links com.fernandocorreia.loci` shows both domains verified.
- **Push:** each kind received with the app open, in background and killed.
- **Sessions:** sign out, expire a token, delete an account; nothing of the old account remains.
- **Real phone, before Wave 4 closes:** a full walk with the screen off, saved-place alert, reboot, offline ticks syncing later, battery use.

## First steps after approval

1. Create `loci-android`; commit this plan as `docs/PLAN.md` and seed `docs/PARITY.md`.
2. Run S1 and S2, the two that could change the stack.
3. Test web Apple sign-in, then open B1 and B2.
4. You start the Play account and get a phone.
