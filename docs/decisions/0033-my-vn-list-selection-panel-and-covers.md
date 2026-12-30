# ADR 0033: The selection of My VN list lives in its own file, and the list is drawn behind its field

Purpose: record how My VN list is sorted, filtered and shown, where the choice of the user is stored, how a cover is loaded and blurred, and which components the later lots reuse.
Status: Accepted. Amends [0024](0024-local-sorting-and-filtering-and-the-details-cache.md) and [0027](0027-list-synchronisation-by-a-full-read.md). Amended 2026-12-29 (the colours of the header of the panel, the height of the fade). Amended by [0035](0035-generic-compose-code-in-core-ui.md). Amended by [0036](0036-details-page-gallery-and-shared-components.md). Amended by [0037](0037-shared-glass-for-floating-elements.md)
Date: 2026-12-28

## Context
- [ADR 0024](0024-local-sorting-and-filtering-and-the-details-cache.md) put the sort and the filters in memory. It left open the default sort, the title sort that a screen uses, an entry that has several statuses, the votes that a chip selects, and the scope of the text.
- [ADR 0027](0027-list-synchronisation-by-a-full-read.md) gave My VN list a temporary content, the number of entries and the time of the last synchronisation. It left open the banner of an expired session above the list.
- [ADR 0026](0026-text-field-state-in-the-view-model.md) left open how a text derives filtered data. [ADR 0016](0016-one-okhttpclient-per-library.md) left open where the image module is created.
- The preference "Reset filters at startup" exists since lot L6 and nothing applies it ([ADR 0031](0031-preferences-image-levels-and-theme-at-startup.md)).
- An image above the levels of the user is blurred (`PREF-4`), and the app starts at API 26. `Modifier.blur` does nothing below API 31.
- The list pane of a two-pane window can be 248 dp wide ([navigation and adaptive](../architecture/navigation-and-adaptive.md)).
- In 3.x, a title that scrolled under the status bar stayed readable behind the clock. The product documents forbade it.
- A DataStore file has one shape in the project (`ARCH-DATA-17`).

