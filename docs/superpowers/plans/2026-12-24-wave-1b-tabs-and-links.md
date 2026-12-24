# Wave 1B: five tabs and links

> **For agentic workers:** use superpowers:executing-plans to work through this task by task.

**Goal:** signed in, a person sees iOS's five tabs, and every Lugarly link opens the right tab and page. The two email links work signed out too.

**Architecture:** links are parsed by plain Kotlin in `:core:domain`. One `AppRouter` holds the selected tab and the link waiting to open; the tab that owns the link takes it. Each tab keeps its own back stack. Pages that belong to later waves show iOS's "Coming in the next update."

**Tech stack:** Navigation 3, Compose, Hilt, DataStore.

**Spec:** `docs/PLAN.md`, and iOS at `8584b9a8`: `Core/Routing/{AppRouter,PendingInvite}`, `Features/Main/UI/{MainTabView,AppLinkDestination}`, `Features/Auth/UI/ResetPasswordView`, `lociApp.swift`.

## Global constraints

- Tabs, in order: Discover, Calendar, Assistant, Saved, Profile. Discover opens first.
- A result link (`SessionLink`) is tried before an `AppLink`, and opens Assistant.
- Web hosts: `lociai.fyi`, `www.lociai.fyi`, `lugarly.com`, `www.lugarly.com`. The API hosts `api.lociai.fyi` and `api.lugarly.com` only for `/share/<code>`.
- `loci://oauth2redirect/…` belongs to sign-in (1F) and is never a page.
- An invite code is kept 30 days, at most 64 characters, sent with the next sign-up, and cleared after any sign-in.
- A link opened signed out waits for sign-in. A session that ends clears the router.
- iOS's words, in `strings.xml`.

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

### 1. Link rules (`:core:domain`, `link/`)

- [ ] Port every case of `AppLinkTests` and `SessionLinkTests` but the one named above, and add odd input: a bad percent escape, no host, a user name before the host.
- [ ] `SessionLink.parse(String)`, `SessionLink.fromData(Map)`, `AppLink.parse(String)`, `AppLink.tab`, `AppLink.isAuthEdge`.

### 2. Router and invite code

- [ ] `AppRouter`: `selectedTab`, `pendingSession`, `pendingLink`, `takeLink(tab)`; port `routesToTheOwningTab` and `openURLPrefersSessionLinks`; clears when a session ends.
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
- [ ] New libraries through a `deps/` branch. `docs/PARITY.md`, `README.md`.
