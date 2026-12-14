# Writing specifications

Purpose: explain how a lot specification is written so that an agent can implement it alone, and how a complex question is answered before it is specified.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Rules
| ID | Rule | Status |
|---|---|---|
| SPEC-1 | A specification is design only: it states what to build and how to check it, not code. It is written in the architect chat and stored in the repository as one file per lot, `docs/specs/<lot-id>.md`, because the repository is the shared memory (see [Where specifications are stored](#where-specifications-are-stored)). | Decided |
| SPEC-2 | Lots are deterministic: given the same specification and the same repository, two implementers reach the same scope. A lot has a closed scope, a list of modules, and checkable acceptance criteria. | Decided |
| SPEC-3 | Every unanswered question is written as a question under "To specify before starting" or "Open points". A gap is never filled with a plausible choice. | Decided |
| SPEC-4 | For a complex or uncertain question, the method is: hypotheses, then a prototype on a local branch, then a measurement, then an opinion. Only then is the specification written. | Decided |
| SPEC-5 | A specification cites the rule IDs it applies, never copies their text, and links to the document that owns the rule. | Recommended |
| SPEC-6 | A specification states the status of every fact with the shared vocabulary: Decided, Measured, Recommended, Open. A measurement gives its unit and "emulator, indicative" when taken on an emulator. | Decided |
| SPEC-7 | The language is English. A specification contains no secret and no personal data. | Decided |
| SPEC-8 | During a lot, the implementer corrects a document only for an indisputable error, proven by a test, a repeated measurement, the code, or a contradiction between two documents. At the slightest doubt, ask the owner first. See [Corrections during a lot](#corrections-during-a-lot-spec-8). | Decided |

## Deterministic lots
A lot is a unit that can be started, finished and checked alone.
- The scope is a list of things to build, not a theme.
- The modules touched are listed. A lot that needs a module outside the list stops and asks.
- The needs are lots that must be merged first ([roadmap](../roadmap.md)).
- The acceptance criteria are checkable: a test, a measurement against a stated threshold, or an observable behaviour.
- The tests required are named by kind, and each new guard has a faulty sample that makes it fail (`QUAL-7`).
- What is not in the lot is stated, so that a neighbouring lot is not started by accident.

## Hypotheses, prototype, measure, opinion
Use this method when the answer depends on a measurement or on a behaviour that has not been observed (for example the fast scroller, the sync algorithms, blobs against normalised tables, the recommendation idea).
1. Hypotheses: write each one as a sentence that can be false, with the figure or behaviour that would confirm it.
2. Prototype: build the smallest throwaway code on a local branch. It is not merged. No secret, no write to VNDB.
3. Measure: warm-up, at least 5 runs, median and p95, cold or warm stated, the device named. "Emulator, indicative" on an emulator ([testing](testing.md)).
4. Opinion: state a recommendation with its evidence and what was not verified. The owner decides. A decision is recorded as a decision record ([decisions](../decisions/README.md)).
A prototype that contradicts a hypothesis is a result, not a failure. It is written down.

## What a specification must contain
So that an agent can implement it alone, a lot specification contains:
1. Identification: the lot, its title, its needs, the branch base (`v5`), what it consumes (which earlier lot, which contract, with a link to the section that defines it) and what it exposes (the contracts that later lots rely on: public signatures, formats, keys, invariants).
2. Scope: what is built, in order, and what is out of scope.
3. Modules touched, with the dependency edges involved, checked against [dependency rules](../architecture/dependency-rules.md).
4. Rules that apply, by ID, with the documents that own them.
5. Product behaviour: the screens or flows, from [navigation and screens](../product/navigation-and-screens.md) and [scope](../product/scope.md), and what is still undecided.
6. Data and API: which field sets, filters and caches, from the [API documents](../api/overview.md).
7. States: loading, empty, error, offline, read-only, and the first-run case.
8. Questions answered: each question of "To specify before starting" with its answer and the status of the answer, or kept open with the lot that will answer it.
9. Acceptance criteria: checkable, with thresholds where a number matters.
10. Tests required: kinds, what each proves, and the commands (available after lot L0).
11. Gates of the lot, with the fallback.
12. Known risks, and what to do if one materialises.
13. Pull requests: how the lot is split, each reviewable alone.
14. Stop conditions: when the implementer must stop and ask (a rule would be broken, a library is missing, a question is unanswered).
15. Errata: the corrections made during the lot (SPEC-8), empty at the start.

## Template
```markdown
# Lot <id> - <title>
Purpose: <one line>
Status: <draft | validated by the owner>, last reviewed <YYYY-MM-DD>

## Identification
Needs: <lots>. Base: v5.
Consumes: <earlier lot, contract, link to the section that defines it>
Exposes: <contracts defined here that later lots rely on: public signatures, formats, keys, invariants>

## Scope
In: <list>
Out: <list>

## Modules touched
<module list, edges checked against ARCH-DEP-1>

## Rules applied
<rule IDs and the documents that own them>

## Behaviour
<screens or flows; states: loading, empty, error, offline, read-only, first run>

## Data and API
<field sets, filters, caches, error mapping>

## Questions answered
| Question | Answer | Status |
|---|---|---|

## Open points
<questions that remain, with the lot that answers each>

## Acceptance criteria
<checkable list>

## Tests required
<kinds and what each proves>

## Gates
<gate ids and fallbacks>

## Known risks
<risks and reactions>

## Pull requests
<split>

## Stop conditions
<when to stop and ask>

## Errata
<empty at the start; one line per correction: what, why, proof, lots impacted>
```

## Where specifications are stored
Status: Decided.
- One file per lot: `docs/specs/<lot-id>.md` (`L7.md`, `LP.md`, `T1.md`). The implementing agent in Android Studio cannot open the architect chat, so the repository is the only place the specification can live.
- The architect chat writes the specification and opens a pull request on the branch `specs/<lot-id>` against `v5`. The pull request adds only that file and its link in [lots](lots.md). The owner reviews and merges it. The merge is the validation: no other record is needed.
- A lot whose specification is not merged is not started (`PROC-2`).
- No parallel structure is created. The index of lots is the [roadmap](../roadmap.md) and [lots](lots.md). The foundation is `docs/architecture` and `docs/product`. The decision register is [decisions](../decisions/README.md). A specification links to them. A fact has one owner document and is never copied.
- Size: at most about 4 pages (about 2,000 words). A longer specification means the lot is too large: split the lot instead (the owner amends the roadmap).
- The section titles of a published specification do not change, because pull requests and prompts cite them.
- The summary of every lot stays in [lots](lots.md).

## Corrections during a lot (SPEC-8)
- An indisputable error is a specification that is impossible or wrong to apply, proven by a test, a repeated measurement, the code, or a contradiction between two documents.
- A preference, an alternative judged better, or a measurement gap without proof of error is not an error.
- At the slightest doubt, the implementer asks the owner before touching any document. Without an answer, the implementer implements the specification as written, or stops on that point, and states the doubt in the pull request.
- A decision validated by the owner is never changed without the owner's explicit agreement.
- A justified correction is made in place, in the owner document of the fact, with the links and the following lots it touches, before the code concerned. It is recorded as one line (what, why, proof, lots impacted) in the "Errata" section of the lot specification, and mentioned in the pull request.
- An error that touches an already merged lot is reported to the owner, not corrected silently.

## Start-of-lot prompt
For each lot, the architect chat gives the implementer a prompt of about 15 lines, built from this template:

```text
Lot <id> - <title>.
Needs: <lots>. They must be merged into v5 before you start. If one is not, stop.
The specification docs/specs/<id>.md must be merged. If it is not, stop.
Create a branch from the current v5.
Read AGENTS.md, docs/specs/<id>.md and the documents that the specification links. Read nothing else by default.
Follow the steps of the specification in order. After each step, run its tests and check its acceptance criteria.
Cite rule IDs in commits and in the pull request.
SPEC-8: correct a document only for an indisputable error with proof; at the slightest doubt, ask the owner and otherwise implement as written.
Write each correction as one line in the Errata section of the specification and mention it in the pull request.
Before the pull request, run all tests and all guards.
Open the pull request against v5. State the doubts, the corrections and the open points in its body.
Then stop. Do not merge. Do not start another lot.
```

## Open points
- None.