# Lugarly for Android

Read `docs/PLAN.md` first. Open UI/UX work is in `docs/BACKLOG.md`. iOS is the spec: read it at `git -C ../loci-ios show origin/main:<path>`, because the local checkout is often behind. Port the iOS tests before the code.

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

<!-- ui-rules:shared -->

## UI/UX rules

These rules override default template patterns and win over this repo's `DESIGN.md`, except where a rule allows the repo's own choice. Prefer calm, restrained, utility-first interfaces over decorative chrome.

- **Tokens only:** Use semantic design tokens for color, spacing and type. NEVER hardcode hex values, arbitrary paddings or unapproved font weights in components.
- **No starter-kit look:** Do NOT default to purple-pink/blue gradients, Inter/Roboto/Manrope/DM Sans unless configured by this repo, or one corner radius on every element. Define distinct surface, border and interactive radii.
- **Stop boxing everything:** NEVER nest bordered boxes inside bordered cards. Use whitespace, typography and hairline dividers first. Keep thick single-sided colored borders for real alerts and callouts.
- **Cut badge and icon noise:** No decorative tinted pills, static "LIVE" dots, or "NEW"/"BETA"/"AI" chips on headings. No icons in translucent tinted squares on every row or card. No emojis in headings, nav labels or buttons.
- **Typography discipline:** Use sentence case for headings, buttons and tabs. NEVER add tiny all-caps eyebrow labels above headings, monospace fonts on non-developer labels, or bold sans headlines with one italic serif accent word.
- **Tight, specific copy:** Use concrete verbs on buttons ("Save invoice", "Delete account"), never "Submit" or "Continue". No subtitles under obvious nav items, no paragraphs explaining self-evident charts or tables, no strings of `·` separators.
- **No gratuitous gamification:** No confetti, streak shaming, points or celebratory banners unless explicitly requested.
- **Contrast:** At least 4.5:1 for normal text and 3:1 for large text, icons and control borders, in every theme the app has.

Before finishing UI work:

- Confirm no new hardcoded colors, arbitrary spacing or mixed-era APIs.
- Confirm empty, loading, error, offline (mobile) and long-text states exist.
- Confirm icon-only controls have accessibility labels and targets meet the platform minimum.
- Report which states and breakpoints you could not verify visually.

<!-- /ui-rules:shared -->

<!-- ui-rules:android -->

## Android UI rules

- **Native navigation:** Use a navigation bar (3–5 destinations) and this repo's Compose navigation. NEVER put a web-style top-left logo on every screen, hide primary routes in a hamburger menu, or show tutorial tooltips on first tap.
- **Platform fidelity:** Use bottom sheets for mid-flow choices, not top-anchored web modals. Never swallow or block system back, predictive back included.
- **Safe areas and gestures:** Draw edge to edge and respect the system bar, cutout and gesture insets on every scroll container and sticky bar. Inset horizontal carousels and sliders, or yield at the edges, so they do not hijack the back gesture.
- **Ergonomics and targets:** Minimum touch target **48×48 dp**; the drawn icon may be smaller. Keep primary actions in the lower thumb zone. Never put a destructive action where the thumb rests, or a primary action in an unreachable top corner.
- **Font scale:** Use `sp` for text, never fixed heights that clip it at 200% font scale. Use lazy lists for long content, not a `Column` over unbounded lists. Verify the keyboard never covers the focused input or the submit button.
- **True dark mode:** Do NOT invert the light palette. Use stepped dark gray surfaces, not pure `#000` everywhere, and lower accent saturation.
- **Offline states:** Never answer a dropped connection with a generic "Something went wrong". Show an offline indicator, keep cached content, and offer an explicit retry.
- **Single framework era:** Match the repo's API generation. NEVER mix deprecated and current patterns, such as `LiveData` with `StateFlow`, or Material 2 with Material 3 components.

<!-- /ui-rules:android -->

## Protos

Never edit `core/proto/src/main/proto`: `tools/sync-proto.sh` writes it. Generated code is not committed.

## Release builds

Test API changes on a minified build too: protobuf and connect-kotlin find things by name, and R8 removes what it cannot see. The keep rules are in `core/proto/src/main/resources/META-INF/proguard/`.

## No secrets in git

This repo is public. Tokens go in `secrets.properties`, which is ignored.
