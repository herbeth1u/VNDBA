# ADR 0015: Consent flow: a repository, a use case and a welcome screen

Purpose: record how the telemetry consent is asked, stored and dispatched: a welcome screen in its own feature module, `ConsentRepository` on DataStore, `AppViewModel` reacting to the flow, and a use case that dispatches the choice to the SDKs.
Status: Accepted. Amended by [0032](0032-telemetry-in-one-lot.md)
Date: 2026-12-14

Refined on 2026-12-16 by [ADR 0020](0020-startup-reactions-in-the-app-view-model.md): the reaction is a flow combined into the `uiState` of `AppViewModel` (not collected in a separate coroutine), and "navigates to `WelcomeRoute`" becomes "the root state shows the welcome screen". The decisions below about the repository, the use case and the welcome screen stand.

## Context
- Telemetry is opt-in (`PROD-6`, `SEC-10`). The consent must be asked once, stored, changeable in Preferences, and must not block startup (`PROD-7`, `PREF-2`).
- The consent is not a system permission: a dialog does not fit. The app needs a place that presents itself and explains why the consent is asked.
- Several SDKs may need the consent later. The decision must not tie the consent to PostHog.
- Layers: `:app -> :feature -> :domain -> :data -> :support -> :core` ([ADR 0001](0001-module-roots-and-dependency-order.md)); features never depend on each other (`ARCH-MOD-8`).

## Decision
- The consent is a `Consent { UNKNOWN, GRANTED, DENIED }` stored in DataStore by `ConsentRepository` (module `:data:consent`), which exposes `consent: Flow<Consent>`, `suspend setConsent(enabled)` and the `suspend` read `isGranted()`. No other class writes it.
- `AppViewModel` collects the flow, sequentially. On `UNKNOWN` it navigates to `WelcomeRoute`. On `GRANTED` or `DENIED` it calls `UpdateTrackingWithConsentUseCase(enabled)`.
- `UpdateTrackingWithConsentUseCase` (module `:domain:telemetry`) is the single place that starts the behaviours allowed only with a consent and stops those that must not run without it, at every change and at every app start (the flow emits at start). For now it calls `ErrorReporter.reload()`, which is `suspend`, takes no parameter and has no `consent` getter, and, after an enable, `RemoteConfigRepository.refresh()`. The reporter has no consent of its own: it reads `TelemetrySettings.isConsentGranted()` (`AppTelemetrySettings`, `:domain:telemetry`) at every event, so a withdrawal is effective as soon as it is persisted.
- The welcome screen is `:feature:welcome` (`WelcomeRoute`, `WelcomeScreen`, `WelcomeViewModel`). It presents the app in a few lines, explains why the consent is asked, links to the privacy policy (lot LL, URL from the remote configuration cache or the compiled default) and offers two buttons of equal weight. `WelcomeViewModel` calls `ConsentRepository.setConsent`. There is no consent dialog, and no `ConsentRoute`, `ConsentScreen` or `ConsentUiState`.
- The Preferences screen shows a switch bound to the same repository.
- Until the first emission of the flow the app stays on the splash screen, so the welcome screen never flashes. The SDK starts after that emission, not in `Application.onCreate`.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| A dialog at first launch | The consent is not a system permission; a dialog cannot present the app nor explain the choice |
| A `ConsentStore` read synchronously at startup | Blocks startup (`PROD-7`) |
| An `ErrorReporter` that exposes its consent as a `StateFlow` and owns the persistence | Mixes the persistence, the SDK and the UI state in one class, and ties the consent to PostHog |
| A `Tracking` object with `enable` and `disable`, called by the UI | The UI must not know the SDK; the dispatch belongs to a use case |
| A busy state on the consent screens | The stop runs behind the use case; the UI only writes the choice |
| The welcome screen in `:app` | `:app` holds no screens; a feature module keeps the rule (`ARCH-MOD-8`) |

## Consequences
- A new SDK that needs the consent is added in the use case only.
- `AppViewModel` has three states: loading, welcome, main. It is defined by lot LA, not by the telemetry lots; the consent reaction is one of the reactions it hosts.
- The chain `ConsentRepository -> AppViewModel -> UpdateTrackingWithConsentUseCase` is a central piece of logic: it can start and stop many behaviours automatically.
- A crash before the first emission of the flow is not captured. This is accepted.
- The welcome screen is a new screen outside the four back stacks and is added to the [screen inventory](../product/navigation-and-screens.md).
- The consent is one boolean per install: a user who clears the data of the app sees the welcome screen again.

## Evidence summary
- Measured (emulator, indicative): a cold blocking DataStore read took 104 ms median with a stored choice and 36 ms without a file on API 36, and 22 to 53 ms on API 26 ([preferences](../product/preferences.md)). The flow is read asynchronously behind the splash screen instead.
- Not tested: the welcome screen, the sequential collection under rapid changes, the effect on cold start time.

## Open points
- The final texts and visuals of the welcome screen: specification of T2.

