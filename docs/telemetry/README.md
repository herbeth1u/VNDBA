# Telemetry documentation

Purpose: index of the telemetry documents (PostHog crash reports and remote configuration): reading order, glossary, and the status of each lot.
Status: draft for 5.0.0, last reviewed 2026-12-14

Specs translated from the French originals; the code is not written yet; lots T1-T6 are scheduled in the roadmap.

## Reading order
1. [00-foundation.md](00-foundation.md): decisions Q1 to Q23, vocabulary, cross-cutting model, invariants I1 to I12, global parameters.
2. [lot-1.md](lot-1.md) to [lot-6.md](lot-6.md): one document per lot, in order.
3. [acceptance.md](acceptance.md): the acceptance recipe (cases R1 to R15, properties P1 to P5, settings to confirm).
4. [conformance-notes.md](conformance-notes.md): every difference between these specifications and the current project rules. **Read it before starting a lot**: it says which conflicts must be decided first.
5. [ADR 0014](../decisions/0014-telemetry.md): the decision record of the telemetry choices.

The summary of the telemetry choices for the whole project is in [security and privacy](../architecture/security-and-privacy.md); the remote-configuration keys and the consent preference are in [preferences](../product/preferences.md).

## Status of the lots
The numbering of the specifications is kept. On the roadmap the lots are T1 to T6 (see [roadmap](../roadmap.md) and [lots](../process/lots.md)). No lot is started.

| Spec lot | Roadmap lot | Title | Document | Status | Conflicts to decide before it starts |
|---|---|---|---|---|---|
| Foundation | Foundation (after L0) | Shared decisions and invariants | [00-foundation.md](00-foundation.md) | Translated, not started | CN-C01, CN-C03, CN-C04, CN-C06 |
| 1 | T1 | Masking of messages and network errors | [lot-1.md](lot-1.md) | Translated, not started | CN-C05, CN-C15 |
| 2 | T2 | Consent contracts and screens | [lot-2.md](lot-2.md) | Translated, not started | CN-C02, CN-C06, CN-C07, CN-C14 |
| 3 | T3 | PostHog adapter, crash | [lot-3.md](lot-3.md) | Translated, not started | CN-C01, CN-C04, CN-C05, CN-C13 |
| 4 | T4 | Withdrawal of consent | [lot-4.md](lot-4.md) | Translated, not started | CN-C05 |
| 5 | T5 | Remote config | [lot-5.md](lot-5.md) | Translated, not started | CN-C01, CN-C03, CN-C05 |
| 6 | T6 | F-Droid delivery, backup, R8, device recipe | [lot-6.md](lot-6.md) | Translated, not started | CN-C08, CN-C09, CN-C10, CN-C12 |
| Recipe | Recipe | Acceptance recipe, invariants I1 to I12 | [acceptance.md](acceptance.md) | Translated, not started | CN-C09 |

"Translated" means that the original specification is in this directory; it does not mean that the lot is specified in the sense of rule `ROAD-1` (a lot that is not specified is not started). The conflicts column lists the decisions that are still needed before the lot can be specified and started.

## Glossary
The full vocabulary of the telemetry is in the [foundation](00-foundation.md#vocabulary). The terms below are the ones needed to read this directory.

| Term | Meaning |
|---|---|
| Spec lot / roadmap lot | "Lot N" of the telemetry specifications is the roadmap lot T N. The word "lot" alone in these documents means a spec lot. |
| `Qn` | A decision of the decision register of the [foundation](00-foundation.md#decision-register). A decision marked proposal is not validated. |
| Proposal | Status word of the original: written, not validated. It matches `Recommended` in the status vocabulary of the project. |
| `I1` to `I12` | The invariants of the [foundation](00-foundation.md#invariants), proved by the cases R1 to R15 of the [acceptance recipe](acceptance.md). |
| `R1` to `R15`, `P1` to `P5` | Cases and random-input properties of the acceptance recipe. |
| `CN-V` / `CN-C` | An update applied during the translation / a conflict left open, in [conformance notes](conformance-notes.md). |
| DRAIN / DROP | The two ways to empty the event queue when consent is withdrawn (lot 4). |
| Plan IDs (A6, G7, ...) | Decision IDs of the project plan quoted in the conformance notes next to the repository rule that states the same decision. |

## Conventions of this directory
- Structure, numbering and IDs are those of the originals. The `##` sections of every file match the source one by one; the "Open points" of each file are a `###` subsection of its last section.
- A "Conformance" line (blockquote) marks a place where a [conformance note](conformance-notes.md) applies. The text above it is the translation of the original, unchanged.
- Every specification file ends with "Corrections made", empty at this stage: one line per correction (what, why, evidence, lots impacted) is added during the lot.

## Open points
- **"References" tabs and the "Index" of the originals were not provided.** The lot documents refer to a "References" tab (corpus of 25 masking cases, texts and string keys of the consent screens, skeletons of `PhContext` and `PhPrefs`, reference values, the inventory of `PRIVACY.md`, the list of the user's prerequisites) and to an "Index" document. The translated files contain the main text of each document only. These contents are needed before lots 1, 2, 3 and 6 are started.
- The location of the operating procedure `docs/telemetry.md` (lot 6), which shares its stem with this directory: to decide (see [conformance notes](conformance-notes.md), CN-V06 and CN-C11).
- All measurements of the originals were taken on PostHog core 7.4.3 and must be replayed on 7.4.4 (CN-V02).
