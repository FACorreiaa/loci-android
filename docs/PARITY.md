# Parity ledger

Every iOS capability and where it stands on Android. Baseline: `loci-ios` `8584b9a8` (v1.5, 2026-12-23).

**Launch gate:** every row is `done` or listed under Exceptions. Status is `todo`, `doing`, `done` or `exception`.

When a wave starts, its rows are split into one row per screen with both source files. When a wave ends, compare iOS with the baseline and add rows for what is new:

```sh
git -C ../loci-ios log --oneline 8584b9a8..origin/main -- loci/loci/Features
```

## Paused on 2026-12-30

Work stopped here on purpose, after 1C.3b (pull request #7). 15 of 61 rows are done: the way in, the Profile hub and most of Settings. Start again in this order:

1. **Finish checking 1C.3b.** CI passed. The end-to-end run was stopped halfway: on Android 16 the switches and forgetting worked against the real server code, and "Reset taste profile" and stopping a standing task never ran. Push to a branch `e2e/personal` to run all of `maestro/personal.yaml` on Android 9 and 16.
2. **Review 1C.3b with fresh eyes.** The review was stopped before it reported. Its questions are under "Review focus for 1C.3b" in `docs/superpowers/plans/2026-12-25-wave-1c-settings.md`.
3. **Build 1C.4:** assistant and agents, the account's notification switches, private account, news strip.
4. Then first run (1D), push (1E), Google and Apple sign-in (1F), links that open the app by themselves (1G), and Wave 2.

## Wave 1: Way in

| iOS folder | Capabilities | Android module | Status |
|---|---|---|---|
| Auth: `LoginScreen`, `SignInView`, `SignUpView`, `MFACodeSheet` | Email sign-in and sign-up; MFA code; session kept and ended | `auth`, `core:session` | done |
| Auth: `ForgotPasswordSheet` | Ask for a reset link | `auth` | done |
| Auth: `ResetPasswordView` | The pages those links open; the invite code kept for sign-up | `auth` | done |
| Auth: Google and Apple | Both buttons and the "or" line; send the invite code with a first sign-in, as sign-up does | `auth` | todo (1F) |
| Onboarding | First-run setup, offered once to new accounts | `auth` | todo |
| Main: `MainTabView`, `AppLinkDestination` | Five tabs: Discover, Calendar, Assistant, Saved, Profile; every link opens its tab. Pages of later waves say "Coming in the next update." | `app` | done |
| Main: toasts | Undo and points toasts; rate prompt | `app` | todo |
| Profile: `ProfileView`, `YouSection` | You hub: rank and streak, plan, a row for every section, Settings, about, GeoNames credit, sign out | `settings` | done |
| Profile: invite sheet | Invite friends, with a QR code | `settings` | done |
| Settings: `SettingsView` | The list of settings pages. Those not built say "Coming in the next update." | `settings` | done |
| Settings: `AccountProfileView` | Name, contact, home, about you | `settings` | done |
| Settings: `LocaleSettingsView` | Time zone, units, currency | `settings` | done |
| Settings: `SecuritySettingsView`, `ChangeEmailView` | Password, email, two-factor codes, devices | `settings` | done |
| Settings: `AccountDataView` | Export; delete the account | `settings` | done |
| Settings: `TravelProfilesView`, `TravelProfileEditor`, `AccessibilityNeedsSection` | Travel profiles, with six parts and access needs behind consent | `settings`, `core:domain` | done |
| Settings: `TagsSettingsView` | Interests; tags | `settings` | done |
| Settings: `PersonalizationSettingsView`, `MemoryView`, `StandingTasksView` | Taste and privacy; what Lugarly remembers; standing tasks | `settings` | done |
| Settings: `ConnectionsView` | Assistant keys; model key; Telegram; outbound servers | `settings` | todo (1C.4) |
| Settings: `ServerNotificationSettingsSection`, `NewsTickerToggle` | The account's switches; private account; news strip | `settings` | todo (1C.4) |
| Settings: `TripCalendarFeedSection`, with `CalendarConnectionsView` | Google and Calendly; the trips feed | `settings` | todo (Wave 3) |
| Settings: `VisitLoggingToggle`, `ReviewPromptToggle`, `NotificationSettingsView` | Log visits; Rate Lugarly; is push on | `settings` | todo (Wave 4, Play listing, 1E) |

Where sign-in differs from iOS on purpose:

- A stored session opens the app at once. iOS waits for a token refresh first, so it stalls on a bad network. A refused refresh still signs out.
- A token refresh that ends after sign-out, or after another account signed in, is dropped. iOS writes the old tokens back.
- The empty password field shows no dots: they look like a password already typed.
- With no network the message is a sentence of ours, not the system's.

Where the tabs differ from iOS on purpose:

- Back goes to the tab's first page, then to Discover, then leaves the app. That is Android's habit; iOS has no Back button.
- On a wide window the tabs stand at the side.
- Tab names do not grow with the system's text size: five of them only just fit across a phone, and larger ones are cut.
- Tabs and pages come back after the system closed the app. Only the page of an email link does not, because the link holds a secret.
- A link that waits for a sign-in also survives that.

Where the hub and Settings differ from iOS on purpose:

- A changed username shows at once. iOS shows the old one until the next sign-in.
- The plan and the rank show once they are known. iOS shows "Free · 0/5 lists" first.
- Saving does not load the page again. iOS does, and shows an error over a save that worked when that second call fails.
- Saving sends what the person sees: a field that was emptied goes back to what is stored, because the server cannot clear it.
- A phone number may be typed with spaces, dots, dashes and brackets. A wrong number or username is explained before it is sent.
- A currency or time zone set elsewhere that the lists do not have still shows, and saving something else keeps it.

Where Security, Your data and the invite sheet differ from iOS on purpose:

- A new password signs every device out, this one too. The page says so first, as on the web, and the sign-in page says why it is there. iOS signs the person out later, without a word.
- Two-factor can be turned off with a recovery code, as on the web. iOS takes only the app's code.
- A wrong code or password is sent once. iOS refreshes and sends it again, which counts twice towards the lockout.
- The setup key has a copy button, like the recovery codes, and the clipboard is told that both are secret.
- The recovery codes go away with "I've saved them". On iOS they stay until the page closes.
- A device shows as "Chrome on macOS", as on the web. iOS shows the raw user agent.
- With no device marked as this one, none can be signed out: it might be this one.
- The export goes where the person says. Nothing is kept on the phone besides that file.

Where travel profiles, interests and tags differ from iOS on purpose:

- The default profile cannot be switched off, only replaced: without one every search fails. iOS lets it happen.
- A stored profile becomes the default with a call of its own. iOS sends it with the save, which the server refuses as a name already taken.
- Only what a profile can link is offered: the person's own tags, and interests that are on. iOS offers everything, and the server refuses the whole save. It does not say which interests are the person's own, so those can still be picked; the refusal is explained.
- The profile form is a page with tabs that scroll, not a sheet with six segments.
- A profile, tag or interest is on, off, made default or deleted from its row, not by swiping.
- A built-in tag has only its switch. A built-in interest says it is built in when the server ignores a change.
- The form of a tag that exists does not ask for a description, because the server ignores it.
- Errors are sentences of ours. These services answer with the database's own words, and iOS shows them.
- A name that is already in the list is not sent.

Where taste, memory and standing tasks differ from iOS on purpose:

- Switches are saved one after the other, and also when the page closes. On iOS two quick flips travel together, and the older one can land last.
- After a failed save the switches show what the server has, which may be the new choice when only the answer was lost.
- A trait says whether it is something liked or avoided. iOS shows a number, and on the memory page nothing.
- With personalisation off, the memory page also says that nothing kept is used, as on the web.
- Forgetting a whole trait asks first, as on the web, because the actions behind it go too.
- An action says what was done and when, not only the place.
- A trait shows five actions and a line for the rest.
- "Forget" and "Stop" are buttons on the row, not swipes.
- A list that could not load says so. iOS shows "No standing tasks".
- The next run is a date and a time. iOS says "in 14 hours", which gets old while the page is open.
- Nothing is pulled down to refresh: these pages load each time they open.

The second suite of `AccessibilityProfileTests`, access in search results, comes with Wave 2.

Analytics events not sent yet, because analytics is not built: `signup_completed`, `password_reset`, `email_change_requested`, `email_change_confirmed`, `discord_link_clicked`.

## Wave 2: Ask and find

| iOS folder | Capabilities | Android module | Status |
|---|---|---|---|
| Search | Composer; dictation; streaming results; multi-city; stop builder; map; place sheet; Eat nearby; Trip Kit; PDF | `search` | todo |
| Chat | Assistant tab; sessions; proactive messages; standing tasks | `search` | todo |
| AskLoci | Voice and text overlay from any screen; spoken replies; confirm and dismiss cards | `search` | todo |
| Discover | Place hero; forecast; highlights; local foods; here brief; GoScore; in-season strip; trending; today's trip | `discover` | todo |
| Gastronomy | City dishes and filters | `discover` | todo |
| Compare | Weekend city compare; save as trip | `discover` | todo |
| Recents | Feed; cities; day buckets | `search` | todo |
| Saved | Places, itineraries, lists; an older save opens as a trip | `search` | todo |
| Lists | Create, edit, delete; add to list; item edits; import from a pasted link | `search` | todo |
| Share | Opens a shared link | `search` | todo |

## Wave 3: Plan

| iOS folder | Capabilities | Android module | Status |
|---|---|---|---|
| Trips | List; Overview editor; undo and history; checklists; comments; members; proposals; AI edits; Fix my day; progress; export; add to trip; offline copy; tick outbox | `trip` | todo |
| Stays | Hotel comparison report; set the stay | `trip` | todo |
| Flights | Airport field; partner search links, no prices | `trip` | todo |
| Calendar | Month grid; trip dates; device calendar; Google and Calendly | `trip` | todo |
| Packs | Browse, detail, claim; no purchase | `packs` | todo |

## Wave 4: On the ground

| iOS folder | Capabilities | Android module | Status |
|---|---|---|---|
| LiveDay | Trip day map and sheet: tick, skip, reorder, travel modes, start point, lock, best order, food and sights, hold to add | `trip` | todo |
| Walk | Stop-by-stop walk; Done? prompt; leftovers walk; walk notification | `trip` | todo |
| Nearby | Map and sheet search; walk; route; follow camera | `nearby` | todo |
| Taste | Match chip; saved places nearby alerts | `nearby` | todo |
| Journal | Day notes; photos; opt-in visit logging | `trip` | todo |
| Intents | Shortcuts: Plan a day, Near me | `app` | todo |

## Wave 5: Together and after

| iOS folder | Capabilities | Android module | Status |
|---|---|---|---|
| Reviews | Place reviews; write; like; report; my reviews | `places` | todo |
| Contribute | Scout standing; claims; hours editor; add or confirm a place; my reports | `places` | todo |
| Progress | Field rank; streak; leaderboard; points toasts | `progress` | todo |
| Achievements | Medallions; showcase; one-time reveal | `progress` | todo |
| Ranking | How was it?; pairwise compare; top 10 | `progress` | todo |
| Social | Follows; feed; cheers; invites with QR; contacts; privacy; blocks; shared trips | `social` | todo |
| Boards | Feed; boards; threads; votes; compose; daily post; admin sanctions | `boards` | todo |
| Recap | Trip and year story; image; share | `recap` | todo |
| Globe | Globe with arcs; stats; legs; visited places | `globe` | todo |

## Across the app

| Capability | Wave | Status |
|---|---|---|
| Links: `loci://` | 1 | done |
| Links: lociai.fyi and lugarly.com open the app by themselves (1G). The app already reads them | 1 | todo |
| Push, with categories and actions | 1 | todo |
| Background refresh: finish a search, fetch the next trip day | 3 | todo |
| Trip-day notification | 4 | todo |
| Spoken replies and dictation | 2 | todo |
| Analytics with the iOS event names; crash reports (Android only) | 1 | todo |
| In-app review prompt | 3 | todo |
| Reduced motion, large text, screen reader | 1 | todo |
| Tablet and foldable layouts | 1 | todo |

## Exceptions

| iOS | Why not |
|---|---|
| Look Around | Apple only |
| Transit time estimate | Mapbox has no transit. The row opens Google Maps |
| Facebook friends row, plan gating, 3D mascot, unused code | Off or dead on iOS |
| Purchases | iOS sells nothing in the app |
