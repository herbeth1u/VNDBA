# Lot L6 - Contracts
Purpose: define exactly what lot L6 consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-25

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| LA | `AppViewModel`, `AppUiState`, `AppScreen`, `AppRoute`, `onEachReporting`, `errorReportingExceptionHandler`, `ErrorReporter`, `ExpectedFailure`, `AppDispatchers`, `AppInfo` | [LA](../LA.md) |
| L1 | `VndbaTheme(darkTheme, dynamicColor, content)`, `AppTopBar`, `LoadingBar`, `MessageEffect`, `MessageUiState`, `UiText`, `AppNavigator.navigateOnce` and `goBack`. Real names and paths are read in the code, under `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/` and `app/src/main/kotlin/org/vndba/app/navigation/` | [L1](../L1.md) |
| L4 | `AppInfo.dataStoreDirectory`, the pattern of `sessionDataModule`, `settingsEntries`, `SettingsScreen`, `SessionTestRule`, `FakeVndb` | [L4 contracts](../L4/contracts.md#exposes) |
| L5 | the reaction of `AppViewModel` on the session, `:core:testing`, `:core:uitesting`, `scrollAndClick` of `:app` | [L5 contracts](../L5/contracts.md#exposes) |
| LE | The CI job `instrumented-tests` runs every instrumented test on API 37.2. The CI job `instrumented-tests-min-sdk` runs on API 26 only the tests that have the annotation `org.vndba.core.uitesting.MinSdkTest` of `:core:uitesting`, on a class or on a function. Both block, and `./gradlew checkInstrumentedTestResults` fails when no test ran | [contracts of LE](../LE/contracts.md#exposes) and `QUAL-10` |

## Exposes
Every block gives the module, the file path from the repository root, the exact code, then the guarantees. Visibility is public unless the code says `internal` or `private`. Imports are not written. Names that a block does not list (private helpers) are the implementer's, and no other file may depend on them. A code block that ends a signature without a body leaves the body to [behaviour](behaviour.md#specification).

### 1. The model of `:data:preferences` (new module)
File `data/preferences/src/main/kotlin/org/vndba/data/preferences/model/UserPreferences.kt`.
```kotlin
enum class ThemeMode { System, Light, Dark }

enum class TitlesLanguage { Romanized, Original }

/** [value] is the spoiler level of the kana API. */
enum class SpoilerLevel(
    val value: Int,
) {
    Hide(0),
    Minor(1),
    All(2),
}

enum class SexualLevel { Safe, Suggestive, Explicit }

enum class ViolenceLevel { Safe, Violent, Brutal }

/**
 * The preferences of the user. The constructor has no default value, so a preference that a caller forgets does not
 * compile. The defaults are in [Default].
 */
data class UserPreferences(
    val themeMode: ThemeMode,
    val dynamicColors: Boolean,
    val titlesLanguage: TitlesLanguage,
    val spoilerLevel: SpoilerLevel,
    val spoilIfFinished: Boolean,
    val sexualLevel: SexualLevel,
    val violenceLevel: ViolenceLevel,
    val resetFiltersAtStartup: Boolean,
) {
    companion object {
        /**
         * The only source of truth of the default of every preference (PREF-6). To change a default, change it here and
         * in the table of `docs/product/preferences.md`. No other code writes a default: it reads this value.
         */
        val Default: UserPreferences =
            UserPreferences(
                themeMode = ThemeMode.System,
                dynamicColors = true,
                titlesLanguage = TitlesLanguage.Romanized,
                spoilerLevel = SpoilerLevel.Hide,
                spoilIfFinished = false,
                sexualLevel = SexualLevel.Safe,
                violenceLevel = ViolenceLevel.Safe,
                resetFiltersAtStartup = false,
            )
    }
}
```
The entries of `SpoilerLevel`, `SexualLevel` and `ViolenceLevel` are declared from the mildest to the strongest, and the code compares them by this order.

### 2. The rules of `:data:preferences`
File `data/preferences/src/main/kotlin/org/vndba/data/preferences/model/ContentRules.kt`.
```kotlin
fun sexualLevelOf(score: Double?): SexualLevel

fun violenceLevelOf(score: Double?): ViolenceLevel

/** True when an image with these two scores is blurred. */
fun UserPreferences.blursImage(
    sexual: Double?,
    violence: Double?,
): Boolean

/** The spoiler level to apply to one visual novel. [isFinished] is true when the entry of the user has the label 2. */
fun UserPreferences.spoilerLevelFor(isFinished: Boolean): SpoilerLevel
```
They are pure. The bounds are in [behaviour](behaviour.md#the-level-of-an-image).

### 3. The storage of `:data:preferences`
File `data/preferences/src/main/kotlin/org/vndba/data/preferences/datastore/PreferenceKeys.kt`.
```kotlin
internal object PreferenceKeys {
    val THEME = stringPreferencesKey("theme")
    val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
    val TITLES_LANGUAGE = stringPreferencesKey("titles_language")
    val SPOILER_LEVEL = stringPreferencesKey("spoiler_level")
    val SPOIL_IF_FINISHED = booleanPreferencesKey("spoil_if_finished")
    val SEXUAL_LEVEL = stringPreferencesKey("sexual_level")
    val VIOLENCE_LEVEL = stringPreferencesKey("violence_level")
    val RESET_FILTERS = booleanPreferencesKey("reset_filters_at_startup")
}
```
File `data/preferences/src/main/kotlin/org/vndba/data/preferences/datastore/PreferenceMapping.kt`.
```kotlin
internal val ThemeMode.storedValue: String
internal val TitlesLanguage.storedValue: String
internal val SpoilerLevel.storedValue: String
internal val SexualLevel.storedValue: String
internal val ViolenceLevel.storedValue: String

internal fun Preferences.toUserPreferences(): UserPreferences {
    val default = UserPreferences.Default
    return UserPreferences(
        themeMode = ThemeMode.entries.find { it.storedValue == this[PreferenceKeys.THEME] } ?: default.themeMode,
        dynamicColors = this[PreferenceKeys.DYNAMIC_COLORS] ?: default.dynamicColors,
        titlesLanguage =
            TitlesLanguage.entries.find { it.storedValue == this[PreferenceKeys.TITLES_LANGUAGE] } ?: default.titlesLanguage,
        spoilerLevel = SpoilerLevel.entries.find { it.storedValue == this[PreferenceKeys.SPOILER_LEVEL] } ?: default.spoilerLevel,
        spoilIfFinished = this[PreferenceKeys.SPOIL_IF_FINISHED] ?: default.spoilIfFinished,
        sexualLevel = SexualLevel.entries.find { it.storedValue == this[PreferenceKeys.SEXUAL_LEVEL] } ?: default.sexualLevel,
        violenceLevel = ViolenceLevel.entries.find { it.storedValue == this[PreferenceKeys.VIOLENCE_LEVEL] } ?: default.violenceLevel,
        resetFiltersAtStartup = this[PreferenceKeys.RESET_FILTERS] ?: default.resetFiltersAtStartup,
    )
}
```
The file holds only the preferences that the user has changed. A key that was never written is null, and the mapping then takes the value of `UserPreferences.Default`: before the first change, `dynamicColors` is read as true although nothing is stored. The mapping never writes a default to the file.

Each `storedValue` is an exhaustive `when` over the entries, never the `name` of the entry, so a rename in Kotlin does not change the file:

| Type | Stored values, in the order of the entries |
|---|---|
| `ThemeMode` | `system`, `light`, `dark` |
| `TitlesLanguage` | `romanized`, `original` |
| `SpoilerLevel` | `hide`, `minor`, `all` |
| `SexualLevel` | `safe`, `suggestive`, `explicit` |
| `ViolenceLevel` | `safe`, `violent`, `brutal` |

A key, its type and a stored value never change after this lot.

File `data/preferences/src/main/kotlin/org/vndba/data/preferences/datastore/PreferencesDataStoreFactory.kt`.
```kotlin
internal const val PREFERENCES_FILE_NAME: String = "preferences.preferences_pb"

internal fun createPreferencesDataStore(
    directory: File,
    scope: CoroutineScope,
    onCorruption: (CorruptionException) -> Unit,
): DataStore<Preferences>
```
File `data/preferences/src/main/kotlin/org/vndba/data/preferences/datastore/PreferencesDataStoreDataSource.kt`.
```kotlin
/** The only class that reads or writes the file of the preferences (`ARCH-MOD-12`). */
internal class PreferencesDataStoreDataSource(
    private val store: DataStore<Preferences>,
    private val errorReporter: ErrorReporter,
) {
    val preferences: Flow<UserPreferences>

    /** Writes one key in one `edit`. Throws an `IOException` when the file cannot be read or written. */
    suspend fun <T> save(
        key: Preferences.Key<T>,
        value: T,
    )
}
```

### 4. The Repository of `:data:preferences`
File `data/preferences/src/main/kotlin/org/vndba/data/preferences/PreferencesRepository.kt`.
```kotlin
class PreferencesRepository internal constructor(
    private val local: PreferencesDataStoreDataSource,
) {
    /** The stored preferences, or the defaults. It always emits, and a file that cannot be read never makes it fail. */
    val preferences: Flow<UserPreferences>

    suspend fun setThemeMode(value: ThemeMode)

    suspend fun setDynamicColors(value: Boolean)

    suspend fun setTitlesLanguage(value: TitlesLanguage)

    suspend fun setSpoilerLevel(value: SpoilerLevel)

    suspend fun setSpoilIfFinished(value: Boolean)

    suspend fun setSexualLevel(value: SexualLevel)

    suspend fun setViolenceLevel(value: ViolenceLevel)

    suspend fun setResetFiltersAtStartup(value: Boolean)
}
```
- `preferences` is the flow of the DataSource. Each setter calls `save` once, with the key of the preference and its `storedValue` or its Boolean. A value equal to the default is stored too: it is a choice of the user, and a later change of the default does not touch it.
- A setter throws what `save` throws. The caller shows the failure.

File `data/preferences/src/main/kotlin/org/vndba/data/preferences/PreferencesDataModule.kt`.
```kotlin
/** The qualifier of the scope in which the DataStore of the preferences lives. A test replaces it. */
internal const val PREFERENCES_STORE_SCOPE: String = "preferences-store"

val preferencesDataModule: Module
```
The module has three definitions, written as those of `sessionDataModule`: `single<CoroutineScope>(named(PREFERENCES_STORE_SCOPE))`, `single { PreferencesDataStoreDataSource(...) }` and `singleOf(::PreferencesRepository)`. It includes no other module. The DataStore is not a definition of its own. `:app` provides `AppInfo`, `AppDispatchers` and `ErrorReporter`.

File `data/preferences/build.gradle.kts`: plugin `vndba.jvm.library`; `implementation` of `projects.core.common`, `projects.core.info`, `projects.core.logging`, `libs.androidx.datastore.preferences`, `libs.koin.core`; `api` of `libs.kotlinx.coroutines.core`; `testImplementation` of `projects.core.testing`, `libs.kotlinx.coroutines.test`, `libs.koin.test`, `libs.koin.test.junit4`.

### 5. The theme of the app in `:app`
File `app/src/main/kotlin/org/vndba/app/AppUiState.kt`. `AppScreen` is unchanged.
```kotlin
/** The two preferences that the root of the UI applies. */
data class AppTheme(
    val mode: ThemeMode,
    val dynamicColors: Boolean,
)

internal fun UserPreferences.toAppTheme(): AppTheme = AppTheme(mode = themeMode, dynamicColors = dynamicColors)

internal fun isDarkTheme(
    mode: ThemeMode,
    systemInDarkTheme: Boolean,
): Boolean

data class AppUiState(
    val screen: AppScreen,
    val theme: AppTheme,
)
```
File `app/src/main/kotlin/org/vndba/app/SystemNightMode.kt`.
```kotlin
/** Gives the theme of the app to the system, which draws the splash of the next start with it. */
fun interface SystemNightMode {
    fun setMode(mode: ThemeMode)
}

class AndroidSystemNightMode(
    private val context: Context,
) : SystemNightMode {
    override fun setMode(mode: ThemeMode)
}
```
File `app/src/main/kotlin/org/vndba/app/SystemBarsEffect.kt`.
```kotlin
/** Keeps the icons of the system bars readable when the theme of the app differs from the one of the system. */
@Composable
internal fun SystemBarsEffect(darkTheme: Boolean)
```
File `app/src/main/kotlin/org/vndba/app/AppViewModel.kt`. The constructor becomes:
```kotlin
class AppViewModel(
    sessionRepository: SessionRepository,
    preferencesRepository: PreferencesRepository,
    private val syncVnList: SyncVnListUseCase,
    systemNightMode: SystemNightMode,
    errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel()
```
`appStateModule` gains `single<SystemNightMode> { AndroidSystemNightMode(androidContext()) }`, `appModule` includes `preferencesFeatureModule` after `settingsFeatureModule`, and `app/build.gradle.kts` gains `implementation(projects.feature.preferences)` after `projects.feature.settings` and `implementation(projects.data.preferences)` after `projects.data.session`.

### 6. The design system
File `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/theme/Theme.kt`. One function is added, and `colorSchemeFor` calls it in place of its own comparison.
```kotlin
/** False below Android 12 (API 31), where [VndbaTheme] ignores `dynamicColor`. */
fun areDynamicColorsAvailable(): Boolean = Build.VERSION.SDK_INT >= DYNAMIC_COLOR_MIN_SDK
```

### 7. The Preferences screen: `:feature:preferences` (new module)
All files are in `feature/preferences/src/main/kotlin/org/vndba/feature/preferences/`.

`PreferencesKey.kt`, `PreferencesEntries.kt`, `PreferencesFeatureModule.kt`:
```kotlin
@Serializable
data object PreferencesKey : NavKey

fun EntryProviderScope<NavKey>.preferencesEntries(onBack: () -> Unit)

/** Includes `preferencesDataModule` and declares `viewModelOf(::PreferencesViewModel)`. */
val preferencesFeatureModule: Module
```
`PreferencesUiState.kt`:
```kotlin
/** [choices] is null until the store has answered. */
data class PreferencesUiState(
    val choices: PreferencesChoices?,
    val message: PreferencesMessageUiState?,
)

data class PreferencesChoices(
    val themeMode: ThemeMode,
    val dynamicColors: Boolean,
    val titlesLanguage: TitlesLanguage,
    val spoilerLevel: SpoilerLevel,
    val spoilIfFinished: Boolean,
    val sexualLevel: SexualLevel,
    val violenceLevel: ViolenceLevel,
    val resetFiltersAtStartup: Boolean,
)

sealed interface PreferencesMessageUiState : MessageUiState {
    data object SaveFailed : PreferencesMessageUiState {
        override val text: UiText = UiText.Resource(R.string.preferences_save_failed)
        override val actionLabel: UiText? = null
    }
}

/** One change made by the user. */
sealed interface PreferenceChange {
    data class Theme(val mode: ThemeMode) : PreferenceChange

    data class DynamicColors(val enabled: Boolean) : PreferenceChange

    data class Titles(val language: TitlesLanguage) : PreferenceChange

    data class Spoilers(val level: SpoilerLevel) : PreferenceChange

    data class SpoilIfFinished(val enabled: Boolean) : PreferenceChange

    data class Sexual(val level: SexualLevel) : PreferenceChange

    data class Violence(val level: ViolenceLevel) : PreferenceChange

    data class ResetFilters(val enabled: Boolean) : PreferenceChange
}
```
`PreferencesViewModel.kt`:
```kotlin
class PreferencesViewModel(
    private val repository: PreferencesRepository,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    val uiState: StateFlow<PreferencesUiState>

    fun onChange(change: PreferenceChange)

    fun onMessageShown()
}
```
`PreferencesRoute.kt` and `PreferencesScreen.kt`:
```kotlin
@Composable
fun PreferencesRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
)

@Composable
fun PreferencesScreen(
    uiState: PreferencesUiState,
    dynamicColorsAvailable: Boolean,
    onChange: (PreferenceChange) -> Unit,
    onMessageShown: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
)
```
`PreferenceControls.kt`, the four controls of the screen:
```kotlin
@Composable
internal fun PreferenceSection(title: String)

@Composable
internal fun SwitchPreference(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
)

/** A row of segments, one of which is selected. */
@Composable
internal fun ChoicePreference(
    title: String,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
)

/** A discrete slider with one stop per label. It shows the labels and never a number. */
@Composable
internal fun LevelPreference(
    title: String,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
)
```
File `feature/preferences/build.gradle.kts`: a copy of `feature/settings/build.gradle.kts` with the namespace `org.vndba.feature.preferences` and `projects.data.preferences` in place of `projects.data.session`.

### 8. The Settings hub: `:feature:settings`
```kotlin
fun EntryProviderScope<NavKey>.settingsEntries(
    onOpenLogin: () -> Unit,
    onOpenPreferences: () -> Unit,
)

@Composable
fun SettingsRoute(
    onOpenLogin: () -> Unit,
    onOpenPreferences: () -> Unit,
    modifier: Modifier = Modifier,
)

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onOpenLogin: () -> Unit,
    onOpenPreferences: () -> Unit,
    modifier: Modifier = Modifier,
)
```
`SettingsUiState` and `SettingsViewModel` do not change, except the KDoc of the ViewModel (step 3). `:feature:settings` does not depend on `:feature:preferences` (`ARCH-MOD-8`).

### 9. The architecture test 22
File `app/src/test/kotlin/org/vndba/app/architecture/ArchitectureRules.kt`.
```kotlin
/** The production files in which the owner has validated a `SharedFlow`, by path from the root. Never a `Channel` nor a `LiveData`. */
val allowedSharedFlowFiles: Set<String> = emptySet()

fun forbiddenStreams(
    scope: KoScope,
    allowedSharedFlow: Set<String> = allowedSharedFlowFiles,
): List<String>
```
It reads `productionFiles(scope)` without their comments, with `code()`, and reports each line that has one of the whole words `Channel`, `LiveData`, `MutableLiveData`, `SharedFlow` and `MutableSharedFlow`. The last two are accepted in a file whose path ends with an entry of `allowedSharedFlow`. The message of a violation gives the path, the word and `ARCH-STATE-8`. The test sources are not read: `VnListDaoTest` reads a flow of Room through a `Channel`.

### 10. The text of a field in the instrumented tests: `:core:uitesting`
File `core/uitesting/src/main/kotlin/org/vndba/core/uitesting/ComposeSteps.kt`, after `click`.
```kotlin
/**
 * Sets the text without focusing the field, so the keyboard stays closed. `performTextInput` opens it: the screen then
 * shrinks while the test goes on, and the next tap can miss its button on a small screen.
 */
fun ComposeTestRule.enterText(
    matcher: SemanticsMatcher,
    text: String,
) {
    waitFor(matcher)
    onNode(matcher).performSemanticsAction(SemanticsActions.SetText) { setText -> setText(AnnotatedString(text)) }
}
```
The imports to add are `androidx.compose.ui.semantics.SemanticsActions`, `androidx.compose.ui.test.performSemanticsAction` and `androidx.compose.ui.text.AnnotatedString`. The text replaces the one of the field. The module gets no new dependency.

### 11. The keyboard inset of every screen: `:app`
File `app/src/main/kotlin/org/vndba/app/AppShell.kt`, in the content of `NavigationSuiteScaffold`. The line `Box {` is replaced by:
```kotlin
// UI-11: the scaffold takes the height of its bar, but only consumes the system bar. Without this call, a
// screen with imePadding counts the bar twice, and a gap appears above the keyboard.
Box(modifier = Modifier.fillMaxSize().recalculateWindowInsets()) {
```
`fillMaxSize()` stays before `recalculateWindowInsets()`, which does nothing without a fixed size. The imports to add, after the one of `androidx.compose.foundation.layout.Box`, are `androidx.compose.foundation.layout.fillMaxSize` and `androidx.compose.foundation.layout.recalculateWindowInsets`. The content of the `Box` and the overload of `NavigationSuiteScaffold` do not change.

File `app/src/main/AndroidManifest.xml`, on the `activity` element of `.MainActivity`, after `android:theme`:
```xml
android:theme="@style/Theme.Vndba.Starting"
android:windowSoftInputMode="adjustResize">
```
The comment above `application` gets this sentence at its end: "UI-11: adjustResize gives the keyboard to the app as an inset. Without it, API 26 to 29 give no inset, and the system can move the whole window."

File `docs/product/ui-principles.md`, this row after the one of `UI-10`:

| ID | Rule | Status |
|---|---|---|
| UI-11 | A screen with a text field keeps its content above the keyboard with, in this order, `padding(innerPadding)`, `consumeWindowInsets(innerPadding)`, `imePadding()`, then the scroll. `AppShell` already removes the bar and the rail of the app from the insets, and `MainActivity` declares `adjustResize`, so no screen corrects the insets itself (owner, 2026-12-25). | Decided |

No screen changes: `LoginScreen` already has this order.

### 12. The skills that name the rules of the screens
The owner allows these three edits (Q16). Since Q18, the agents edit the skills themselves, and step 7 also replaces the former rule in `lot-workflow`, `resolve-review-threads` and the README of the skills.

File `.claude/skills/review-against-rules/SKILL.md`, two lines are replaced by:
```markdown
- UI (`docs/product/ui-principles.md`): `UI-1` to `UI-11`.
3. A missing `@Preview`, missing insets handling, a screen that ignores the adaptive rule, a screen with a text field that does not follow the order of `UI-11` or that corrects the insets itself (`ARCH-STATE-13`, `ARCH-NAV-10`, `UI-1`, `UI-2`, `UI-11`).
```
The first one replaces the line that ends with "`UI-1` to `UI-10`.", the second one the item 3 of "What to look at first".

File `.claude/skills/new-screen/SKILL.md`, section "UI rules", this line is added after the one that starts with "- Edge-to-edge":
```markdown
- A screen with a text field stays above the keyboard with the modifiers of `UI-11`, in the order of that rule. It never corrects the insets itself: `AppShell` does it.
```

### 13. The effects of Compose during the launch: `:core:uitesting`
File `core/uitesting/src/main/kotlin/org/vndba/core/uitesting/LaunchEffectsRule.kt`.
```kotlin
class LaunchEffectsRule(
    private val activityClass: Class<out Activity>,
) : ExternalResource() {
    val effectContext: TestDispatcher = StandardTestDispatcher()
}
```
- When an Activity of this class is created, the rule runs the queue of `effectContext` on the main thread, every 16 ms, until the Activity has drawn a frame or is destroyed. An Activity that is recreated is a new one.
- Its order is just before the one of the Compose rule, which is `createAndroidComposeRule<MainActivity>(ComposeUiTestConfig(effectContext = launchEffects.effectContext))`. `LoginFlowTest`, `SyncFlowTest` and `PreferencesFlowTest` use it, and no test uses `UnconfinedTestDispatcher` for Compose: it resumes Compose on the thread that emits ([P9](references.md#p9-the-compose-rule-on-two-threads-h21-and-h22)).
- The module gets no new dependency.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L6-I1 | Without a file, `preferences` emits `UserPreferences.Default`, whose eight values are the defaults of [preferences](../../product/preferences.md) | `PreferencesRepositoryTest.withoutAFileEveryPreferenceHasItsDefault` in [tests](tests.md#tests) |
| L6-I2 | A saved value is read again after the process ends, and saving one preference changes no other key | `PreferencesRepositoryTest.everyValueSurvivesARestart`, `PreferencesRepositoryTest.aSetterWritesOnlyItsKey` in [tests](tests.md#tests) |
| L6-I3 | A stored value that the app does not know reads as the default of this preference only | `PreferencesRepositoryTest.anUnknownValueReadsAsTheDefaultOfItsPreference` in [tests](tests.md#tests) |
| L6-I4 | `preferences` always emits: a corrupted file and a file that cannot be read give the defaults and are reported | `PreferencesRepositoryTest.aCorruptedFileGivesTheDefaultsAndIsReportedOnce`, `PreferencesRepositoryTest.anUnreadableFileGivesTheDefaultsAndIsReported` in [tests](tests.md#tests) |
| L6-I5 | An image is blurred when at least one of its two levels is above the level chosen for it, and an image without a score has the highest level | `ContentRulesTest.anImageIsBlurredAboveEitherLevel`, `ContentRulesTest.theBoundsOfTheTwoScores` in [tests](tests.md#tests) |
| L6-I6 | A finished visual novel is shown with the level `All` when "Spoil me if finished" is on, and every other case has the default level | `ContentRulesTest.theSpoilerLevelOfAVisualNovel` in [tests](tests.md#tests) |
| L6-I7 | The changes are saved one after the other in the order of the taps, and the last one wins | `PreferencesViewModelTest.theChangesAreSavedInTheOrderOfTheTaps` in [tests](tests.md#tests) |
| L6-I8 | A write that has started ends, even when the screen is closed | `PreferencesViewModelTest.aStartedWriteEndsAfterTheScreenIsClosed` in [tests](tests.md#tests) |
| L6-I9 | A control shows the stored value: after a failed write it still shows the former one, with a message | `PreferencesViewModelTest.aFailedWriteShowsAMessageAndKeepsTheValue` in [tests](tests.md#tests) |
| L6-I10 | The splash stays until the preferences are read, so no frame is drawn with another theme | `AppViewModelTest.theGateWaitsForThePreferences` in [tests](tests.md#tests) |
| L6-I11 | The mode given to the system is the stored theme, at every start and after every change | `AppViewModelTest.theSystemReceivesTheStoredTheme` in [tests](tests.md#tests) |
