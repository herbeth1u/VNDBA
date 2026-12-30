# ADR 0038: The values of VNDB are typed in the data layer, and one module turns them into texts

Purpose: record where a raw value of VNDB becomes a type, where a type becomes a text, and what a composable can see.
Status: Accepted. Completes [0029](0029-display-values-in-intermediate-flows.md)
Date: 2026-12-30

## Context
- Lot L8 shares the names of the labels, of the lengths, of the platforms and of the languages between screens. Its step 3 put them in `:domain:designsystem`, as functions that take a raw id or a raw code.
- Composables called these functions, so texts were prepared during the composition, which `ARCH-STATE-11` forbids. The panel of My VN list also read enums of `:data:vnlist`. Previews formatted their own values.
- The names of the platforms and of the languages were Kotlin text, which `stringResource` cannot translate.
- The `:data` modules returned raw ids and codes, so every layer above had to know them.

## Decision
Status: Decided by the project owner on 2026-12-30 (review of the pull request 226).
- A `:data` module returns typed values. The labels, the bands of the length, the platforms and the languages are types of `:support:vndbmodel`: `LabelId`, `LengthBand`, `Platform` and `Language`. A value that the app does not know keeps its raw form in the type. The database and the files keep the raw ids and codes (`ARCH-DATA-18`).
- Step 5 of lot L8 types the development status, the relation, the two roles, the medium, the voicing, the release type, the type of a developer, the category of a tag, and the sex, the gender and the blood type of a character in `:data:vndetails`, their only user. Their texts come with lot L9, except those of the development status, which no lot shows.
- `:domain:vnformatting` turns these types into the UI types of the design system. It has no composable, and only a ViewModel, or a function that a ViewModel calls, uses it.
- `:domain:designsystem` holds UI types and composables. It knows no id and no code of VNDB.
- The UI layer has its own types. A composable, a preview, a `*UiState` and a `*Ui` class use no type of `:data` or `:support`: the ViewModel converts an enum of `:data` to an enum of the UI (`ARCH-STATE-24`).
- A preview is built from final values and calls no formatting function (`ARCH-STATE-13`).
- Every text that the app writes is in a `strings.xml`, the names of VNDB included (`UI-14`).

Status: Decided, by the merge of the pull request 226, for the choices of the architect.
- `UiText.Composed` assembles prepared texts through a resource, so a separator is in XML too.
- `FastScroller` takes `indexLabel: (Int) -> String?`: a label is a `UiText`, looked up only when the bubble shows it.
- Architecture tests 25 and 26 of the [dependency rules](../architecture/dependency-rules.md) check the two rules on types and formatting.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Keep the functions in the design system and call them from ViewModels only | Nothing would stop a composable from calling them, and the design system would still know the ids of VNDB |
| One formatting function per feature | My VN list, the details, Search and the rankings show the same labels, lengths and votes |
| Type only the labels and the lengths now | Rejected by the owner: `:data:vndetails` is converted before its first screen |
| Closed enums without an unknown case | VNDB adds platforms and languages (`API-PIT-9` is the same case for relations) |

## Consequences
- A new text on a value of VNDB is one line in `strings.xml` and one line in `:domain:vnformatting`. An exhaustive `when` makes the compiler ask for it.
- A category of length outside 1 to 5 gives no band. Before, it was kept as a number.
- Rules created with this record: `ARCH-DATA-18` in [data layer](../architecture/data-layer.md), `ARCH-STATE-24` in [state and ViewModels](../architecture/state-and-viewmodels.md) and `UI-14` in [UI principles](../product/ui-principles.md). `ARCH-STATE-11`, `ARCH-STATE-13` and `ARCH-MOD-7` are completed.

## Open points
- No lot shows the development status (`devstatus`). Does a screen show it, and which one, or is it removed from the request, the models and the cache? To decide by the owner.
- `:data:vndetails` still returns the spoiler level of a tag, of a trait and of the link between a character and a visual novel as a number from 0 to 2. Is it typed too, and in which lot? To decide by the owner.
