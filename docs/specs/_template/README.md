# Lot <id> - <title>
Purpose: <one sentence: what the lot builds and why>
Status: <draft | validated by the owner>, last reviewed <YYYY-MM-DD>

## Identification
- Needs: <lots that must be merged into `v5` first>. Base: `v5`.
- Consumes: <one line per source lot. The table is in [contracts](contracts.md#consumes)>.
- Exposes: <one line. The signatures are in [contracts](contracts.md#exposes)>.
- Risk: <low | medium | high>, <the one point that carries the risk>.

## Scope
In, in order:
1. <what is built>

Out:
- <what is not built, with the lot that builds it>

## Modules touched
<every module of the lot, with the edges it adds or uses, each checked against `ARCH-DEP-1`. End with: "Any other module or library: stop.">

## Rules applied
<rule IDs in backticks, grouped by owner document, each group followed by the link to its owner>

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | <question> | <the answer, written as it applies to the code> | <owner, YYYY-MM-DD> |

## Reading order
| Order | File | Read when |
|---|---|---|
| 1 | [README.md](README.md) | always |
| 2 | [contracts.md](contracts.md) | always |
| 3 | [behaviour.md](behaviour.md) | always |
| 4 | [steps.md](steps.md) | always |
| 5 | [tests.md](tests.md) | always |
| 6 | [references.md](references.md) | only when a step or a criterion cites it |
| 7 | [errata.md](errata.md) | before correcting a document, and at the end of the lot |

## Known risks
- <risk>: <the reaction if it happens>

## Stop conditions
Stop and ask the owner if: <each situation in which the implementer must not decide alone>.

## Open points
None.
