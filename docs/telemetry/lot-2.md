# Telemetry lot 2: consent and error reporter contracts, screens

Purpose: specify the contracts `Consent`, `ConsentStore`, `ErrorReporter` and `NoOpErrorReporter`, the persistence of the user's choice, and the two consent screens (first-launch dialog and setting).
Status: draft for 5.0.0, last reviewed 2026-12-14

Translation of the French "Lot 2" specification. See the [foundation](00-foundation.md) for the shared decisions, vocabulary and invariants. On the roadmap this lot is T2.

## In brief

Goal: define the contracts `Consent`, `ConsentStore`, `ErrorReporter` and `NoOpErrorReporter`, persist the user's choice, and deliver the two consent screens (dialog at first launch, setting). This lot wires no SDK: only `NoOpErrorReporter` is bound in DI. Nothing is sent anywhere. Unchanged: the rest of the app.

## Position

- **Branch**: `telemetry/lot-2-consent`.
- **Depends on**: nothing (independent of lot 1).
- **Unblocks**: lots 3, 4, 5 (they implement or read these contracts) and 6.
- **Risk**: low. Points of attention: the dialog must not flash for a user who has already chosen, and the text must be true (see Specification).

> Conformance: the roadmap makes T2 depend on T1 and on L1, while this lot depends on nothing (CN-C05). The text of this lot must be reread against the defaults rule before it is run (CN-C02). No "welcome screen" exists in the project's screen inventory, and the consent setting belongs to Settings, Preferences (CN-C07).

## Consumes

Not applicable: no contract of another lot. The lot reads, in the foundation, the Vocabulary, the repository rules, the invariant I1 and the decisions Q8, Q13 and Q14.

## Exposes

Module `:core:logging`, package `<root>.core.logging.consent`. Contracts that are authoritative for lots 3 to 6.

```kotlin
enum class Consent { UNKNOWN, GRANTED, DENIED }

interface ConsentStore {
    /** Persisted value; UNKNOWN if absent or unreadable. Synchronous read, called once per process. */
    fun current(): Consent
    /** Persists before returning. May throw an I/O exception. */
    suspend fun write(consent: Consent)
}

/** State shared by all ErrorReporter implementations. */
class ConsentState(private val store: ConsentStore) {
    val flow: StateFlow<Consent>          // initialised with store.current()
    suspend fun set(granted: Boolean)     // write(GRANTED|DENIED) then flow.value; if write throws, flow is unchanged and the exception propagates
}

interface ErrorReporter {
    /** false: nothing to consent to (build without a token). The UI hides the dialog and the setting. */
    val available: Boolean
    val consent: StateFlow<Consent>
    /** Called from Application.onCreate. Initialises nothing if !available, if consent is not GRANTED, or in debug. */
    fun startIfAllowed()
    /** Persists the choice first, then starts (granted) or stops (refusal) the SDK. Must not run on the main thread for a refusal: see lot 4. */
    suspend fun setConsent(granted: Boolean)
    /** No effect as long as consent is not GRANTED and the SDK is not started. Never throws. */
    fun capture(throwable: Throwable)
}

class NoOpErrorReporter(store: ConsentStore, override val available: Boolean = false) : ErrorReporter
// consent through ConsentState; startIfAllowed() and capture() do nothing; setConsent() only persists.
```

DI binding (expected result): release with a token → `PostHogErrorReporter` (lot 3); release without a token → `NoOpErrorReporter(available = false)`; debug → `NoOpErrorReporter(available = true)` (the UI can be tested, nothing leaves). This lot binds only the `NoOpErrorReporter`.

Screens: `ConsentViewModel` (state `ConsentUiState(showPrompt, checked, busy)`; actions `accept()`, `decline()`, `dismissPrompt()`, `toggle(granted)`), `ConsentDialog`, `CrashReportSetting`. Texts: keys in the "References" tab.

> Conformance: the `ConsentStore.current()` synchronous read and the module placement of the contracts, store and screens conflict with, or are not settled by, the project rules (CN-C02, CN-C06). The shape of `ConsentViewModel` and `ConsentUiState` must follow `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-9`, `ARCH-STATE-10` and `ARCH-STATE-12` (CN-C14).

## Specification

### Persistence

- Key `telemetry_consent` in the preference mechanism already used by the app (read it in the repository). Values `granted` and `denied`; absent key or unknown value → `UNKNOWN`.
- This file is **distinct** from `ph-<token>.xml` (PostHog): the choice survives the deletion of PostHog data and does not depend on it.
- `ConsentStore.current()` is read once, in the constructor of `ConsentState`. With DataStore, use a single first blocking read; its duration is to be measured in lot 6.
- `ConsentState.set`: `write` first, then update the flow. If `write` throws, the flow does not change and the exception propagates to the ViewModel.

### Dialog at first launch (Q14)

