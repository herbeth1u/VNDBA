# ADR 0035: The generic Compose code lives in `:core:ui`

Purpose: record where a component that another app could use lives, and what stays in the design system of VNDBA.
Status: Accepted. Amends [0033](0033-my-vn-list-selection-panel-and-covers.md)
Date: 2026-12-29

## Context
- `:domain:designsystem` held every shared component: those that carry the look or the vocabulary of VNDBA, and those that know neither.
- `:app` held `withoutAutoFocus`, which turns off the automatic focus of the list-detail scaffold (`ARCH-NAV-14`). Nothing in it is specific to VNDBA.
- `:core` holds generic code only (`ARCH-DEP-3`), and had no module for Compose components.

## Decision
Status: Decided by the project owner on 2026-12-29, in the review of the pull request 220.
- `:core:ui` is an Android library that holds the generic Compose code. Its name follows `:core:uitesting`.
- It holds `withoutAutoFocus`, `FloatingPanel`, `FastScroller`, `LoadingBar` and `CardShell`, with their tests and previews.
- `SearchField` stays in `:domain:designsystem`.
- `:domain:designsystem` keeps what is specific to VNDBA: the theme, the icons, the cards, the states, the messages and the components not named above.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Keep the components in `:domain:designsystem` | It should stay specific to VNDBA (owner) |
| The name `:core:compose` | It avoids a name of layer, but the owner chose the same naming as `:core:uitesting` |
| Move only `withoutAutoFocus` and `FloatingPanel` | `FastScroller`, `LoadingBar` and `CardShell` are generic too |
| Move `SearchField` too | Rejected by the owner |

## Consequences
- A component of `:core:ui` reads its colours from `MaterialTheme`. It uses no token of VNDBA, because `:core` cannot depend on `:domain` (`ARCH-DEP-1`).
- The chevron of the panel is a drawable of `:core:ui`, and `AppIcon` loses `ExpandMore`, which only the panel used.
- The previews of the module use the default colours of Material, and not the theme of VNDBA. The app looks the same.
- `:core:ui` is production code: `ARCH-DEP-11` does not cover it. `:app`, `:domain:designsystem`, `:feature:vnlist`, `:feature:login` and `:feature:preferences` depend on it.
- No library is added: the module uses entries that the version catalog already has.
- Rule changed with this record: `ARCH-MOD-7`.
