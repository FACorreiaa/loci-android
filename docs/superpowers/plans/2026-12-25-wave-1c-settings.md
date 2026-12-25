# Wave 1C: the You hub and Settings

> **For agentic workers:** use superpowers:executing-plans to work through this task by task.

**Goal:** Profile is iOS's hub, and every settings page that needs nothing from a later wave works.

**Architecture:** screens and view models live in `:feature:settings`. They ask repositories in `:core:data`. `:app` holds the routes: `Route.Section` for the "You" pages and `Route.Settings` for Settings, pushed on the tab the person is on.

**Tech stack:** Compose, Hilt, connect-kotlin. A QR code library comes with 1C.2.

**Spec:** `docs/PLAN.md`, and iOS at `8584b9a8`: `docs/ios/03-settings.md`, `Core/Routing/SettingsRoute`, `Core/Entitlements/*`, `Features/Profile/UI/*`, `Features/Settings/UI/*`, `Features/Auth/Model/AuthEdges`.

## Four pull requests

| Part | What | Why apart |
|---|---|---|
| **1C.1** | Hub, the Settings list, Profile, Region and units | The routes and the list components the rest uses |
| 1C.2 | Security (password, email, two-factor, devices), Your data, the invite sheet | Passwords, session ends, a new library |
| 1C.3 | Travel profiles, Interests, Tags, Taste and privacy, What Lugarly remembers, Standing tasks | Lists and editors |
| 1C.4 | Assistant and agents, the account's notification switches, private account, news strip | Keys shown once, outside services |

Rows whose page is not built open "Coming in the next update.", as links already do.

**Later, with what they need:** Calendars (Wave 3), logging visits (Wave 4), asking for a rating and `Rate Lugarly` (Play listing), push status (1E).

## Global constraints

- iOS's words, in `strings.xml`.
- A failed call shows the server's sentence, then ours.
- A page that could not load offers "Try again". It never shows an empty form that would save.
- Profile fields are sent only when they changed and are not empty: each is optional with a minimum length of 1, so an empty one is refused.
- Units are `metric` or `imperial`; currencies are iOS's eight; unset means metric and EUR.
- `-1` on a plan's limit means unlimited. Pro plans: `premium_monthly`, `premium_annual`, `premium`, `pro`, `paid`, `explorer`.
- The plan is asked for at most once in five minutes, and forgotten when the session ends. It gates nothing.
- The hub credits GeoNames, with its links: the licence asks for it.

## Decisions

- **`UiText` and the form message move to `:core:designsystem`,** which may now depend on `:core:domain`. Every feature shows errors the same way.
- **`Clock` follows the phone's zone.** It was UTC, so "this phone's time zone" would have been wrong, and it must change when a traveller lands.
- **Saving does not load the page again.** What was sent becomes what is stored. iOS loads again, and shows an error over a save that worked when that second call fails.
- **A field that was emptied goes back to what is stored,** because the server cannot clear it.
- **Spaces, dots, dashes and brackets are dropped from a phone number,** and the two fields with a pattern are checked on the phone. The server's own words for those are for programmers.
- **A new username reaches the session,** so the hub greets the person by it. iOS shows the old one until the next sign-in.
- **The plan shows once it is known.** iOS shows "Free · 0/5 lists" first, which is wrong for most people. The copy kept on the phone comes with the file cache in Wave 2.

## For 1C.2, found in the server

- **A wrong password or code answers `UNAUTHENTICATED`,** which our client takes for a dead token: it refreshes and sends the call again. Each wrong code would count twice towards the lockout. `ChangePassword`, `ChangeEmail`, `ConfirmMFAEnrollment`, `DisableMFA` and `RegenerateRecoveryCodes` need a client that adds the token and never repeats.
- **The lockout answers `RESOURCE_EXHAUSTED`,** which we read as a quota. Show the server's sentence.
- **`ChangePassword` ends every session, this phone's too.** The web says so before the form. Do the same, then sign out. iOS says nothing, and signs the person out at the next refresh.
- **`DeleteAccount` ends the session without a Logout call,** and runs every cleaner.
- **`ListSessions` and `RevokeOtherSessions` send the refresh token.** An outdated one would sign this phone out as well. Get a good access token first, then read the refresh token, in `:core:session`.
- Recovery codes, the setup key and passwords are never in saved state, and are marked sensitive on the clipboard.

## Review focus for 1C.1

1. No network: each page says so and "Try again" works; the hub still opens, without the plan.
2. Turning the phone while a form has unsaved text: the text stays.
3. A second tap on a row while the page opens: one page, not two.
4. A plan or rank that arrives after signing out: the next account does not see it.
5. A time zone the phone's list does not have: it shows, and saving something else does not lose it.

## Tasks

### 1. Rules (`:core:domain`, `account/`)

- [ ] `Entitlements(plan, listsUsed, listsLimit, placesSaved, placesLimit)` with `isPro`, `listsRemaining`, `placesRemaining`. Port the pure cases of `EntitlementsTests`.
- [ ] `ProfileField` and `ProfileEdits.changes(stored, typed)`, `ProfileEdits.problem(field, value)`. Port `profileUpdateOmitsUnchangedAndEmptyFields`; add phone numbers with separators and names with spaces.
- [ ] `Region(timeZone, units, currency)` with `Region.of(…, phoneZone)`, and `TimeZones.matching(query)`.

### 2. Shared pieces

- [ ] Move `UiText`, `Message` and `FormMessage` to `:core:designsystem`; allow the module edge in `ModuleGraphPlugin` and `docs/PLAN.md`.
- [ ] `LociPage` (title, Back, actions), `LociGroup` (title, rows, footer), `LociRow`, `LociRadioRow`, with screenshots. `:app` uses `LociPage`.
- [ ] `DeviceClock` in `:app`.

### 3. Account data (`:core:data`, `:core:session`)

- [ ] `Sessions.renamed(username)`: stores it and changes the phase, only while signed in.
- [ ] `AccountRepository.profile()`, `update(changes)`, `updateRegion(region)`.
- [ ] `PlanRepository`: one request in five minutes, a failed one may be repeated at once, a late reply after a session end is dropped.
- [ ] `ProgressRepository.fieldProfile()`.

### 4. Screens (`:feature:settings`)

- [ ] `HubScreen`, `SettingsScreen`, `AccountProfileScreen`, `RegionScreen`, each with a view model where it loads something, view model tests, and screenshots light, dark, at font scale 2 and on a tablet.

### 5. Routes (`:app`)

- [ ] `Route.Section`, `Route.Settings`, `ShellState.push`: not the page already on top. Saved and restored like the rest.
- [ ] The end-to-end flows sign out from the hub, and change the display name and the units.

### 6. Ledger

- [ ] `docs/PARITY.md`: one row per page, the differences above, and the events not sent yet.
