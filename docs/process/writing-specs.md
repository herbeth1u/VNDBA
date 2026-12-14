# Writing specifications

Purpose: explain how a lot specification is written so that an agent can implement it alone, and how a complex question is answered before it is specified.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Rules
| ID | Rule | Status |
|---|---|---|
| SPEC-1 | A specification is design only: it states what to build and how to check it, not code. It is written in the architect chat and stored in the repository, because the repository is the shared memory. | Decided (design only, repository as memory); Open (where it is stored) |
| SPEC-2 | Lots are deterministic: given the same specification and the same repository, two implementers reach the same scope. A lot has a closed scope, a list of modules, and checkable acceptance criteria. | Decided |
| SPEC-3 | Every unanswered question is written as a question under "To specify before starting" or "Open points". A gap is never filled with a plausible choice. | Decided |
| SPEC-4 | For a complex or uncertain question, the method is: hypotheses, then a prototype on a local branch, then a measurement, then an opinion. Only then is the specification written. | Decided |
| SPEC-5 | A specification cites the rule IDs it applies, never copies their text, and links to the document that owns the rule. | Recommended |
| SPEC-6 | A specification states the status of every fact with the shared vocabulary: Decided, Measured, Recommended, Open. A measurement gives its unit and "emulator, indicative" when taken on an emulator. | Decided |
| SPEC-7 | The language is English. A specification contains no secret and no personal data. | Decided |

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
1. Identification: the lot, its title, its needs, the branch base (`v5`).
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

## Template
```markdown
# Lot <id> - <title>
Purpose: <one line>
Status: <draft | validated by the owner>, last reviewed <YYYY-MM-DD>

## Identification
Needs: <lots>. Base: v5.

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
```

## Where specifications are stored
The summary of every lot is in [lots](lots.md). Where the detailed specification of a lot is stored once it is written is Open: a file per lot under `docs/` is a Recommended option, because the repository is the shared memory. Until it is decided, the specification is written in the architect chat and its decisions are recorded in the repository by the lot's pull request.

## Open points
- Where detailed lot specifications are stored.
- Whether a lot specification needs the owner's explicit validation recorded in the file.
