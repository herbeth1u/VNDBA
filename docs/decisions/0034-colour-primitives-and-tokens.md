# ADR 0034: Every colour goes from a primitive to a token, and the code uses tokens only

Purpose: record how the design system defines its colours, and what the rest of the code may use.
Status: Accepted. Amended 2026-12-30 (the extended colours are public)
Date: 2026-12-29

## Context
- The schemes of Material 3 were constants with literals. The colours of the labels and of the votes of a card were literals too, next to the card.
- The card chose between its dark and its light colours with the luminance of `surface`, because no token carried them.

## Decision
Status: Decided by the project owner on 2026-12-29, in the review of the pull request 219 (`UI-12`).
- A primitive is a colour with a name, for example `blue600`. The primitives are internal to `:domain:designsystem`, in `ColorPrimitives.kt`, the only file with colour literals.
- A token gives a primitive a role in a theme, for example `primary = blue600` in `LightColors`. The tokens are the schemes of Material 3 (`ColorSchemes.kt`) and, for the roles that Material does not have, `ExtendedColors` (`ExtendedColors.kt`). `VndbaTheme` provides both.
- The rest of the code, the design system included, uses tokens only. `Color.Transparent` and `Color.Unspecified` are the absence of a colour, so they are allowed.

The implementation adds two choices:
- The number of a primitive is 1000 minus ten times its tone, to the nearest ten. A new shade then has one possible name.
- A composable reads the extended colours with `VndbaTheme.colors`, in every module, as it reads those of Material with `MaterialTheme.colorScheme`. The composition local and the two sets of values stay internal. Decided by the project owner on 2026-12-30, in the review of the pull request 226. Before, `ExtendedColors` was internal, and another module needed one function of the design system per colour.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Literals in the tokens or next to the component | The code before this record. The same value is written in several places, and nothing shows that a component has its own colours |

## Consequences
- A component that needs a new colour adds a token, and a primitive when no primitive has the value.
- The extended tokens do not follow the dynamic colours: the colour of a label or of a vote has a meaning.
- Test 24 of the [dependency rules](../architecture/dependency-rules.md) checks the rule. It reads Kotlin only: `window_background` in `app/src/main/res/values/colors.xml` and `values-night/colors.xml` repeats the `background` of the schemes, for the window and the splash that the system draws before Compose.

## Evidence summary
- `ArchitectureRulesViolationsTest` has faulty samples for a direct colour and for a primitive outside the tokens.
- The values of the schemes, of the labels and of the votes did not change. `ColorSchemesTest` and `VnCardColorsTest` check their contrast.