1. Display condition: `reporter.available && consent == UNKNOWN`, **after** the welcome screen (otherwise, on the welcome screen of the app).
2. Shown at most once per process (flag held by the ViewModel, which survives rotations).
3. Two buttons of equal visual weight, "Accept" and "Decline" (both `TextButton`, ≥ 48 dp). Accept → `setConsent(true)`; Decline → `setConsent(false)`.
4. Closing without choosing (back, touch outside the dialog) leaves `UNKNOWN`: it reappears at the next cold start.
5. The text says what is sent, what is not, where (PostHog, EU servers), that the IP is seen by the server, that the error message is filtered but may contain a search term, and that the choice can be changed in the settings. Full text (English) in the References. The sentence about the IP is **subject to** the server setting confirmed in lot 6.

### Setting

- Row "Send crash reports" in the settings screen, with a switch (`Switch`, role declared for accessibility); hidden if `!available`.
- Checked only if `GRANTED` (`UNKNOWN` is displayed unchecked). Summary text under the title; a "Learn more" link opens the same text as the dialog, with a single "Close" button.
- During `setConsent` (a refusal can last up to 3 s, lot 4), the switch is disabled and a progress indicator is shown (`busy = true`).
- If `setConsent` throws an exception: the switch returns to its previous value, no message, nothing is sent to the reporter (no loop).

### Behaviour rules

- No network request, no SDK in this lot.
- Strings are in resources, English only (UI in English, no `values-fr`).
- The dialog and the setting read the state of the same `ErrorReporter`: a single owner of the state.

## Steps

1. Read the repository: preference mechanism, DI, welcome screen, settings screen, Compose theme, ViewModel conventions.
2. In `:core:logging`, package `consent`: `Consent`, `ConsentStore`, `ConsentState`, `ErrorReporter`, `NoOpErrorReporter` with the signatures of the Exposes section.
3. Implement `ConsentStore` with the preference mechanism of the repository (key `telemetry_consent`, values `granted` and `denied`), in the module that already owns the preferences.
4. Bind `NoOpErrorReporter` in DI: `available = false` in release, `true` in debug. Call `startIfAllowed()` from `Application.onCreate` (no effect here).
5. Add the English strings in `values/strings.xml` (keys and texts in the References).
6. `ConsentViewModel` and `ConsentUiState`; `ConsentDialog` (Compose); `CrashReportSetting` (settings row); wiring on the screen after the welcome and on the settings screen.
7. Tests (below) with an in-memory fake `ConsentStore`.
8. Update the repository docs (the architecture README if it lists the modules). Lot status in the [README](README.md).

## Tests

Unit tests (`ConsentStateTest`, `ConsentViewModelTest`, `NoOpErrorReporterTest`) and Compose tests (`ConsentDialogTest`, `CrashReportSettingTest`).

| Edge case | Expected behaviour |
| --- | --- |
| No persisted value | `UNKNOWN`, dialog shown if `available` |
| Unknown persisted value (`maybe`) | `UNKNOWN` |
| `available = false` | neither dialog nor settings row, whatever the consent |
| `GRANTED` or `DENIED` persisted | no dialog, no flash at startup |
| Dialog closed without a choice | `UNKNOWN` kept, not shown again before the next cold start |
| Rotation during the dialog | a single dialog, same state |
| Process killed during the dialog | `UNKNOWN` at restart, dialog shown again |
| `ConsentStore.write` throws an exception | flow unchanged, switch returns to its value, no crash |
| Two quick taps on the switch | the second is ignored while `busy` |
| `NoOpErrorReporter.setConsent(true)` | persists `GRANTED`, no other action |
| `capture(…)` on `NoOpErrorReporter` | does nothing and does not throw |
| Languages | English strings present for all keys (resource test) |
| Accessibility | buttons ≥ 48 dp; the switch announces its state and its label |

## Acceptance measurement and criteria

No prototype measurement for this lot. Criteria:

- Tests green; build, lint and resource tests of the repository green.
- Text search: no `com.posthog` import in the repository at the end of the lot.
- Manual check (device or emulator): 1st launch → dialog after the welcome; Accept then relaunch → no dialog, switch on; Decline → switch off; close the dialog without choosing → it returns at the next start; TalkBack reads the label and the state.
- Invariant I1 prepared: `NoOpErrorReporter` has no network effect (the full proof is in lot 3).

## Corrections made

No correction made so far. One line per correction: what, why, evidence, lots impacted.

### Open points

Ambiguities and gaps of the original, copied without resolution:

- What "the welcome screen" is, and in which module the dialog is attached (the original says "after the welcome screen (otherwise, on the welcome screen of the app)").
- "The preference mechanism already used by the app" and "the module that already owns the preferences" are left to be read in the repository; the duration of a first blocking DataStore read is "to be measured in lot 6".
- The sentence about the IP depends on the server setting "Discard client IP data", confirmed in lot 6.
- The full dialog text, the string keys and the "Learn more" text are in the "References" tab, which was not provided with the translated export. The English labels used above ("Accept", "Decline", "Send crash reports", "Learn more", "Close") are translations of the French labels of the original, and are provisional (CN-V04).
