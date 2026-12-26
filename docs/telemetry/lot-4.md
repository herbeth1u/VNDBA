# Telemetry lot 4 (T4): withdrawal of consent, DRAIN then DROP

Purpose: specify how the SDK stops when the consent is refused or withdrawn, with no PostHog request after `reload()` returns with a refused consent, and how a consent granted again is handled in the same process.
Status: Superseded by [LT](../specs/LT/README.md) on 2026-12-26. Kept because the specifications of earlier lots link to it.

## Identification
- Needs: T3. Base: `v5`.
- Consumes: `PostHogAnalytics` and the queue folder of [lot 3](lot-3.md#exposes), `ErrorReporter.reload` and the use case of [lot 2](lot-2.md#exposes), `DRAIN_TIMEOUT_MS` and `TEL-I2`, `TEL-I10` of the [foundation](00-foundation.md).
- Exposes: the behaviour of `PostHogAnalytics.reload()` when the consent is not granted.
- Risk: medium. A plain flush, opt-out and close still sends a request 24 to 78 ms after the opt-out (measured on the JVM prototype): this is why the empty queue is awaited.

## Scope
In: the stop of the SDK, the cleanup of the queue, the behaviour of a consent granted again in the same process.
Out: capture, masking and remote configuration (unchanged). The use case that triggers the stop is the one of lot T2.

## Modules touched
`:core:logging-posthog` only. No UI change: the welcome screen and the Preferences row have no busy state, the stop runs behind `AppViewModel` and the use case.

## Rules applied
`TEL-8`, `TEL-15`, `TEL-16`, `TEL-17`; `TEL-I2`, `TEL-I10`, `TEL-I13`, `PROD-7`.

## Exposes
```kotlin
// PostHogAnalytics (lot 3), behaviour added by this lot
override suspend fun reload()
// consent not granted (read from TelemetrySettings): withContext(Dispatchers.IO) { stop() }
// Guarantee TEL-I2: on return, no PostHog request is in flight or to come, and no .event file remains.

const val DRAIN_TIMEOUT_MS = 3000
```

`reload` is `suspend` and does the blocking work on `Dispatchers.IO`: it never blocks the main thread (`TEL-I10`) and needs no check of the calling thread. The consent is already persisted by `ConsentRepository` before the use case runs: if the process dies during the DRAIN, the next start does not start the SDK.

## Specification

### The stop
1. Nothing to set: the consent is already persisted as `DENIED` and `settings.isConsentGranted()` is `false` (lot 3), so `capture` and `PhBeforeSend` already drop every event. The reporter has no consent of its own.
2. Under a lock. If the SDK is not set up in this process, go to step 6 (idempotent cleanup: a previous process may have left a queue).
3. `PostHog.flush()`.
4. Wait for the empty queue: every 25 ms, count the `*.event` files of `noBackupFilesDir/ph-queue`; leave when the count is 0, or after `DRAIN_TIMEOUT_MS`.
5. `PostHog.optOut()` then `PostHog.close()`.
6. DROP fallback: recursively delete `ph-queue` and check that no `.event` remains (otherwise an `IllegalStateException`, reported locally only).
7. Mark the SDK as not set up. The stable anonymous identifier is kept.

The stop touches only what PostHog owns. The remote-configuration cache of `:data:config` is not touched: it is data already fetched, it needs no consent to be read, and it stays after a refusal (see [lot 5](lot-5.md#local-cache)). No other preference file exists: the rest of the PostHog state lives in memory (see [Local storage](00-foundation.md#local-storage)).

### Cancellation of the stop (risk identified in lot LA)
The use case runs in the `viewModelScope` of `AppViewModel`, in the `combine` of `uiState` ([specification of LA](../specs/LA.md), `WhileSubscribed(5_000)`). Two things can cancel it in the middle of the DRAIN:
- The ViewModel is cleared, for example when the user turns the switch off and leaves the app at once (Back, or the Activity finishes). The scope is cancelled immediately.
- The UI stops collecting for more than 5 seconds. A DRAIN lasts 3 s at most (`DRAIN_TIMEOUT_MS`), so this case needs a slow `close()` or a start of the stop just before the end of a 5-second background period; unlikely, not impossible.
A cancelled stop would leave the queue neither sent nor deleted, after a refusal. The consent is already `DENIED`, so nothing new is sent, but the leftover queue stays until the next start (step 2 of the stop cleans it then).
This lot owns the consistency of its effect (decided by the owner in LA): steps 5 to 7 of the stop, the `close()`, the DROP fallback and the marking of the state run in `withContext(NonCancellable)`, so that a cancellation never leaves the SDK half stopped. The DRAIN wait of step 4 may stay cancellable, but a cancellation there must go on to the DROP and the cleanup, inside `NonCancellable`. The test `CancelDuringDrain` below proves it.

### Why wait
| Case | Result (JVM prototype) |
|---|---|
| Normal DRAIN | queue emptied in 119 ms; no request after the opt-out |
| Server cut | 3025 ms, then DROP; zero `.event`; no request after the opt-out |
| `flush`, `optOut`, `close` without waiting | one request 24 to 78 ms after the opt-out (not to reproduce) |

### Consent granted again in the same process
Not tested in the prototypes. Decision rule for this lot:
1. Write the test `ReEnable`: stop, then `reload()` with the consent granted again in the same process, then a `capture`.
2. If it succeeds (one `$exception` request, no duplicate, a single active crash handler, a single `GET /config`), `reload()` starts the SDK again directly.
3. Otherwise `reload()` does not start the SDK in this process, and the SDK starts at the next launch, when `AppViewModel` calls the use case. The screen shows no special message. The test becomes a test of the retained behaviour.

### Other behaviours
- After the stop, `capture` does nothing and a crash writes no `.event`; the previous crash handler is still called (test `CrashAfterDisable`).
- If the stop throws, the error is logged locally. The consent stays `DENIED` and nothing is sent.
- A refusal at cold start (stored `DENIED`) goes through the same path: no SDK is set up, so only the cleanup of a leftover queue runs.

## Steps
1. Add `DRAIN_TIMEOUT_MS` and the stop to `PostHogAnalytics` according to the seven steps; the empty-queue detection lists `*.event` in `ph-queue`.
2. Write `ReEnable` and decide the behaviour of `reload()` after a new grant with the rule above; record the result in the pull request and, if needed, here.
3. Tests below, then the acceptance measurement.

## Tests
JVM tests with `mockwebserver3` and a fake `TelemetrySettings` whose `isConsentGranted()` the test sets to `false` before calling `reload()`, as the persisted consent would. After `reload()` returns, the test waits 500 ms, then counts the requests received: the count must not have changed.

| Test | Scenario | Expected | Invariant |
|---|---|---|---|
| `DrainNormal` | 3 events in the queue, the relay answers 200 | queue empty in under 1 s, no request after return, zero `.event` | `TEL-I2` |
| `DrainServerCut` | the relay cuts the connection | return in 3.0 to 3.3 s, DROP, zero `.event`, no request after return | `TEL-I2` |
| `DrainNoNetwork` | the relay is stopped | same as `DrainServerCut` | `TEL-I2` |
| `MainThread` | `reload()` with a refused consent called from the main dispatcher | the blocking work runs on `Dispatchers.IO`; the main thread is never blocked | `TEL-I10` |
| `Idempotent` | `reload()` with a refused consent, twice | no exception, same state | - |
| `NeverStarted` | `reload()` with a refused consent, without a start | deletes a leftover queue, no exception | - |
| `CrashAfterDisable` | simulated crash after the stop | zero `.event`, previous handler called | `TEL-I2` |
| `ConsentFirst` | refusal, then process death before the end of the DRAIN | next start: consent `DENIED`, the SDK is not started, the leftover queue is deleted | `TEL-I1` |
| `ReEnable` | stop, start, `capture` | see the decision rule | - |
| `CancelDuringDrain` | the calling coroutine is cancelled during the wait of step 4 | the stop ends in a consistent state: SDK closed, `ph-queue` deleted, no `.event`, state marked as not set up; `CancellationException` still propagates afterwards | `TEL-I2` |

| Edge case | Expected behaviour |
|---|---|
| Queue at 1000 events | the DRAIN probably exceeds 3 s: DROP, accepted |
| Send in flight at the time of the call | awaited with the queue; at the deadline, DROP then `close()` |
| Two quick consecutive withdrawals | idempotent; the use case calls are sequential |
| `ph-queue` folder absent | queue considered empty |
| Unreadable `.event` file | counted as non-empty, deleted at the DROP |

## Acceptance criteria
- All tests pass, with the build and the guards of the repository.
- Measurement: `DrainNormal`, `DrainServerCut` and `DrainNoNetwork`, 10 runs each. Zero request after return in the 30 runs; normal DRAIN under 1 s; DROP between 3.0 and 3.3 s; zero `.event`. A difference with the reference (119 ms; 3025 ms) is reported, not adjusted.
- `ReEnable` decided and recorded in the pull request.
- `CancelDuringDrain` passes: a cancellation of the use case never leaves a half-stopped SDK or a leftover queue.
- Text search: the stop is called only from `PostHogAnalytics`, and never from a UI component or a ViewModel.

## Open points
- Whether a consent granted again in the same process restarts the SDK at once: decided by `ReEnable` in this lot.
- The real duration of a withdrawal on a mobile network is not measurable without a physical phone (`ROAD-6`); the emulator figure is indicative.
