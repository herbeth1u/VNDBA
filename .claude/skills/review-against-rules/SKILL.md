---
name: review-against-rules
description: Use to review a VNDBA diff or pull request against the documented rule IDs (modules, state, Compose, UI, API, data, build, dependencies, security, product), or before opening a pull request to check your own change. Do not use for reviewing code style that Spotless or Detekt already checks.
---

# Review against the rules

Read first: `AGENTS.md` (hard rules), then the documents of the areas the diff touches. Cite rule IDs in every finding. Never renumber or reword an ID.

## Rule IDs to verify, by area
- Modules and dependencies (`docs/architecture/dependency-rules.md`, `docs/architecture/modules.md`): `ARCH-OVR-1`, `ARCH-DEP-1` to `ARCH-DEP-11`, `ARCH-MOD-1` to `ARCH-MOD-12`.
- State and Compose (`docs/architecture/state-and-viewmodels.md`): `ARCH-STATE-1` to `ARCH-STATE-25`.
- Navigation and adaptive (`docs/architecture/navigation-and-adaptive.md`): `ARCH-NAV-1` to `ARCH-NAV-15`.
- UI (`docs/product/ui-principles.md`): `UI-1` to `UI-15`.
- Data layer (`docs/architecture/data-layer.md`): `ARCH-DATA-1` to `ARCH-DATA-19`.
- API use (`docs/api/`): `API-OVR-*`, `API-CLI-*`, `API-FLD-*`, `API-FLT-*`, `API-PIT-*`, `API-SYNC-*`, `API-RNK-*`, `API-EDIT-*`, `API-TEST-*`.
- Build and toolchain (`docs/architecture/build-and-toolchain.md`): `BUILD-1` to `BUILD-14`.
- Dependencies (`docs/architecture/dependencies.md`): `DEPS-1` to `DEPS-10`.
- Quality (`docs/architecture/quality-gates.md`): `QUAL-1` to `QUAL-11`.
- Security and privacy (`docs/architecture/security-and-privacy.md`): `SEC-1` to `SEC-12`.
- Product and preferences (`docs/product/overview.md`, `docs/product/preferences.md`): `PROD-1` to `PROD-8`, `PREF-1` to `PREF-6`.
- Updates of versions (`docs/process/dependency-updates.md`): `UPD-1` to `UPD-10`.
- Process (`docs/process/`): `PROC-*`, `TEST-*`, `REL-*`, `FDR-*`, `SPEC-*`, `ROAD-*`.

## What to look at first
1. Edges between modules, and anything specific to VNDB in `:core` (`ARCH-DEP-1`, `ARCH-DEP-3`).
2. A ViewModel as a composable parameter, `koinViewModel` outside a `*Route`, a text field without a `TextFieldState` of the ViewModel (`value` with `onValueChange`, `TextFieldValue`, `rememberTextFieldState`), the text of a field in `uiState`, `update { it.copy(...) }`, `copy` on a `UiState` in a ViewModel, a `Channel`, a `LiveData` or a `SharedFlow` that the owner has not validated, a `List` in a composable parameter or a `UiState`, formatting or data logic (filter, sort, map) in a composable, a formatting function called by a composable or a preview, a type of `:data` or `:support` in a composable, a `*UiState`, a `*Ui` class or the design system, a raw id or code of VNDB in a model of `:data`, a lazy list without the `key` or the `contentType` that it needs, a source of a ViewModel that is not guarded by `readReporting` or `orDefaultReporting`, an error screen that replaces a content (`ARCH-STATE-3`, `ARCH-STATE-4`, `ARCH-STATE-5`, `ARCH-STATE-8`, `ARCH-STATE-10`, `ARCH-STATE-11`, `ARCH-STATE-12`, `ARCH-STATE-13`, `ARCH-STATE-22`, `ARCH-STATE-23`, `ARCH-STATE-24`, `ARCH-STATE-25`, `ARCH-DATA-18`).
3. A missing `@Preview`, missing insets handling, a screen that ignores the adaptive rule, a screen with a text field that does not follow the order of `UI-11` or that corrects the insets itself, a colour that is not a token, a text of the UI written in Kotlin, an element that floats over content without the shared glass or with its own blur (`ARCH-STATE-13`, `ARCH-NAV-10`, `UI-1`, `UI-2`, `UI-11`, `UI-12`, `UI-13`, `UI-14`, `UI-15`).
4. A cached screen without pull-to-refresh (`UI-6`, `API-CLI-10`).
5. Room: `@Entity` and `@Dao` outside `:data`, `@Database` outside `:app`, SQL across modules, a junction table without `withoutRowId`, a cleanup of a cache that can evict the row just written or that has no test for it (`ARCH-DEP-6`, `ARCH-DEP-7`, `ARCH-DATA-6`, `ARCH-DATA-19`).
6. A dependency or version outside the catalog, a pre-release, a library without a validated proposal, `posthog-android` (`BUILD-6`, `DEPS-1`, `DEPS-5`, `DEPS-8`).
7. A secret or token in code, a log, a document or a pull request; cleartext traffic; a write to VNDB in a test outside the integration tests that `docs/api/list-editing.md` allows (`SEC-2`, `SEC-3`, `SEC-7`, `SEC-9`).
8. Local-only data, offline edits, a startup blocked by preferences or the network, the default of a preference written outside `UserPreferences.Default` (`PROD-2`, `PROD-3`, `PROD-7`, `PREF-1`, `PREF-6`).
9. A gap filled with a guess instead of a question, a missing decision record, non-English text (`PROC-6`, `PROC-7`, `PROC-9`).
10. A new guard without a faulty sample that makes it fail (`QUAL-7`).
11. A unit test that calls the constructor of a class that a Koin module defines, a private copy of a shared test double, a module of test code in a production configuration (`TEST-13`, `ARCH-DEP-11`).

## Output format
Write the review in English, with two sections, most serious first. Each finding has: file and line, the rule ID, what is wrong, and what to do.

```
Blocking
- <file>:<line> <RULE-ID> <what is wrong>. <what to do>.

Non-blocking
- <file>:<line> <RULE-ID or "style"> <suggestion>.
```

- Blocking: a hard rule of `AGENTS.md`, a rule ID marked Decided, an unmet acceptance criterion, a failing test or guard, a secret.
- Non-blocking: a rule marked Recommended, naming, readability, a missing test that the lot does not require.
- If nothing is found in a section, write "None". End with the tests and guards that were run, and those that were not.

## Stop and ask the owner if
- A rule seems wrong or two rules conflict. Report it; do not decide.
- The change cannot be reviewed without information that is not in the repository.
