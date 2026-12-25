# ADR 0023: Expected failures are never reported, and an unexpected failure is reported once

Purpose: record how a failure reaches `ErrorReporter`, so that an expected failure never does and an unexpected failure does exactly once, whichever path it takes.
Status: Accepted (decided by the owner on 2026-12-20 in the review of pull request 170 of lot L2)
Date: 2026-12-20
Amended: 2026-12-25 (see "Amendments")

## Context
- `VndbApi` reports `Malformed` and `Unknown` to `ErrorReporter` and does not report `Offline`, `Unauthorized`, `RateLimited` and `Server`, which are normal outcomes of a network call ([ADR 0022](0022-vndb-client-in-two-support-modules.md), `L2-I14`). It rethrows the same instance.
- [ADR 0021](0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md) makes the last net report every exception that no one caught: `errorReportingExceptionHandler` and `onEachReporting` call the same `ErrorReporter`, and `:app` binds one `AppErrorReporter` for every class.
- Two paths therefore meet. A `Malformed` that reaches the last net is reported twice. An `Offline` that reaches it is reported once, although the client chose to keep it out of the reports.
- The filter lives in one class (`VndbApi`) and the last net does not know it. `:core:logging` cannot name `NetworkException`, and `:app` would have to repeat the list of expected types.

## Decision
Status: Decided (owner, 2026-12-20).
- `:core:logging` gets the marker `interface ExpectedFailure`. A failure type that the app handles as a normal outcome implements it. A failure type that does not is unexpected, so a new type is reported by default.
- `NetworkException.Offline`, `Unauthorized`, `RateLimited` and `Server` implement `ExpectedFailure`; `Malformed` and `Unknown` do not. `:core:network` gains `api(projects.core.logging)`, an edge that the matrix of `ARCH-DEP-1` allows (`:core` to `:core`); the marker is in the public supertypes, so the dependency is `api`.
- `AppErrorReporter` is the one place that decides. It ignores a throwable that is an `ExpectedFailure`, and it ignores an instance that it has already captured, in a debug build as well as in any other.
- The callers do not test the marker (amended 2026-12-25): `VndbApi` and the ViewModels give every failure that they catch to `capture`. The list of expected types is written once, on the types.
- The general rule is `ARCH-STATE-20`, in [state and ViewModels](../architecture/state-and-viewmodels.md).
- Acceptance criteria (owner): expected failures are never reported; unexpected failures are reported only once.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| An identity guard only | It stops the double report of `Malformed`, but an `Offline` that escapes is still reported, and the owner wants expected failures silent on every path |
| A filter by type in `AppErrorReporter` | The list of expected types is written twice, in `VndbApi` and in `:app`, and the two can drift apart |
| The handler of `:core:logging` skips `NetworkException` | `:core:logging` would depend on `:core:network`, and a real bug would be hidden |
| Report in the callers and remove the report from `VndbApi` | Every caller repeats the filter, and one that forgets floods the reports with `Offline` |

## Consequences
- An expected failure that escapes uncaught is silent. The missing handling shows as a failed test or a frozen screen, not as a report: a caller that can receive an expected failure turns it into UI state and has a test for it.
- A failure that wraps another is a different instance. A wrapper around a `Malformed` is reported on its own, and the identity guard does not link the two.
- `AppErrorReporter` keeps a weak set of the instances it captured. Exception types of the app must not override `equals`, or two failures would count as one.
- `:core:network` is no longer free of project dependencies (`:core:logging` is generic, pure JVM, and has no dependency on `:core:network`).
- Lot L2 pull request 5 implements it: [steps](../specs/L2/steps.md) step 8 and errata E8.

## Amendments
- 2026-12-25 (owner, review of pull request 203 of lot L6): the callers no longer test the marker. Before, `VndbApi` reported a failure only when it was not an `ExpectedFailure`, and `LoginViewModel` and `PreferencesViewModel` repeated the same test, although `AppErrorReporter` already ignores an expected failure. `RecordingErrorReporter`, the shared test double, ignores an `ExpectedFailure` too, so the tests that check that an expected failure is not reported keep their meaning. What is reported does not change.

## Evidence summary
- Not measured. The behaviour is specified by JVM tests of pull request 5 (`AppErrorReporterTest`, `NetworkExceptionTest`, `VndbApiTest`).

## Open points
- Whether a `Throwable` that reaches the last net with a cause that is an `ExpectedFailure` is reported. Not decided: no such path exists yet. To settle when the first one appears.
