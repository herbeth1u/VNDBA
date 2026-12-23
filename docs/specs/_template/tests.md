# Lot <id> - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of the lot.
Status: <draft | validated by the owner>, last reviewed <YYYY-MM-DD>

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | <Planned or Not planned> | <Planned: the tests and `step <n>`. Not planned: the reason, and the level that covers the risk or "risk accepted"> |
| Guards | <Planned or Not planned> | <the same> |
| JVM unit tests | <Planned or Not planned> | <the same> |
| DAO tests on the JVM | <Planned or Not planned> | <the same> |
| Koin tests | <Planned or Not planned> | <the same> |
| Contract tests | <Planned or Not planned> | <the same> |
| Robolectric tests | <Planned or Not planned> | <the same> |
| Instrumented Compose tests | <Planned or Not planned> | <the same> |
| Journeys | <Planned or Not planned> | <the same> |

### Test list
| Test | File | Verifies | Cites |
|---|---|---|---|
| `<TestName>` | `<path>` | <what it proves> | <lot invariant or rule ID> |

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| <zero, maximum, empty, negative, bound minus one, bound plus one, old data> | <exact behaviour> | `<TestName>` |

## Acceptance criteria
1. <Verifiable: a command that passes, or a threshold with unit, number of runs, statistic and the "emulator, indicative" mention>

## Measurements
| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| <what> | <how, with the link to references.md> | <value and unit> | <step number> |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| <gate ID, or Not applicable: reason> | <check> | <fallback> |
