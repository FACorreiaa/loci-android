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

- [x] `Entitlements(plan, listsUsed, listsLimit, placesSaved, placesLimit)` with `isPro`, `listsRemaining`, `placesRemaining`. Port the pure cases of `EntitlementsTests`.
- [x] `ProfileField` and `ProfileEdits.changes(stored, typed)`, `ProfileEdits.problem(field, value)`. Port `profileUpdateOmitsUnchangedAndEmptyFields`; add phone numbers with separators and names with spaces.
- [x] `Region(timeZone, units, currency)` with `Region.of(…, phoneZone)`, and `TimeZones.matching(query)`.

### 2. Shared pieces

- [x] Move `UiText`, `Message` and `FormMessage` to `:core:designsystem`; allow the module edge in `ModuleGraphPlugin` and `docs/PLAN.md`.
- [x] `LociPage` (title, Back, actions), `LociGroup` (title, rows, footer), `LociRow`, `LociRadioRow`, with screenshots. `:app` uses `LociPage`.
- [x] `DeviceClock` in `:app`.

### 3. Account data (`:core:data`, `:core:session`)

- [x] `Sessions.renamed(username)`: stores it and changes the phase, only while signed in.
- [x] `AccountRepository.profile()`, `update(changes)`, `updateRegion(region)`.
- [x] `PlanRepository`: one request in five minutes, a failed one may be repeated at once, a late reply after a session end is dropped.
- [x] `ProgressRepository.fieldProfile()`.

### 4. Screens (`:feature:settings`)

- [x] `HubScreen`, `SettingsScreen`, `AccountProfileScreen`, `RegionScreen`, each with a view model where it loads something, view model tests, and screenshots light, dark, at font scale 2 and on a tablet.

### 5. Routes (`:app`)

- [x] `Route.Section`, `Route.Settings`, `ShellState.push`: not the page already on top. Saved and restored like the rest.
- [x] The end-to-end flows sign out from the hub, and change the display name and the units.

### 6. Ledger

- [x] `docs/PARITY.md`: one row per page, the differences above, and the events not sent yet.

# 1C.2: Security, Your data, the invite sheet

**Decided:**

- **`@SendOnce`,** a third client: it adds the token and never repeats. For the calls above and `RevokeSession`, whose "session not found" is `UNAUTHENTICATED` too.
- **`Sessions.signOut(reason)`** and `SessionPhase.SignedOut(reason)`. `PasswordChanged` is a normal sign-out, so the push registration goes while the access token still works. `AccountDeleted` skips the two server steps. The sign-in screen says which it was.
- **`Devices` in `:core:session`.** `TokenKeeper` starts no refresh while its call is on the way: the server deletes the old session before it stores the new one, so a token read a moment too early would end this phone's session with the others.
- **No row marked as this phone:** no button to end any of them.
- **Turning two-factor off also takes a recovery code,** as on the web. iOS takes only the app's code. Never both fields: an empty one is refused.
- **Export:** fetched first, then the system's "save document". Fetched again if the app was closed behind that dialog. Nothing is left on the phone but the file the person saved.
- **QR codes:** the encoder of ZXing 3.5.4, drawn in `:core:designsystem` (`LociQrCode`), dark on white in both themes. 3.6.0 was six days old.
- **The end-to-end server gets a two-factor key,** and `maestro/totp.js` works out the code from the setup key on screen.

## Review focus for 1C.2

1. A wrong password or code: one request, no refresh, the typed text stays, the server's lockout sentence shows.
2. Leaving the page while the password changes or the account goes: it finishes, and the session ends.
3. Turning the phone while recovery codes show: they stay. After the system closed the app: gone, and never written down.
4. A server without two-factor: that group is not there and the rest of Security works.
5. No authenticator app, no app to save or share with: a sentence, not a crash.

Known and left: when another call finds its token refused in the moment between the password change and the sign-out, the session ends without the "Password changed" sentence.

## Tasks for 1C.2

- [x] **Rules** (`:core:domain`, `account/`): `EmailChange.problem(password, email)`, `EmailChange.normalise`; `PasswordChange.problem`; `DeviceName.of(userAgent)`. Port `emailChangeRulesAndRequest`.
- [x] **Network:** `SendOnce`, tested in `AuthorizedClientTest`: one request, nothing refused.
- [x] **Session:** `signOut(reason)`, `Devices` (`list`, `endOthers`), `TokenKeeper.hold`.
- [x] **Data:** `SecurityRepository`, `TwoFactorRepository`, `AccountDataRepository`, `InviteRepository`; `MfaAnswer.of(text)`: six digits are a code, anything else a recovery code.
- [x] **Shared pieces:** `LociQrCode`, `LociButtonStyle.Danger`, copying to the clipboard as sensitive.
- [x] **Screens and routes:** Security, Change password, Change email, Your data, the invite sheet, each with view model tests and screenshots.
- [x] **End to end:** `maestro/security.yaml`, last, because it deletes the account.
- [x] **Ledger.**

# 1C.3: Travel profiles, interests, tags; then taste, memory, standing tasks

Two pull requests: **1C.3a** profiles, interests, tags. **1C.3b** taste and privacy, what Lugarly remembers, standing tasks.

**Read on the server (`70c00d2`), and what the app does about it:**

