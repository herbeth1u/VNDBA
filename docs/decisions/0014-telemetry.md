# ADR 0014: Telemetry: PostHog Cloud EU through the core artifact behind a wrapper, opt-in only

Purpose: record the choice of the telemetry back end and its principles: PostHog Cloud EU, core artifact behind a project wrapper, opt-in only, public project token, remote configuration by one feature flag per property, other crash reporters dropped.
Status: Accepted. Amended by [0032](0032-telemetry-in-one-lot.md)
Date: 2026-12-14

## Context
- VNDBA needs to know when the app crashes and to set a few parameters remotely, at zero cost and without hosting a server. An earlier plan (Cloudflare Worker and D1) was abandoned.
- The app is distributed through F-Droid only (`DEPS-2`, [ADR 0010](0010-fdroid-distribution.md)): the F-Droid scanner must report nothing, and the build must stay reproducible.
- `com.posthog:posthog-android` is flagged by the scanner. The core artifact `com.posthog:posthog` is not.
- `:core` holds generic code only (`ARCH-DEP-3`, [ADR 0002](0002-core-generic-support-root-session-and-stats.md)).
- Startup never blocks on preferences or remote configuration (`PROD-7`).
- The design is in [docs/telemetry](../telemetry/README.md).

## Decision
- The back end is PostHog Cloud, EU region, free plan without a credit card. VNDBA reports to one project, the production project, from a release build only: a debug build sends nothing (no crash autocapture, no non-fatal error), a release build enables everything. A second project, the test project, is used only by an independent shell app that is never shipped. Decided.
- The dependency is the core artifact `com.posthog:posthog` 7.4.4, behind a project wrapper. `com.posthog:posthog-android` is never used (`DEPS-8`). Decided.
- Telemetry is opt-in only, off by default: nothing is initialised or sent without an explicit agreement, and the user can withdraw it in Settings, Preferences (`SEC-10`, `PROD-6`). The consent flow is in [ADR 0015](0015-consent-flow-and-welcome-screen.md). Decided.
- The PostHog project token (`phc_...`) is public by design: it is one constant in the source, the same for every build type, so that F-Droid builds include it and stay reproducible. It is not copied into documentation (`SEC-2`). Decided.
- The remote configuration is carried by PostHog feature flags, one flag per property, all read in one request. A flag has one property and its format never changes: there is no schema version and no flag that groups several properties. Every property has a local default (`PREF-1`, `PROD-7`). The project caches every fetched value in a DataStore of `:data:config`, one independent key per property, read without consent and never cleared by a refusal. Decided.
- Raw exception messages are kept for diagnosis, with defensive masking only and no custom exception. There is no custom crash handler. Decided.
- Obfuscation stays mandatory (R8 defaults, `mapping.txt` kept for every release). Decided.
- PostHog has its own `OkHttpClient` ([ADR 0016](0016-one-okhttpclient-per-library.md)). Decided.
- A stable random anonymous identifier, generated once and stored in DataStore, is given to PostHog. It is not erased when the consent is refused. Decided.
- The code is organised as: contracts and bricks in `:core:logging`, the PostHog adapter in `:core:logging-posthog`, the consent in `:data:consent`, the identifier in `:data:telemetry`, the remote configuration in `:data:config`, the dispatch in `:domain:telemetry`, the welcome screen in `:feature:welcome`. Decided.
- Sentry, GlitchTip and ACRA are dropped, with no further re-evaluation. Decided.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| `com.posthog:posthog-android` | Flagged by the F-Droid scanner (1 source problem and 3 APK references on 4.3.3); a reviewer judged it non-free. Never a dependency |
| Sentry | Dropped by the project owner; the back end is PostHog |
| GlitchTip | Dropped by the project owner |
| ACRA | Dropped; it needs a server to receive reports |
| Cloudflare Worker and D1 | Abandoned; PostHog Cloud replaces it at no cost |
| Local copy of the sources of `posthog-android` | The core artifact plus project code is enough |
| One JSON payload `vndba-config` with a schema version | A schema version has no meaning for a remote value that never changes format; one flag per property is simpler and each one can fail alone |
| A canary build variant with a "trigger a crash" item | Rejected by the owner: no extra variant. Tests use the debug build, local release builds or an independent shell app |
| `-dontobfuscate` to read traces without a mapping | Rejected: obfuscation is mandatory; traces are read with the `mapping.txt` of the release |
| Persisting the PostHog preferences (SDK keys, flag cache) | Only the anonymous identifier needs to survive the process; it is supplied by the project, and the SDK default (in memory) keeps the rest. The flags are cached by the project itself in `:data:config` rather than by the SDK, so that they stay readable without consent |
| The reporter keeps its own local consent, sample rate and identifier | Several sources of truth. The reporter reads one `TelemetrySettings` interface (`:core:logging`), implemented by `AppTelemetrySettings` in `:domain:telemetry` |
| A separate test project reached by a build variant | Rejected by the owner: one project for VNDBA; the test project serves the independent shell app only |

