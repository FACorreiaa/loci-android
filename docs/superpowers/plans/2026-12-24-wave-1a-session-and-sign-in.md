# Wave 1A: session and email sign-in

> **For agentic workers:** use superpowers:executing-plans to work through this task by task.

**Goal:** a person can create an account, sign in with email (second factor included), ask for a password reset, stay signed in across launches, and sign out.

**Architecture:** every API call goes through one `ProtocolClientInterface` wrapper that adds the token and, after `UNAUTHENTICATED`, refreshes once and repeats the call. Tokens live sealed in one DataStore. `SessionManager` owns the phase the app shows and runs every `SessionEndCleaner` when a session ends.

**Tech stack:** connect-kotlin 0.10.0, DataStore, kotlinx-serialization, Hilt, Compose.

**Spec:** `docs/PLAN.md`, and iOS at `8584b9a8`: `Core/Network/{AuthTokenProvider,AuthInterceptor,APIError,APIError+Connect,ConnectTransport}`, `Core/Security/*`, `Features/Auth/*`, `lociApp.swift`.

## Wave 1, in order

| Slice | What | Waits for |
|---|---|---|
| **1A** | This plan | nothing |
| 1B | Five-tab shell, `AppLink` and `SessionLink`, reset-password and confirm-email pages, invite code kept for sign-up | nothing |
| 1C | Settings and the You hub | 1B |
| 1D | First-run setup | 1B |
| 1E | Push | Firebase project |
| 1G | `assetlinks.json` (B3), so web links open the app | Play signing fingerprint |
| 1F | Google and Apple sign-in | S4: Android OAuth clients |

## Global constraints

- Unary calls time out after 30 s, streams after 10 minutes, with no read timeout and an HTTP/2 ping every 20 s.
- A token counts as expired 30 s before its `exp`.
- A refresh is rejected on `UNAUTHENTICATED`, `INVALID_ARGUMENT`, `PERMISSION_DENIED`, `NOT_FOUND`; anything else keeps the session.
- One refresh at a time. It runs in the application scope: a screen that closes must not cancel a refresh that has already rotated the token.
- Explicit sign-out, as iOS: cleaners' `beforeLogout` (push), cleaners' `clean`, `Logout`; the two server steps have 3 s each. Then clear the tokens, show sign-in, and `clean` again, for what a screen wrote meanwhile. Any other end skips `beforeLogout` and `Logout`.
- iOS's words, in `strings.xml`. The server's own message is shown when it sends one.

## Where Android differs from iOS

- A stored session opens the app at once. iOS waits for the refresh first, so it stalls on a bad network. A rejected refresh still signs out.
- A refresh that finishes after sign-out, or after another account signed in, is dropped. iOS would write the old tokens back.
- Repeating a call after `UNAUTHENTICATED` uses a token another call has just refreshed, instead of refreshing again.
- No Google and Apple buttons, and no "or" line, until 1F.

## Review focus

1. Sign-out while a refresh is running: stays signed out.
2. A wrong password (`UNAUTHENTICATED` from `Login`): shows the message, never starts a refresh or ends a session.
3. The Keystore key is gone (restored phone, cleared lock screen): signed out cleanly, no crash loop.
4. No network at sign-in: a sentence a person understands, not an exception's text.
5. A double tap on Sign in: one request.

## Tasks

### Task 0: modules and dependencies

A new dependency means running `tools/update-dependencies.sh` from an empty cache, so they all come first: DataStore, kotlinx-serialization, coroutines and coroutines-test, OkHttp, lifecycle-viewmodel-compose, hilt-lifecycle-viewmodel-compose.

- [ ] Create `:core:domain`, `:core:storage`, `:core:network`, `:core:session`, `:core:data`, `:feature:auth` with their build files, run the script once, commit.

### Task 1: rules (`:core:domain`, `loci.core.jvm`)

