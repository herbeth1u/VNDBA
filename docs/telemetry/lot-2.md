# Telemetry lot 2 (T2): consent, welcome screen and error reporter contract

Purpose: specify the persisted consent, the use case that dispatches it, the `ErrorReporter` contract, the welcome screen that asks for the consent at first launch, and the switch in Preferences.
Status: draft for 5.0.0, last reviewed 2026-12-14
Amended 2026-12-16 (owner, lot LA pull request 2, [ADR 0020](../decisions/0020-startup-reactions-in-the-app-view-model.md)): lot LA creates `:core:logging` with `ErrorReporter` and `Analytics` (each with `capture` only), `onEachReporting`, and binds `AppErrorReporter` of `:app`, the one `ErrorReporter` of the app, which dispatches to every bound `Analytics` backend. This lot adds `reload()` to `ErrorReporter` (implemented by `AppErrorReporter`, which calls the `reload()` that this lot also adds to `Analytics`). There is no `NoOpErrorReporter`: tests use a fake, and `AppErrorReporter` with no backend bound does nothing. The reaction of `AppViewModel` uses `onEachReporting` from `:core:logging`: the effect of the consent completes before the value goes downstream.

## Identification
- Needs: LA (the `AppViewModel` and the startup reactions), L1 and L6 (the Preferences screen that holds the switch), LL (the privacy policy page whose URL the welcome screen links to). Base: `v5`. It does not depend on T1.
- Consumes: the rules `TEL-3`, `TEL-4`, `TEL-15`, `TEL-17` and the [consent workflow](00-foundation.md#consent-workflow) of the foundation.
- Exposes: `Consent`, `ConsentRepository`, `reload()` on `ErrorReporter` and `Analytics`, and `UpdateTrackingWithConsentUseCase`, which lots 3 to 6 implement or read.
- Risk: low. Points of attention: the welcome screen must not flash for a user who already chose, and its text must be true.

## Scope
In:
- the consent persisted in DataStore and exposed as a `Flow`;
- `reload()` on the `ErrorReporter` and `Analytics` contracts (created by lot LA); no `Analytics` backend is bound in this lot;
- the use case that dispatches the consent to the reporters;
- the reaction of `AppViewModel` (created by lot LA) to the consent, including the navigation to the welcome screen;
- the welcome screen in its own feature module, with a link to the privacy policy;
- the consent switch in Settings, Preferences.

Out: any PostHog code (lot 3), the stop of the SDK (lot 4), the remote configuration (lot 5).

## Modules touched
| Module | New or changed | Content |
|---|---|---|
| `:data:consent` | new | `Consent`, `ConsentRepository`, `ConsentDataSource` (DataStore) |
| `:core:logging` | created by lot LA | `ErrorReporter` and `Analytics` (`capture` in LA, `reload()` added here) |
| `:domain:telemetry` | new | `UpdateTrackingWithConsentUseCase` |
| `:feature:welcome` | new | `WelcomeRoute`, `WelcomeScreen`, `WelcomeViewModel` |
| `:feature:preferences` | changed | the consent row |
| `:app` | changed | the consent reaction registered in `AppViewModel` (lot LA), the switch between the welcome screen and the destinations, Koin wiring |

Edges: `:app` to every module above; `:feature:welcome` and `:feature:preferences` to `:data:consent`; `:domain:telemetry` to `:core:logging`; `:data:consent` to `:core`. Checked against `ARCH-DEP-1` and `ARCH-DEP-5`.

## Rules applied
`TEL-3`, `TEL-4`, `TEL-15`, `TEL-17`; `PROD-7` and `PREF-1` to `PREF-3` (startup never blocked); `ARCH-STATE-1`, `ARCH-STATE-2`, `ARCH-STATE-4` to `ARCH-STATE-6`, `ARCH-STATE-9`, `ARCH-STATE-10`, `ARCH-STATE-12` (state, Route and Screen, stability); `ARCH-NAV-10` and `UI-1` (edge-to-edge); `ARCH-MOD-4`, `ARCH-MOD-8` and `ARCH-MOD-9`.

## Exposes
```kotlin
// :data:consent
enum class Consent { UNKNOWN, GRANTED, DENIED }

class ConsentRepository(dataSource: ConsentDataSource) {
    /** Reactive, from DataStore. UNKNOWN while nothing was chosen or when the file is unreadable. */
    val consent: Flow<Consent>
    /** Persists GRANTED (true) or DENIED (false). May throw an I/O exception. */
    suspend fun setConsent(enabled: Boolean)
    /** One read of the stored value: true only when it is GRANTED (UNKNOWN, DENIED or an unreadable file give false). */
    suspend fun isGranted(): Boolean
}

// :core:logging (created by lot LA with `capture` only; this lot adds `reload()` to both interfaces)
interface ErrorReporter {
    /** Calls `reload()` of every Analytics backend. Idempotent. Implemented by AppErrorReporter (:app). */
    suspend fun reload()
    /** Never throws. */
    suspend fun capture(throwable: Throwable)
}
interface Analytics {
    /** Re-reads the consent from the TelemetrySettings of the backend (lot 3), then starts the reporting if it is granted, or stops it if it is not. Idempotent. */
    suspend fun reload()
    /** No effect while the consent is not granted. Never throws. */
    suspend fun capture(throwable: Throwable)
}

// :domain:telemetry
class UpdateTrackingWithConsentUseCase(errorReporter: ErrorReporter) {
    /** Dispatches the consent to every telemetry SDK. For now: ErrorReporter.reload(), then, after an enable, RemoteConfigRepository.refresh() (lot 5). */
    suspend operator fun invoke(enabled: Boolean)
}
```

Binding: `AppErrorReporter` is bound by lot LA and stays the only `ErrorReporter`. `PostHogAnalytics` (lot 3) implements `Analytics`, is bound with `bind Analytics::class` and is gathered by `AppErrorReporter` (`getAll()`); it does not implement `ErrorReporter`.

## Specification

### Persistence
- `ConsentDataSource` owns a DataStore of its own. One optional boolean key `telemetry_consent`: absent is `UNKNOWN`, `true` is `GRANTED`, `false` is `DENIED`. A read error (for example a corrupted file) gives `UNKNOWN`, which shows the welcome screen again.
- `ConsentRepository.setConsent` writes first. If the write throws, the flow does not change and the exception propagates to the ViewModel that called it.
- `consent` is the flow that drives the app (`AppViewModel`, the switch). `isGranted()` is a `suspend` read of the stored value, used by `TelemetrySettings` (lot 3) at every event. It is the first element of the same DataStore flow compared with `GRANTED`. The repository holds no coroutine scope and no copy of the value: every caller is a `suspend` function that runs behind the startup (`PROD-7`).

### `AppViewModel`
The class and its mechanism (loading gate, root state, registration of reactions to flows) belong to lot LA. This lot registers one reaction:
- Collects `ConsentRepository.consent` in its own scope, sequentially (`collect`).
- Until the first emission the app state is "loading": the splash screen stays (`PREF-2`), nothing is navigated, and the use case is not called.
- `UNKNOWN`: the app shows the welcome screen instead of the four destinations. The use case is not called.
- `GRANTED` or `DENIED`: the app shows the destinations, and the use case is called with `enabled = (consent == GRANTED)`. At every cold start with a stored choice it is therefore called once, which is what starts the SDK in lot 3.
- If the use case throws, the error is logged locally and the consent stays as stored. Nothing is sent.
- The reaction follows the rules of lot LA ([specification](../specs/LA.md)): it runs again at every foreground return after 5 seconds without a collector (`WhileSubscribed(5_000)`), so the use case is idempotent; and it can be cancelled when the collection stops or the ViewModel is cleared, so a critical effect protects itself with `withContext(NonCancellable)` (for the stop, see [lot 4](lot-4.md#cancellation-of-the-stop-risk-identified-in-lot-la)).

### Welcome screen
Status: Decided (existence, own module, content blocks, buttons); Open (final texts and visuals).

The screen presents the app in a few lines, then explains why a consent is asked, then offers the choice. It is shown only when the consent is `UNKNOWN`.
1. Presentation: the name and the icon of the app, one sentence, and three short highlights of what the app does (your list available offline, search and discover, edit your list when logged in). Illustration and wording are for the lot specification.
2. Explanation, in plain language: what is sent (crash reports and some error reports: app version, system version, device model, language, a filtered technical trace; the message is filtered but may still contain a search term); what is never sent (the VNDB token, the account, the list, the usage of the app); where (PostHog, servers in the EU); that the server sees the IP address (wording subject to the server setting confirmed in lot 6); that nothing is sent without agreement; that the app works the same if the user declines; that the choice can be changed at any time in Settings, Preferences. The text ends with a link "Privacy policy" that opens the page in the browser (below).
   The privacy policy link opens `RemoteConfig.privacyPolicyUrl` with an `ACTION_VIEW` intent, never in a `WebView` of the app. The value is read from the local cache of the remote configuration (lot 5), which exists without consent once it was fetched; otherwise it is the default URL compiled into the app. The page itself is the work of lot LL. Showing the welcome screen still depends only on the consent being `UNKNOWN`: the link is a plain value and never gates the screen.
3. Two buttons of equal visual weight and size, "Accept" and "Decline", at least 48 dp. Accept calls `ConsentRepository.setConsent(true)`; Decline calls `setConsent(false)`.
4. There is no way to dismiss the screen without choosing. Back leaves the app. The consent stays `UNKNOWN` and the screen shows again at the next start.
5. After the choice, the flow emits and `AppViewModel` replaces the welcome screen by the destinations. The welcome screen does no navigation by itself.
6. `WelcomeViewModel` takes `ConsentRepository`, ignores any call after the first choice, and exposes no busy state. If the write throws, the screen stays and the user can choose again.
7. The screen is edge-to-edge and handles its insets. From 600 dp the content is centred in a column of limited width. It scrolls when the text does not fit (large font, landscape).
8. All texts are string resources, English only.

The welcome screen is outside the four back stacks: no bottom bar, no rail. It is added to the [screen inventory](../product/navigation-and-screens.md).

### Preferences row
- A row "Send crash reports" with a switch in Settings, Preferences. It is checked when the consent is `GRANTED` and unchecked otherwise.
- The summary under the title says in one sentence what is sent. A "Learn more" entry shows the same explanation as the welcome screen, with the same link to the privacy policy.
- Toggling calls `ConsentRepository.setConsent(checked)`. The switch always follows the flow, not the tap. The row has no busy state: the stop of the SDK happens behind it, in `AppViewModel` and lot 4.
- The row is part of the state of the Preferences screen. There is no consent screen of its own.

## Steps
1. Read the repository: DataStore conventions of `:data:preferences`, `AppViewModel`, the Preferences screen, Koin modules.
2. `:data:consent`: `Consent`, `ConsentDataSource`, `ConsentRepository`, Koin module.
3. `:core:logging`: `reload()` on `ErrorReporter` and `Analytics`, and its call in `AppErrorReporter`. `:domain:telemetry`: the use case.
4. `AppViewModel`: collect the consent, expose the loading, welcome and main states, call the use case.
5. `:feature:welcome`: Route, Screen, ViewModel, previews, strings. Wiring in `:app`.
6. The row in `:feature:preferences`.
7. Tests below, with fakes of `ErrorReporter` and of the DataStore file.
8. Update the [screen inventory](../product/navigation-and-screens.md) if the final screens differ.

## Tests
Unit tests with fakes (`ConsentRepositoryTest`, `AppViewModelTest`, `WelcomeViewModelTest`, `UpdateTrackingWithConsentUseCaseTest`, and the `reload()` case of `AppErrorReporterTest`) and Compose tests (`WelcomeScreenTest`, preferences row).

| Edge case | Expected behaviour |
|---|---|
| No stored value | `UNKNOWN`, welcome screen shown |
| Unreadable DataStore file | `UNKNOWN` |
| `GRANTED` or `DENIED` stored | no welcome screen, no flash at startup, use case called once |
| Consent not read yet | loading state, use case not called |
| Back on the welcome screen | the app closes, consent still `UNKNOWN` |
| Rotation on the welcome screen | one screen, same state |
| Process killed on the welcome screen | `UNKNOWN` at restart, welcome screen again |
| `setConsent` throws | the flow is unchanged, no crash, the user can choose again |
| Two quick taps on the buttons | only the first choice counts |
| Two consent changes in a row | the use case calls are sequential, none cancelled |
| Use case throws | reported through `ErrorReporter` by `onEachReporting`, no crash, the next value is processed |
| `AppErrorReporter.reload` with no `Analytics` bound | does nothing and does not throw |
| `isGranted()` with `GRANTED`, `DENIED`, no value, an unreadable file stored | `true`, `false`, `false`, `false` |
| `isGranted()` after `setConsent(true)` then `setConsent(false)` | follows the stored value |
| Privacy policy link | opens `ACTION_VIEW` on the cached or default URL; no `WebView`; the screen is shown with or without a cached remote value |
| Accessibility | both buttons at least 48 dp; the switch announces its label and state |
| Font scale 2.0, landscape, 600 dp and more | the content scrolls or centres, nothing is cut |

## Acceptance criteria
- The tests pass, with the build and the guards of the repository.
- Text search: no `com.posthog` import in the repository at the end of the lot.
- Manual check on the emulator: first launch shows the welcome screen; Accept then relaunch shows no welcome screen and the switch on; Decline then relaunch shows the switch off; closing the app on the welcome screen shows it again at the next start; TalkBack reads the label and the state.
- `TEL-I1` is prepared: `AppErrorReporter` with no `Analytics` bound has no network effect (the full proof is in lot 3).

## Open points
- The final texts and the visuals of the welcome screen, and the "Learn more" form: to write in the specification of T2.
- The sentence about the IP address depends on the server setting "Discard client IP data", confirmed in lot 6.
- Whether T2 waits for L6 or the row is delivered by L6: see the needs above.
