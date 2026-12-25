# Lot L6 - Behaviour
Purpose: describe what the lot does, state by state, with the algorithms in numbered steps, so that no behaviour is left to choose.
Status: draft, last reviewed 2026-12-24

## Behaviour
### The Settings hub
The hub has two rows, in this order: "VNDB account" (unchanged), then "Preferences". The second is a `ListItem` with an `onClick`, the title `settings_preferences_title` and the supporting text `settings_preferences_description`. A tap calls `onOpenPreferences`, which `:app` implements with `navigator.navigateOnce(PreferencesKey)`: a double tap opens one screen. The new row has no icon.

### The Preferences screen
- It is pushed on the stack of Settings. The up arrow and Back return to the hub.
- Every change is saved at once. There is no Save button and no confirmation.
- Layout: a `Scaffold` with `AppTopBar(title, onBack = onBack)` and a `SnackbarHost`; a `Column` with, in this order, `fillMaxSize()`, `padding(innerPadding)`, `consumeWindowInsets(innerPadding)`, `wrapContentWidth(Alignment.CenterHorizontally)`, `widthIn(max = 640.dp)`, `verticalScroll(rememberScrollState())`, `padding(vertical = 8.dp)`. The message is shown by `MessageEffect`.
- Content, from top to bottom:

| Section | Control | Type | Labels, from the first to the last |
|---|---|---|---|
| Appearance | Theme | `ChoicePreference` | System, Light, Dark |
| Appearance | Dynamic colours, only when `dynamicColorsAvailable` is true | `SwitchPreference` | none |
| Titles | Language of titles | `ChoicePreference` | Romanized, Original |
| Spoilers | Default spoiler level | `LevelPreference` | Hide, Minor, Spoil me! |
| Spoilers | Spoil me if finished | `SwitchPreference` | none |
| Images | Sexual content | `LevelPreference` | Safe, Suggestive, Explicit |
| Images | Violent content | `LevelPreference` | Safe, Violent, Brutal |
| My VN list | Reset filters at startup | `SwitchPreference` | none |

Under the title of the section "Images", the text `preferences_images_description` is shown in `bodyMedium`, colour `onSurfaceVariant`, with 16 dp of horizontal padding.

