# Lot L7 - Contracts
Purpose: define exactly what lot L7 consumes and what it exposes, so that the later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-28

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L1 | `SearchField`, `CardShell`, `StatusBanner`, `EmptyState`, `AppIcon`, `UiText`, `FastScroller` | [ui-principles](../../product/ui-principles.md#fast-scroller) and `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem` |
| L2 | `createOkHttpClient` | [L2, block 1](../L2/contracts.md#1-generic-http-client-corenetwork) |
| L3 | `VnListCard`, `VnListCriteria`, `applyCriteria`, `TextFilter`, `filterByText`, `VnListRepository.observeCards`, `observeLabels` | [L3, block 3](../L3/contracts.md#3-models-and-pure-functions-of-datavnlist) and [block 4](../L3/contracts.md#4-datasource-repository-and-koin-module-of-datavnlist) |
| L4 | `SessionRepository.session`, `clearSession`, `LogOutUseCase`, `LogInUseCase` | [L4, block 4](../L4/contracts.md#4-the-repository-and-the-koin-module-of-datasession) and [block 5](../L4/contracts.md#5-use-cases-of-domainsession) |
| L5 | `VnListRepository.syncState`, `clearList`, `SyncVnListUseCase`, the banners and the pull gesture of `VnListScreen` | [L5, block 4](../L5/contracts.md#4-the-repository-of-datavnlist) and [block 9](../L5/contracts.md#9-my-vn-list-featurevnlist) |
| L6 | `PreferencesRepository`, `UserPreferences`, `TitlesLanguage`, `blursImage`, `enterText`, `LaunchEffectsRule`, `PreferencesTestRule` | [L6, blocks 1 to 4](../L6/contracts.md#1-the-model-of-datapreferences-new-module) and [block 10](../L6/contracts.md#10-the-text-of-a-field-in-the-instrumented-tests-coreuitesting) |
| LT | `RemoteConfigRepository.config`, `ConsentTestRule`, the order of the test rules | [LT, block 8](../LT/contracts.md#8-the-remote-configuration-dataconfig-new-module) and [block 16](../LT/contracts.md#16-the-rules-for-the-instrumented-tests-of-app) |

## Exposes
### 1. The images: `:core:media` (new module)
Module `:core:media`, an Android library. File `core/media/build.gradle.kts`:
```kotlin
plugins {
    id("vndba.android.library")
    id("vndba.compose")
}

android {
    namespace = "org.vndba.core.media"
}

dependencies {
    implementation(projects.core.network)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
}
```
File `core/media/src/main/kotlin/org/vndba/core/media/ImageLoading.kt`:
```kotlin
package org.vndba.core.media

/**
 * Registers the image loader of the app. The loader, its `OkHttpClient` and its disk cache are created at the first
 * image, never here (`PROD-7`). Call it once, in `Application.onCreate`.
 */
fun installImageLoader() {
    SingletonImageLoader.setSafe { context -> createImageLoader(context) }
}

/** One loader with its own `OkHttpClient` (`ARCH-DATA-14`, ADR 0016) and the default caches of Coil. */
internal fun createImageLoader(context: PlatformContext): ImageLoader =
    ImageLoader
        .Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { createOkHttpClient() })) }
        .build()
```
File `core/media/src/main/kotlin/org/vndba/core/media/NetworkImage.kt`:
```kotlin
package org.vndba.core.media

/**
 * An image of the network that fills the size given by [modifier], cropped to it. Nothing is drawn while it loads, when
 * [url] is null and when it cannot be loaded: the caller draws the background. With [isBlurred], the image is decoded
 * on 10 x 15 pixels and enlarged, so it never exists in detail on the screen or in the memory cache.
 *
 * It has no content description: the text beside it names what it shows.
 */
@Composable
fun NetworkImage(
    url: String?,
    isBlurred: Boolean,
    modifier: Modifier = Modifier,
)

/** The request of [NetworkImage]. */
internal fun imageRequest(context: PlatformContext, url: String, isBlurred: Boolean): ImageRequest
```
The body of both functions is in [behaviour](behaviour.md#the-cover-and-its-blur).

Guarantees:
1. No type of Coil is visible outside the module. No name of the module contains `Vn`, `Vndb` or `Vndba` (`ARCH-DEP-3`).
2. The module has no Koin module, like `:core:network`: it holds no definition.
3. The lots L8, L9, L11, L13 and L14 show their images with `NetworkImage`.

### 2. The catalog
In `gradle/libs.versions.toml`, in `[versions]` after `collectionsImmutable`, then in `[libraries]` after `kotlinx-collections-immutable`:
```toml
# https://github.com/coil-kt/coil/releases/tag/3.7.0
coil = "3.7.0"

# The images (ADR 0016), used by :core:media only
coil-compose = { module = "io.coil-kt.coil3:coil-compose", version.ref = "coil" }
coil-network-okhttp = { module = "io.coil-kt.coil3:coil-network-okhttp", version.ref = "coil" }
```

### 3. The list functions of `:data:vnlist`
Module `:data:vnlist`, package `org.vndba.data.vnlist.model`.

In `VnListCriteria.kt`, `VnListCriteria` gets a companion, and the last sentence of its KDoc becomes "`VnListCriteria()` is \"no filter, sorted by id ascending\"; [Default] is what the screen shows until the user changes it.":
```kotlin
    companion object {
        /** The first criteria of My VN list, and the only source of truth of this default: Playing first. */
        val Default: VnListCriteria = VnListCriteria(sort = VnListSort.Status, direction = SortDirection.Ascending)
    }

    /** The same sort without any filter. */
    fun withoutFilters(): VnListCriteria = VnListCriteria(sort = sort, direction = direction)
```
In `VnListSelection.kt`, the branch `VnListSort.Status` of `comparator()` becomes `statusOrder(ascending)`:
```kotlin
/** The status first, then the entry changed last, whatever the direction, then the id (ADR 0033). */
private fun statusOrder(ascending: Boolean): Comparator<VnListCard> =
    Comparator { a, b ->
        val byStatus = compareNullable(ascending, a.statusKey, b.statusKey)
        val byChange = if (byStatus == 0) b.lastmod.compareTo(a.lastmod) else byStatus
        byChange.takeIf { it != 0 } ?: idAscending(a, b)
    }
```
The KDoc of `applyCriteria` says: "The ties go to the id ascending, except those of the status, which go to the entry changed last, then to the id".

In `VnListModels.kt`, the properties `lengthBand` and `statusKey` become public, with the KDoc "The band 1 to 5 of the length, or null when it is unknown." and "The lowest label id among 1 to 4, or null for an entry without a status.".

New file `VoteChips.kt`:
```kotlin
/** The votes that the chip [number], 1 to 10, selects: the raw votes with the same first number, 10 being 100 only. */
fun voteChip(number: Int): VoteSelection.Range
```

### 4. The stored sort and filters of `:data:vnlist`
The file follows the only pattern of the project for a DataStore ([data layer](../../architecture/data-layer.md#a-datastore-file), `ARCH-DATA-17`): `:data:preferences` with other names. The one addition is the reset of the filters at the start of a process.

Package `org.vndba.data.vnlist.datastore`, file `VnListDataStoreFactory.kt`:
```kotlin
internal const val VNLIST_FILE_NAME: String = "vnlist.preferences_pb"

/**
 * Builds the DataStore of the sort and the filters of My VN list. It does no disk access until the first read or write
 * (`PROD-7`). A corrupted file is replaced by empty preferences after [onCorruption] ran.
 */
internal fun createVnListDataStore(
    directory: File,
    scope: CoroutineScope,
    onCorruption: (CorruptionException) -> Unit,
): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler =
            ReplaceFileCorruptionHandler {
                onCorruption(it)
                emptyPreferences()
            },
        scope = scope,
        produceFile = {
            directory.mkdirs()
            File(directory, VNLIST_FILE_NAME)
        },
    )
```
File `VnListCriteriaMapping.kt`:
```kotlin
internal fun Preferences.toVnListCriteria(): VnListCriteria

/** Removes the six keys, then writes the keys of [criteria]. */
internal fun MutablePreferences.write(criteria: VnListCriteria)
```
File `VnListDataStoreDataSource.kt`:
```kotlin
/** The only class that reads or writes the file of the sort and the filters (`ARCH-MOD-12`). */
internal class VnListDataStoreDataSource(
    private val store: DataStore<Preferences>,
) {
    /**
     * The stored criteria. When the file cannot be read, the default is emitted and the flow ends: the next collection
     * reads the file again. This failure is not reported, like those of the other files.
     */
    val criteria: Flow<VnListCriteria> =
        store.data
            .catch { failure ->
                if (failure !is IOException) throw failure
                emit(emptyPreferences())
            }.map { it.toVnListCriteria() }
            .distinctUntilChanged()

    /** Replaces the stored criteria in one `edit`. Throws an `IOException` when the file cannot be written. */
    suspend fun update(transform: (VnListCriteria) -> VnListCriteria) {
        store.edit { it.write(transform(it.toVnListCriteria())) }
    }
}
```
Package `org.vndba.data.vnlist`, file `VnListCriteriaRepository.kt`. The body of `resetOnce` is in [behaviour](behaviour.md#the-stored-sort-and-filters):
```kotlin
/**
 * The sort and the filters of My VN list. The file is the source of truth. The first use in a process removes the
 * filters when "Reset filters at startup" is on.
 */
class VnListCriteriaRepository internal constructor(
    private val local: VnListDataStoreDataSource,
    private val preferencesRepository: PreferencesRepository,
) {
    private val mutex = Mutex()

    /** Guarded by [mutex]. */
    private var isStarted = false

    /** The stored criteria, or the default. It always emits, and a file that cannot be read never makes it fail. */
    val criteria: Flow<VnListCriteria> =
        flow {
            resetOnce()
            emitAll(local.criteria)
        }

    /** Stores the result of [transform]. Throws an `IOException` when the file cannot be written. */
    suspend fun update(transform: (VnListCriteria) -> VnListCriteria) {
        resetOnce()
        local.update(transform)
    }

    /** Removes every filter and keeps the sort: used when the list is erased. Throws like [update]. */
    suspend fun clearFilters() = local.update { it.withoutFilters() }
}
```
File `VnListDataModule.kt`:
```kotlin
/** The qualifier of the scope in which the DataStore of the sort and the filters lives. A test replaces it. */
internal const val VNLIST_STORE_SCOPE: String = "vnlist-store"

/** Alone in its module, so that an instrumented test can start it again without a second DataStore on the file. */
val vnListCriteriaModule: Module =
    module {
        singleOf(::VnListCriteriaRepository)
    }

/**
 * The Koin module of `:data:vnlist` (ARCH-MOD-9). The DAO, `AppDispatchers`, `AppInfo`, `ErrorReporter` and the `Clock`
 * are provided by `:app`. Nothing here makes a request or reads the disk when it is created (`PROD-7`).
 */
val vnListDataModule =
    module {
        includes(vndbClientModule, preferencesDataModule, vnListCriteriaModule)
        single<CoroutineScope>(named(VNLIST_STORE_SCOPE)) {
            val dispatchers = get<AppDispatchers>()
            val handler =
                errorReportingExceptionHandler(get<ErrorReporter>(), CoroutineScope(SupervisorJob() + dispatchers.io))
            CoroutineScope(SupervisorJob() + dispatchers.io + handler)
        }
        // The DataStore is not a definition of its own: only the DataSource may touch the file (ARCH-MOD-12).
        single {
            val errorReporter = get<ErrorReporter>()
            val scope = get<CoroutineScope>(named(VNLIST_STORE_SCOPE))
            VnListDataStoreDataSource(
                createVnListDataStore(
                    directory = get<AppInfo>().dataStoreDirectory,
                    scope = scope,
                    onCorruption = { scope.launch { errorReporter.capture(it) } },
                ),
            )
        }
        singleOf(::VnListDatabaseDataSource)
        singleOf(::VnListRemoteDataSource)
        singleOf(::VnListRepository)
    }
```
`VnListRepository` gets a last constructor parameter `private val criteriaRepository: VnListCriteriaRepository`, and `clearList` calls `criteriaRepository.clearFilters()` after `status.value = RunStatus()`, inside the lock. A failure propagates, like one of `local.clear()`: the logout stops before the session is cleared, and the user can repeat it. Its KDoc says "erases the five tables, forgets the last failure and removes the filters".

`data/vnlist/build.gradle.kts` gets `implementation(projects.data.preferences)`, `implementation(projects.core.info)`, `implementation(projects.core.logging)` and `implementation(libs.androidx.datastore.preferences)`. An edge already declared is not repeated.

Guarantees:
1. Lots L8 and L10 never touch the criteria. A change of an entry reaches the screen through `observeCards`.
2. `VnListCriteriaRepository` is the only writer of `vnlist.preferences_pb`.

### 5. The icons and the field of `:domain:designsystem`
`AppIcon` gets three entries, after `VisibilityOff`: `Filter(R.drawable.ds_ic_filter_list)`, `ExpandMore(R.drawable.ds_ic_expand_more)`, `Sort(R.drawable.ds_ic_sort)`. The three drawables are created in `domain/designsystem/src/main/res/drawable`:

| File | `viewportWidth` x `viewportHeight` | `pathData` |
|---|---|---|
| `ds_ic_filter_list.xml` | 24 x 24 | `M10,18h4v-2h-4v2zM3,6v2h18V6H3zM6,13h12v-2H6v2z` |
| `ds_ic_expand_more.xml` | 24 x 24 | `M16.59,8.59L12,13.17 7.41,8.59 6,10l6,6 6,-6z` |
| `ds_ic_sort.xml` | 24 x 24 | `M3,18h6v-2H3v2zM3,6v2h18V6H3zM3,13h12v-2H3v2z` |

Their other attributes are those of `ds_ic_close.xml`; `ds_ic_sort.xml` also has `android:autoMirrored="true"`.

`SearchField` (`components/SearchField.kt`):
```kotlin
@Composable
fun SearchField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: AppIcon = AppIcon.Search,
    onSearch: () -> Unit = {},
)
```
Its placeholder becomes `Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis)`: at the font scale 2 it wrapped on two lines ([P5](references.md#p5-the-screen-at-the-font-scale-2-h9)).

### 6. The card of a visual novel: `:domain:designsystem`
`domain/designsystem/build.gradle.kts` gets `implementation(projects.core.media)` and `implementation(libs.androidx.activity.compose)`. Package `org.vndba.domain.designsystem.card`, files `VnCardUi.kt`, `VnCardColors.kt` and `VnCard.kt`:
```kotlin
/** What a card shows, prepared by a ViewModel (`UI-8`). [id] is the id of VNDB, for example `v4`. */
data class VnCardUi(
    val id: String,
    val title: String,
    val info: UiText?,
    /** The same information for a compact card: the name of the length without its hours. */
    val compactInfo: UiText?,
    val coverUrl: String?,
    val isCoverBlurred: Boolean,
    val vote: VnCardVoteUi?,
    val labels: ImmutableList<VnCardLabelUi>,
    /** The labels of a compact card: [labels] without the custom ones. */
    val compactLabels: ImmutableList<VnCardLabelUi>,
)

data class VnCardVoteUi(val text: String, val tone: VoteTone)

data class VnCardLabelUi(val id: Int, val text: UiText, val tone: LabelTone)

enum class VoteTone { Low, Medium, High }

enum class LabelTone { Playing, Finished, Stalled, Dropped, Wishlist, Neutral }

/** The colour of a label, the same on a card and in a panel. */
@Composable
@ReadOnlyComposable
fun LabelTone.color(): Color

@Composable
fun VnCard(
    card: VnCardUi,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
)

/** The place of a [VnCard] while the content loads, with its sizes. File `VnCardPlaceholder.kt`. */
@Composable
fun VnCardPlaceholder(
    isCompact: Boolean,
    modifier: Modifier = Modifier,
)
```
Guarantees:
1. `VnCard` formats nothing and reads no preference.
2. Lot L8 gives `onClick`; lot L11 uses the same card and the same placeholder for its results. The values of the layout are in [behaviour](behaviour.md#the-card).

### 7. The floating panel: `:domain:designsystem`
The accent of the theme comes first. Package `org.vndba.domain.designsystem.theme`, new file `AccentColors.kt`:
```kotlin
/** The strong accent of the app, and the colour of what is written on it. */
@Immutable
internal data class AccentColors(val container: Color, val content: Color)

/** The seed `#2979FF` with white: the accent of the two static schemes. */
internal val SeedAccentColors: AccentColors = AccentColors(container = Color(0xFF2979FF), content = Color.White)

/** `primary` and `onPrimary` of [scheme] when it is dynamic, otherwise [SeedAccentColors]. */
internal fun accentColors(scheme: ColorScheme, isDynamic: Boolean): AccentColors

/** Given by [VndbaTheme]. The default is for a composition without the theme. */
internal val LocalAccentColors: ProvidableCompositionLocal<AccentColors> = staticCompositionLocalOf { SeedAccentColors }
```
In `Theme.kt`, `VndbaTheme` keeps its signature. It computes `val isDynamic = dynamicColor && areDynamicColorsAvailable()` and `val scheme = colorSchemeFor(darkTheme, isDynamic)`, whose second parameter is renamed `isDynamic` and which no longer reads the version of Android, then wraps `MaterialTheme` in `CompositionLocalProvider(LocalAccentColors provides accentColors(scheme, isDynamic))`.

Package `org.vndba.domain.designsystem.panel`, file `FloatingPanel.kt`:
```kotlin
internal enum class FloatingPanelValue { Expanded, Collapsed }

/** The position of a [FloatingPanel]: UI state only (`ARCH-STATE-2`). */
@Stable
class FloatingPanelState internal constructor(
    internal val draggable: AnchoredDraggableState<FloatingPanelValue>,
) {
    /** True as soon as the panel moves to its expanded position. */
    val isExpanded: Boolean

    /** The height of the header, measured, in pixels. 0 before the first layout. */
    var headerHeightPx: Int
        internal set
}

/**
 * The position survives a recreated Activity and a change of destination. [initiallyExpanded] is for the previews: a
 * screen never gives it.
 */
@Composable
fun rememberFloatingPanelState(initiallyExpanded: Boolean = false): FloatingPanelState

/**
 * A panel that floats at the bottom of its parent, with a header that is always visible. [maxHeight] is the height that
 * the header and the content may use together. [bottomInset] is drawn under the content in its colour. [summary] is the
 * end of the header; its parameter says that the header is stacked. The header gives its text colour through
 * `LocalContentColor`, so [summary] names no colour. Back collapses the panel.
 */
@Composable
fun FloatingPanel(
    state: FloatingPanelState,
    title: String,
    maxHeight: Dp,
    bottomInset: Dp,
    summary: @Composable (isStacked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
)
```
Two strings are added to the resources of the module: `ds_panel_expanded` "Expanded", `ds_panel_collapsed` "Collapsed". Lot L8 uses the same panel for "Edit your lists". The gestures and the sizes are in [behaviour](behaviour.md#the-floating-panel).

### 8. My VN list: `:feature:vnlist`
`feature/vnlist/build.gradle.kts` gets `implementation(projects.data.preferences)`.

`VnListUiState.kt`:
```kotlin
enum class VnListScreenStatus { Loading, NotConnected, TokenRejected, FirstSync, FirstSyncFailed, Empty, Content }

data class VnListUiState(
    val status: VnListScreenStatus,
    val canRefresh: Boolean = false,
    val isRefreshing: Boolean = false,
    val showTokenRejected: Boolean = false,
    val showLimitedAccess: Boolean = false,
    val failure: VnListFailureUi? = null,
    /** Why the local list is incomplete, or null when it is complete (`L5-I20`). */
    val incomplete: UiText? = null,
    val cards: ImmutableList<VnCardUi> = persistentListOf(),
    /** One label per item of the list, the banners included. */
    val indexLabels: ImmutableList<String> = persistentListOf(),
    /** Changes with the sort, the filters and the text: the list then goes back to its top. */
    val selectionKey: String = "",
    /** Not null exactly when [status] is `Content`. */
    val panel: VnListPanelUi? = null,
    val tokenPageUrl: String,
)

data class VnListPanelUi(
    /** The formatted number, which is the start of [count]. */
    val countNumber: String,
    val count: UiText,
    /** Null when no filter is active. */
    val activeFilters: UiText?,
    val sort: VnListSortOption,
    val direction: SortDirection,
    val status: VnListStatus?,
    val wishlist: WishlistGroup?,
    val isAnyVoteSelected: Boolean,
    val isNoVoteSelected: Boolean,
    val voteNumbers: ImmutableSet<Int>,
    val customLabels: ImmutableList<VnListLabelUi>,
)

data class VnListLabelUi(val id: Int, val name: String, val isSelected: Boolean)

/** The eight chips of "Sort by", in this order. The title follows the "Language of titles". */
enum class VnListSortOption { Id, Title, ReleaseDate, Length, Popularity, Rating, Status, Vote }

/** What the user does in the panel. */
sealed interface VnListPanelAction {
    data class SelectSort(val sort: VnListSortOption) : VnListPanelAction
    data class SelectDirection(val direction: SortDirection) : VnListPanelAction
    data class ToggleStatus(val status: VnListStatus) : VnListPanelAction
    data class ToggleWishlist(val wishlist: WishlistGroup) : VnListPanelAction
    data object ToggleAnyVote : VnListPanelAction
    data object ToggleNoVote : VnListPanelAction
    data class ToggleVote(val number: Int) : VnListPanelAction
    data class ToggleLabel(val id: Int) : VnListPanelAction
    data object ClearFilters : VnListPanelAction
}
```
`VnListFailureUi` does not change. `count` and `detail` are deleted.

`VnListViewModel.kt`:
```kotlin
class VnListViewModel(
    sessionRepository: SessionRepository,
    vnListRepository: VnListRepository,
    private val criteriaRepository: VnListCriteriaRepository,
    preferencesRepository: PreferencesRepository,
    remoteConfigRepository: RemoteConfigRepository,
    private val syncVnList: SyncVnListUseCase,
    private val clock: Clock,
    errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    /** The text of the field (`ARCH-STATE-3`, `ARCH-STATE-4`). Empty at each start of the process. */
    val query: StateFlow<TextFieldState>
    val uiState: StateFlow<VnListUiState>

    fun onRefresh()
    fun onPanelAction(action: VnListPanelAction)

    /** The button of the empty result: clears the text and the filters, keeps the sort. Called on the main thread. */
    fun onClearTextAndFilters()
}
```
`VnListRoute(onOpenLogin, modifier)` keeps its signature. `VnListScreen.kt`:
```kotlin
@Composable
fun VnListScreen(
    uiState: VnListUiState,
    query: TextFieldState,
    onOpenLogin: () -> Unit,
    onOpenTokens: () -> Unit,
    onRefresh: () -> Unit,
    onPanelAction: (VnListPanelAction) -> Unit,
    onClearTextAndFilters: () -> Unit,
    modifier: Modifier = Modifier,
)
```
New internal files of the same package, one per role: `VnListContent.kt` (`internal @Composable fun VnListContent`, the list, its fade and its panel, and `internal fun LazyListScope.banners`, used by the skeleton too), `VnListSkeleton.kt` (`internal @Composable fun VnListSkeleton`), `FilterFieldScroll.kt` (below), `AdvancedFilters.kt` (`internal @Composable fun AdvancedFiltersContent`, `internal @Composable fun AdvancedFiltersSummary`), `VnListPresentation.kt` (the pure functions of [behaviour](behaviour.md#the-flows-of-the-viewmodel)). `VnListFeatureModule` also includes `preferencesDataModule`.
```kotlin
/**
 * Moves the filter field with the list: UI state only (`ARCH-STATE-2`). [topItemScroll] gives the distance scrolled in
 * the first item, or null when that item is out of the screen.
 */
@Stable
internal class FilterFieldScroll(private val topItemScroll: () -> Int?) : NestedScrollConnection {
    /** The distance that takes the field out of the screen. 0 before the first layout. */
    var travelPx: Int

    /** The vertical position of the field: 0 when it is shown, `-travelPx` when it is out. */
    val offsetPx: Int

    fun show()
}
```

### 9. The app
`VndbaApplication.onCreate` calls `installImageLoader()` after `startKoin`. `app/build.gradle.kts` gets `implementation(projects.core.media)`. `settings.gradle.kts` gets `include(":core:media")` after `include(":core:network")`.

In `app/src/debug/kotlin/org/vndba/app/debug/DebugShell.kt`, the padding of the button of `DebugShellOverlay` becomes `padding(end = 16.dp, bottom = 88.dp)`: at 16 dp it covers the number in the header of the panel, on every debug build. Lot L8 deletes this button, see [README](README.md#open-points).

### 10. The shared code of the instrumented tests of `:app`
In `app/src/androidTest/kotlin/org/vndba/app`:
```kotlin
/**
 * Starts and ends each test with the default sort and without a filter. Order 2 or less: before the Activity starts and
 * after `PreferencesTestRule`.
 */
internal class ListCriteriaTestRule : ExternalResource() {
    val repository: VnListCriteriaRepository get() = GlobalContext.get().get()

    /** Gives a new Repository on the same file: its first use is the start of a process again. */
    fun restartRepository() {
        unloadKoinModules(vnListCriteriaModule)
        loadKoinModules(vnListCriteriaModule)
    }
}
```
`before` and `after` call `repository.update { VnListCriteria.Default }` in `runBlocking`.

`FakeVndb.Entry` becomes `Entry(id, lastmod, isPrivate = false, title: String = "VN $id", labels: List<Int> = emptyList(), vote: Int? = null)`. `toJson` writes the three values, `labels` as an array of objects with `id` and `label`, `vote` only when it is not null. `FakeVndb.labels()` returns the ids 0 to 7 with the names of `API-PIT-26` and one custom label, 10, "Favourites". The new property `var isTokenRejected: Boolean`, false after `reset()`, makes every request answer 401.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L7-I1 | A change of the sort, of a filter or of the text reaches the cards without a request to VNDB and without a second read of the database | `VnListViewModelTest.aChangeOfTheSelectionReadsNothingAgain` in [tests](tests.md#test-list) |
| L7-I2 | The number of the header is the number of cards of the list | `VnListViewModelTest.theCountIsTheNumberOfCards` in [tests](tests.md#test-list) |
| L7-I3 | The sort is kept at every start. The filters are erased at the start of a process when "Reset filters at startup" is on, and at no other moment of its life | `VnListCriteriaRepositoryTest.theFiltersFollowThePreferenceAtTheStart` in [tests](tests.md#test-list) |
| L7-I4 | The typed text is never written to the disk | `VnListCriteriaRepositoryTest.theFileHoldsTheSixKeysOnly` in [tests](tests.md#test-list) |
| L7-I5 | No filter stays after the list is erased | `VnListCriteriaRepositoryTest.clearListRemovesTheFilters` in [tests](tests.md#test-list) |
| L7-I6 | A file that cannot be read or written never stops the list or the panel: the choice that is shown is the stored one, or the default | `VnListCriteriaRepositoryTest.aFailedWriteKeepsTheStoredChoice` in [tests](tests.md#test-list) |
| L7-I7 | Two entries of the same status are ordered by the last change first, in both directions | `VnListSelectionTest.theStatusTiesGoToTheLastChange` in [tests](tests.md#test-list) |
| L7-I8 | A cover above the chosen levels is only decoded on 10 x 15 pixels | `ImageRequestTest.aBlurredImageIsDecodedOnTenByFifteenPixels` in [tests](tests.md#test-list) |
| L7-I9 | An expired session never hides a local list | `VnListViewModelTest.anExpiredSessionKeepsTheList` in [tests](tests.md#test-list) |
| L7-I10 | The keyboard never opens before a tap on the field | `VnListFlowTest.theKeyboardStaysClosedAtLaunch` in [tests](tests.md#test-list) |
| L7-I11 | An incomplete list is never shown as complete | `VnListViewModelTest.anIncompleteListSaysSo` in [tests](tests.md#test-list) |
