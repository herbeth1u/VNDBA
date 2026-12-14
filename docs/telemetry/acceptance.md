# Telemetry acceptance recipe

Purpose: give the cross-cutting test plan of the PostHog telemetry: recipe cases R1 to R15, properties P1 to P5 on random inputs, and the settings still to confirm by measurement. The invariants I1 to I12 are defined in the [foundation](00-foundation.md#invariants).
Status: draft for 5.0.0, last reviewed 2026-12-14

Translation of the French "Recette" specification. On the roadmap this is the acceptance recipe, run just before L16.

## In brief

Cross-cutting test plan of the PostHog telemetry. It refers to the lot docs and redefines nothing: each case names the lot that specifies it and the invariant of the foundation that it proves. To be played lot by lot as merges happen, then in full after lot 6.

## Recipe order

1. Lots 1 and 2: unit and Compose tests, without network.
2. Lot 3: integration (Robolectric + `MockWebServer`); cases R1 to R7.
3. Lot 4: withdrawal; cases R8 and R9.
4. Lot 5: remote config; cases R10 and R11.
5. Lot 6: delivery; cases R12 to R15, then the recipe on a real device.
6. End: properties on random inputs, then a global text search (no `com.posthog.android` import, no personal `phx_` key, no committed VNDB token, password or keystore; `phc_` is allowed: the project token is public and versioned).

> Conformance: a real device is not available (CN-C09).

## Recipe cases

| Id | Case | Expected behaviour | Lot | Invariant |
| --- | --- | --- | --- | --- |
| R1 | First launch, consent `UNKNOWN` | dialog shown after the welcome; 0 PostHog requests, 0 `ph-*` file | 2, 3 | I1 |
| R2 | Accept | 1 `GET /config`; a captured error arrives in 1 gzip `POST` | 2, 3 | I4 |
| R3 | Decline | persisted `DENIED`; 0 requests, including after relaunch | 2, 3 | I1 |
| R4 | Crash after agreement | fatal `$exception` received at relaunch, only 1, same `distinct_id` | 3 | I5 |
| R5 | Crash without network, then network | received once | 3 | I5 |
| R6 | Exception containing e-mail, token, URL with identifier, JSON | nothing sensitive in the received event (cause chain included) | 1, 3 | I3, I7 |
| R7 | 30 identical non-fatal errors | 2 sent; a crash always passes | 1, 3 | Q15 |
| R8 | Withdraw consent | DRAIN in < 1 s if the network answers; otherwise DROP at 3 s; 0 requests after return; 0 `.event` | 4 | I2, I10 |
| R9 | Grant consent again | `ReEnable` behaviour retained in lot 4 | 4 | I1 |
| R10 | Change the remote config payload | new value read at the next cold start | 5 | I8 |
| R11 | Offline, flag absent or payload unreadable | default values or last known values, no crash | 5 | I8 |
| R12 | Build with an empty token (tests, forks) | no dialog, no setting, 0 requests | 6 | I1 |
| R13 | F-Droid scanner | 0 problems source, release, R8 | 6 | I6 |
| R14 | Restore of a backup | no `ph-*.xml` restored | 6 | I11 |
| R15 | "Exception autocapture" disabled in the test project | no more crashes received after reload of `/config`; re-enabling restores them | 6 | Q19 |

### Invariants proved by the cases

Copied from the [foundation](00-foundation.md#invariants), where they are authoritative, so that the numbering is visible next to the cases.

| Id | Invariant (always true) | Tested by |
| --- | --- | --- |
| I1 | As long as consent is not `GRANTED`, `PostHog.setup` is not called: no PostHog network call, no `ph-*` file, no queue. | Lot 3 |
| I2 | After `Tracking.disable()` returns, no PostHog request is issued and the queue is empty (zero `.event`). | Lot 4 |
| I3 | Every exception message goes through `PhScrub.message` before leaving the device (`beforeSend`, the whole cause chain). | Lots 1 and 3 |
| I4 | The only events emitted are `$exception`; never `identify`, `$feature_flag_called` or screen capture. | Lot 3 |
| I5 | A crash produces exactly 1 fatal `$exception`, written to disk before the process dies and sent at the latest at the next launch if consent is `GRANTED`. | Lot 3 |
| I6 | The dependency graph contains neither `posthog-android` nor `.so`, and `fdroid scanner` reports 0 problems (source, release APK, R8 APK). | Lot 6 |
| I7 | No VNDB token, device name, VNDB account identifier or HTTP request/response body is sent. | Lots 1 and 3 |
| I8 | The remote config never has a blocking effect: absent, invalid or offline, the local default values apply. | Lot 5 |
| I9 | Debug builds never initialise PostHog. | Lot 3 |
| I10 | `Tracking.disable()` never runs on the main thread (it throws if called there). | Lot 4 |
| I11 | The `ph-*.xml` files are excluded from the Android backup. | Lot 6 |
| I12 | The remote config keys contain no secret (the payload is public for anyone who extracts the token from the APK). | Lot 5 |

## Properties on random inputs

500 draws each, fixed seed recorded in the test.

| Property | Inputs | Must always be true | Lot |
| --- | --- | --- | --- |
| P1 | Random strings with e-mails, tokens, JWTs, URLs with credentials, JSON inserted | `message` is idempotent; the length is ≤ `maxChars`; no inserted sensitive value appears (outside the residual leak classes listed in [lot 1](lot-1.md)) | 1 |
| P2 | Random sequences of events (fingerprints, fatals, sampling rates) | accepted non-fatals ≤ `maxPerProcess` and ≤ `maxPerFingerprint` per fingerprint; a fatal is always accepted | 1 |
| P3 | Random JSON payloads (wrong types, nested, very long, `NaN`) | `parse` never throws; values within [0, 1] and [50, 1000] | 5 |
| P4 | Random `Map` and `List` of scalars | identical `PhPrefs` round trip after relaunch; `getAll()` without internal keys | 3 |
| P5 | Random sequences of accept, decline, close, toggle, relaunch (model) | `setup` is never called outside `GRANTED`; after a decline, 0 requests | 2, 3, 4 |

## Real-device recipe and settings to confirm by measurement

The real-device recipe list is in [lot 6](lot-6.md) (Tests section). This table lists what was **not** measured in the prototypes (all on Robolectric/JVM, process death simulated) or remains a proposal.

| Setting or point | Lot | Correction lever |
| --- | --- | --- |
| Crash and SIGKILL on a real device | 6 | if a crash is not recovered, review the startup `flush()` |
| Duration of `enable()` on a real device (synchronous or background) | 3, 6 | switch to synchronous if < 50 ms |
| `PhThrottle` values (10 per process, 2 per fingerprint) | 1, 3 | adjust after observing the real volumes |
| Re-activation in the same process | 4 | fallback: takes effect at restart |
| Real duration of the withdrawal on a mobile network | 4, 6 | reduce or increase `DRAIN_TIMEOUT_MS` |
| Propagation of `/config` (5 min cache) and stop by "Exception autocapture" | 6 | document the delay in `docs/telemetry.md` |
| Behaviour at the free-quota limits | 6 | add a monthly monitoring |
| Server setting "Discard client IP data" | 6 | reword the IP sentence of the dialog |
| Current Android backup policy of the app | 6 | explicit exclusion if it is active |
| F-Droid acceptance of the core alone, anti-features | 6 | depends on the F-Droid answer |
| Stability of the `@PostHogInternal` interfaces | 3 to 5 | pinned version, tests replayed at each upgrade |
| Exact signature of `captureException` in 7.4.4 | 3 | fallback to `capture("$exception", …)` |
| Exact regexes of `PhScrub` against the prototype | 1 | prototype corpus replayed |
| Refresh of the remote config at every start (Q17) | 5 | add a throttling if the quota is a concern |
| Token for F-Droid builds (Q22, decided: public and versioned) | 6 | no action: the public token is included in all builds |
| `canary` variant (Q23) | 6 | another way to cause a real crash |

### Open points

Ambiguities and gaps of the original, copied without resolution:

- The reference text says "exact signature of `captureException` in 7.4.3"; the version is updated to 7.4.4 here (CN-V02), but the signature was never read on 7.4.4.
- The seeds, and the exact random generators of the properties P1 to P5, are not specified ("fixed seed recorded in the test").
- The cases R1 to R15 refer to "the welcome" (R1); what it is is not specified (see [lot 2](lot-2.md)).
