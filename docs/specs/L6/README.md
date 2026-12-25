# Lot L6 - Settings and Preferences
Purpose: let the user choose the theme, the titles, the spoilers, the images and the reset of the filters, keep these choices, and apply the theme from the first frame, so that the later lots only read them.
Status: draft, last reviewed 2026-12-25

## Identification
- Needs: L1 and LE, merged. It also builds on L4 (the Settings hub) and L5 (the reaction of `AppViewModel`), both merged. Base: `v5`.
- Consumes: the reaction host of LA, the design system of L1, the hub and the DataStore pattern of L4, the shared test code of L5. The table is in [contracts](contracts.md#consumes).
- Exposes: `PreferencesRepository`, `UserPreferences` and its five enums, `blursImage`, `spoilerLevelFor`, `areDynamicColorsAvailable`, `preferencesEntries`, `PreferencesTestRule`, `enterText`, `LaunchEffectsRule`. The signatures are in [contracts](contracts.md#exposes).
- Risk: low. The start of the app reads one more file, and M1 measures it.

## Scope
In, in order:
1. ADR 0031 and the amended documents (step 1).
2. The module `:data:preferences`: the eight preferences, their storage, the rules of the images and of the spoilers; the architecture test of `ARCH-STATE-8` (step 2).
3. The Preferences screen and its row in Settings (step 3).
4. The theme and the dynamic colours of the app, the system bars, the splash from API 31 (step 4).
5. Three instrumented tests, one journey, the closing (steps 5 and 6).
6. The stability of the instrumented tests that start the app, and the gap between the Login form and the keyboard (step 7).

Out:
- The effect of the titles language, of the spoiler level, of the two image levels and of the reset of the filters: lots L7, L8 and L9, on the screens that show them.
- The row "Send crash reports" and the privacy link: telemetry lot T2.
- The remote configuration and `:data:config`: telemetry lot T5. This lot has no remote key.
- A preference on the server, a backup or an export of the preferences: not planned in any lot.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:data:preferences` (new, pure JVM) | everything | `:core:common`, `:core:info`, `:core:logging` |
| `:feature:preferences` (new, Android) | everything | `:domain:designsystem`, `:data:preferences`, `:core:common`, `:core:logging` |
| `:feature:settings` | the row "Preferences" and its callback | none |
| `:domain:designsystem` | `areDynamicColorsAvailable` | none |
| `:core:uitesting` | `enterText` and `LaunchEffectsRule`, generic (`ARCH-DEP-3`) | none |
| `:app` | the theme, the reaction, the splash, the entries, the instrumented tests, the insets of the shell, `windowSoftInputMode` | adds `:feature:preferences`, `:data:preferences` |

The tests of the two new modules use `:core:testing`. No library is added. Any other module or library: stop.

## Rules applied
- Preferences and product: `PREF-1`, `PREF-2`, `PREF-3`, `PROD-3`, `PROD-5`, `PROD-7`, `API-FLD-6`. Step 1 amends `PREF-2`, `API-FLD-6`, `ARCH-STATE-8` and `UI-1`, and adds PREF-4, PREF-5 and PREF-6. Step 7 adds UI-11. Owners: [preferences](../../product/preferences.md), [overview](../../product/overview.md), [field sets](../../api/field-sets.md).
- Modules: `ARCH-DEP-1`, `ARCH-MOD-4`, `ARCH-MOD-8`, `ARCH-MOD-9`, `ARCH-MOD-12`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md).
- State: `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-8`, `ARCH-STATE-9`, `ARCH-STATE-10`, `ARCH-STATE-12`, `ARCH-STATE-17`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-21`, `ARCH-STATE-22`. Owner: [state and ViewModels](../../architecture/state-and-viewmodels.md).
- UI, navigation and security: `ARCH-NAV-10`, `UI-1`, `SEC-6`. Owners: [navigation and adaptive](../../architecture/navigation-and-adaptive.md), [UI principles](../../product/ui-principles.md), [security and privacy](../../architecture/security-and-privacy.md).
- Tests and quality: `TEST-3`, `TEST-8`, `TEST-10`, `TEST-11`, `TEST-12`, `TEST-13`, `QUAL-2`, `QUAL-6`, `QUAL-7`, `QUAL-10`, `SPEC-14`. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md), [writing specs](../../process/writing-specs.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | What replaces "Always show NSFW content", and with which bounds? | Two preferences. Sexual content: Safe, Suggestive (above 0.4), Explicit (above 1.3). Violent content: Safe, Violent (above 0.4), Brutal (above 1.3). Default: Safe for both. Each is a discrete slider that shows the labels and not the values. An image is blurred when either score is above the choice | owner, 2026-12-24 |
| Q2 | What does "Spoil me if finished" do, and what is its default? | A visual novel with the label Finished is shown with the level "Spoil me!", whatever the default level. Off by default, to avoid spoilers | owner, 2026-12-24 |
| Q3 | What is the default of "Reset filters at startup"? | Off. This lot stores it, lot L7 applies it | owner, 2026-12-24 |
| Q4 | What is the default of the titles language? | Romanized | owner, 2026-12-24 |
| Q5 | Which choices for the theme, and does the splash follow them? | System (default), Light, Dark, and a switch "Dynamic colours", on by default and shown from API 31. The splash follows the choice from API 31 if this is not complex. The prototype shows one call to the system ([P4](references.md#p4-the-splash-h10-h11)), so it is kept. Android 8 to 11 keep a splash in the theme of the system | owner, 2026-12-24 |
| Q6 | How is the screen organised? | Everything visible on one screen, opened from a new row "Preferences" in Settings, each change saved at once, without a Save button. Sections: Appearance, Titles, Spoilers, Images, My VN list | owner, 2026-12-24 |
| Q7 | Which tests go beyond the JVM? | Three instrumented Compose tests and one journey. No Robolectric | owner, 2026-12-24 |
| Q8 | Are `Channel`, `LiveData` and `SharedFlow` allowed outside one-shot messages? | `Channel` and `LiveData`: never. `SharedFlow`: only where `StateFlow` cannot work, and only once the owner has validated it. The order of the writes is protected by a lock. An architecture test enforces the rule on the production code | owner, 2026-12-25, review of the pull request 198 |
| Q9 | Does the navigation bar keep the translucent background of the library? | No. Both system bars are fully transparent, so the UI uses the whole screen | owner, 2026-12-25, review of the pull request 198 |
| Q10 | What is the source of truth of the defaults? | `UserPreferences.Default`, and nothing else. The mapping of the file, the first state of the app and the tests read it. The permanent documents say so (PREF-6 and `AGENTS.md`), so that nobody needs this specification to find it | owner, 2026-12-25, review of the pull request 198 |
| Q11 | On which Android versions does the CI run the instrumented tests? | On the latest stable version, API 37.2, for all of them, and on the lowest supported one, API 26, in a second job, for the tests of what can break there. Lot LE made the change, and ADR 0013 records it | owner, 2026-12-25, review of the pull request 198 |
| Q12 | Where are the unstable tests that log in repaired? | In a last step of this lot, step 7, with its own pull request. They are tests of the lots L4 and L5 | owner, 2026-12-25 |
| Q13 | Where is the empty gap between the Login form and the open keyboard repaired? | In step 7 too. The screen is of the lot L4 | owner, 2026-12-25 |
| Q14 | Is `windowSoftInputMode="adjustResize"` added to `MainActivity`? | Yes | owner, 2026-12-25 |
| Q15 | How do the later screens with a text field avoid the same gap? | The shell gives every screen the right insets, if the prototype works. If not, a rule asks each screen for `recalculateWindowInsets()`. The prototype works ([P8](references.md#p8-the-repair-in-the-shell-h19-and-h20)), so the shell does it, and the rule UI-11 says what a screen writes | owner, 2026-12-25 |
| Q16 | Who updates the skills for UI-11? | Step 7 edits them, with the three lines of the [block 12](contracts.md#12-the-skills-that-name-the-rules-of-the-screens). It was an exception for this step, until Q18 | owner, 2026-12-25 |
| Q17 | Is the Compose rule of the instrumented tests, which measures the layout on two threads, repaired in this step? | Yes, in the pull request 5, with the [block 13](contracts.md#13-the-effects-of-compose-during-the-launch-coreuitesting) | owner, 2026-12-25 |
| Q18 | Who edits the skills under `.claude/skills`? | The agents, always. The rule that reserved them to the owner is replaced in the documents and in the skills | owner, 2026-12-25 |
| Q19 | What does an agent do when Windows PowerShell refuses a script? | It runs `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` in its own session, always | owner, 2026-12-25 |

### Architect decisions
The owner validates these by merging the pull request that holds this specification. Each is written as final in the other files.
| Decision | Value | Where |
|---|---|---|
| Form of the defaults | `UserPreferences.Default`; the constructor has no default value | [contracts](contracts.md#1-the-model-of-datapreferences-new-module) |
| Stored form | one key per preference, with an explicit text for each value | [contracts](contracts.md#3-the-storage-of-datapreferences) |
| Encryption | none: the file holds no secret | [behaviour](behaviour.md#data-and-api) |
| Unreadable file | the defaults, a report, no message | [behaviour](behaviour.md#reading-the-store) |
| An image without a score | the highest level, as VNDB does for an image without votes | [behaviour](behaviour.md#the-level-of-an-image) |
| Bounds 0.4 and 1.3 | constants, not remote keys: they are the definition of VNDB | [behaviour](behaviour.md#parameters) |
| Order of the writes | one `launch` per change, and a `Mutex` asked on the main dispatcher; a started write always ends | [behaviour](behaviour.md#saving-a-change) |
| Position of a control | the stored value, never the finger | [behaviour](behaviour.md#the-slider) |
| Gate of the start | the splash waits for the first read of the preferences | `L6-I10` |
| Theme of the splash | `UiModeManager.setApplicationNightMode`, in a reaction of `AppViewModel` | [behaviour](behaviour.md#the-mode-given-to-the-system) |
| `:data:config` | not created here: no preference needs it, and T5 specifies it | [scope](#scope) |
| Text of a field in an instrumented test | set by the semantics action, without the focus, so the keyboard never opens | [contracts](contracts.md#10-the-text-of-a-field-in-the-instrumented-tests-coreuitesting) |
| Effects of Compose in an instrumented test | on the main thread only: a `StandardTestDispatcher`, whose queue a rule runs until the first frame | [contracts](contracts.md#13-the-effects-of-compose-during-the-launch-coreuitesting) |
| Place of the correction of the insets | one call around the `NavDisplay` of `AppShell`; no screen changes, Login included | [contracts](contracts.md#11-the-keyboard-inset-of-every-screen-app) |

## Reading order
| Order | File | Read when |
|---|---|---|
| 1 | [README.md](README.md) | always |
| 2 | [contracts.md](contracts.md) | always |
| 3 | [behaviour.md](behaviour.md) | always |
| 4 | [steps.md](steps.md) | always |
| 5 | [tests.md](tests.md) | always |
| 6 | [references.md](references.md) | only when a step or a criterion cites it |
| 7 | [errata.md](errata.md) | before correcting a document, and at the end of the lot |

## Known risks
- Six of the eight preferences have no visible effect until the lots L7, L8 and L9. Version 5.0.0 is not published before them.
- With the default, an image that nobody rated on VNDB is blurred. It is the choice of the site too, and the user can raise the two levels.
- After a read failure, the flow of the preferences keeps the defaults until the next collection. A change saved in this time is stored, and is shown at the next opening.
- The start of the app now waits for two files, the session and the preferences, read at the same time. M1 measures it.
- From API 31, a change of theme can recreate the Activity once, 0.3 s later on the emulator. The back stack and the scroll are restored.
- No test reads the splash, because the system draws it before the app starts. The CI checks on API 37.2 that the system received the mode; the picture itself is checked by hand (criterion 5), at each lot that touches it.
- After step 7, no instrumented test opens the keyboard, so none checks a screen while the keyboard covers it. The Login screen is checked by hand (criterion 14).

## Stop conditions
Stop and ask the owner if: a step needs a library or a module that this document does not list; the splash needs more than the call of [behaviour](behaviour.md#the-mode-given-to-the-system); a rule of `AGENTS.md` blocks a step; M1 exceeds its alert level; the only attached device is a physical phone.

## Open points
- Confirm at implementation: `captureToImage` reads the pixel of `PreferencesFlowTest.theDarkThemeApplies` on API 26. Rule: the test asserts the luminance on every API level. Fallback: below API 31, the test asserts `isAppearanceLightStatusBars` alone, and an erratum says so.
- Deferred to L7: the titles language and the blur on the cards of the design system, which the later screens reuse, and the reset of the filters. Until then: the values are stored and read by no screen.
- Deferred to L8: the spoiler level, and the blur of the cover and of the screenshots, on the details of a visual novel, with `spoilerLevelFor` and `blursImage`. Until then: the two functions are used by their tests only.
- Deferred to L9: the spoiler level of the tags and of the characters, and the blur of the images of the characters. Until then: no screen shows them.
- Deferred to T2: the row "Send crash reports" of the Preferences screen, see [telemetry lot 2](../../telemetry/lot-2.md). Until then: the screen has no row on telemetry.
- Deferred to L16: the accessibility review of the screen with a screen reader. Until then: each control is one node with a name, a role and a state.
