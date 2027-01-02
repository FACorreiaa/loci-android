# Lugarly for Android: backlog

UI/UX work that is not done. The port itself is in `docs/PLAN.md` and `docs/PARITY.md`. IDs are stable: never renumber. Move a finished item to a **Done** section at the end, with its pull request.

## UI/UX audit (2027-01-02)

Measured against the UI rules in this repo's agent files (`23008e5` on `main`). Code was read and public pages and stored screenshots were looked at; nothing was run on a phone. Order: what blocks use or access first, then what people see, then tokens. Where a rule and `DESIGN.md` disagreed, the rule won and `DESIGN.md` was changed, so until an item here is done the code is behind the document.

| Rule | Android |
| --- | --- |
| Tokens only | pass |
| No starter-kit look | pass |
| Stop boxing everything | pass |
| Cut badge and icon noise | pass |
| Typography discipline | partly |
| Tight, specific copy | partly |
| No gratuitous gamification | pass |
| Contrast | pass |
| Native navigation | pass |
| Platform fidelity | pass |
| Safe areas and gestures | pass |
| Ergonomics and targets | partly |
| Font scale | partly |
| True dark mode | pass |
| Offline states | partly |
| Single framework era | pass |

**Not verified visually:**

- Only 6 of the 144 goldens were opened (hub dark x2, hub light, tabs profile dark x2, sign-in dark x2, tabs small landscape, plus file names of the rest)
- Keyboard overlap, predictive back and system bar insets: not drawn in goldens, no emulator run
- TalkBack reading order and labels
- Tablet goldens were not opened

### UIX-301 · Add an offline indicator and cached content, not only a retry message · L

A failed load shows a clear sentence ("Lugarly can't be reached. Check your connection and try again.") and a Try again button, which is good, but there is no offline indicator and nothing cached stays on screen. The plan lists the offline cache under Wave 3. Rule: Offline states. Severity: visible.

**Evidence:** `core/designsystem/src/main/res/values/strings.xml:13`, `feature/settings/src/main/kotlin/com/fernandocorreia/loci/feature/settings/PageStates.kt:33`, `docs/PLAN.md:116`. See also PLAN.md Wave 3 (offline cache).

**Done when:** With the network off, a screen that was loaded before still shows its content with an offline marker, and a first load shows the retry state.

### UIX-302 · Decide whether Save moves out of the top app bar corner · OPEN, owner

Edit screens (account profile, region, travel profile) put their only primary action, Save, as a text button in the top-right of the app bar, which the rule calls an unreachable corner. Targets themselves meet 48 dp. Rule: Ergonomics and targets. Severity: visible.

**Evidence:** `feature/settings/src/main/kotlin/com/fernandocorreia/loci/feature/settings/PageStates.kt:46`, `feature/settings/src/main/kotlin/com/fernandocorreia/loci/feature/settings/AccountProfileScreen.kt:67`, `feature/settings/src/main/kotlin/com/fernandocorreia/loci/feature/settings/planning/TravelProfileScreen.kt:96`. 3 matches: `git grep -nP 'actions = \{ SaveAction\(' -- feature`.

**Done when:** The owner has recorded a verdict; if the rule stands, these screens carry a bottom-anchored `LociButton` that stays above the keyboard, and the count command returns 0.

### UIX-303 · Write the four title-case strings in sentence case · S

Four labels are in title case while the rest of the app uses sentence case. Rule: Typography discipline. Severity: visible.

**Evidence:** `feature/auth/src/main/res/values/strings.xml:40`, `feature/auth/src/main/res/values/strings.xml:42`, `feature/auth/src/main/res/values/strings.xml:34`, `app/src/main/res/values/strings.xml:13`.

**Done when:** The strings read "Reset password", "Send reset link", "Recovery code" and "City pack", and the auth screenshot goldens are re-recorded.

### UIX-304 · Name the action on "Confirm" and unchain the `·` summaries · S

The two-factor button says only "Confirm", and the travel profile summary and the rank line join facts with `·` (the profile hub shows two such lines one above the other in the hub goldens). Rule: Tight, specific copy. Severity: visible.

**Evidence:** `feature/settings/src/main/res/values/strings.xml:144`, `feature/settings/src/main/res/values/strings.xml:194`, `feature/settings/src/main/res/values/strings.xml:10`.

**Done when:** The button names what it confirms (for example "Turn on two-factor"), and no string resource joins three or more values with `·`.

### UIX-305 · Set the taste score in the interface font · S

The taste trait score uses the Space Mono coordinate style; it is a plain number for the user, not a code or coordinate. Rule: Typography discipline. Severity: tokens and consistency.

**Evidence:** `feature/settings/src/main/kotlin/com/fernandocorreia/loci/feature/settings/personal/TasteScreen.kt:107`.

**Done when:** `textStyles.coordinate` is used only for codes and secrets (TwoFactorGroup) and, later, coordinates and stop numbers.

### UIX-306 · Render growing lists on settings pages lazily · M

`LociPage` is a scrolling Column, and pages with lists the user can keep adding to (memory traits, interests and tags) render every row with `forEach` inside it. Rule: Font scale. Severity: tokens and consistency.

**Evidence:** `core/designsystem/src/main/kotlin/com/fernandocorreia/loci/core/designsystem/component/LociPage.kt:81`, `feature/settings/src/main/kotlin/com/fernandocorreia/loci/feature/settings/personal/MemoryScreen.kt:84`, `feature/settings/src/main/kotlin/com/fernandocorreia/loci/feature/settings/planning/LabelsScreen.kt:107`.

**Done when:** Pages whose row count depends on user data use `LazyColumn` (as RegionScreen already does), or the list is capped with a documented limit.

### UIX-307 · Make CI enforce the UI rules · M

Goldens already cover light, dark, font scale 2 and a tablet. No test catches small targets, low contrast or missing labels yet. Rule: self-check. Severity: tokens and consistency.

**Done when:** Compose tests run the Accessibility Test Framework checks on every main screen in CI (target size, contrast, labels). Each exception names the element and the reason.

