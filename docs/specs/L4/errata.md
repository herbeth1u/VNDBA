# Lot L4 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-21

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | Step 1 also corrects four lines that its list does not name. `docs/api/sync.md` (row "Logout") and `docs/process/lots.md` (scope of L4) say that logout also erases the details cache. `docs/api/field-sets.md` (row "Login" of the call matrix) says that `/authinfo` is called on login only; before: "On login and on any `401`". `docs/product/scope.md` (row "Login") says that the feature is specified by lot L4; before: "To specify at lot L4". | Each line contradicts this specification or the rule `SEC-6` that step 1 amends. | Contradiction between two documents: [behaviour](behaviour.md#startup) says that a 401 during a session calls nothing, and [behaviour](behaviour.md#logout) clears the details cache. | L4, L5. |
| E2 | In the table "Architect decisions" of the README, Settings and My VN list gain a dependency on `:data:session`. Before: `:domain:session`. | The two ViewModels take a `SessionRepository` and no use case. | Contradiction between two documents: the table "Modules touched" of the README, the blocks 9 and 10 of [contracts](contracts.md#9-the-settings-hub-featuresettings) and the row `checkModuleGraph` of [tests](tests.md#tests) say `:data:session`. | L4 (step 8). |
