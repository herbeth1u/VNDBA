# Writing specifications

Purpose: explain how a lot specification is written so that two implementers reach the same result, how a complex question is answered before it is specified, and how the specification is stored and checked.
Status: draft for 5.0.0, last reviewed 2026-12-28

## Rules
| ID | Rule | Status |
|---|---|---|
| SPEC-1 | A specification is design only: it states what to build and how to check it, not code. It is written in the architect chat and stored in the repository as one folder per lot, `docs/specs/<lot-id>/`, with the seven files of `SPEC-9`, because the repository is the shared memory (see [Where specifications are stored](#where-specifications-are-stored)). | Decided |
| SPEC-2 | Lots are deterministic: given the same specification and the same repository, two implementers produce the same scope, the same files, the same public identifiers, the same step order and the same test names. A lot has a closed scope, a list of modules, and checkable acceptance criteria. | Decided |
| SPEC-3 | Every unanswered question is asked to the owner in the architect chat, one at a time with options, before the specification is written. The answer is final and is recorded in "Questions answered". A gap is never filled with a plausible choice. | Decided |
| SPEC-4 | For a complex or uncertain question, the method is: hypotheses, then a prototype on a local branch, then a measurement, then an opinion. Only then is the specification written. | Decided |
| SPEC-5 | A specification cites the rule IDs it applies, never copies their text, and links to the document that owns the rule. A fact is written once. | Recommended |
| SPEC-6 | Merging a specification validates it: every fact in the six reading files is Decided. A figure carries its unit and the word `Measured`, with "emulator, indicative" when taken on an emulator. The words `Recommended` and `Open` appear only in `references.md`. | Decided |
| SPEC-7 | The language is English. A specification contains no secret and no personal data. | Decided |
| SPEC-8 | During a lot, the implementer corrects a document only for an indisputable error, proven by a test, a repeated measurement, the code, or a contradiction between two documents. At the slightest doubt, ask the owner first. See [Corrections during a lot](#corrections-during-a-lot-spec-8). | Decided |
| SPEC-9 | A specification is a folder of seven files, with an `images/` folder when `SPEC-18` applies. The files have fixed names, fixed `##` titles and a fixed order, copied from [`docs/specs/_template/`](../specs/_template/README.md). A section with nothing to say contains `Not applicable: <reason>`. A section is never removed, renamed or invented, and the titles of a published specification never change. | Decided |
| SPEC-10 | Everything the implementation needs is written exactly: module names, packages, file paths, identifiers, signatures with their visibility, parameter names, default values, keys, labels, thresholds with unit and with the bound stated as inclusive or exclusive, and orders. The implementer is left no choice. A list whose order has no meaning is sorted alphabetically. | Decided |
| SPEC-11 | No open point blocks the implementation at merge. What the owner can answer is answered before the pull request (`SPEC-3`). What remains is written in one of two forms, one per line: `Deferred to <lot>: <question>. Until then: <exact behaviour>.` or `Confirm at implementation: <what to read>. Rule: <how to decide>. Fallback: <value>.` | Decided |
| SPEC-12 | Every step of `steps.md` is numbered in execution order and has a `Files:` line (path, then created, changed or deleted), a `Symbols:` line when it writes code, and a `Done when:` line (a command that passes or an observable result). Documentation steps come first. | Recommended |
| SPEC-13 | Every lot invariant `<lot-id>-I<n>` is defined in `contracts.md` and covered by at least one test of `tests.md`. Every test cites the invariant or the rule it verifies. Every edge case has an expected behaviour and a test. Every acceptance criterion is verifiable: a command that passes, or a threshold with its unit, number of runs and statistic. | Recommended |
| SPEC-14 | Before the pull request, two checks run and their result is in the body of the pull request: the mechanical check (`config/specs/lint_specs.py`, zero finding) and the cold read (see [Checking determinism](#checking-determinism)). | Recommended |
| SPEC-15 | Every test of a lot is planned in its specification, at every level. The section "Tests" of `tests.md` starts with the table `### Test levels`: one row per level of the [test pyramid](testing.md#test-pyramid), in the same order, each `Planned` with its step or `Not planned` with its reason (see [Planning the test levels](#planning-the-test-levels-spec-15)). A level is never left out and never deferred to the implementation. | Decided |
| SPEC-16 | For every parameter of `behaviour.md`, the specification considers the remote configuration (`PREF-1`, `TEL-7`). A value that the owner could want to change without a release (a frequency, an age, a limit, a URL) becomes a remote key with its local default. In doubt, the owner is asked (`SPEC-3`). A parameter that stays a constant has its reason in "Parameters". A remote key is added to `ConfigValues`, `ConfigRemoteDataSource` and `ConfigKeys` of `:data:config`, to the table of the remote keys in `docs/product/preferences.md` and to `docs/telemetry/operations.md`. | Decided (owner, 2026-12-23, review of the pull request 190) |
| SPEC-17 | Pseudo-code names the real coroutine function (`launch`, `async`, `withContext`, `coroutineScope`). For every coroutine that a lot starts, `behaviour.md` states its scope, the context passed, its dispatcher and where its failure goes (`ARCH-STATE-18`, `ARCH-STATE-19`). | Decided (owner, 2026-12-23, review of the pull request 190) |
| SPEC-18 | A lot that creates or changes a screen shows it. `behaviour.md` holds one image of the screen in the light theme and one in the dark theme, and, for a new screen, one at the font scale 2 on 320x640 dp. The images are PNG files in `docs/specs/<lot-id>/images/`, rendered from a throwaway Compose prototype with `VndbaTheme(dynamicColor = false)` and the final texts. The prototype is never committed. When an image and the text differ, the text wins, and a defect that an image shows is corrected in the text before the pull request. | Decided (owner, 2026-12-26, review of the pull request 206) |
| SPEC-19 | For every loading state of a screen, the row "Loading" of `behaviour.md` says shimmer or `LoadingBar`, with the reason that `UI-9` gives. A shimmer is specified like a component: its blocks, their sizes and places, their number, what TalkBack reads, and an image (`SPEC-18`). | Decided (owner, 2026-12-28, review of the pull request 215) |
| SPEC-20 | A lot that creates or changes a screen considers glass for every element that floats over content that scrolls or over an image. `behaviour.md` names each of these elements and says "glass" or "not in glass", with the reason that `UI-13` gives. For an element in glass, it states its `GlassStyle` and its tint, the source, what `observeContent` reads, and it has an image with content behind the element and one without (`SPEC-18`). A new style, or a glass on an element that `UI-13` excludes, is a question for the owner (`SPEC-3`). A screen without such an element says so in one sentence. | Decided (owner, 2026-12-29, review of the pull request 223) |
| SPEC-21 | Every lot considers deep links. For each screen, tab or content that the lot creates or changes, `behaviour.md` names the addresses of VNDB that show the same thing, starting from [the addresses of VNDB](../product/vndb-links.md), and says for each one "opens in the app", with its destination, or "not in the app", with the reason. An address that opens in the app has its case in `deepLinkKey`, its path in the intent filter, what Back and Up do, and its tests (`ARCH-NAV-15`). The step that opens it updates `docs/product/vndb-links.md`. An address that the lot leaves for later has its lot there, and this lot is in the [roadmap](../roadmap.md): an address never stays without a lot. A doubt is a question for the owner (`SPEC-3`). A lot without such an address says so in one sentence. It applies to the specifications written after it: the published ones do not change. | Decided (owner, 2026-12-31, reviews of the pull requests 231 and 234) |

## Deterministic lots
A lot is a unit that can be started, finished and checked alone.
- The scope is a list of things to build, in order, not a theme.
- The modules touched are listed. A lot that needs a module outside the list stops and asks.
- The needs are lots that must be merged first ([roadmap](../roadmap.md)).
- The acceptance criteria are checkable: a test, a measurement against a stated threshold, or an observable behaviour.
- The tests required are named, and each new guard has a faulty sample that makes it fail (`QUAL-7`).
- What is not in the lot is stated, so that a neighbouring lot is not started by accident.

## Planning the test levels (SPEC-15)
Lot L4 was specified without a word about Robolectric, journeys or instrumented tests, and the owner had to add them during the lot (errata E8 and E9, question Q8 and step 10 of [L4](../specs/L4/README.md)). An omission is invisible in a review; a row `Not planned` is not.
1. Before writing `tests.md`, go through [Choosing the levels of a lot](testing.md#choosing-the-levels-of-a-lot) level by level. Start from what the JVM tests replace with a fake or a mock: each replaced part is a risk that another level covers, or that the specification accepts in writing.
2. When the lot touches an Android module, put the choice for Robolectric, instrumented Compose tests and journeys to the owner as one question, with a recommendation for each (`SPEC-3`). The answer goes to "Questions answered".
3. Fill the table. `Planned` names the tests and the step that writes them, as `step <n>`. `Not planned` says why, and which level covers the risk or that the risk is accepted. "Not needed" alone is not a reason.
4. Specify each planned level completely: its tests in the tables of `tests.md`, its files in a step, its command or its replay in the acceptance criteria. A level used for the first time in the project also needs its libraries (validated by the owner, `DEPS-5`), its Gradle configuration and its CI job in the steps.
5. List the `Not planned` rows in the body of the pull request, so that the owner sees them before merging.
6. Name in `contracts.md` or `steps.md` the shared doubles that the tests use ([Shared test code](testing.md#shared-test-code)), and the file of each new double. A specification never plans a copy of a shared double.

The folders L2, L3 and L4 were published before this rule and are exempt. If a level proves missing during a later lot, the implementer asks the owner (`SPEC-8`).

## Hypotheses, prototype, measure, opinion
Use this method when the answer depends on a measurement or on a behaviour that has not been observed (for example the fast scroller, the sync algorithms, blobs against normalised tables, the recommendation idea).
1. Hypotheses: write each one as a sentence that can be false, with the figure or behaviour that would confirm it.
2. Prototype: build the smallest throwaway code on a local branch. It is not merged. No secret, no write to VNDB. On a device, it runs on the Android version of `TEST-14`.
3. Measure, on a release build (`TEST-8`): warm-up, at least 5 runs, median and p95, cold or warm stated, the device named. "Emulator, indicative" on an emulator ([testing](testing.md)).
4. Opinion: state a recommendation with its evidence and what was not verified. The owner decides. A decision is recorded as a decision record ([decisions](../decisions/README.md)).
A prototype that contradicts a hypothesis is a result, not a failure. It is written down in `references.md`. What the owner decides from it goes to "Questions answered" and, in its final form, into the five other reading files: the implementer never reads a hypothesis to learn what to build.

## The seven files
The skeleton of each file is in [`docs/specs/_template/`](../specs/_template/README.md). The skeleton owns the section titles; this table owns the purpose of each file.

| File | Sections, in order | Holds |
|---|---|---|
| `README.md` | Identification, Scope, Modules touched, Rules applied, Questions answered, Reading order, Known risks, Stop conditions, Open points | The lot in one page: needs, ordered scope with what is out, modules and edges, the rule IDs, the final answers of the owner, the risks and the situations in which the implementer stops |
| `contracts.md` | Consumes, Exposes, Invariants | What the lot takes from earlier lots (a link to the source section) and what it gives to later lots (exact signatures, formats, keys), and the numbered invariants |
| `behaviour.md` | Behaviour, Parameters, States, Data and API, Specification | What the lot does: flows and screens, every parameter with default, unit and place, the six states, field sets and migrations, the algorithms in numbered steps with pseudo-code |
| `steps.md` | Steps, Pull requests | The work in execution order, each step with its files, symbols and check, then the split into pull requests |
| `tests.md` | Tests, Edge cases, Acceptance criteria, Measurements, Gates | The decision for each test level, the tests with what each proves, the edge cases with expected behaviour, the verifiable criteria, the measurements to replay and the gates with their fallback |
| `references.md` | Hypotheses, Prototypes and measurements, Rejected options, Sources | The evidence behind the lot. Read only when a step or a criterion cites it |
| `errata.md` | Errata | The corrections made during the lot, empty at the start |

The implementer reads `README.md`, `contracts.md`, `behaviour.md`, `steps.md` and `tests.md` in that order, then only the documents they link.

## Checking determinism
Two checks, both before the pull request (`SPEC-14`).
1. Mechanical: from the repository root, `python3 -I config/specs/lint_specs.py . docs/specs/<lot-id>`. It checks that the seven files and their sections exist in order, the words that leave a choice open (`approximately`, `if needed`, `etc`, `some`, `should`, `TBD` and the others listed in the script), the absence of `Recommended` and `Open` outside `references.md`, the two allowed forms of an open point, links and anchors, rule IDs that no document defines, invariants without a test, steps without `Files:` or `Done when:`, and the table `### Test levels` (`SPEC-15`: a level missing or out of order, a decision other than the two allowed, a planned level without an existing step, a level not planned without a reason). It reads the levels from the table of the [test pyramid](testing.md#test-pyramid), so a pull request that adds a level there also adds its row to the template and to every folder that is not exempt. On any other document the same command runs the wording, status, link and rule-ID checks only. Its exit code is 0 only with no finding.
   CI runs it as the job `specs` of the workflow `checks` (`.github/workflows/checks.yml`), on every pull request and on every push to `v5`. On a pull request it checks the folders `docs/specs/<lot-id>/` that the pull request changes (`git diff --name-only <base>...HEAD`), and `docs/specs/_template` too when the pull request changes `config/specs/`, `docs/specs/_template/` or this document. When it changes [testing](testing.md), which holds the test levels, it checks every folder and the template. On a push it checks every folder. The single files `L0.md`, `L1.md` and `LA.md` are not checked. With nothing to check, the job prints "no specification to check" and exits 0: it has no `paths` filter and no `if`, so it never leaves a pull request that changes no specification pending. It runs every folder before it fails, so that one run shows all the findings. It is not a required check until the owner makes it one in the GitHub settings.
2. Cold read: read the folder as a developer who never saw the discussion, and list every choice that is still to be made (a name, a path, a value, an order, a bound, a test, a test level whose reason does not hold). Each item found is written into the specification. The list is empty at the end. When two independent readers are available, each writes the same manifest from the folder alone (files created or changed, public signatures, test names, step order); a difference between the manifests is a gap in the specification.

## What a specification must contain
So that an agent can implement it alone, the folder contains, by file:
- `README.md`: the lot and its title, its needs, the base (`v5`), what it consumes and exposes in one line each, the ordered scope and what is out of scope, the modules touched with the edges checked against [dependency rules](../architecture/dependency-rules.md), the rule IDs applied with the documents that own them, the questions answered, the known risks and what to do if one materialises, the stop conditions.
- `contracts.md`: the table of consumed contracts with the link to the section that defines each one, the exposed contracts as exact code, and the invariants.
- `behaviour.md`: the screens or flows from [navigation and screens](../product/navigation-and-screens.md) and [scope](../product/scope.md), the parameters, the six states (loading, empty, error, offline, read-only, first run), the data and API facts from the [API documents](../api/overview.md), and the algorithms.
- `steps.md`: the steps and the split into pull requests, each reviewable alone.
- `tests.md`: the decision for each test level (`SPEC-15`), the tests required and the commands (available after lot L0), the edge cases, the acceptance criteria, the measurements and the gates of the lot with their fallback.
- `references.md` and `errata.md`.

## Where specifications are stored
Status: Decided.
- One folder per lot: `docs/specs/<lot-id>/` (`L7/`, `LP/`, `LT/`). The implementing agent in Android Studio cannot open the architect chat, so the repository is the only place the specification can live.
- The architect chat writes the specification and opens a pull request on the branch `specs/<lot-id>` against `v5`. The pull request adds only that folder and its link in [lots](lots.md). The owner reviews and merges it. The merge is the validation: no other record is needed.
- A lot whose specification is not merged is not started (`PROC-2`).
- No parallel structure is created. The index of lots is the [roadmap](../roadmap.md) and [lots](lots.md). The foundation is `docs/architecture` and `docs/product`. The decision register is [decisions](../decisions/README.md). A specification links to them. A fact has one owner document and is never copied.
- The section titles of a published specification do not change, because pull requests and prompts cite them.
- The summary of every lot stays in [lots](lots.md).
- Specifications written before this format (L0, L1 and LA) stay as single files, `docs/specs/L0.md`, `docs/specs/L1.md` and `docs/specs/LA.md`: code comments and workflows cite them. They are not migrated. Every lot specified afterwards uses the folder.

## Corrections during a lot (SPEC-8)
- An indisputable error is a specification that is impossible or wrong to apply, proven by a test, a repeated measurement, the code, or a contradiction between two documents.
- A preference, an alternative judged better, or a measurement gap without proof of error is not an error.
- At the slightest doubt, the implementer asks the owner before touching any document. Without an answer, the implementer implements the specification as written, or stops on that point, and states the doubt in the pull request.
- A decision validated by the owner is never changed without the owner's explicit agreement.
- A justified correction is made in place, in the owner document of the fact, with the links and the following lots it touches, before the code concerned. It is recorded as one row (what, why, proof, lots impacted) in `errata.md` of the lot specification, and mentioned in the pull request.
- An error that touches an already merged lot is reported to the owner, not corrected silently.

## Start-of-lot prompt
For each lot, the architect chat gives the implementer a prompt of about 15 lines, built from this template:

```text
Lot <id> - <title>.
Needs: <lots>. They must be merged into v5 before you start. If one is not, stop.
The specification folder docs/specs/<id>/ must be merged. If it is not, stop.
Create a branch from the current v5.
Read AGENTS.md, then docs/specs/<id>/ in the order of its README: README, contracts, behaviour, steps, tests. Read references.md only when a step or a criterion cites it. Read nothing else by default.
Follow the steps in order. After each step, run its "Done when" check.
Cite rule IDs in commits and in the pull request.
SPEC-8: correct a document only for an indisputable error with proof; at the slightest doubt, ask the owner and otherwise implement as written.
Write each correction as one row of errata.md and mention it in the pull request.
Before the pull request, run all tests and all guards, then the acceptance criteria of tests.md one by one.
Open the pull request against v5. State the doubts, the corrections and the open points in its body.
Then stop. Do not merge. Do not start another lot.
```

## Open points
- None.
