# ADR 0014: Telemetry: PostHog Cloud EU through the core artifact behind a wrapper, opt-in only

Purpose: record the choice of the telemetry back end and its principles: PostHog Cloud EU, core artifact behind a project wrapper, opt-in only, public project token, remote configuration by a feature flag, other crash reporters dropped.
Status: Accepted
Date: 2026-12-14

## Context
- VNDBA needs to know when the app crashes and to set a few parameters remotely, at zero cost and without hosting a server. The former plan (Cloudflare Worker + D1) is obsolete.
- The app is distributed through F-Droid only (`DEPS-2`, [ADR 0010](0010-fdroid-distribution.md)): the F-Droid scanner must report nothing, and the build must stay reproducible.
- `com.posthog:posthog-android` is flagged by the scanner. The core artifact `com.posthog:posthog` is not.
- `:core` holds generic code only (`ARCH-DEP-3`, [ADR 0002](0002-core-generic-support-root-session-and-stats.md)). The project has one HTTP stack ([ADR 0008](0008-one-http-stack.md)).
- The specifications of the six telemetry lots are in [docs/telemetry](../telemetry/README.md). Where they differ from the project rules, the differences are in [conformance notes](../telemetry/conformance-notes.md).

## Decision
- The back end is PostHog Cloud, EU region, free plan without a credit card. The production project is distinct from the test project. Decided.
- The dependency is the core artifact `com.posthog:posthog` 7.4.4, behind a custom wrapper. `com.posthog:posthog-android` is never used (`DEPS-8`). Decided.
- Telemetry is opt-in only, off by default: nothing is initialised or sent without an explicit agreement, and the user can withdraw it in Settings, Preferences (`SEC-10`, `PROD-6`). Decided.
- The PostHog project token (`phc_...`) is public by design: it is committed as a constant in the source so that F-Droid builds include it and stay reproducible. It is not copied into documentation (`SEC-2`). Decided.
- The remote configuration is carried by a PostHog feature flag named `vndba-config`. Every key has a local default and nothing blocks startup (`PREF-1`, `PROD-7`). Decided.
- Sentry, GlitchTip and ACRA are dropped, with no further re-evaluation. Decided.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| `com.posthog:posthog-android` | Flagged by the F-Droid scanner (1 source problem and 3 APK references on 4.3.3); a reviewer judged it non-free. Never a dependency |
| Sentry | Dropped by the project owner; the back end is PostHog |
| GlitchTip | Dropped by the project owner |
| ACRA | Dropped; it needs a server to receive reports |
| Cloudflare Worker + D1 (former plan) | Obsolete; PostHog Cloud replaces it at no cost |
| Local copy of the sources of `posthog-android` | Rejected in the specifications (decision Q3): the core artifact plus project code is enough |

## Consequences
- The telemetry code is a wrapper: contracts and generic bricks in `:core:logging`, the PostHog adapter in `:core:logging-posthog`. Anything specific to VNDBA (remote-config keys, the flag name `vndba-config`) must live in a `:data` module (`ARCH-DEP-3`; conflict CN-C01).
- Every PostHog version change replays the tests of lots 3 to 5, because two PostHog interfaces used by the wrapper are `@PostHogInternal`.
- Lot 6 must add the guards: the scanner in CI (APK mode, see `FDR-5` and `QUAL-9`), a test that `posthog-android` is absent from the release tree, and a test that pins the version.
- A user who does not consent always uses the local defaults: the remote configuration is read only after consent.
- Risk accepted: the F-Droid reviewers' decision on the core alone is not known; no anti-feature is declared in advance ([ADR 0010](0010-fdroid-distribution.md)).

## Evidence summary
- Measured (prototypes on Robolectric/JVM with a local relay and a PostHog test project, process death simulated; not on a real device, not on VNDBA code; PostHog core 7.4.3): the scanner reported 0 problems on the core in source, release APK and R8 APK, and 1 + 3 on `posthog-android` 4.3.3; Exodus found 0 trackers for the core; a crash event was recovered 18 times out of 18 at relaunch with a `flush()` at startup; the DRAIN took 119 ms normally and 3025 ms when the server was cut.
- Measured: the F-Droid scanner 2.4.6 found nothing on the full project stack, PostHog core included (see [ADR 0010](0010-fdroid-distribution.md)). Compilation of 7.4.4 with the same `PostHogConfig` API as 7.4.3 and the same transitive list (gson 2.10.1, okio 3.11.0) is recorded in [ADR 0008](0008-one-http-stack.md).
- Quotas of the free plan read in the test project: Product analytics 1 M, Feature flags 1 M, Error tracking 100 K events per month.
- Not tested: the measurements on 7.4.4; the upload under OkHttp 5.5.1 (gate G4); any behaviour on a real device; the behaviour at the quota limits.

## Open points
- The conflicts between the telemetry specifications and the project rules, each with a proposed resolution and the lot it blocks: [conformance notes](../telemetry/conformance-notes.md) (CN-C01 to CN-C15). They include the module placement of the remote configuration, the startup rule for the consent read, the `genres` key, the OkHttp 5.5.1 upload (gate G4), the R8 and trace-deobfuscation rule, and the real-device recipe when no phone is available.
- The `canary` variant, the throttling values, the refresh at every cold start and the modules of the wrapper are proposals in the specifications, not decided here.
- Acceptance by the F-Droid reviewers of the core alone, and any anti-feature: lot 6.
- Consent screen wording and the consent preference: [preferences](../product/preferences.md) and lot T2.
