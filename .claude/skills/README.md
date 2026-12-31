# Project skills

Purpose: explain what the project skills in this folder are, how they are kept in sync with the documents, and how they are changed.
Status: draft for 5.0.0, last reviewed 2026-12-23

## What these files are
- Nine project skills for work on VNDBA: [new-module](new-module/SKILL.md), [new-screen](new-screen/SKILL.md), [vndb-api](vndb-api/SKILL.md), [add-dependency](add-dependency/SKILL.md), [update-dependencies](update-dependencies/SKILL.md), [lot-workflow](lot-workflow/SKILL.md), [review-against-rules](review-against-rules/SKILL.md), [resolve-review-threads](resolve-review-threads/SKILL.md) and [vndba-specs](vndba-specs/SKILL.md).
- `resolve-review-threads` starts by itself when the owner says that a pull request has been reviewed. `review-against-rules` writes a review; `resolve-review-threads` answers one.
- Claude loads project skills from `.claude/skills/<name>/SKILL.md`. This folder is that location.
- An agent edits a skill itself, in the pull request that makes the change necessary, in a commit of type `docs(skills)`. The owner reviews it there (owner, 2026-12-25).

`vndba-specs` writes the specification of a lot; `lot-workflow` implements it. Since 2026-12-23 the version of this folder is the only source of `vndba-specs`: a copy in a Claude account is not maintained. The generic user-level skill "specs par lots" is not in this folder, and `vndba-specs` wins over it.

## Design rules
- Each skill has a `name` and a `description` that says precisely when to use it.
- The body is short (at most 80 lines). It links to the documents and cites rule IDs. It does not repeat the text of a rule: the documents own the rules.
- Links are written as repository paths from the repository root, for example `docs/architecture/dependency-rules.md`, because a skill cannot use relative links to `docs/` from this folder.
- Build, Konsist, Detekt and test commands are named only when they exist. Until they are documented in `docs/process/testing.md`, the body says so instead of naming a command. A skill never names a lot number: lot numbers live only in `docs/roadmap.md` and `docs/process/lots.md`, and a skill points to a document or a rule ID.
- Each skill has stop conditions: situations in which the agent stops and asks the owner.

## Keeping the skills in sync
- When a rule ID is added, renamed or removed in a document, search these skills for the ID and update them in the same change. Rule IDs are never renumbered, so a cited ID stays valid.
- When a document that a skill points to is moved or renamed, update the path in the skills in the same change.
- A skill that is out of date is worse than none: check the skills when a document changes.

## Open points
- A check that the skills cite only existing rule IDs and existing paths (not written).
- Whether the skill list of the session shows project skills in Android Studio (reported: `.claude/skills` loads, `.agents/skills` reaches only the Studio system prompt).
