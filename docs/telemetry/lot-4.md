# Telemetry lot 4: withdrawal of consent: DRAIN then DROP fallback

Purpose: specify how the SDK is stopped when the user withdraws consent, without any PostHog request after `Tracking.disable()` returns, and how consent is granted again in the same process.
Status: draft for 5.0.0, last reviewed 2026-12-14

Translation of the French "Lot 4" specification. See the [foundation](00-foundation.md) for the shared decisions, vocabulary and invariants. On the roadmap this lot is T4.

## In brief

Goal: when the user withdraws consent, stop the SDK without losing what can be sent quickly, and without any PostHog request leaving after `Tracking.disable()` returns (I2). **DRAIN with DROP fallback** method (Q7): the queue is sent, and if it is not empty after 3 s it is deleted. This lot also delivers the local data erased and the re-activation in the same process. Unchanged: capture, masking, remote config.

## Position

- **Branch**: `telemetry/lot-4-withdrawal`.
- **Depends on**: lot 3 merged.
- **Unblocks**: lot 6 (end-to-end recipe). Lot 5 is independent, but must be merged after this one if both touch `Tracking`.
- **Risk**: medium. A plain `flush` → `optOut` → `close` still sends 1 request 24-78 ms after the opt-out (measured): this is why the empty queue is awaited.

> Conformance: the roadmap says T4 needs L1 and L2 and does not mention lot 3 (CN-C05).

## Consumes

