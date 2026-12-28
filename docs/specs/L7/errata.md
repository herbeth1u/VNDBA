# Lot L7 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-28

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | Step 1 also corrects a sentence of `docs/product/preferences.md` that its list does not name. In the row "Reset filters at startup": "When on, the start of the app erases the filters and keeps the sort."; before: "When on, the filters are not persisted." In `docs/product/ui-reference/README.md`, the open point on the panel "Edit your lists" repeats the whole question; before: "The same question for", which pointed at the row that step 1 deletes. | [Behaviour](behaviour.md#the-stored-sort-and-filters) says that the filters are always written, and that the next start erases them. Without the first row, the second has no meaning. | Contradiction between two documents. | L7 only. The question of L8 does not change. |
| E2 | Step 3 also changes `VnListSelectionTest.nullKeysAreLastInBothDirections`, which the [test list](tests.md#test-list) does not name. For the sort `Status` it now expects the ids 10, 9, 7 at the end; before: 7, 9, 10. | The entries without a status are ties too, so they follow the new rule of `L7-I7`: the last change first. The row of the golden orders already says it. | The rule and the fixture, whose `lastmod` is the id. | L7 only. |
