---
name: vndba-specs
description: Use to write or complete the specification of a VNDBA lot (the list is in `docs/roadmap.md`) as the folder of seven deterministic files under `docs/specs/`, or when asked to specify, design or plan a lot before its implementation. Use it instead of `specs-par-lots` for this project. Do not use to implement a lot (use lot-workflow).
---

# Specification of a VNDBA lot

Goal: a folder `docs/specs/<lot-id>/` that two developers can implement without a choice left to make (`SPEC-2`). The documents own the format: `docs/process/writing-specs.md` (rules `SPEC-*`), the skeleton `docs/specs/_template/` and the check `config/specs/lint_specs.py`. This skill owns the conduct of the architect and the quality loop. Do not copy the format or the rules, here or in a specification. If `specs-par-lots` conflicts with this skill, this skill wins.

## 1. Prepare
1. Start from an up-to-date `v5` (clone `herbeth1u/VNDBA` if the repository is not open). Read in this order: `AGENTS.md`, `docs/process/writing-specs.md`, the seven files of `docs/specs/_template/`, `docs/process/testing.md`, `docs/roadmap.md`, the section of the lot in `docs/process/lots.md`, then only the documents that this section names.
2. Read `docs/specs/L6` once: it is the level of precision to reach (exact contract, steps, traced tests, edge cases).
3. Check in `docs/roadmap.md` that the needs of the lot are merged. If not, say so and propose the order. For each consumed contract, read `contracts.md` of the source lot. If the source lot is specified in a single file, read the real names in the code of `v5` and cite the path.
4. Create the task list: reading, questions, prototypes, test levels, one task per file, check, delivery.

## 2. Decide before writing
- List everything that an implementer would have to choose: behaviour, thresholds, states, names, paths, signatures, order, tests and test levels. Each item comes from one of three sources: a document of the repository (cite it); an architect decision for names, paths and signatures, taken from `docs/architecture/modules.md` and the existing code, and written as final; a decision of the owner.
- Decisions of the owner: one question at a time (AskUserQuestion, 2 to 4 options, the recommended one first), numbered Q1, Q2 and so on. Ask every blocking question before writing. The answer is final and goes to "Questions answered" with its date. It is reopened only for a contradiction.
- What depends on a later lot, or can only be read at compilation, takes one of the two forms of `SPEC-11`.
- Complex or uncertain choice: hypotheses, throwaway prototype outside the repository, measurements, taken on a release build, then an opinion with figures (`SPEC-4`, `TEST-8`), on the latest stable Android version (`TEST-14`). Check a hypothesis taken from literature with a web search and real sources. The evidence goes to `references.md`, the final decision to the other files.

## 3. Plan the test levels (`SPEC-15`)
Do this before writing `tests.md`, for every lot. "Tests required" in `docs/process/lots.md` is a minimum, not the plan.
1. List what the JVM tests of the lot replace with a fake or a mock: Keystore, files, navigation, Activity, browser, server. Each one is a risk to cover or to accept in writing.
2. Go through "Choosing the levels of a lot" in `docs/process/testing.md`, level by level, none skipped.
3. When the lot touches an Android module, ask the owner one question on Robolectric, instrumented Compose tests and journeys, with a recommendation and its reason for each.
4. Fill the table `### Test levels`: `Planned` with the tests and `step <n>`, or `Not planned` with the reason and the level that covers the risk, or "risk accepted".
5. Specify each planned level completely: tests, files, step, acceptance criterion. For a level that the project uses for the first time, also specify its libraries (`DEPS-5`), its Gradle configuration and its CI job.

## 4. Write
Copy `docs/specs/_template` to `docs/specs/<lot-id>`, then fill `contracts.md`, `behaviour.md`, `tests.md`, `steps.md`, `README.md` and `references.md`, in this order. The rules are `SPEC-9` to `SPEC-13` and `SPEC-15`. In practice:
- Write every name, path, signature, key, label, default value, threshold and order in full. Use pseudo-code for a step with branches, and tables for cases.
- Before designing a screen, open the images that `docs/product/ui-reference/README.md` names for the lot. They are inspiration, not a layout to copy.
- Render every screen that the lot creates or changes and add its images (`SPEC-18`). Write the prototype in a Git worktree outside the project, render it with `android preview render`, look at each image, and correct the text when it shows a defect.
- For every element that floats over content that scrolls or over an image, decide glass or not (`SPEC-20`), and render it with content behind it and without.
- For every screen, tab or content of the lot, look for its addresses in `docs/product/vndb-links.md`, and decide for each one whether it opens in the app (`SPEC-21`).
- Look for the edge cases that nobody has seen: zero, maximum, empty, negative, old data, bounds plus and minus one.
- The decision record and the amended rules are the first step of `steps.md`, not files of the specification pull request.
- There is no size limit: the specification is as long as it needs to be complete.
- Add the link to the folder in the section of the lot in `docs/process/lots.md`.

## 5. Prove determinism (definition of done)
1. `python3 -I config/specs/lint_specs.py . docs/specs/<lot-id>` gives zero finding. Correct the specification, never the script. Report a proven false positive to the owner.
2. Cold read (`SPEC-14`): read the folder as a developer who never saw the discussion, and list every choice left. Challenge each `Not planned` too: the check sees that a reason exists, not that it holds. Write each item into the specification, and repeat until the list is empty.
3. No blocking question remains. Offer the test with two independent readers in the final summary, and run it only if the owner accepts.

## 6. Deliver
- Branch `specs/<lot-id>` from the current `v5`, with only the folder and its link in `docs/process/lots.md`. Commit `docs(specs): specify lot <id>`.
- Push with `git push`, never with a connector that pushes files. Open the pull request against `v5` with `gh api repos/herbeth1u/VNDBA/pulls` (`title`, `head`, `base=v5`, `body=@<file>`).
- Body: the lot in two lines, the questions answered, the `Not planned` test levels with their reasons, the `Deferred` and `Confirm at implementation` points, the result of the check and of the cold read.
- Then stop. The owner merges, and the merge is the validation.
- Final summary in five lines: link, result of the check, choices left, measurements to replay, lots impacted. On request, give the prompt of "Start-of-lot prompt" in `docs/process/writing-specs.md`.

## Never
- Write application code or start the implementation. A prototype is never committed.
- Create an index, a foundation or a decision register outside `docs/`, or use Claude Docs.
- Write anything but English in the repository. The discussion uses the language of the owner.

## Stop and ask the owner if
- `docs/specs/_template/` or `config/specs/lint_specs.py` is missing on `v5`.
- Two documents contradict each other, or a hard rule of `AGENTS.md` blocks the design.
- The lot needs a library or a module that no document validates.
