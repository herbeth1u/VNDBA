# State and ViewModels

Purpose: define the state model, the ViewModel pattern, the Route and Screen split, the text field rule and the Compose stability rules.
Status: draft for 5.0.0, last reviewed 2027-01-01

## Rules
| ID | Rule | Status |
|---|---|---|
| ARCH-STATE-1 | One single source of truth and unidirectional data flow. Parameters are held in one place. | Decided |
| ARCH-STATE-2 | `mutableStateOf` is allowed only for state that is 100 % UI (for example an expanded flag, a scroll position, or the navigation state of `AppNavigator`, see `ARCH-STATE-15`). Everything else lives in the ViewModel. | Decided |
| ARCH-STATE-3 | `TextFieldState` is the only acceptable way to hold the state of a text field. A field is called with the named argument `state`; `value` with `onValueChange`, and `TextFieldValue`, are rejected. `rememberTextFieldState` is rejected too: the ViewModel owns the state (`ARCH-STATE-4`), and that function saves the text. A field that holds a secret follows the four rules of [ADR 0026](../decisions/0026-text-field-state-in-the-view-model.md#decision). | Decided (owner, 2026-12-22); Measured (emulator, 2026-12-22) |
| ARCH-STATE-4 | Mandatory, for every text field: its `TextFieldState` lives in the ViewModel, in its own public `StateFlow<TextFieldState>`, and is always read directly by the Route for the field, which edits it synchronously. It is never private to the ViewModel and never a property of a `UiState`. Its text may also be an input of the `combine` that builds `uiState`, through `snapshotFlow`, to derive data only (a filtered or searched list); the asynchronous hop that this adds is accepted for derived data and never for the text shown in the field. Measured with the typing regression test: see [ADR 0026](../decisions/0026-text-field-state-in-the-view-model.md#evidence-summary). | Decided (owner, 2026-12-15; type of the flow: owner, 2026-12-22); Measured (emulator, 2026-12-22) |
| ARCH-STATE-5 | In a ViewModel, one private `MutableStateFlow` per individually updated datum, updated with `flow.update { value }` (a toggle is `update { !it }`). Never `update { it.copy(...) }`. The only exception is `SavedStateHandle.getStateFlow`, which is read-only and written with `set()`. | Decided |
| ARCH-STATE-6 | A ViewModel exposes a single `uiState: StateFlow<XxxUiState>`, built with `combine` (up to 5 flows) or the typed `combineMore` (6, 7 or 8 flows), then `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)`. Coroutines use `viewModelScope` only. | Decided |
| ARCH-STATE-7 | A `UiState` is an immutable data class or enum whose name ends with `UiState`. Properties are `val`. Collections are `ImmutableList`, `ImmutableMap` or `ImmutableSet`. | Decided |
| ARCH-STATE-8 | A one-shot message is a nullable field `message: XxxMessageUiState?` of the `uiState` and a function `onMessageShown()` that sets it to null. `Channel` and `LiveData` are never used in production code, for a message or for anything else. `SharedFlow` is allowed only where `StateFlow` cannot work, and only once the owner has validated this use, which the specification of the lot records. | Decided (owner; every use, not only messages: owner, 2026-12-25, ADR 0031) |
| ARCH-STATE-9 | Every screen is split in a `Route` (gets the ViewModel from Koin, collects the state, passes state and callbacks down) and a `Screen` (no ViewModel, a `Scaffold`, a `@Preview`). | Decided |
| ARCH-STATE-10 | A ViewModel is never a parameter of a composable. `koinViewModel(...)` appears only in a function named `*Route`. `koinViewModel { parametersOf(key) }` is allowed and is the way to pass a navigation key. One exception, for one call: `MainActivity` gets `AppViewModel` with `by viewModel()` because the splash API reads its keep condition in `onCreate`, outside any composable; the Activity reads `uiState.value` there and does not collect ([ADR 0020](../decisions/0020-startup-reactions-in-the-app-view-model.md)). | Decided (exception: owner, 2026-12-16) |
| ARCH-STATE-11 | No formatting logic (numbers, dates, plurals, strings assembly) and no data logic (filtering, sorting, mapping or converting a collection) in composables. The ViewModel or a use case prepares display values, one per variant when a layout needs several (for example `labels` and `compactLabels`). A composable only chooses between prepared values. It never calls a function that prepares one, whatever its module: the shared ones are in `:domain:vnformatting`, which only a ViewModel and the functions it calls use (architecture test 26, [ADR 0038](../decisions/0038-typed-vndb-values-and-one-formatting-module.md)). | Decided (data logic: owner, 2026-12-29; shared formatting: owner, 2026-12-30, review of the pull request 226) |
| ARCH-STATE-12 | Compose stability is strict: every composable parameter must be reported `stable` by the Compose compiler report. `List` is replaced by `ImmutableList`. `@Immutable` is allowed on a class of another module that breaks the stability only because it is in a separate module: the class is immutable and is reported `stable` in its own module. It is also allowed on a sealed interface when each of its nested classes is immutable and is reported `stable` without the annotation, because the compiler never infers the stability of an interface. It never hides an unstable class. | Decided (`@Immutable`: owner, 2026-12-29, review of the pull request 220; sealed interface: owner, 2027-01-01) |
| ARCH-STATE-13 | Each Screen has a `@Preview` built from plain `UiState` values, with no `koinViewModel()` and no Koin import in the Screen part. The values are final, for example `VoteUi("8.7", VoteTone.High, 0.87f)`: a preview calls no formatting function and no conversion (architecture test 26). | Decided (final values: owner, 2026-12-30, review of the pull request 226) |
| ARCH-STATE-14 | A navigation key is never read from `SavedStateHandle` by assumption: Navigation 3 does not put the key's fields in it. `SavedStateHandle` is used only for UI state that must survive process death. | Measured |
| ARCH-STATE-15 | The navigation state (the current destination and the back stacks) is 100 % UI state. `mutableStateOf` with `rememberSaveable` stays in `AppNavigator`, which is tested on the JVM. This respects `ARCH-STATE-2`. | Decided (owner, 2026-12-15) |
| ARCH-STATE-16 | The text of a one-shot message is a `UiText` (a plain string, or a string or plurals resource with already formatted arguments). An `XxxMessageUiState` implements `MessageUiState` (`val text: UiText`), and a screen shows it with the one helper `MessageEffect` of `:domain:designsystem`, never with its own `LaunchedEffect`. `MessageEffect` consumes the message (`onMessageShown()`) before it shows the snackbar, the snackbar can be dismissed, and an action is optional (`MessageUiState.actionLabel`, `onAction`). Refines `ARCH-STATE-8`; see [ADR 0019](../decisions/0019-one-shot-message-text-and-the-message-helper.md). | Decided (owner, 2026-12-15) |
| ARCH-STATE-17 | A startup reaction of `AppViewModel` is a `Flow` of a `:data` module whose repository, and the use case it calls, are constructor parameters. Its effect is attached with `onEachReporting(errorReporter) { useCase(it) }`, a plain `onEach` that reports a failure: the effect always completes before the value goes downstream, so it holds the gate until it returns and must terminate (`PROD-7`). The flow is an input of the `combine` that builds `uiState` (directly or through an intermediate `combine`, within `ARCH-STATE-6`); it is never collected in a separate coroutine. There is no other mode: no effect after the value, no parallel or cancelling effect; an effect may only start work in `viewModelScope`, with the handler, when this work is idempotent and must not hold the gate: the synchronisation of the list and the dispatch of the consent do (ADR 0032); effects of different reactions are independent, and conflicting effects are combined into one by their lots. An effect that throws is reported and the flow goes on; a `CancellationException` is not swallowed. The source is guarded apart (`ARCH-STATE-25`): a store that cannot be read gives its last value or its default, or lets the gate open without its reaction, so it never holds the splash ([ADR 0042](../decisions/0042-a-failed-source-is-a-visible-state.md)). Every class reports through `ErrorReporter` of `:core:logging`; `:app` binds one `AppErrorReporter`, which in a debug build only logs locally (`Log.e`, no backend, so debugging spends no telemetry quota) and otherwise dispatches to every `Analytics` backend bound (the telemetry SDK behind the consent since lot LT). `onEachReporting` is in `:core:logging`. Effects run on the IO dispatcher (`ARCH-STATE-18`), and every effect is idempotent, because reactions stop 5 seconds after the UI stops collecting and replay at the next collection. A critical effect stays consistent when cancelled (for example `withContext(NonCancellable)`). Gate rule: a flow that is an input of the `combine` comes from a persisted source; synchronisation and the network never take part in the gate. There is no timeout. See [ADR 0020](../decisions/0020-startup-reactions-in-the-app-view-model.md) and [LA](../specs/LA.md). | Decided (owner, 2026-12-16; effect always before the value, no helper and `ErrorReporter`: owner, 2026-12-16, pull request 2) |
| ARCH-STATE-18 | Every `Flow` and coroutine of the app runs on the IO dispatcher by default. The dispatcher is the injected `AppDispatchers.io` of `:core:common`, never the `Dispatchers.IO` object, so that a test replaces it (`TestAppDispatchers`, created after `Dispatchers.setMain`). In a ViewModel, `flowOn(dispatchers.io)` goes upstream of `stateIn`; a coroutine is started with `launch(dispatchers.io)`. UI state and Compose stay on the main dispatcher, and CPU-bound work with no blocking call may use `dispatchers.default`; any other exception is written where it applies. `Dispatchers.IO` appears only in the file of `AppDispatchers`, which an architecture test checks. See [ADR 0021](../decisions/0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md). | Decided (owner, 2026-12-16) |
| ARCH-STATE-19 | Every coroutine scope of the app has a `CoroutineExceptionHandler` built with `errorReportingExceptionHandler` of `:core:logging`, which reports to `ErrorReporter`: in a ViewModel, `stateIn(viewModelScope + exceptionHandler, ...)` and `launch(exceptionHandler)`. The app never crashes because of an exception in a coroutine, and every such error is reported. The handler is the last net: an error that can be handled is caught where it happens, and a coroutine that failed is over: a `stateIn` keeps its last value, often `Loading`, and nothing starts it again. So the handler never replaces the handling of a source (`ARCH-STATE-25`). An architecture test checks that every use of `viewModelScope` in a ViewModel carries a handler, by name (any identifier that holds `handler`, not only `errorReportingExceptionHandler`). Room and DataStore reads rely on the ViewModel for the dispatcher. See [ADR 0021](../decisions/0021-flows-run-on-io-and-uncaught-exceptions-are-reported.md). | Decided (owner, 2026-12-16) |
| ARCH-STATE-20 | Error reporting: an expected failure is never reported, and an unexpected failure is reported once, on every path (a client, `onEachReporting`, the exception handler of `ARCH-STATE-19`). A failure type that the app handles as a normal outcome (no connection, an expired token, a rate limit, a server error) implements `ExpectedFailure` of `:core:logging`; a type that does not is unexpected, so a new type is reported by default. `AppErrorReporter` is the one place that decides: it ignores an `ExpectedFailure` and an instance that it has already captured, in a debug build as well. A class that reports a failure and rethrows it rethrows the same instance. A caller that can receive an expected failure turns it into UI state. A class that reports gives every failure that it catches to `ErrorReporter.capture` and does not test the marker: the reporter filters. An expected failure that escapes is not reported either, so the missing handling is caught by its test. See [ADR 0023](../decisions/0023-expected-failures-are-never-reported-unexpected-ones-once.md). | Decided (owner, 2026-12-20; amended 2026-12-25) |
| ARCH-STATE-21 | No complex formatting (numbers, dates, plurals, assembly of texts) inside the `combine` that builds `uiState`. An intermediate flow of the ViewModel prepares it from the only sources it needs, and `uiState` combines that flow with the others, so a change of another source, such as `isRefreshing`, does not compute it again. A plain mapping of values is not complex formatting. See [ADR 0029](../decisions/0029-display-values-in-intermediate-flows.md). | Decided (owner, 2026-12-24) |
| ARCH-STATE-22 | A ViewModel never calls `copy` on a `UiState`: the `combine` of `uiState` builds it once, with its constructor. A `copy` there usually means that an intermediate flow is missing (`ARCH-STATE-21`). Previews and tests may use `copy`. See [ADR 0029](../decisions/0029-display-values-in-intermediate-flows.md). | Decided (owner, 2026-12-24) |
| ARCH-STATE-23 | Every lazy list considers `key` and `contentType` when it is written. Items that come from data have a stable `key`, such as their id. A list that mixes several layouts gives each one its `contentType`, so that Compose reuses an item only for the same layout. A list of one fixed layout, such as placeholders alone, needs neither. | Decided (owner, 2026-12-29, review of the pull request 220) |
| ARCH-STATE-24 | The UI layer has its own types. A file with a composable, a `*UiState` or a `*Ui` class, and the whole `:domain:designsystem`, use no type of `:data` or `:support`. The ViewModel converts an enum of `:data` to an enum of the UI, and converts it back in its actions; a chip or a row arrives with its text, its state and its option. Architecture test 25 checks it and names the four files written before the rule. See [ADR 0038](../decisions/0038-typed-vndb-values-and-one-formatting-module.md). | Decided (owner, 2026-12-30, review of the pull request 226) |
| ARCH-STATE-25 | A source that fails is always visible, and `Loading` never outlives a failure. Every flow that a ViewModel combines and that reads a database, a file or a Repository goes through `readReporting(errorReporter, retries)` of `:core:logging`, which reports the exception and gives it as a value with the last value read, or through `orDefaultReporting(errorReporter, default)` when the screen can do without it (a preference, the remote configuration). **When a content is on the screen, it stays there under an error banner. An error screen is only for a screen that had no content.** Both have a "Retry" button, which changes `retries` and reads the source again. Each test of a ViewModel breaks its sources before and after the first value (`BreakableSource` of `:core:testing`). Architecture test 27 checks, by name, that a ViewModel with a `stateIn` uses one of the two functions; the review checks that every source does. See [ADR 0042](../decisions/0042-a-failed-source-is-a-visible-state.md). | Decided (owner, 2027-01-01); Measured (emulator, 2027-01-01) |

## ViewModel pattern
```kotlin
class VnListViewModel(
    repository: VnListRepository,
    errorReporter: ErrorReporter,
    dispatchers: AppDispatchers,
) : ViewModel() {
    private val exceptionHandler = /* errorReportingExceptionHandler(...), the last net (ARCH-STATE-19) */

    // Text field: public, read directly by the Route, edited by the field itself (ARCH-STATE-3, ARCH-STATE-4).
    // Its text may also feed the combine below with snapshotFlow, to derive data only.
    val query: StateFlow<TextFieldState> = MutableStateFlow(TextFieldState()).asStateFlow()

    private val sortDescending = MutableStateFlow(false)
    private val message = MutableStateFlow<VnListMessageUiState?>(null)
    private val retries = MutableStateFlow(0)

    // Prepared here, so that a new message does not prepare the rows again (ARCH-STATE-21).
    // A failure is a value, with the last rows that were read (ARCH-STATE-25).
    private val rows: Flow<ReadResult<ImmutableList<VnRowUiState>>> =
        combine(repository.observeAll(), sortDescending) { all, desc ->
            /* filter, sort and format, then toImmutableList() */
        }.readReporting(errorReporter, retries)

    val uiState: StateFlow<VnListUiState> =
        combine(rows, message) { rows, msg ->
            // Built once, no copy (ARCH-STATE-22).
            VnListUiState(
                status = if (rows.value == null) Status.Failed else Status.Content,
                rows = rows.value ?: persistentListOf(),
                hasReadFailed = rows.failure != null, // a banner above the rows, or the error screen
                message = msg,
            )
        }.flowOn(dispatchers.io)
            .stateIn(viewModelScope + exceptionHandler, SharingStarted.WhileSubscribed(5_000), VnListUiState(Status.Loading))

    fun onRetry() = retries.update { it + 1 }
    fun onToggleSort() = sortDescending.update { !it }
    fun onMessageShown() = message.update { null }
}
```
The names above are illustrative. `combineMore` is a typed extension for 6 to 8 flows built on `combine(listOf(...))`; it is placed in `:core:common`. A list screen with six sources needed it in practice, and it works with `stateIn`.

## Failures of a source
An exception of a flow ends the coroutine of `stateIn`. The state keeps its last value, and a return to the foreground does not read the source again. This is how the screens stayed on their shimmer when the database could not be opened (ADR 0042).

| The source | On the screen | What the user sees |
|---|---|---|
| fails, and nothing was ever read | the loading state | an error screen with "Retry": `ReadFailedState`, or the error state of the page |
| fails after a first value | a content | the same content, under an error banner with "Retry": `ReadFailedBanner`, or the banner of the page |
| fails again at a return to the foreground | a content | the same: `readReporting` keeps the last value |
| has a default | anything | nothing: `orDefaultReporting`, and the failure is reported |

- Put `readReporting` after the `combine` of the sources that fail together (the tables of one database), and keep apart those that do not, such as the session: an unreadable list must not hide a logout.
- A progress that comes from the failed source is frozen too. A first synchronisation whose database has failed is an error, not a skeleton.
- A debug build writes the exception in Logcat with the tag `VNDBA`, once for each read that fails. A release build sends it to the telemetry only, if the user has agreed.

## Route and Screen
```kotlin
@Composable
fun VnListRoute(onOpenDetail: (VnId) -> Unit, modifier: Modifier = Modifier) {
    // The ViewModel is created in the body, never received as a parameter (ARCH-STATE-10)
    val viewModel = koinViewModel<VnListViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    VnListScreen(uiState, query, onOpenDetail, viewModel::onMessageShown, modifier)
}

// A route that receives a navigation key passes it with parametersOf
@Composable
fun VnDetailsRoute(key: VnDetailsKey, onBack: () -> Unit) {
    val viewModel = koinViewModel<VnDetailsViewModel> { parametersOf(key) }
    /* ... */
}
```
## One-shot messages
```kotlin
sealed interface VnListMessageUiState : MessageUiState {
    data object RefreshFailed : VnListMessageUiState {
        override val text = UiText.Resource(R.string.vnlist_refresh_failed)
    }
}

// In the Screen, with the Scaffold's SnackbarHostState:
MessageEffect(uiState.message, snackbarHostState, onMessageShown)
```
`MessageEffect` shows `message.text` in the snackbar and calls `onMessageShown()` when the snackbar is gone. The ViewModel never has a `Context`: it produces the message, and the resource is looked up in the UI. Arguments of a `UiText` are strings that the ViewModel or a use case already formatted (`ARCH-STATE-11`, `UI-8`). A ViewModel test asserts the kind of message, for example `assertEquals(VnListMessageUiState.RefreshFailed, state.message)`.

## Text fields (mandatory pattern)
The `TextFieldState` lives in its own public `StateFlow` in the ViewModel. The Route reads it with `collectAsStateWithLifecycle()` and passes it to the Screen, which gives it to the field as `state`. The field edits it: there is no `onQueryChange`. It is not a property of any `UiState`, and the field never reads its text from `uiState`. The flow never emits a second value, because the `TextFieldState` in it is what changes, so data derived from the text (for example a filtered list) comes from `snapshotFlow { query.value.text.toString() }`, which may be an input of the `combine` of `uiState`; the extra asynchronous hop is accepted for derived data and never for the text of the field. For a filter in memory there is no debounce, and the text is combined with the list that is already sorted (ADR 0033). A `TextFieldState` is edited on the main thread only, and a field that must not change during an operation is disabled.
Why: in an earlier spike, a text field bound to a `uiState` produced through `combine` and `stateIn` corrupted the typed text once ("nnovel 2ovel 2") on the first typing while the CPU of the emulator was saturated, and about ten runs on a quiet emulator were clean. That is one corruption in about eleven runs, not a rate. The pattern avoids the asynchronous hop for the text shown in the field.
Status: decided and measured on the emulator with the typing regression test (fast typing through `adb`, at rest and under CPU load, on the direct field and on the variant whose text also feeds the `combine` of `uiState`). It passed with a `String` in lot L1 ([ADR 0006](../decisions/0006-state-management.md#typing-regression-test-lot-l1)) and again with a `TextFieldState` in lot L4 ([ADR 0026](../decisions/0026-text-field-state-in-the-view-model.md#evidence-summary)). It is not verified on a physical phone or with a real software keyboard.

## Creating a ViewModel with a navigation key
`koinViewModel { parametersOf(key) }` is allowed. Evidence kept from the measurements:
- With `parametersOf`, the first composed frame already knows the key. An alternative that was measured and not retained uses `koinViewModel()` without argument and delivers the key through a `LaunchedEffect` and an `onKeyChange` function: the first frame has no key, forgetting the `LaunchedEffect` compiles and leaves the screen on "Loading" forever, and a rule "`koinViewModel()` takes no argument" had to be dropped.
- Time to first content (emulator, indicative, 10 cold starts each): medians 154 ms, 161 ms and 182 ms for the three variants measured, with overlapping ranges. There is no measurable difference.
- Changing the key inside the same ViewModel instance is not a requirement: the app navigates again.
- A ViewModel created by plain `koinViewModel()` has a `SavedStateHandle` that already contains the intent extras of the Activity. A key name equal to an extra would collide.
- Koin injects `SavedStateHandle` automatically and combines it with `parametersOf`; a JVM test proves it.

## Compose stability
- The rule is a performance-hygiene rule, enforced by a Gradle task that parses the Compose compiler reports (see [quality gates](quality-gates.md)).
- Strong skipping (default since Kotlin 2.0.20) makes lambdas remembered and compares unstable parameters by instance, so a composable stays skippable with unstable parameters. It does not make the rule redundant for data: an unstable class (a `List`, a `var` property, a class from a module compiled without the Compose plugin) is compared with `===`, and a new equal instance triggers recomposition.
- Measured: the Compose compiler report does not write `unstable` for `List<String>`: the parameter line has no prefix. Therefore the check requires the prefix `stable` on every parameter. A `kotlin.collections.List` is a violation.
- ViewModel classes are reported `unstable`. That is irrelevant because a ViewModel is never a composable parameter (`ARCH-STATE-10`).
- A value class over `String` and an enum from a non-Compose module were inferred stable.

## Tests of ViewModels
- Use `runTest(UnconfinedTestDispatcher())` together with `Dispatchers.setMain(UnconfinedTestDispatcher())` and `resetMain()`, which `MainDispatcherRule` of `:core:testing` does. With the default dispatcher, `backgroundScope.launch { vm.uiState.collect {} }` does not start until the test body suspends, so assertions on `.value` see the initial value (four tests failed on this).
- Collect in `backgroundScope` and assert `vm.uiState.value` for states. Use Turbine only when the order of emissions matters.
- Type in a field with `query.value.setTextAndPlaceCursorAtEnd(text)`, then `Snapshot.sendApplyNotifications()`: without a UI nothing else wakes the `snapshotFlow` of the ViewModel.
- Break every source of the ViewModel with `BreakableSource` of `:core:testing`: before the first value (an error, never `Loading`), after it (the same content and a failure), and after a repair and a "Retry" (`ARCH-STATE-25`).
- Prefer fakes to mocks.

## Open points
- The typing regression test passed on the emulator (lots L1 and L4). Not verified on a physical phone or with a real software keyboard: lot L16.
- Whether a Konsist rule must check that a `*Route` with a key parameter really passes it: not needed while `parametersOf` is used.
