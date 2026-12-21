# Lot L3 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-21

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | Architecture test 18 (`noReadQueryUsesSelectStar`) matches the regular expression `(?i)(?:\bselect\s+(?:distinct\s+)?\|,\s*)(?:\w+\.)?\*`. Before: `(?i)select\s+\*`. Changed in tests (row `ArchitectureTest`) and in `ArchitectureRules.kt`. | Owner, review of the pull request 175 (2026-12-21): `SELECT *` never exists, as ARCH-DATA-15 says. The first pattern let `SELECT v.*`, the form of the skeleton DAO, pass. | `ArchitectureRulesViolationsTest.anAliasedOrMixedSelectStarFails`: `SELECT v.*`, `SELECT DISTINCT *` and `SELECT id, v.*` each give a violation; `COUNT(*)` still passes. | L3 (step 5), and every lot that adds a `@Query`. |
