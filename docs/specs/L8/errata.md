# Lot L8 - Errata
Purpose: record every correction made to this specification during the lot (SPEC-8).
Status: draft, last reviewed 2026-12-29

## Errata
| ID | What | Why | Proof | Lots impacted |
|---|---|---|---|---|
| E1 | Step 1 also changes two skills that its list does not name, for `UI-13`: `.claude/skills/review-against-rules/SKILL.md`, which stopped at `UI-12`, and `.claude/skills/new-screen/SKILL.md`, which did not mention the glass. | A skill that does not know a rule is out of date, and it is updated in the change that adds the rule. | Contradiction between two documents: [steps](steps.md#steps) and the section "Keeping the skills in sync" of `.claude/skills/README.md`. The errata E7 of [lot L6](../L6/errata.md) is the same case. | L8, and every later lot with a UI. |