**Files:** `ApiResult.kt`, `ApiError.kt`, `JwtInspector.kt`, `ApplicationScope.kt`, `SessionEndCleaner.kt`; tests `JwtInspectorTest`.

**Produces:**
- `sealed interface ApiResult<out T> { data class Ok<T>(val value: T); data class Err(val error: ApiError) }`
- `data class ApiError(val kind: Kind, val serverMessage: String? = null, val quotaReason: String? = null)`; `Kind { Unauthorized, Forbidden, NotFound, Conflict, Offline, Unimplemented, Quota, Cancelled, Other }`
- `JwtInspector.expiresAt(token): Instant?`, `userId(token): String?` (`userId`, then `sub`)
- `interface SessionEndCleaner { suspend fun beforeLogout() {}; suspend fun clean() }`; `clean` runs twice on an explicit sign-out, so it must be safe to repeat
- `@ApplicationScope` qualifier

- [ ] Tests: expiry and user id from an unsigned token; `sub` when `userId` is missing; garbage, one segment and no `exp` give null.

### Task 2: sealed storage (`:core:storage`)

**Files:** `SessionStore.kt`, `TokenCipher.kt`, `KeystoreTokenCipher.kt` (from Khepri), `di/StorageModule.kt`; tests `SessionStoreTest` with a fake cipher.

**Produces:**
- `data class StoredSession(accessToken, refreshToken, userId, username)`
- `interface SessionStore { suspend fun read(): StoredSession?; suspend fun replace(session: StoredSession?); suspend fun update(change: (StoredSession?) -> StoredSession?): StoredSession? }`. `update` throws `IOException` and changes nothing when the old session can't be read right now; `replace` does not need it

- [ ] Tests: round trip and nothing readable in the file; `update` to null clears; `SealedDataLostException` clears and reads null; any other cipher failure throws `IOException` and keeps the data; a corrupt file reads null.

### Task 3: API client (`:core:network`)

**Files:** `ApiClient.kt`, `AuthorizedClient.kt`, `TokenSource.kt`, `ApiCall.kt`, `di/NetworkModule.kt`; tests `AuthorizedClientTest`, `ApiCallTest`.

**Produces:**
- `interface TokenSource { suspend fun accessToken(): String?; suspend fun replacementFor(rejected: String): String? }`
- `class AuthorizedClient(delegate: ProtocolClientInterface, tokens: TokenSource) : ProtocolClientInterface`
- `@Bare ProtocolClientInterface` for calls made without a session; the unqualified one is authorized
- `fun <T> ResponseMessage<T>.toResult(): ApiResult<T>`
- `data class ApiConfig(val baseUrl: String, val userAgent: String)`, provided by `:app`

`AuthorizedClient`'s callback and blocking calls throw `UnsupportedOperationException`: they would leave without a token, and nothing uses them.

- [ ] Tests: the token is attached; a caller's own `Authorization` is kept and never retried; signed out sends none; one retry after `UNAUTHENTICATED`; no retry when the refresh gives nothing, or for other codes; a stream gets the header. Every code maps to its kind; the quota reason comes from `x-loci-quota-reason`, any case.

### Task 4: session (`:core:session`)

**Files:** `TokenKeeper.kt`, `SessionServer.kt`, `SessionManager.kt`, `Sessions.kt`, `di/SessionModule.kt`; tests `TokenKeeperTest` (ports `AuthTokenProviderTests`), `SessionManagerTest`.

**Produces:**
- `sealed interface TokenRefreshResult { Refreshed(accessToken, refreshToken); Rejected; Unavailable }`, `interface SessionServer { refresh(refreshToken); logout(accessToken, refreshToken) }`
- `class TokenKeeper : TokenSource { val rejected: Flow<StoredSession> }`. `SessionManager` collects `rejected`; the keeper never calls the manager, and the manager gets its cleaners from a `Provider`. That is what breaks the circle manager → authorized client → keeper → manager.
- `sealed interface SessionPhase { Launching; SignedOut; data class SignedIn(userId, username, isNewUser) }`
- `interface Sessions { val phase: StateFlow<SessionPhase>; suspend fun start(); suspend fun signedIn(session: StoredSession, isNewUser: Boolean): Boolean; suspend fun signOut() }`