- **A profile links only built-in interests and the person's own tags.** Any other id refuses the whole save with NotFound. iOS offers them all. We offer own tags, and interests unless the server says they are custom. It never says: `ToInterestProto` leaves `source` out. So NotFound on a save says a link was refused, never that the profile is gone.
- **Without a default profile every search fails** (`FetchUserData`). iOS lets the default be switched off. Here the switch is locked on for the default profile.
- **`UpdateUserPreferenceProfile{is_default: true}` hits the one-default index** before its trigger can clear the old one, and answers "profile name already exists". An update leaves `is_default` out, and `SetDefaultProfile` follows it.
- **A tag belongs to one profile:** picking it elsewhere moves it. The form says so.
- **Built-in tags and interests can only be switched on or off.** Renaming one is ignored, deleting one fails. Built-in tags have only the switch, as on the web.
- **`UpdateTag` ignores the description,** so the form of an existing tag does not ask for it. A new tag or interest is always on.
- **These services wrap every failure as Internal, SQL and all.** Their pages show our sentences, never the server's, and names are checked against the list before they are sent.
- **Every new account has a "Default" profile,** and the server refuses to delete the default. No Delete on that row.

**Decided:**

- The profile form is a page of its own (`Route.TravelProfile`) with six scrolling tabs. iOS uses a sheet with six segments; at double text size those do not fit.
- The four preference messages the form shows only in part go back as they came, from the stored profile.
- Access needs are health data. They live in the view model only: not saved with the page, not logged, not sent before consent.
- Interests and tags are one screen and one view model: `LabelKind`. The switch is on the row, as on the web.

## Review focus for 1C.3a

1. A profile with preferences the form does not show, saved unchanged: nothing is lost.
2. Access needs typed without consent, or consent withdrawn: nothing leaves the phone, or the server is told to delete.
3. A number out of range, a pair the wrong way round, a blank or unknown option from the server: the form opens and can be saved.
4. The save works and the default call after it fails: the page stays, says so, and saving again is harmless.
5. A name that is taken, a refused interest, no network: a sentence of ours, the typed text stays.

## Tasks for 1C.3a

- [x] **Rules** (`:core:domain`, `planning/`): `TravelProfileDraft`, `AccessNeeds`, `AccessDraft`, `TravelProfileOptions`. Port `AccessibilityProfileTests` (its first suite; the second is Wave 2) and the two travel profile cases of `SettingsPayloadTests`.
- [x] **Data** (`:core:data`, `planning/`): `TravelProfileRepository`, `LabelRepository`, and the mapping to and from the messages.
- [x] **Shared pieces:** `LociSwitchRow`, `LociStepperRow`, `LociChoiceRow`, `ChipGrid`.
- [x] **Screens and routes:** Travel profiles, the profile form, Interests, Tags, with view model tests and screenshots.
- [x] **End to end:** `maestro/planning.yaml`, before `security`.
- [x] **Ledger.**

# 1C.3b: Taste and privacy, what Lugarly remembers, standing tasks

**Read on the server (`70c00d2`), and what the app does about it:**

- **`UpdatePersonalizationSettings` writes both switches every time,** so two saves on their way at once can land in the wrong order. One goes at a time; a switch flipped meanwhile is sent after it.
- **With personalisation off nothing is recorded and nothing learned before is used,** but it is kept. The page says all three. iOS says only the first, the web only the other two.
- **A trait needs two actions.** Forgetting one of two makes the whole trait go, so the list is read again after every change and never edited on the phone.
- **Forgetting a trait deletes the actions behind it,** or the next count would bring it back. It asks first, as on the web.
- **A trait can be left without actions:** the server counts again only while a place it knows remains. It says so, and can still be forgotten.
- **A score below zero is something avoided.** iOS shows the number alone, and on the memory page not even that.
- **Taste answers with the database's own words; memory with a programmer's.** All three pages show our sentences.
- **A standing task that is due is started within minutes,** so a next run in the past is not shown as a time.

**Decided:**

- A failed save reads the switches again: a call that got no answer may have worked. If that fails too, they go back to the last ones the server confirmed.
- Saving a switch, resetting and forgetting finish when the page closes. A privacy switch that looks off and never reached the server is the worst that can happen here.
- "Forget" and "Stop" are buttons on the row, not swipes. Only what removes many things at once asks first: the reset, and a whole trait.
- A trait shows five actions and a button for the rest: there can be hundreds.
- The next run is a date and a time, in the phone's zone. iOS says "in 14 hours", which is wrong once the page has been open for a while.
- `StandingTaskRepository` is in `tasks/`: Wave 2 adds proposing and creating, for the chat.

**Tests to port:** `StandingTasksStoreTests`. iOS has none for taste or memory. The other suites of `StandingRequestTests` belong to the chat (Wave 2).

## Review focus for 1C.3b

1. Both switches flipped quickly, back and forth, or the page closed meanwhile: the server ends with what the page showed last.
2. A save that fails or gets no answer: the switches show what the server has.
3. A trait that vanishes, comes back or has no actions left: no crash, no row that cannot be removed.
4. A list that loaded once and fails the next time: it stays, and the page says so. One that never loaded is not shown as empty.
5. Something already gone on the server: it goes from the list, without an error.

## Tasks for 1C.3b

- [ ] **Data** (`:core:data`): `TasteRepository` and `MemoryRepository` in `learning/`, `StandingTaskRepository` in `tasks/`.
- [ ] **Shared piece:** `LociConfirmDialog`.
- [ ] **View models** (`:feature:settings`, `personal/`): `TasteViewModel`, `MemoryViewModel`, `StandingTasksViewModel`.
- [ ] **Screens and routes,** with screenshots.
- [ ] **End to end:** `maestro/personal.yaml`, before `security`. No provider key and no places there, so `maestro/seed.sql` puts in what the server would have learned.
- [ ] **Ledger.**
