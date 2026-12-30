---
name: lot-workflow
description: Use at the start of any work on a VNDBA lot (the list is in `docs/roadmap.md`), when asked to implement a lot, open a pull request for one, or check whether a lot is done. Do not use for pure documentation questions that name no lot.
---

# Lot workflow

Read first: `AGENTS.md`, `docs/roadmap.md`, `docs/process/workflow.md`, and the section of the lot in `docs/process/lots.md`.

## Before writing code
1. Identify the lot and its needs in `docs/roadmap.md`. A lot whose needs are not merged is not started, unless the roadmap marks it parallel.
2. Check that the specification folder `docs/specs/<lot-id>/` is merged (L0, L1 and LA are single files: `docs/specs/L0.md`, `docs/specs/L1.md`, `docs/specs/LA.md`). If not, stop: do not start a lot that is not specified. Read it in the order of its README: README, contracts, behaviour, steps, tests.
3. Read the documents that the lot section names, and the rule IDs of `AGENTS.md` that apply.
4. List every question under "To specify before starting". An unanswered question is asked to the owner, not guessed.
5. Create a branch from the current `v5`. Never push to `v5` directly.

## While working
- Work on the scope of the lot only. Do not start the next lot in the same discussion.
- Small commits in Conventional Commits, in English, for example `feat(vnlist): add advanced filters panel`.
- Run the tests that concern the change after each step. Use the commands documented in `docs/process/testing.md`; if none is documented yet, say so.
- Every new architecture decision gets a decision record (`docs/decisions/README.md`).
- Not decided or not specified means an open point written as a question, never a plausible choice.
- Measurements are always taken on a release build (`TEST-8`). They carry their unit and "emulator, indicative" when taken on the emulator.
- A long command runs in the background, because a tool call over about 2 minutes times out.
- A change that makes a skill out of date updates it in the same pull request (`.claude/skills/README.md`).

## Before the pull request
1. Run all tests and all guards (`QUAL-11`). Each new guard must fail on a faulty sample (`QUAL-7`).
2. Check the acceptance criteria of the lot one by one, and the gates listed for it.
3. Review the diff against the rules with the skill `review-against-rules`.
4. Check the definition of done in `docs/process/workflow.md`: previews, insets, no new library without a validated proposal, documents updated, English only, no secret.
5. Open the pull request against `v5`, with the body described in `docs/process/workflow.md`. If `gh` is unavailable, push and give the compare URL. Then stop. When the owner later says the pull request has been reviewed, use the skill `resolve-review-threads`.

## Never
- Merge a pull request, unless the owner explicitly tells you to. The owner merges, always by rebase.
- Force-push (unless the owner asks), or commit a keystore, a token or `local.properties`.
- Write to VNDB outside the integration tests that `docs/api/list-editing.md` allows.

## Stop and ask the owner if
- A hard rule of `AGENTS.md` blocks the work.
- A document contradicts another, or the lot section contradicts a document.
- A gate fails: apply the fallback of `docs/roadmap.md` only after telling the owner.
- The lot needs a module, a library or a decision that is not specified.