| Source lot | Contract | Section |
| --- | --- | --- |
| Lot 3 | `Tracking` (`enable`, `isEnabled`), `PostHogErrorReporter`, queue folder `noBackupFilesDir/ph-queue`, `PhPrefs` (`ph-<token>`) | [Lot 3, "Exposes"](lot-3.md#exposes) |
| Lot 2 | `ConsentState.set`, `ErrorReporter.setConsent`, `ConsentUiState.busy` | [Lot 2, "Exposes"](lot-2.md#exposes) |
| Foundation | `DRAIN_TIMEOUT_MS`, I2, I10, Q7 | [Foundation, "Global parameters"](00-foundation.md#global-parameters) |

## Exposes

```kotlin
// internal class Tracking (module :core:logging-posthog), additions of this lot
fun disable()    // blocking, never on the main thread (I10); idempotent; at the end isEnabled == false
                 // Guarantee I2: on return, 0 PostHog request in flight or to come; 0 .event file; ph-<token> preferences deleted
const val DRAIN_TIMEOUT_MS = 3000

// PostHogErrorReporter.setConsent(false): state.set(false) THEN withContext(Dispatchers.IO) { tracking.disable() }
// PostHogErrorReporter.setConsent(true):  state.set(true) THEN enable() (re-activation, see Specification)
```

`disable()` called on the main thread throws `IllegalStateException`. Consent is **persisted before** the stop: if the process dies during the DRAIN, the next start does not restart the SDK.

## Specification

### `Tracking.disable()`

1. If the call comes from the main thread (`Looper.myLooper() == Looper.getMainLooper()`) → `IllegalStateException`.
2. Under a lock. If the SDK is not active in this process, go directly to step 7 (idempotent cleanup).
3. `PostHog.flush()`.
4. Wait for the queue to be empty: every 25 ms, count the `*.event` files of `noBackupFilesDir/ph-queue`; exit when the count is 0, or after `DRAIN_TIMEOUT_MS` (3000 ms).
5. `PostHog.optOut()` then `PostHog.close()`.
6. **DROP fallback**: if the queue was not empty at the deadline, recursively delete `ph-queue` and check that no `.event` remains (otherwise `IllegalStateException`, local report only).
7. Delete the preference file `ph-<token>` (anonymous identifier, `deviceId`, cached flags). **Proposal**: the withdrawal erases the local identity; the remote config restarts from its default values (lot 5).
8. Mark `isEnabled = false`.

### Why wait (measured values)

| Case | Result |
| --- | --- |
| Normal DRAIN | queue emptied in 119 ms; 0 requests after the opt-out |
| Server cut | 3025 ms then DROP; 0 `.event`; 0 requests after the opt-out |
| `flush` → `optOut` → `close` without waiting | 1 request 24-78 ms after the opt-out (not to be reproduced) |

### Re-activation in the same process

Not tested in the prototypes. Decision rule for this lot:

1. Write the `ReEnable` test: `disable()`, then `enable()` in the same process, then a `capture`.
2. If this test succeeds (1 `$exception` request, 0 duplicate, a single active crash handler, 1 single `GET /config`), `setConsent(true)` calls `enable()` directly.
3. Otherwise, `setConsent(true)` persists `GRANTED` and the SDK starts at the next launch (`startIfAllowed`). The screen shows no special message. The test becomes a test of the retained behaviour.

### Other behaviours

- After `disable()`, `capture` does nothing and a crash writes no `.event`; the previous handler is still called (test `CrashAfterDisable`).
- `setConsent` runs on `Dispatchers.IO`: the switch of lot 2 is `busy` for at most ≈ 3.1 s.
- If `disable()` throws an exception: the error is logged locally (`Log`), consent stays `DENIED`, no event is sent.

## Steps

1. Add `DRAIN_TIMEOUT_MS` and `Tracking.disable()` according to the 8 steps of the Specification; the empty-queue detection lists `*.event` in `ph-queue`.
2. Wire `PostHogErrorReporter.setConsent(false)`: `state.set(false)`, then `disable()` on `Dispatchers.IO`.
3. Write `ReEnable` and decide the behaviour of `setConsent(true)` according to the decision rule; record the result in the PR.
4. Wire the `busy` state of lot 2 to the duration of `setConsent` (no contract change expected: verify).
5. Tests (below), then replay the acceptance measurement.
6. Update the [README](README.md) and, if `ReEnable` failed, the "Specification" section of this doc (retained behaviour) and the Decision register of the [foundation](00-foundation.md).

## Tests

Robolectric + `MockWebServer`. After `disable()` returns, the test **waits 500 ms** then counts the requests received: the count must not have changed.

| Test | Scenario | Expected | Invariant |
| --- | --- | --- | --- |
| `DrainNormal` | 3 events in the queue, relay answers 200 | queue empty < 1 s, 0 requests after return, 0 `.event` | I2 |
| `DrainServerCut` | relay cuts the connection | return in 3.0 to 3.3 s, DROP, 0 `.event`, 0 requests after return | I2, I11 |
| `DrainNoNetwork` | relay stopped | same as `DrainServerCut` | I2 |
| `MainThread` | `disable()` from the main thread | `IllegalStateException` | I10 |
| `Idempotent` | `disable()` twice | no exception, same state | - |
| `NeverEnabled` | `disable()` without `enable()` | deletes any files, no exception | - |
| `PrefsDeleted` | after `disable()` | `ph-<token>.xml` absent | - |
| `CrashAfterDisable` | simulated crash after `disable()` | 0 `.event`, previous handler called | I2 |
| `ConsentFirst` | refusal then process death before the end of the DRAIN | consent `DENIED` persisted, no restart of the SDK | I1 |
| `ReEnable` | `disable()`, `enable()`, `capture` | see decision rule | - |

| Edge case | Expected behaviour |
| --- | --- |
| Queue at 1000 events | the DRAIN probably exceeds 3 s: DROP, accepted |
| Send in flight at the time of the call | awaited with the queue; at the deadline, DROP then `close()` |
| Two quick consecutive withdrawals (UI) | the second is ignored by `busy`; otherwise idempotent |
| `ph-queue` folder absent | queue considered empty |
| Unreadable `.event` file | counted as non-empty, deleted at the DROP |

## Acceptance measurement and criteria

**Measurement to replay** (outside the repository, results copied into the PR): `DrainNormal`, `DrainServerCut` and `DrainNoNetwork`, 10 repetitions each. Reference: 119 ms for the normal DRAIN; 3025 ms for the cut; 0 requests after the opt-out; 0 `.event`. The third case of the prototypes is not named in the reports: `DrainNoNetwork` is the closest equivalent. A duration difference is reported, not adjusted.

Criteria:

- All tests green; build, lint and tests of the repository green.
- 0 requests after return in the 30 runs of the measurement.
- Normal DRAIN duration < 1 s; DROP duration between 3.0 and 3.3 s.
- `ReEnable` decided and recorded in the PR.
- Text search: `disable()` is called only from `PostHogErrorReporter` and never from a UI component.

## Corrections made

No correction made so far. One line per correction: what, why, evidence, lots impacted.

### Open points

Ambiguities and gaps of the original, copied without resolution:

- Re-activation in the same process (`ReEnable`) was not tested; the lot decides it with the rule above.
- Erasing the local identity at withdrawal is a **proposal**.
- The third measurement case of the prototypes is not named in the reports; `DrainNoNetwork` is "the closest equivalent".
- The real duration of the withdrawal on a mobile network is measured in lot 6 (see the [acceptance recipe](acceptance.md)).