## Decision
Status: Decided by the project owner on 2026-12-28 (Q1 to Q18 of the [specification](../specs/L7/README.md#questions-answered)).

**The selection.**
- The default sort is the status, Playing first (Q7). Inside one status, the entry changed last comes first, in both directions (Q8). A new sort keeps the direction (Q9).
- A vote chip selects the votes with the same first number: 8 is 8.0 to 8.9, and 10 is 10 only. The chips combine with OR (Q5).
- The text searches the two titles, and not the notes (Q6). It is kept during the session only (Q10).

**The screen.**
- The filter field replaces the title bar, with a filter icon (Q2). It leaves by the distance of the scroll, and comes back as soon as the list scrolls the other way, at any place of the list (Q18).
- The cards scroll behind the field and the status bar, under a fade that is always drawn, at the top only (Q3). Its height is the one of the status bar, whether the field is shown or not (owner, 2026-12-29, review of the pull request 220 and test on a device). Since 2026-12-30 it is more transparent, so that the cards stay visible through it (owner, review of the pull request 229); for a few hours before, it covered 70 % of the status bar. The first choice was a fade as high as the field, which shrank with it down to the status bar and 16 dp (Q14). This replaces the rule that forbade it, and amends `UI-1`.
- While the list loads, a shimmer has the shape and the place of the field and of the cards (Q17).

**The card.**
- The cover is at the start, with a centred title and chips. The vote badge is cut by the bottom-start corner of the card and has no border (Q1). Replaced by a tile in the corner of the cover ([ADR 0036](0036-details-page-gallery-and-shared-components.md)).
- A list narrower than 310 dp shows a compact card (Q1), without the hours of the length and without the custom labels (Q16).
- The vote badge has three colours, the same in both themes: red below 4, amber from 4 to 6.9, green from 7 (Q13). Replaced by a tile in the corner of the cover ([ADR 0036](0036-details-page-gallery-and-shared-components.md)).

**The panel "Advanced filters".**
- Its header shows the count and the number of active filters. It is `primary` with `onPrimary` in every theme (owner, 2026-12-29, review of the pull request 219). The first choice was `#2979FF` with white text when the dynamic colours are off (Q4, Q15).
- It opens and closes by a tap on its header or a swipe on it. It also closes by a swipe down in its content, when the content was at its top at the start of the gesture (Q12).

**The tests** (Q11). Four instrumented Compose tests and one new journey go beyond the JVM. No Robolectric.

Status: Decided, by the merge of the specification, for the choices of the architect.
- The sort and the filters are in the DataStore file `vnlist.preferences_pb` of `:data:vnlist`, on the common pattern (`ARCH-DATA-17`). The file is the source of truth, and `VnListCriteriaRepository` is its only writer.
- The filters are always written. When "Reset filters at startup" is on, the first use of the Repository in a process erases them and keeps the sort. Erasing the list also erases the filters.
- The typed text is derived with `snapshotFlow`, without a debounce, and combined with the list that is already sorted.
- `:core:media` is created. It holds the image loader, with its own `OkHttpClient`, and `NetworkImage`. No type of Coil is visible outside it.
- A blurred cover is decoded on 10 x 15 pixels and enlarged, on every version of Android. It never exists in detail on the screen or in the memory cache.
- `VnCard` is in `:domain:designsystem` and `FloatingPanel` in `:core:ui`, because the lots L8 and L11 reuse them. The panel was in `:domain:designsystem` until [ADR 0035](0035-generic-compose-code-in-core-ui.md).
- An expired session never hides a local list: its banner is above the cards, without the other banners and without the pull gesture.
- The number of entries and the time of the last synchronisation of lot L5 leave the screen. The header of the panel gives the count, and the failure banner says how old the list is.

## Alternatives considered
The full list is in the [references of lot L7](../specs/L7/references.md#rejected-options).

| Alternative | Why it was not retained |
|---|---|
| A card with the text over the cover, or a badge with a border | Rejected by the owner (Q1) |
| A title bar above the field | Rejected by the owner (Q2): it takes 64 dp from the list |
| Cards that stop under the field | Rejected by the owner (Q3) |
| A field that is always visible | Rejected by the owner (Q18): it takes 72 dp from the list |
| A fade that keeps its height, or no fade, when the field is out | Rejected by the owner (Q14): the first darkens a card that nothing covers, the second mixes the titles with the clock |
| A fade as high as the field while it is shown | Replaced by the owner on 2026-12-29: it is too big |
| A fade that goes 16 dp or 8 dp under the status bar | Rejected by the owner on 2026-12-29, after a test on a device |
| `LoadingBar` under a title bar while the list loads | Rejected by the owner (Q17): the content moved when the cards arrived |
| `enterAlwaysScrollBehavior` of Material 3 | It is made for a `TopAppBar`, whose height it changes, while here the list keeps its padding |
| A bottom sheet of Material 3 for the panel | It is modal or owns the whole scaffold, and it collapses in the gesture that reaches the top, against Q12 |
| `primaryContainer` for the header with the dynamic colours | Rejected by the owner (Q15): it is less distinct from the content |
| `Modifier.blur`, or a blur computed on the pixels | The first does nothing below API 31. The second is more code for the same result |
| The sort and the filters in `:data:preferences` | They belong to one screen, and `:data:preferences` would depend on the types of `:data:vnlist` |
| The sort and the filters in the database | The logout erases the tables, and the sort must stay |
| A copy of the selection in the memory of the Repository | A second source of truth beside the file, and a shape that no other DataStore file has |
| Filters that are not written while the reset is on | Erasing them at the start gives the user the same result, with one path of code |
| A debounce on the text | The filter runs on cards that are already in memory |
| FTS5 for the text | It needs a table and a query, for a list that is already in memory (ADR 0024) |
| The image loader as a Koin definition | The singleton of Coil is already lazy, and the module needs nothing from Koin |

## Consequences
- This record amends [ADR 0024](0024-local-sorting-and-filtering-and-the-details-cache.md): the ties of the status go to the last change, then to the id. The other sorts keep the id ascending. The golden orders of the status change.
- This record amends [ADR 0027](0027-list-synchronisation-by-a-full-read.md): the temporary content of My VN list ends, and the banner of an expired session is decided.
- `:data:vnlist` depends on `:data:preferences`, `:core:info` and `:core:logging`.
- A change of "Reset filters at startup" applies at the next process.
- When the file cannot be written, a logout stops before the session is cleared, and the user can repeat it.
- The covers stay in the disk cache after a logout: `SEC-6` does not name the images.
- The text of some coloured chips has a contrast below 4.5 on its own background. It also names the label, so the colour never carries the meaning alone. Lot L16 owns the contrast (`UI-10`).
- Documents changed with this record: [filters and sorting](../api/filters-and-sorting.md), [field sets](../api/field-sets.md), [sync](../api/sync.md), [data layer](../architecture/data-layer.md), [modules](../architecture/modules.md), [dependencies](../architecture/dependencies.md), [navigation and adaptive](../architecture/navigation-and-adaptive.md), [state and ViewModels](../architecture/state-and-viewmodels.md), [navigation and screens](../product/navigation-and-screens.md), [scope](../product/scope.md), [UI principles](../product/ui-principles.md), [UI reference](../product/ui-reference/README.md), [preferences](../product/preferences.md), [lots](../process/lots.md).

## Evidence summary
Measured with throwaway prototypes, which are not in the repository, on emulators with API 26 and API 37.2, indicative. The details are in the [references of lot L7](../specs/L7/references.md#prototypes-and-measurements).
- Panel: the six gesture tests pass on both versions. A swipe that brings the content back to its top does not close the panel, and the next one does.
- Field: it moves by the distance of the list and comes back at any place. A tap under the fade reaches the card. After a pull past the top on API 37.2, the card moves by 144 pixels and the field by 143.
- Back: the first press closes the panel and the second finishes the Activity, on both versions.
- Blur: at 80 x 116 dp, no shape is recognisable with 10 x 15 pixels. 16 x 24 let shapes through, and 6 x 9 lost the colours.
- Images: the client of `:core:network` works in the loader of Coil 3.7.0 on both versions. `t.vndb.org` answered 200 without a redirect, for one cover.
- Card: the information line of the wide card wraps in a list of 298 dp and fits at 320 dp.
- Not tested: the versions from API 27 to API 37.1, the predictive animation of Back, TalkBack, and the time to prepare 3,000 cards.

## Open points
- How does a hardware keyboard reach a detail that opens beside the list, how does it move between the list and the panel, and do the coloured chips need a higher contrast? Lot L16.
