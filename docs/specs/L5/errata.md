# Lot L5 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-23

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | Step 1 also corrects lines that its list does not name. `docs/api/client-rules.md`, row "First synchronisation": 9 requests and 408 KB; before: 8 and 331 KB. `docs/api/field-sets.md`: the row "My VN list, first sync" is deleted, because the rows "incremental" and "full read" describe its requests, and the row "Login" starts with "On login"; before: "On login only". `docs/process/lots.md`, section L5: the tests required say "full read", the known risks give the new cost and no longer call the algorithms a recommendation, and the scope names `VnListSyncState`; before: `SyncState`. `docs/architecture/data-layer.md`: the section "Synchronisation" also links to ADR 0027. | Each line contradicts this specification or a line that step 1 changes. | Contradiction between two documents: [behaviour](behaviour.md#data-and-api) gives 9 requests and calls `/authinfo` at each run, [contracts](contracts.md#4-the-repository-of-datavnlist) names `VnListSyncState`, and the "Done when" of step 1 allows no "sweep" in `lots.md`. | L5. |
