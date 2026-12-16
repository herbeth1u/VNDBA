# Lot <id> - Contracts
Purpose: define exactly what the lot consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: <draft | validated by the owner>, last reviewed <YYYY-MM-DD>

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| <lot> | <name or signature> | <link to the "Exposes" section of the source lot> |

## Exposes
One block per contract: the module, the file path from the repository root, the exact code, then the guarantees.

### <Contract name>
Module `<:module>`, file `<path/File.kt>`.
```kotlin
<exact signatures: visibility, parameter names, types, default values>
```
Guarantees:
1. <behaviour that later lots rely on>

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| <lot>-I1 | <a statement that a test can falsify> | `<TestName>` in [tests](tests.md#tests) |
