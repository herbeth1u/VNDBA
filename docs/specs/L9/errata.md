# Lot L9 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2027-01-01

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | Step 1 also changes the open point of ADR 0011 on the lifetime of the releases, `API-PIT-2`, `docs/product/ui-reference/README.md`, the row of a person in the inventory of the screens, the scope and the tests of L9 in `docs/process/lots.md`, the row "VN details" of `docs/product/scope.md`, and the number of preferences in `docs/architecture/data-layer.md`. | These sentences left to lot L9 a question that it answers, or described the tabs and the preferences without what it adds. | Contradiction between two documents: each sentence and the [questions answered](README.md#questions-answered). | L9 only |
| E2 | The card of a visual novel without a label, or outside the list, is shown as usual, without a chip or a text that says so. Before: "nothing is shown" for such a visual novel. Q10, [contracts](contracts.md), [behaviour](behaviour.md#relations) and [steps](steps.md#what-step-1-writes) say so. The decision does not change. | The former words could mean that the card is hidden. | Decision of the owner (owner, 2027-01-01, review of the pull request 245). | L11, which shows the same card |
| E3 | `trim` takes `keptOwnerId` and keeps this row first, and `store` gives it the row just written. [Contracts](contracts.md) and [tests](tests.md#test-list) say so. | With a clock moved back and a full cache, the new row was evicted in the transaction that wrote it, and the page never received its content. Lot L8 protected this row. | Decision of the owner (owner, 2027-01-01, pull request 246), now the rule `ARCH-DATA-19`. | Every lot that adds a cache with a ceiling |
