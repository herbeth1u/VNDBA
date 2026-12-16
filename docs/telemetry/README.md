# Telemetry documentation

Purpose: index of the telemetry documents (PostHog crash reports and remote configuration): reading order and the status of each lot.
Status: draft for 5.0.0, last reviewed 2026-12-14

The code is not written yet; lots T1 to T6 are scheduled in the [roadmap](../roadmap.md).

## Reading order
1. [00-foundation.md](00-foundation.md): rules `TEL-1` to `TEL-17`, vocabulary, modules, the consent workflow, local storage, invariants `TEL-I1` to `TEL-I13`, global parameters.
2. [lot-1.md](lot-1.md) to [lot-6.md](lot-6.md): one document per lot, in order.
3. [acceptance.md](acceptance.md): cases R1 to R20, properties P1 to P5, points to confirm by measurement.
4. The decision records: [ADR 0014](../decisions/0014-telemetry.md) (PostHog and opt-in), [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md) (consent flow and welcome screen), [ADR 0016](../decisions/0016-one-okhttpclient-per-library.md) (one `OkHttpClient` per library).

The summary for the whole project is in [security and privacy](../architecture/security-and-privacy.md). The remote-configuration keys and the consent preference are in [preferences](../product/preferences.md).

## Status of the lots
On the roadmap the lots are T1 to T6 ([roadmap](../roadmap.md), [lots](../process/lots.md)). Lot N of these documents is T N. No lot is started. The specification of a lot, written from its document here, is stored in the folder `docs/specs/T<N>/` ([writing specs](../process/writing-specs.md)); a lot without a merged specification is not started (`ROAD-1`).

| Lot | Title | Document | Needs | Status |
|---|---|---|---|---|
| Foundation | Rules, modules, consent workflow, invariants | [00-foundation.md](00-foundation.md) | L0 | Drafted |
| T1 | Masking of messages and network errors | [lot-1.md](lot-1.md) | L0 | Drafted |
| T2 | Consent, welcome screen, `ErrorReporter` contract | [lot-2.md](lot-2.md) | LA, L1, L6, LL | Drafted |
| T3 | PostHog adapter, crash capture | [lot-3.md](lot-3.md) | T1, T2, L2 | Drafted |
| T4 | Withdrawal of consent | [lot-4.md](lot-4.md) | T3 | Drafted |
| T5 | Remote configuration by feature flags | [lot-5.md](lot-5.md) | T3 | Drafted |
| T6 | F-Droid delivery and trace deobfuscation | [lot-6.md](lot-6.md) | T1 to T5 | Drafted |
| Recipe | Acceptance recipe | [acceptance.md](acceptance.md) | T1 to T6 | Drafted |

## Conventions of this directory
- Every fact has one owner document. A lot document cites the rule IDs of the foundation and of the project documents and does not copy them.
- Status words are the project's: Decided, Measured, Recommended, Open. A figure measured on a prototype or an emulator is marked as such.
- The specification of a lot, with its errata, is the folder `docs/specs/T<N>/`; these documents carry the design and are corrected in place only for the decisions of the owner.

## Open points
The open points of each lot are at the end of its document. Those that cross lots are at the end of the [foundation](00-foundation.md#open-points).
