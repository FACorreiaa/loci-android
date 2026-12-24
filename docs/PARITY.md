# Parity ledger

Every iOS capability and where it stands on Android. Baseline: `loci-ios` `8584b9a8` (v1.5, 2026-12-23).

**Launch gate:** every row is `done` or listed under Exceptions. Status is `todo`, `doing`, `done` or `exception`.

When a wave starts, its rows are split into one row per screen with both source files. When a wave ends, compare iOS with the baseline and add rows for what is new:

```sh
git -C ../loci-ios log --oneline 8584b9a8..origin/main -- loci/loci/Features
```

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
| Settings | Account profile; units and locale; security, MFA, devices; data export and delete; travel profiles; interests; tags; taste; memory; MCP keys; model key; Telegram; outbound servers; notification settings | `settings` | todo |
| Profile | You hub, plan chip, links to every section | `settings` | todo |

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

Analytics events not sent yet, because analytics is not built: `signup_completed`, `password_reset`, `email_change_confirmed`.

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
