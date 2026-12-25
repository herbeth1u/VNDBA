# Lot L6 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-25

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | Step 1 also corrects lines that its list does not name. `docs/decisions/0006-state-management.md`: the line "Amended" names ADR 0031. `docs/process/lots.md`, section LA: "the preferences (L6)"; before: "the preferences snapshot (L6)". `docs/api/field-sets.md` and `docs/api/filters-and-sorting.md`: the preference is called "Language of titles"; before: "Titles language". `docs/telemetry/lot-2.md`: the open point on who delivers the consent row is deleted. `docs/telemetry/00-foundation.md`: the consent row belongs to lot 2; before: lot L6. In `docs/roadmap.md`, the change 12 replaces the last sentence of the bullet on T2, not its last two, because the bullet has two sentences and must still start with "T2 needs L6 for the Preferences row". | Each line contradicts a line that step 1 changes. | Contradiction between two documents: PREF-2 and the table of [preferences](../../product/preferences.md), the bullet on T2 of the [roadmap](../../roadmap.md), and the index of the [decisions](../../decisions/README.md). | LA and L7 (wording only), T2, L6. |
