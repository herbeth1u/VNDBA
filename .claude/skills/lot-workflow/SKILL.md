---
name: lot-workflow
description: Use at the start of any work on a VNDBA lot (L0 to L16, LP, T1 to T6), when asked to implement a lot, open a pull request for one, or check whether a lot is done. Do not use for pure documentation questions that name no lot.
---

# Lot workflow

Read first: `AGENTS.md`, `docs/roadmap.md`, `docs/process/workflow.md`, and the section of the lot in `docs/process/lots.md`.

## Before writing code
1. Identify the lot and its needs in `docs/roadmap.md`. A lot whose needs are not merged is not started, unless the roadmap marks it parallel.
2. Check that the lot is specified: scope, modules touched, questions answered, acceptance criteria, tests required (`docs/process/writing-specs.md`). If not, stop: do not start a lot that is not specified.
3. Read the documents that the lot section names, and the rule IDs of `AGENTS.md` that apply.
4. List every question under "To specify before starting". An unanswered question is asked to the owner, not guessed.
5. Create a branch from the current `v5`. Never push to `v5` directly.

## While working
- Work on the scope of the lot only. Do not start the next lot in the same discussion.
- Small commits in Conventional Commits, in English, for example `feat(vnlist): add advanced filters panel`.
- Run the tests that concern the change after each step. Available after lot L0.
- Every new architecture decision gets a decision record (`docs/decisions/README.md`).
- Not decided or not specified means an open point written as a question, never a plausible choice.
- Measurements carry their unit and "emulator, indicative" when taken on the emulator.
- A long command runs in the background, because a tool call over about 2 minutes times out.

## Before the pull request
1. Run all tests and all guards (`QUAL-11`). Each new guard must fail on a faulty sample (`QUAL-7`).
2. Check the acceptance criteria of the lot one by one, and the gates listed for it.
3. Review the diff against the rules with the skill `review-against-rules`.
4. Check the definition of done in `docs/process/workflow.md`: previews, insets, no new library without a validated proposal, documents updated, English only, no secret.
5. Open the pull request against `v5`, with the body described in `docs/process/workflow.md`. If `gh` is unavailable, push and give the compare URL. Then stop.

## Never
- Merge a pull request, unless the owner explicitly tells you to. The owner merges, always by rebase.
- Force-push (unless the owner asks), or commit a keystore, a token or `local.properties`.
- Write to VNDB outside the editing integration tests of lot L10.
- Edit anything under `.claude`: it is rejected, and the owner copies skill drafts by hand.

## Stop and ask the owner if
- A hard rule of `AGENTS.md` blocks the work.
- A document contradicts another, or the lot section contradicts a document.
- A gate fails: apply the fallback of `docs/roadmap.md` only after telling the owner.
- The lot needs a module, a library or a decision that is not specified.