- [ ] Tests: iOS's four; a caller that gives up does not cancel the refresh; a refresh that ends after sign-out writes nothing; a refresh for account A never touches account B; a stale token another call has replaced needs no refresh; an empty refresh token in the reply keeps the old one.
- [ ] Tests: start with and without a session; an unreadable store opens signed out and keeps the data; sign-out order `beforeLogout`, `clean`, `Logout`, tokens cleared, `clean`; `Logout` sends the refresh token as it is after the access token was refreshed, not one read before; a dead network signs out within 6 s; a failing cleaner does not stop the next; a rejected refresh ends the session once, without `Logout`.

### Task 5: sign-in calls (`:core:data`)

**Files:** `auth/AuthRepository.kt`; tests `AuthRepositoryTest` against a fake `ProtocolClientInterface`.

**Produces:** `AuthRepository { signIn(email, password): ApiResult<SignInStep>; signUp(email, username, password): ApiResult<SignUpResult>; verifyMfa(token, MfaAnswer): ApiResult<Unit>; forgotPassword(email): ApiResult<Unit> }`; `SignInStep { Done; NeedsCode(token) }`; `SignUpResult { SignedIn; AccountCreated }`; `MfaAnswer { Code; Recovery }`

- [ ] Tests: email and username are trimmed, the password is not; a second factor stores nothing; sign-up signs in and marks the user as new; a failed automatic sign-in gives `AccountCreated`; a recovery code leaves `code` out; these calls use the bare client.

### Task 6: shared controls (`:core:designsystem`)

**Files:** `component/{LociButton,LociTextField,MessageBanner,SegmentedTabs}.kt`, Material Symbols drawables; screenshots in `ComponentScreenshotTest`.

- [ ] Button: `PrimaryFill` with a white label, and a secondary style, spinner while loading, 48 dp at least. Field: label above, icon, show and hide for a password, autofill type. Banner: error or success, announced politely by TalkBack. Light, dark, font scale 2.

### Task 7: sign-in screens (`:feature:auth`)

**Files:** `SignInViewModel.kt`, `SignInScreen.kt`, `MfaSheet.kt`, `ForgotPasswordSheet.kt`, `ForgotPasswordViewModel.kt`, `FormSheet.kt`, `UiText.kt`; tests for both view models, screenshots.

- [ ] Tests: iOS's messages for empty fields and passwords that differ; one request for two taps; a wrong password shows the server's text; offline shows ours; the code step opens, fails inside the sheet, and can be cancelled; `AccountCreated` returns to sign-in with the email kept and both passwords cleared; switching mode clears messages.
- [ ] Screenshots: sign in, create account, an error, the code sheet, the reset sheet; light, dark, font scale 2, tablet.

### Task 8: wire the app

**Files:** `app/…/{MainActivity,LociApplication,RootScreen,SignedInScreen}.kt`, `di/AppModule.kt`, a network config that allows `10.0.2.2` in the `debug` and `minified` build types only; delete `StartScreen`.

- [ ] `Launching` shows the plain background, `SignedOut` the sign-in screen, `SignedIn` a stand-in with Sign out until 1B.
- [ ] `./gradlew … -Ploci.api=http://10.0.2.2:8000` points a build at a local server. The default is production, and a release build refuses anything else.
- [ ] On emulators, minified, against our own API with an empty database and no provider keys (`maestro/sign-in.yaml`, run by `.github/workflows/e2e.yml`; no test account on production): sign up, close and reopen, sign out, wrong password, sign in, expired token.
- [ ] Record in `docs/PARITY.md` the differences above and the analytics events not sent yet (`signup_completed`, `password_reset`).
- [ ] Update `docs/PARITY.md`, `README.md`, `CLAUDE.md`.
