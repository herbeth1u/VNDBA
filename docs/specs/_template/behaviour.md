# Lot <id> - Behaviour
Purpose: state what the lot does, with every value, order and bound the implementation needs.
Status: <draft | validated by the owner>, last reviewed <YYYY-MM-DD>

## Behaviour
<Flows and screens, in order. For a screen: destination, fields, exact English labels, actions, content descriptions, and its images from `images/` (SPEC-18). Product facts are linked to their owner document, never copied. For each element that floats over content: glass or not, with the reason (SPEC-20). For each address of VNDB that shows the same content: opens in the app or not, with the reason (SPEC-21).>

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| <NAME> | <value> | <unit> | <meaning> | <constant and file, preference key, or remote key> |

<The parameters that stay constants, each with the reason why it is not a remote key (SPEC-16).>

## States
| State | Behaviour |
|---|---|
| Loading | <shimmer or `LoadingBar`, with the reason (SPEC-19), then the behaviour, or Not applicable: reason> |
| Empty | <behaviour, or Not applicable: reason> |
| Error | <behaviour, or Not applicable: reason> |
| Offline | <behaviour, or Not applicable: reason> |
| Read-only | <behaviour, or Not applicable: reason> |
| First run | <behaviour, or Not applicable: reason> |

## Data and API
<Field sets, filters, caches, error mapping. For a migration: a table "item / before / after / unexpected form". Write Not applicable: reason when the lot touches neither data nor API.>

## Specification
### <Algorithm or rule>
1. <step, in order, with exact thresholds and the bound stated as inclusive or exclusive>

```
<pseudo-code for every step that has a branch>
```
