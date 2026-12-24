# Wave 1B: five tabs and links

> **For agentic workers:** use superpowers:executing-plans to work through this task by task.

**Goal:** signed in, a person sees iOS's five tabs, and every Lugarly link opens the right tab and page. The two email links work signed out too.

**Architecture:** links are parsed by plain Kotlin in `:core:domain`. `MainViewModel` holds the link waiting to open; `ShellState` holds the selected tab and each tab's own back stack, and puts the link's page on the stack of the tab that owns it. Pages that belong to later waves show iOS's "Coming in the next update."

**Tech stack:** Navigation 3, Compose, Hilt, DataStore.

**Spec:** `docs/PLAN.md`, and iOS at `8584b9a8`: `Core/Routing/{AppRouter,PendingInvite}`, `Features/Main/UI/{MainTabView,AppLinkDestination}`, `Features/Auth/UI/ResetPasswordView`, `lociApp.swift`.

## Global constraints

- Tabs, in order: Discover, Calendar, Assistant, Saved, Profile. Discover opens first.
- A result link (`SessionLink`) is tried before an `AppLink`, and opens Assistant.
- Web hosts: `lociai.fyi`, `www.lociai.fyi`, `lugarly.com`, `www.lugarly.com`. The API hosts `api.lociai.fyi` and `api.lugarly.com` only for `/share/<code>`.
- `loci://oauth2redirect/…` belongs to sign-in (1F) and is never a page.
- An invite code is kept 30 days, at most 64 characters, sent with the next sign-up, and cleared after any sign-in.
- A link opened signed out waits for sign-in. A session that ends drops the waiting link and every tab's pages.
- iOS's words, in `strings.xml`.

## Decisions

- The shell and its routes live in `:app`: per-tab stacks and view model stores come from Khepri's `NavigationState` and `TabHost`, without its installers. Features give composables with callbacks.
- Every page opened from a link has its own id, so the same link opened twice is two pages with separate state, as iOS does with `.id(link)`. Never key a page by `toString()`: the email links leave their token out of it.
- The email pages over sign-in have their own view model store. The one of the activity would hand the second link the first one's password and token.
- The token of an email link is not written into the saved back stack.
- An intent is read when there is no saved state, and in `onNewIntent`. The waiting link is in saved state, so it survives the process dying on the sign-in screen.
- The shell resets when a session ends, not when the app finds no session at launch: a link may already wait.
- Until Discover and Assistant are built, their placeholder takes `Plan` and result links, so none stays waiting.
- `PendingInvite` is not a `SessionEndCleaner`: opened as one account, it must survive signing out to sign up as another. It is cleared once any sign-in or sign-up succeeds, even when the sign-in after a sign-up fails.

## Not in this slice

- Web links open the app by themselves only after 1G (`assetlinks.json`). Until then `loci://` does, and tests send web links by hand.
- `FixPreselect` (iOS `aFixLinkMakesItsPreselect`): with trips, Wave 3.
- Push primer, trip setup, toasts, rate prompt, the assistant overlay and the check-in: with their own slices.

## Review focus

1. A link opened from cold, signed out: sign in, then the page opens, once.
2. Rotation or the system killing the app: the same link must not open a second time.
3. A reset link while signed in as someone else.
4. A link with odd characters, a missing id or a foreign host: nothing opens, nothing crashes.
5. Back from a linked page: the tab's own first page, then out of the app.

## Tasks

### 0. Libraries

- [ ] Navigation 3 and its view model store, at Khepri's versions, through a `deps/` branch.

### 1. Link rules (`:core:domain`, `link/`)

- [ ] Port every case of `AppLinkTests` and `SessionLinkTests` but the one named above, and add odd input: a bad percent escape, no host, a user name before the host.
- [ ] `SessionLink.parse(String)`, `SessionLink.fromData(Map)`, `AppLink.parse(String)`, `AppLink.tab`, `AppLink.isAuthEdge`.

### 2. Router and invite code

- [ ] `ShellState.open(link)` and `MainViewModel.open(text)`, in place of iOS's `AppRouter`; port `routesToTheOwningTab` and `openURLPrefersSessionLinks`; the waiting link goes when a session ends.
- [ ] `PendingInvite`, one DataStore, with the injected `Clock`; port its three tests. Sign-up sends it, any sign-in clears it.

### 3. Shell (`:app`)

- [ ] Navigation 3 with one back stack per tab, kept across tab changes, rotation and process death; bar on a phone, rail on a wide window.
- [ ] Profile holds Sign out until 1C.
- [ ] `loci://` intent filter. An intent is read once.

### 4. Reset password and confirm email (`:feature:auth`)

- [ ] `AuthRepository.resetPassword` and `confirmEmailChange` on the bare client.
- [ ] Both pages, signed in or out, with iOS's words and errors; view model tests and screenshots.

### 5. Prove it

- [ ] Maestro on Android 9 and 16: each tab, a `loci://` link signed out and then signed in, a web link sent by hand, Back.
- [ ] `docs/PARITY.md`, with a note that provider sign-in (1F) sends the invite code too, and `README.md`.
