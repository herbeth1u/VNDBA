# Workflow

Purpose: define how work is organised: who does what, discussions per lot, branches, commits, pull requests, review and the definition of done.
Status: draft for 5.0.0, last reviewed 2026-12-23

## Rules
| ID | Rule | Status |
|---|---|---|
| PROC-1 | Hybrid workflow. Specifications, documentation and review are written in the architect chat. Implementation, builds, emulator runs and agent journeys happen in Claude Agent inside Android Studio. The repository is the shared memory: nothing that is not in the repository can be relied on. The method, the format and the storage of specifications are in [writing specs](writing-specs.md); the conduct of the architect chat (how questions are asked, prototypes, task lists) is in the skill [vndba-specs](../../.claude/skills/vndba-specs/SKILL.md). | Decided |
| PROC-2 | One lot is one or more discussions and one or more pull requests. Do not start a lot whose specification is not merged in `docs/specs/`. | Decided |
| PROC-3 | Pull requests are opened against `v5`. Nobody pushes to `v5` directly. Nobody merges except the project owner, or an agent the owner explicitly tells to merge. Merges are always by rebase. No force-push, unless the owner asks for it (for example to remove information from the history). | Decided |
| PROC-4 | Commit messages follow Conventional Commits, in English, for example `feat(vnlist): add advanced filters panel`. | Decided |
| PROC-5 | While working, run the tests that concern the change. Before opening a pull request, run all tests and all guards. | Decided |
| PROC-6 | Anything not decided or not specified is an open point, written as a question. Do not fill a gap with a plausible choice. | Decided |
| PROC-7 | Every new decision about architecture is recorded as a decision record ([decisions](../decisions/README.md)). | Decided |
| PROC-8 | A hard rule of [AGENTS.md](../../AGENTS.md) is never broken silently. If a rule blocks the work, stop and ask. | Decided |
| PROC-9 | Everything in the repository is English: code, comments, documents, commits, pull request text and UI strings. GitHub vocabulary is used (pull request, GitHub Actions). | Decided |
| PROC-10 | No secret appears in the repository, a log, a document, a chat message or a pull request. The test token is read from the environment variable `VNDB_TOKEN` only. | Decided |

## Who does what
| Place | Work |
|---|---|
| Architect chat | Specifications of lots, reference documents, decision records, reviews of pull requests, the open questions |
| Claude Agent in Android Studio | Code, Gradle, tests, emulator, screenshots, agent journeys, changes to the skills under `.claude/skills`, commits, pushes and pull requests |
| Project owner | Decisions, merges, creation of the keystore and GitHub secrets |
| Repository | The shared memory: [AGENTS.md](../../AGENTS.md), the documents under `docs/`, the code |

Facts about the harness that shape the workflow:
- `CLAUDE.md` contains only `@AGENTS.md`. `AGENTS.md` is not loaded alone by the harness; the import is what delivers it.
- Nested `CLAUDE.md` files are not relied on. Module rules stay in `AGENTS.md` or in `docs/`.
- Project skills live in `.claude/skills`. Agents edit them, and the owner reviews the change in the pull request (owner, 2026-12-25, [skills](../../.claude/skills/README.md)).
- A tool call longer than about 2 minutes times out. Long builds and the emulator run in the background and are polled.
- Journeys cannot be run by one deterministic command. They are local agent-driven checks (see [testing](testing.md)).

## Discussions of a lot
1. Read [AGENTS.md](../../AGENTS.md), then the roadmap entry and the lot section in [lots](lots.md), then the documents that the lot section names.
2. Check that the lot is specified: its specification folder `docs/specs/<lot-id>/` is merged. A lot specification states its scope, the modules touched, the questions to answer first, the acceptance criteria and the tests required ([writing specs](writing-specs.md)). If it is missing or has an unanswered question, stop and ask.
3. Implement in small commits. Run the affected tests while working.
4. Before the pull request, run all tests and all guards, and read the diff once against the rules (the checklist below).
5. Open the pull request, then stop. A lot usually needs several pull requests: each one is a separate unit of work. Do not start another lot in the same discussion.

