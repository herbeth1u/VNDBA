# Telemetry documentation

Purpose: index of the telemetry documents (PostHog crash reports and remote configuration): reading order and status.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Reading order
1. [00-foundation.md](00-foundation.md): rules `TEL-1` to `TEL-17`, vocabulary, modules, the consent workflow, local storage, invariants `TEL-I1` to `TEL-I13`, global parameters.
2. [LT](../specs/LT/README.md): the specification of the lot.
3. The decision records: [ADR 0014](../decisions/0014-telemetry.md) (PostHog and opt-in), [ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md) (consent flow and welcome screen), [ADR 0016](../decisions/0016-one-okhttpclient-per-library.md) (one `OkHttpClient` per library), [ADR 0032](../decisions/0032-telemetry-in-one-lot.md) (one lot, and what it changes in the first design).
4. [operations.md](operations.md): the two PostHog projects, the flags, the build on the test project, the reading of a trace, the delays, the privacy page.

The summary for the whole project is in [security and privacy](../architecture/security-and-privacy.md). The remote-configuration keys and the consent preference are in [preferences](../product/preferences.md).

## Status of the lots
The telemetry is one lot, [LT](../specs/LT/README.md). The foundation keeps the rules. The seven other documents are the first design, kept for the links: [lot-1.md](lot-1.md), [lot-2.md](lot-2.md), [lot-3.md](lot-3.md), [lot-4.md](lot-4.md), [lot-5.md](lot-5.md), [lot-6.md](lot-6.md) and [acceptance.md](acceptance.md).

## Conventions of this directory
- Every fact has one owner document. The specification cites the rule IDs of the foundation and of the project documents and does not copy them.
- Status words are the project's: Decided, Measured, Recommended, Open. A figure measured on a prototype or an emulator is marked as such.
- The specification of the lot, with its errata, is the folder `docs/specs/LT/`. The foundation is corrected in place only for the decisions of the owner.

## Open points
The open points are at the end of the [foundation](00-foundation.md#open-points) and in the README of [LT](../specs/LT/README.md#open-points).
