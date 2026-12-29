# Lot L8 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-29

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | Step 1 also changes two skills that its list does not name, for `UI-13`: `.claude/skills/review-against-rules/SKILL.md`, which stopped at `UI-12`, and `.claude/skills/new-screen/SKILL.md`, which did not mention the glass. | A skill that does not know a rule is out of date, and it is updated in the change that adds the rule. | Contradiction between two documents: [steps](steps.md#steps) and the section "Keeping the skills in sync" of `.claude/skills/README.md`. The errata E7 of [lot L6](../L6/errata.md) is the same case. | L8, and every later lot with a UI. |
| E2 | Step 1 also changes the scope of L8 in `docs/process/lots.md`: "titles, information tiles, description, platforms, languages, External links"; before: "titles, platforms, languages, bubbles, External links". | The values of Summary are tiles (Q6), and Summary also holds the description (Q3). | Contradiction between two documents: `lots.md` and the [README](README.md#questions-answered). Owner, 2026-12-29. | L8 only. |
| E3 | Step 2 also changes `data/vnlist/src/main/kotlin/org/vndba/data/vnlist/VnListMappers.kt`, which its list does not name: it gets the conversion of the row of one entry to `VnListEntry`. | The conversion needs `toLabelIds`, which is private in this file, and the other conversions of the module are there. | Read of the code. | L8 only. |
| E4 | Step 2 also changes `data/vndetails/build.gradle.kts`: `:core:logging` becomes `api`; before: `implementation`. | `VnNotFoundException` is public and its supertype is `ExpectedFailure`, so a module that names the exception must see the supertype. `:core:network` does the same for `NetworkException` (errata E8 of [lot L2](../L2/errata.md)). | `:domain:vndetails:compileTestKotlin` failed: "Cannot access 'org.vndba.core.logging.ExpectedFailure' which is a supertype of 'VnNotFoundException'". | L8 and L9, which use `:data:vndetails`. |