### The controls
- `PreferenceSection`: a `Text` in `titleSmall`, colour `primary`, padding start 16, end 16, top 16, bottom 8 dp, with the semantics `heading()`.
- `SwitchPreference`: the Material overload `ListItem(checked, onCheckedChange, modifier, supportingContent, trailingContent, content)`, with `Modifier.semantics { role = Role.Switch }` and `trailingContent = { Switch(checked = checked, onCheckedChange = null) }`. The whole row is the target.
- `ChoicePreference`: a `Column` with a padding of 16 dp horizontal and 8 dp vertical and a spacing of 8 dp, which holds the title in `bodyLarge`, then a `SingleChoiceSegmentedButtonRow` of the full width with one `SegmentedButton` per label, `shape = SegmentedButtonDefaults.itemShape(index, labels.size)` and the default icon.
- `LevelPreference`: a `Column` with a padding of 16 dp horizontal and 8 dp vertical, which holds the title in `bodyLarge`, the slider, then a `Row` of the full width with one label per stop, each with `weight(1f)`, aligned to the start for the first, to the end for the last and centred for the one in the middle.
- A label of a segment (`labelLarge`) or of a slider (`labelMedium`) has one line and shrinks to fit: `maxLines = 1`, `autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = <font size of the style>, stepSize = 0.5.sp)`. Without it, "System" and "Suggestive" break inside the word at a font scale of 2.0 ([P3](references.md#p3-the-screen-h6-to-h9)).

### The slider
The slider is `Slider(state, onValueChange, modifier)` of Material 3 with a `SliderState`. The overload with `value` and `valueRange` is deprecated in 1.5.0 and is not used. `rememberSliderState` is not used either: it keeps its own value and does not follow the store.
```kotlin
val state = remember(labels.size) { SliderState(selectedIndex.toFloat(), labels.size - 2, 0f..labels.lastIndex.toFloat()) }
SideEffect { state.value = selectedIndex.toFloat() }
Slider(
    state = state,
    onValueChange = { value -> value.roundToInt().let { if (it != selectedIndex) onSelect(it) } },
    modifier = Modifier.semantics(mergeDescendants = true) {
        contentDescription = title
        stateDescription = labels[selectedIndex]
    },
)
```
- The thumb moves only when the stored value changes. A drag over two stops saves the first, then the second.
- `mergeDescendants = true` gives one accessible node that holds the name, the label of the level and the action `SetProgress`. Without it, the slider that a screen reader finds has no name ([P3](references.md#p3-the-screen-h6-to-h9)).
- The title and the row of labels have `clearAndSetSemantics {}`: the slider already says both.

### The strings
`feature/settings/src/main/res/values/strings.xml`, added at the end:

| Name | Text |
|---|---|
| `settings_preferences_title` | Preferences |
| `settings_preferences_description` | Theme, titles, spoilers and images |

`feature/preferences/src/main/res/values/strings.xml`, in this order:

| Name | Text |
|---|---|
| `preferences_title` | Preferences |
| `preferences_section_appearance` | Appearance |
| `preferences_theme` | Theme |
| `preferences_theme_system` | System |
| `preferences_theme_light` | Light |
| `preferences_theme_dark` | Dark |
| `preferences_dynamic_colors` | Dynamic colours |
| `preferences_dynamic_colors_description` | Use the colours of your wallpaper |
| `preferences_section_titles` | Titles |
| `preferences_titles_language` | Language of titles |
| `preferences_titles_romanized` | Romanized |
| `preferences_titles_original` | Original |
| `preferences_section_spoilers` | Spoilers |
| `preferences_spoiler_level` | Default spoiler level |
| `preferences_spoiler_hide` | Hide |
| `preferences_spoiler_minor` | Minor |
| `preferences_spoiler_all` | Spoil me! |
| `preferences_spoil_if_finished` | Spoil me if finished |
| `preferences_spoil_if_finished_description` | Shows every spoiler for the visual novels that you have finished |
| `preferences_section_images` | Images |
| `preferences_images_description` | Images above these levels are blurred |
| `preferences_sexual_level` | Sexual content |
| `preferences_sexual_safe` | Safe |
| `preferences_sexual_suggestive` | Suggestive |
| `preferences_sexual_explicit` | Explicit |
| `preferences_violence_level` | Violent content |
| `preferences_violence_safe` | Safe |
| `preferences_violence_violent` | Violent |
| `preferences_violence_brutal` | Brutal |
| `preferences_section_list` | My VN list |
| `preferences_reset_filters` | Reset filters at startup |
| `preferences_reset_filters_description` | Resets all your filters (but not the sort order) in your VN list every time the app starts. |
| `preferences_save_failed` | The change could not be saved |

Previews of `PreferencesScreen.kt`, each with `@PreviewLightDark` and `VndbaTheme(dynamicColor = false)`: `PreferencesScreenDefaults` (the defaults, dynamic colours available), `PreferencesScreenWithoutDynamicColors` (the defaults, not available), `PreferencesScreenLoading` (`choices` null). One more, `PreferencesScreenLargeFont`, has `@Preview(fontScale = 2f, widthDp = 360, heightDp = 1600)` and the last value of every control.

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `SUGGESTIVE_ABOVE` | 0.4 | score, 0 to 2 | A score strictly above it has at least the middle level | private constant, `ContentRules.kt` |
| `EXPLICIT_ABOVE` | 1.3 | score, 0 to 2 | A score strictly above it has the highest level | private constant, `ContentRules.kt` |
| `ContentMaxWidth` | 640 | dp | Cap of the content width, padding included | private constant, `PreferencesScreen.kt` |
| `STOP_TIMEOUT_MS` | 5,000 | ms | Time without a collector after which `uiState` stops | private constant, `PreferencesViewModel.kt` |

None is a remote key (`SPEC-16`). The two bounds are the definition that the VNDB site itself uses in its source, not a setting of the app. The width and the time are those of every other screen. The defaults of the preferences are choices of the owner, and a remote change of a default would change what a user sees without an action.

## States
| State | Behaviour |
|---|---|
| Loading | `choices` is null: the top bar and a `LoadingBar(Modifier.padding(innerPadding))`, no control. The store is already in memory, because the gate of the app has read it, so the state lasts until the first emission |
| Empty | Not applicable: every preference has a value |
| Error | A failed write: the snackbar "The change could not be saved", and the control keeps the stored value. A file that cannot be read: the defaults are shown, without a message, and the failure is reported |
| Offline | No difference: the lot makes no request |
| Read-only | No difference: a preference is local and needs no permission of the token |
| First run | The defaults. The screen works without a login |

## Data and API
The lot calls no endpoint. The preferences are in one DataStore file, `preferences.preferences_pb`, in `AppInfo.dataStoreDirectory`, next to the file of the session. It is not encrypted: it holds no secret and no personal data. It is not in a backup (`allowBackup` is false). A logout does not touch it (`SEC-6`).

There is no migration: no published version has the file.

## Specification
### The coroutines
| Coroutine | Scope | Context passed | Dispatcher | Its failure goes to |
|---|---|---|---|---|
| `stateIn` of `AppViewModel.uiState` (existing) | `viewModelScope` | `exceptionHandler` | `flowOn(dispatchers.io)` upstream | the effect: `onEachReporting`; the rest: the handler |
| `stateIn` of `PreferencesViewModel.uiState` | `viewModelScope` | `exceptionHandler` | `flowOn(dispatchers.io)` upstream | the handler |
| `launch` of `PreferencesViewModel.onChange`, one per change | `viewModelScope` | `exceptionHandler` | the main one for the lock, then `withContext(NonCancellable + dispatchers.io)` | caught: message and report |
| the internal coroutines of DataStore | the scope `PREFERENCES_STORE_SCOPE`: `SupervisorJob()`, `dispatchers.io` and the exception handler | none | `dispatchers.io` | the handler |
| `launch` of the report of a corruption | the scope `PREFERENCES_STORE_SCOPE` | none | `dispatchers.io` | the handler |

### Reading the store
1. `createPreferencesDataStore` calls `PreferenceDataStoreFactory.create` with a `ReplaceFileCorruptionHandler` that calls `onCorruption(it)` and returns `emptyPreferences()`, with `scope`, and with a `produceFile` that calls `directory.mkdirs()` and returns `File(directory, PREFERENCES_FILE_NAME)`. `onCorruption` launches `errorReporter.capture(it)` in the scope of the store.
2. `PreferencesDataStoreDataSource.preferences` is:
```kotlin
store.data
    .catch { failure ->
        if (failure !is IOException) throw failure
        errorReporter.capture(failure)
        emit(emptyPreferences())
    }.map { it.toUserPreferences() }
    .distinctUntilChanged()
```
3. After a read failure the flow has emitted the defaults and ends. The collector keeps them, and the next collection reads the file again. In the running app, that is the next return to the foreground after more than 5 seconds, or the next opening of the screen.
4. `toUserPreferences` reads each key on its own: an absent key, or a text that is the `storedValue` of no entry, gives the value of `UserPreferences.Default` for this preference (the code is in [contracts](contracts.md#3-the-storage-of-datapreferences)). The comparison is exact, case included.

### Saving a change
```kotlin
/** Its waiters are served in the order of their calls. */
private val writes = Mutex()

fun onChange(change: PreferenceChange) {
    viewModelScope.launch(exceptionHandler) {
        writes.withLock {
            withContext(NonCancellable + dispatchers.io) { save(change) }
        }
    }
}

private suspend fun save(change: PreferenceChange) {
    try {
        store(change)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        message.update { PreferencesMessageUiState.SaveFailed }
        errorReporter.capture(e)
    }
}
```
1. `store(change)` is an exhaustive `when` that calls the setter of the Repository for the change.
2. The lock is asked on the main dispatcher of `viewModelScope`, before the change of dispatcher, so the changes wait in the order of the taps. This is the one coroutine of the lot that does not start with `launch(dispatchers.io)` (`ARCH-STATE-18` lets an exception be written where it applies); the write itself runs on `dispatchers.io`. With `launch(dispatchers.io)`, two quick taps ask for the lock from two threads, and the order was wrong in 63 rounds out of 1,000 ([P1](references.md#p1-the-order-of-two-writes-h1-h2)).
3. `NonCancellable` lets a started write end when the user leaves the screen at once. Without it the write is lost ([P2](references.md#p2-the-failures-of-the-store-h3-to-h5)). A change that still waits for the lock when the ViewModel is cleared is lost: the write before it takes a few milliseconds, so a user cannot tap, tap again and leave in that time.
4. `errorReporter` ignores an `ExpectedFailure`, so `save` does not test it (`ARCH-STATE-20`, errata E2). `message` is a private `MutableStateFlow<PreferencesMessageUiState?>(null)`, and `onMessageShown` sets it to null. `exceptionHandler` is built as in `AppViewModel`.
5. `uiState` is `combine(choices, message, ::PreferencesUiState)`, where `choices` is `repository.preferences.map { ... }` to `PreferencesChoices`. The initial value is `PreferencesUiState(choices = null, message = null)`.

### The theme at the start and after a change
1. `AppViewModel` has the reaction:
```kotlin
private val theme: Flow<AppTheme> =
    preferencesRepository.preferences
        .map { it.toAppTheme() }
        .distinctUntilChanged()
        .onEachReporting(errorReporter) { systemNightMode.setMode(it.mode) }
```
2. `uiState` is `combine(screen, sessionReaction, theme) { screen, _, theme -> AppUiState(screen, theme) }`. The initial value is `AppUiState(AppScreen.Loading, UserPreferences.Default.toAppTheme())`.
3. `MainActivity` keeps `installSplashScreen()`, the keep condition and `enableEdgeToEdge()`. Its `setContent` block is `AppRoute()` alone.
4. `AppRoute` collects `uiState`, computes `val darkTheme = isDarkTheme(uiState.theme.mode, isSystemInDarkTheme())`, calls `SystemBarsEffect(darkTheme)`, then wraps the `when` on `screen` in `VndbaTheme(darkTheme = darkTheme, dynamicColor = uiState.theme.dynamicColors)`.
5. `isDarkTheme`: `System` gives `systemInDarkTheme`, `Light` gives false, `Dark` gives true.

### The mode given to the system
`AndroidSystemNightMode.setMode` does nothing below API 31. From API 31 it calls `context.getSystemService(UiModeManager::class.java).setApplicationNightMode(...)` once:

| `ThemeMode` | Argument |
|---|---|
| `System` | `UiModeManager.MODE_NIGHT_AUTO` |
| `Light` | `UiModeManager.MODE_NIGHT_NO` |
| `Dark` | `UiModeManager.MODE_NIGHT_YES` |

- The system keeps the mode and draws the next splash with it. The resources `values` and `values-night` of the splash do not change.
- A mode that changes the configuration recreates the Activity. The back stack and the scroll position are saved by the existing `rememberSaveable`. The same mode again recreates nothing, so the call at every start is harmless (`ARCH-STATE-17` asks for an idempotent effect).
- On API 26 to 30 the splash has the theme of the system, and the app has the chosen one.

### The system bars
Both bars are fully transparent on every screen, with every navigation mode. `SystemBarsEffect` reads `LocalActivity.current as? ComponentActivity`. When it is null (a preview), nothing happens. Otherwise a `DisposableEffect(activity, darkTheme, LocalConfiguration.current)` calls the following, with an empty `onDispose`:
```kotlin
val style =
    if (darkTheme) {
        SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    }
activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
```
`Color` is `android.graphics.Color`.
- `SystemBarStyle.auto` is not used: with it, `enableEdgeToEdge` sets `isNavigationBarContrastEnforced` to true, and from API 29 the system draws a translucent background behind the three navigation buttons, even when the two colours are transparent. `dark` and `light` set it to false.
- The configuration is a key of the effect, because `enableEdgeToEdge` applies the style of its first call again, the one of `MainActivity`, when the configuration changes without a new Activity.

### The level of an image
`sexualLevelOf` and `violenceLevelOf` use the same bounds, and test them in this order, so that a value that is not a number gets the highest level:

| Score | Sexual level | Violence level |
|---|---|---|
| not null and at most 0.4 (0.4 included) | `Safe` | `Safe` |
| not null, above 0.4 and at most 1.3 (1.3 included) | `Suggestive` | `Violent` |
| every other case: above 1.3, null, `NaN` | `Explicit` | `Brutal` |

`blursImage` is `sexualLevelOf(sexual) > sexualLevel || violenceLevelOf(violence) > violenceLevel`. With `Explicit` and `Brutal` chosen, nothing is blurred. The scores are the fields `sexual` and `violence` of an image of the API, averages of the votes from 0 to 2. An image that nobody has rated has 2.0 in the database of VNDB, so it is blurred until the highest level is chosen.

### The spoiler level of a visual novel
`spoilerLevelFor(isFinished)` is `SpoilerLevel.All` when `spoilIfFinished && isFinished`, and `spoilerLevel` otherwise. The label Finished is `VnListStatus.Finished`, of id 2. The caller gives false for a visual novel that is not in the list.
