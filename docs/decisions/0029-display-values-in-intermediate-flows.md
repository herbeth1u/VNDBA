# ADR 0029: Display values are prepared in intermediate flows, and a UI state is built once

Purpose: record where a ViewModel prepares the texts of its `uiState`, and why it never completes a UI state with `copy`.
Status: Accepted. Amended 2026-12-29 (data logic, see Decision). Completed by [0038](0038-typed-vndb-values-and-one-formatting-module.md)
Date: 2026-12-24

## Context
- `ARCH-STATE-6` gives a ViewModel one `uiState`, built with `combine`. `ARCH-STATE-11` lets the ViewModel prepare the display values. Neither says where in the ViewModel.
- In lot L5, the `combine` of `VnListViewModel` took the session, the synchronisation state, the number of entries and `refreshing`. It formatted the texts, then set `isRefreshing` with `copy`. A change of `refreshing` alone formatted every text again.

## Decision
Status: Decided by the project owner on 2026-12-24, in the review of the pull request 195.
- No complex formatting inside the `combine` that builds `uiState`: an intermediate flow prepares it (`ARCH-STATE-21`).
- A ViewModel never calls `copy` on a UI state: it likely means that an intermediate flow is missing (`ARCH-STATE-22`).
- Amended by the owner on 2026-12-29, in the review of the pull request 219: `ARCH-STATE-11` also forbids data logic in a composable (filtering, sorting, mapping or converting a collection). The contract of the compact card made it filter its labels.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Format in the `combine` of `uiState` and set the other members with `copy` | The first version of lot L5. The texts are computed again when a source that they do not use changes |

## Consequences
- A ViewModel may have a private type for the result of an intermediate flow, whose members `uiState` copies one by one. This is a little more code.
- Previews and tests may still use `copy` on a UI state.
- No architecture test checks the two rules: the reviews do. Test 11 of the [dependency rules](../architecture/dependency-rules.md) covers `update { it.copy(...) }` only.
- This record completes [ADR 0006](0006-state-management.md) and changes none of its rules. The example of [state and ViewModels](../architecture/state-and-viewmodels.md#viewmodel-pattern) follows the two new rules.

## Evidence summary
- `VnListViewModelTest.aRefreshDoesNotPrepareTheTextsAgain` checks that the texts are the same instances during a refresh. It fails on the first version of the ViewModel.
- The cost of the repeated formatting was not measured.