## Branches
- The base branch is `v5`. It is an orphan branch; `main` is created at 5.0.0.
- Specification branches are named `specs/<lot-id>` and add only the specification folder and its link in [lots](lots.md) ([writing specs](writing-specs.md)).
- Documentation branches are named `docs/<step>-<topic>` (for example `docs/d3-process-roadmap-skills`).
- Naming of the branches of lots is not decided. Recommended: `<type>/<lot>-<topic>` with the Conventional Commits type, for example `feat/l7-vnlist`.
- Branches are created from the current `v5` and are not reused for another lot.

## Commits
- Conventional Commits, English, imperative, one logical change per commit: `feat(scope)`, `fix(scope)`, `docs(scope)`, `test(scope)`, `build(scope)`, `ci(scope)`, `refactor(scope)`, `chore(scope)`.
- The scope is the module or area (`vnlist`, `architecture`, `build-logic`).
- Cite a rule ID in the body when a commit applies or fixes a rule (for example `ARCH-DEP-3`).
- Never commit a keystore, a token, `local.properties` or a generated build output.

## Pull requests
- Base `v5`. A lot usually needs several pull requests; each one is reviewable alone.
- Recommended body: purpose; lot and modules touched; rule IDs applied; tests and guards run, with their result; open points written in the change; any measurement, with its unit and "emulator, indicative"; any contradiction found between documents.
- A pull request that adds a library links the validated proposal ([dependencies](../architecture/dependencies.md)).
- A pull request that changes an architecture decision adds or supersedes a decision record.
- The owner merges, always by rebase. The author does not merge, even when all checks pass, unless the owner explicitly tells the agent to merge that pull request.
- When `gh` is unavailable or unauthenticated, push the branch and give the compare URL to the owner.

## Review checklist
The detailed list, grouped by rule ID, is in the skill [review-against-rules](../../.claude/skills/review-against-rules/SKILL.md). The short form:
1. Dependencies and modules: edges, `:core` generic, `:data` shape, Room placement ([dependency rules](../architecture/dependency-rules.md), [modules](../architecture/modules.md), [data layer](../architecture/data-layer.md)).
2. State and Compose: ViewModel pattern, text fields, Route and Screen, stability, previews ([state and ViewModels](../architecture/state-and-viewmodels.md)).
3. UI: edge-to-edge, adaptive cases, fast scroller, pull-to-refresh, loading state ([UI principles](../product/ui-principles.md)).
4. API use: field sets, filters, pitfalls, rate budget ([API overview](../api/overview.md), [client rules](../api/client-rules.md), [pitfalls](../api/pitfalls.md)).
5. Build and dependencies: catalog only, stable versions, one JDK, literal versions ([build and toolchain](../architecture/build-and-toolchain.md), [dependencies](../architecture/dependencies.md)).
6. Security: no secret, no cleartext, no VNDB write in tests ([security and privacy](../architecture/security-and-privacy.md)).
7. Product: online-only edits, no local-only data, startup never blocked ([product overview](../product/overview.md), [preferences](../product/preferences.md)).
8. Tests: the tests required by the lot exist, and each new guard fails on a faulty sample (`QUAL-7`).
9. Documents: open points written as questions, decision record added when needed, English only.

## Definition of done
A lot or a pull request is done when all of these hold:
- The acceptance criteria of the lot section ([lots](lots.md)) are met, or each unmet one is an open point accepted by the owner.
- All tests and all guards pass. A guard that is new has been shown to fail on a faulty sample.
- The gates listed for the lot are checked, and their status is updated in the roadmap.
- Every screen of the lot has a `@Preview`, handles insets, and respects the adaptive rule.
- No new library without a validated proposal; the catalog and the table of [dependencies](../architecture/dependencies.md) are updated when one is added.
- Decision records exist for the new decisions, and the documents that state a changed rule are updated in the same pull request.
- Open points are written as questions in the documents, with the lot that answers them.
- No secret, no French, no link to anything outside the repository.
- The owner has reviewed and merged every pull request of the lot.

## Open points
- Naming of the branches of lots.
- Whether the pull request body of lots has a fixed template.
