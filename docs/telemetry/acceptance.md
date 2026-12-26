# Telemetry acceptance recipe

Purpose: give the cross-cutting test plan of the telemetry: recipe cases R1 to R20, properties P1 to P5 on random inputs, and the points still to confirm by measurement.
Status: Superseded by [LT](../specs/LT/README.md) on 2026-12-26. Kept because the specifications of earlier lots link to it.

The recipe is run just before L16. It redefines nothing: each case names the lot that specifies it and the invariant of the [foundation](00-foundation.md#invariants) that it proves. It is played lot by lot as lots merge, then in full after lot 6. It runs on the JVM and on an emulator (`TEL-14`, `ROAD-6`).

## Recipe order
1. Lots 1 and 2: unit and Compose tests, without network; case R20.
2. Lot 3: integration with a local relay; cases R1 to R7.
3. Lot 4: withdrawal; cases R8 and R9.
4. Lot 5: remote configuration; cases R10, R11 and R19.
5. Lot 6: delivery; cases R12 to R15, then the emulator recipe of [lot 6](lot-6.md#tests).
6. End: the properties on random inputs, then a global text search: no `com.posthog.android` import, no personal `phx_` key, no committed VNDB token, password or keystore. `phc_` is allowed: the project token is public.

## Recipe cases
| ID | Case | Expected behaviour | Lot | Invariant |
|---|---|---|---|---|
| R1 | First launch, consent `UNKNOWN` | the welcome screen is shown; no PostHog request, no queue folder | 2, 3 | `TEL-I1` |
| R2 | Accept on the welcome screen | one `GET /config`; a captured error arrives in one gzip `POST` | 2, 3 | `TEL-I4` |
| R3 | Decline | `DENIED` persisted; no request, also after a relaunch | 2, 3 | `TEL-I1` |
| R4 | Crash after agreement | the fatal `$exception` is received at the relaunch, only one | 3 | `TEL-I5` |
| R5 | Crash without network, then network | received once | 3 | `TEL-I5` |
| R6 | Exception holding an e-mail, a token, a URL with an identifier, JSON | nothing sensitive in the received event, cause chain included | 1, 3 | `TEL-I3`, `TEL-I7` |
| R7 | 30 identical non-fatal errors | 2 sent; a crash always passes | 1, 3 | `TEL-12` |
| R8 | Withdraw the consent in Preferences | DRAIN in under 1 s if the network answers, otherwise DROP at 3 s; no request after return; zero `.event` | 4 | `TEL-I2`, `TEL-I10` |
| R9 | Grant the consent again | behaviour retained for `ReEnable` in lot 4 | 4 | `TEL-I1` |
| R10 | Change a flag value in the test project (shell app) | the new value is read at the next cold start | 5 | `TEL-I8` |
| R11 | Offline, flag absent or payload unreadable | the cached value if there is one (a flag absent from a successful response gives its default), otherwise the default; no crash | 5 | `TEL-I8` |
| R12 | `AppErrorReporter` with no `Analytics` bound (lot 2) | no request | 2 | `TEL-I1` |
| R13 | F-Droid scanner on the release APK | no problem | 6 | `TEL-I6` |
| R14 | Everything PostHog writes to disk | under `noBackupFilesDir` only | 3, 6 | `TEL-I11` |
| R15 | "Exception autocapture" disabled in the test project (shell app) | no more crashes received after the reload of `/config`; re-enabling restores them | 6 | `TEL-11` |
| R16 | Toggle the switch in Preferences, relaunch | the switch follows the stored consent; the SDK follows the switch | 2, 3, 4 | `TEL-I1`, `TEL-I2` |
| R17 | Grant, relaunch twice | the same anonymous identifier is sent, also after a decline and a new grant | 3, 4 | `TEL-15` |
| R18 | Debug build | no SDK crash handler is installed and no error reaches a backend; same token as release | 3 | `TEL-I9` |
| R19 | Accept, relaunch (flags fetched), then decline in Preferences and relaunch offline | the cached values are still used, and no `/flags` request is sent | 4, 5 | `TEL-I13`, `TEL-I1` |
| R20 | Tap the privacy policy link on the welcome screen | the browser opens the `https` URL (cached or default); the welcome screen stays | 2, 5 | - |

## Properties on random inputs
500 draws each, with a fixed seed recorded in the test.

| Property | Inputs | Must always be true | Lot |
|---|---|---|---|
| P1 | Random strings with e-mails, tokens, JWTs, URLs with credentials, JSON inserted | `message` is idempotent; the length is at most `maxChars`; no inserted sensitive value appears (outside the residual leak classes of [lot 1](lot-1.md#accepted-residual-leaks)) | 1 |
| P2 | Random sequences of events (fingerprints, fatals, sampling rates) | accepted non-fatals stay within `maxPerProcess` and `maxPerFingerprint` per fingerprint; a fatal is always accepted | 1 |
| P3 | Random payloads for each flag (wrong types, nested, very long, `NaN`) | no decoder throws; the values stay within [0, 1], [50, 1000]; a list is a list of text | 5 |
| P4 | Random sequences of accept, decline, relaunch, toggle (model of the consent) | `setup` is never called while the consent is not `GRANTED`; after a decline, no request | 2, 3, 4 |
| P5 | Random sequences of consent changes at high rate | the use case calls stay sequential; the final state of the SDK matches the last consent | 2, 4 |

## To confirm by measurement
Everything was measured on the JVM or is not measured yet. No physical phone is available (`ROAD-6`): the emulator figures are indicative.

| Point | Lot | Correction lever |
|---|---|---|
| Crash and kill on the emulator | 6 | if a crash is not recovered, review the `flush()` at the start |
| Cost of the start of the SDK on the cold start | 3, 6 | move more work off the start path |
| `PhThrottle` values (10 per process, 2 per fingerprint) | 1, 3 | adjust after observing the real volumes |
| Consent granted again in the same process | 4 | fallback: takes effect at the next launch |
| Duration of the withdrawal | 4, 6 | reduce or increase `DRAIN_TIMEOUT_MS` |
| Propagation of `/config` (5 minute cache) and of "Exception autocapture" | 6 | document the delay in `operations.md` |
| Behaviour at the free-quota limit | 6 | add a monthly check |
| Server setting "Discard client IP data" | 6 | reword the IP sentence of the welcome screen |
| F-Droid acceptance of the core alone, anti-features | 6 | depends on the F-Droid answer |
| Stability of the `@PostHogInternal` members | 3 to 5 | the version is pinned; tests are replayed at each upgrade |
| Exact signature of `captureException` in 7.4.4 | 3 | fallback to `capture("$exception", …)` |
| `adb shell am crash` reaches the SDK crash handler | 6 | another way to cause a crash on the emulator |
| Upload through the PostHog `OkHttpClient` on OkHttp 5.5.1 (gate G4) | 3 | pin OkHttp 4.12.1 |

## Open points
- The exact generators of the properties P1 to P5 are for the specifications of lots 1 to 5.