## Consequences
- Anything specific to VNDBA (flag keys, defaults, event names) lives in `:data:config` and never in `:core` (`ARCH-DEP-3`).
- A PostHog version change replays the tests of lots T3 to T5, because the wrapper uses two `@PostHogInternal` members.
- T6 adds the guards: the scanner in APK mode (`FDR-5`, `QUAL-9`), `posthog-android` absent from the release tree, the version pin, no `-dontobfuscate`.
- A user who does not consent sends nothing and fetches nothing: the remote configuration is fetched only after the consent. The values already fetched stay in a DataStore cache of `:data:config`, read without consent and never cleared by a refusal, and the local defaults apply where nothing was ever fetched.
- The anonymous identifier is stable across launches, so counts of affected users are meaningful.
- Risk accepted: the F-Droid reviewers' decision on the core alone is not known; no anti-feature is declared in advance ([ADR 0010](0010-fdroid-distribution.md)).

## Evidence summary
- Measured (prototypes on the JVM with a local relay and a PostHog test project, process death simulated; not on a physical device, not on VNDBA code): the scanner reported nothing on the core in source, release APK and R8 APK, and 1 plus 3 problems on `posthog-android` 4.3.3; Exodus found 0 trackers in the core; a crash event was recovered 18 times out of 18 at relaunch with a `flush()` at startup; the DRAIN took 119 ms normally and 3025 ms when the server was cut.
- Measured: the F-Droid scanner 2.4.6 found nothing on the full project stack, PostHog core included ([ADR 0010](0010-fdroid-distribution.md)).
- Measured: the 7.4.4 core compiles with the `PostHogConfig` API used here; its transitive list is gson 2.10.1 and okio 3.11.0 ([ADR 0008](0008-one-http-stack.md)). `PostHogConfig.httpClient` and `persistOptOut` exist in 7.4.4, and only the in-memory preferences ship in the core (read from the 7.4.4 jar).
- Quotas of the free plan read in the test project: product analytics 1 M, feature flags 1 M, error tracking 100 K events per month.
- Not tested: the upload through the PostHog client on OkHttp 5.5.1 (gate G4, lot T3); any behaviour on a physical device (none is available); the behaviour at the quota limits.

## Open points
- Acceptance of the core alone by the F-Droid reviewers, and any anti-feature: lot T6.
- Whether PostHog can deobfuscate Android traces with an uploaded mapping, and at what dependency cost: lot T6.
- Whether a debug build still sends non-fatal errors given to `capture`: answered by the owner on 2026-12-16 (lot LA, [ADR 0020](0020-startup-reactions-in-the-app-view-model.md)): no. `AppErrorReporter` logs locally in a debug build and gives the error to no `Analytics` backend, so that debugging does not spend the PostHog quota. `TEL-1` and `TEL-I9` are aligned (a debug build sends nothing, and `autoCapture = false` stays).
