# Lot L9 - Contracts
Purpose: define exactly what lot L9 consumes and what it exposes, so that the later lots depend on these names and on nothing else.
Status: draft, last reviewed 2027-01-01

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L1, L7 | `EmptyState`, `ErrorState`, `OfflineState`, `StatusBanner`, `StateAction`, `ShimmerBox`, `LoadingBar`, `FastScroller`, `VnCard`, `NetworkImage` | [L7, block 1](../L7/contracts.md#1-the-images-coremedia-new-module), [L7, block 6](../L7/contracts.md#6-the-card-of-a-visual-novel-domaindesignsystem) and `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem` |
| L2 | `VndbApi`, `VndbFilter`, `vnQuery`, `characterQuery`, `releaseQuery` | `support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient` |
| L6 | `UserPreferences`, `PreferencesRepository`, `blursImage`, `spoilerLevelFor` | [L6, block 1](../L6/contracts.md#1-the-model-of-datapreferences-new-module) |
| L8 | `VnDetailsKey`, `VnDetailsRepository`, `RefreshVnDetailsUseCase`, `CollapsingHeaderState`, the glass, the gallery, `RoundIconButton`, the parts of a panel | [L8, exposes](../L8/contracts.md#exposes) |
| LP | `ParseDescriptionUseCase`, `FormattedText`, `deepLinkKey`, `AppNavigator.openLink`, `NavigationState.atLink` | [LP, block 2](../LP/contracts.md#2-the-formatted-text-domaindesignsystem) and [LP, block 4](../LP/contracts.md#4-the-deep-links-app) |
| LT | `RemoteConfigRepository.config`, its member `genres` | [LT, block 8](../LT/contracts.md#8-the-remote-configuration-dataconfig-new-module) |

## Exposes
The root of the sources of a module `:a:b` is `a/b/src/main/kotlin/org/vndba/a/b`. Below, a file name alone is in that root, in the folder that the text gives.

### 1. The identifiers: `:support:vndbmodel`
Files `CharacterId.kt` and `ReleaseId.kt`, in `support/vndbmodel/src/main/kotlin/org/vndba/support/vndbmodel`. Each one is the copy of `VnId.kt` with its own letter: `c` for a character, `r` for a release.
```kotlin
@Serializable(with = CharacterIdSerializer::class)
@JvmInline
value class CharacterId(val number: Int) {
    init { require(number >= 1) { "A character number is at least 1, was $number" } }
    override fun toString(): String = "c$number"
    companion object { fun parse(value: String): CharacterId? }
}

@Serializable(with = ReleaseIdSerializer::class)
@JvmInline
value class ReleaseId(val number: Int) {
    init { require(number >= 1) { "A release number is at least 1, was $number" } }
    override fun toString(): String = "r$number"
    companion object { fun parse(value: String): ReleaseId? }
}
```
Guarantees:
1. `parse` refuses what `VnId.parse` refuses: another letter, a capital, a leading zero, 0, a number above `Int.MAX_VALUE`.
2. Each serializer writes the text and throws a `SerializationException` for an invalid one.

### 2. The filters of the client: `:support:vndbclient`
File `VndbFilter.kt`, four classes, written as `VnOfFilter` is:
```kotlin
/** `["id","=","c<n>"]`, on `/character`. */
class CharacterIdFilter(val id: CharacterId) : VndbFilter()      // predicateCount = 1

/** `["id","=","r<n>"]`, on `/release`. */
class ReleaseIdFilter(val id: ReleaseId) : VndbFilter()          // predicateCount = 1

/** `["character","=",["id","=","c<n>"]]`, on `/vn`. */
class VnWithCharacterFilter(val id: CharacterId) : VndbFilter()  // predicateCount = 2

/** `["release","=",["id","=","r<n>"]]`, on `/vn`. */
class VnWithReleaseFilter(val id: ReleaseId) : VndbFilter()      // predicateCount = 2
```
The sort of these requests, `VnSort.Released`, exists.

### 3. The models: `:data:vndetails`
Package `org.vndba.data.vndetails.model`. In `VnDetailsModels.kt`:
```kotlin
// Relation: two members after `devstatus`, and one computed value.
val length: Int?,
val lengthMinutes: Int?,
// in the body
val lengthBand: LengthBand? = LengthBand.of(length, lengthMinutes)

// VnRelease: one member after `extlinks`.
val images: List<ReleaseImage>,

/** An image of a release. [vn] is null when it concerns every visual novel of the release. */
data class ReleaseImage(
    val image: VnImage,
    val type: ReleaseImageType?,
    val photo: Boolean?,
    val vn: VnId?,
    val languages: List<Language>,
)

/** A visual novel as its card shows it, on the page of a character or of a release. */
data class LinkedVn(
    val id: VnId,
    val title: String,
    val alttitle: String?,
    val released: Released?,
    val length: Int?,
    val lengthMinutes: Int?,
    val image: VnImage?,
) {
    val displayTitles: DisplayTitles = DisplayTitles.of(title, alttitle)
    val lengthBand: LengthBand? = LengthBand.of(length, lengthMinutes)
}

/** Who gives their voice to a character in the visual novel [vnId]. */
data class CharacterVoice(
    val vnId: VnId,
    val name: String?,
    val original: String?,
    val note: String?,
)

data class CharacterPage(
    val character: VnCharacter,
    val visualNovels: List<LinkedVn>,
    val voices: List<CharacterVoice>,
)

data class ReleasePage(
    val release: VnRelease,
    val visualNovels: List<LinkedVn>,
)
```
The identifiers become typed (`ARCH-DATA-18`): `VnCharacter.id` and `VoiceActorCharacter.id` are a `CharacterId`; `VnRelease.id`, `ScreenshotRelease.id` and `CharacterReleaseRef.id` are a `ReleaseId`. The DTOs take the same types, as `RelationDto.id` takes `VnId`.

In `VnDetailsCodes.kt`:

| Type | Change |
|---|---|
| `RelationType.Known` | In this order, which is the one of VNDB: `Sequel` `seq`, `Prequel` `preq`, `SameSetting` `set`, `Alternative` `alt`, `SharesCharacters` `char`, `SideStory` `side`, `ParentStory` `par`, `SameSeries` `ser`, `Fandisc` `fan`, `OriginalGame` `orig` |
| `ReleaseImageType` (new, sealed as the others, `code: String`) | `PackageFront` `pkgfront`, `PackageBack` `pkgback`, `PackageContents` `pkgcontent`, `PackageSide` `pkgside`, `Media` `pkgmed`, `Digital` `dig` |

Two exceptions, in the same package, built as `VnNotFoundException`: `CharacterNotFoundException(id: CharacterId)` and `ReleaseNotFoundException(id: ReleaseId)`.

The records of `DetailsRecords.kt` get the same members, and the mappers convert them. The layout hash changes with them, so every stored row of the three sections becomes a miss and is asked again: no migration code is written.

### 4. The pages in the cache: `:data:vndetails`
`VnDetailsEntities.kt`:
```kotlin
/** The page of a character or of a release, which can be opened without its visual novel. */
@Entity(tableName = "entity_page_blob", primaryKeys = ["kind", "entity_id"])
class EntityPageBlobEntity(
    /** 0 character, 1 release. */
    val kind: Int,
    @ColumnInfo(name = "entity_id") val entityId: Int,
    val format: Int,
    @ColumnInfo(name = "layout_hash") val layoutHash: String,
    /** Epoch seconds of the end of the fetch. */
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "last_accessed_at") val lastAccessedAt: Long,
    val body: ByteArray,
)
```
`VnDetailsDao` gets these functions. Every query lists its columns (`ARCH-DATA-15`):
```kotlin
suspend fun entityPage(kind: Int, entityId: Int): EntityPageBlobEntity?
fun observeEntityPage(kind: Int, entityId: Int): Flow<EntityPageBlobEntity?>
@Upsert suspend fun upsertEntityPage(page: EntityPageBlobEntity)
suspend fun touchEntityPage(kind: Int, entityId: Int, now: Long)
suspend fun deleteEntityPage(kind: Int, entityId: Int)
/** Keeps the [ceiling] rows with the highest `last_accessed_at`; on a tie, the highest `kind`, then `entity_id`. */
suspend fun trimEntityPages(ceiling: Int)
suspend fun deleteAllEntityPages()
/** `upsertEntityPage`, then `trimEntityPages`, in one transaction. */
@Transaction suspend fun storeEntityPage(page: EntityPageBlobEntity, ceiling: Int)
```
`clearAll()` also calls `deleteAllEntityPages()`. `AppDatabase` lists the entity, its version stays 1 and `1.json` is generated again (`ARCH-DATA-10`).

`VnDetailsDatabaseDataSource.kt`:
```kotlin
/** [code] is the value of the column `kind`. */
internal enum class EntityPageKind(val code: Int) { Character(0), Release(1) }

/** The number of pages of characters and releases that are kept, both kinds together. */
internal const val ENTITY_PAGE_CEILING: Int = 100

fun observeCharacterPage(id: CharacterId): Flow<CharacterPage?>
fun observeReleasePage(id: ReleaseId): Flow<ReleasePage?>
suspend fun pageFetchedAt(kind: EntityPageKind, number: Int): Instant?
suspend fun writeCharacterPage(id: CharacterId, page: CharacterPage)
suspend fun writeReleasePage(id: ReleaseId, page: ReleasePage)
suspend fun touchPage(kind: EntityPageKind, number: Int)
suspend fun discardPage(kind: EntityPageKind, number: Int)
```
They follow the functions of the sections: same container, `DETAILS_BLOB_FORMAT`, same layout hash rule, same null for a row that cannot be read, `distinctUntilChanged`. A corrupt row throws `CorruptEntityPageException(kind: EntityPageKind, number: Int)`, a copy of `CorruptDetailsCacheException`.

### 5. The requests: `:data:vndetails`
`VnDetailsFieldSets.kt`:
```kotlin
// VN_RELATIONS: one more line.
"relations.length,relations.length_minutes",

// RELEASE_DETAILS: two more lines.
"images.id,images.url,images.dims,images.thumbnail,images.thumbnail_dims,images.sexual,images.violence",
"images.votecount,images.type,images.photo,images.vn,images.languages",

/** The visual novels of a character or of a release, as their cards show them. */
internal val LINKED_VN: FieldSet =
    fieldSetOf(
        "title,alttitle,released,length,length_minutes",
        "image.id,image.url,image.dims,image.thumbnail,image.thumbnail_dims,image.sexual,image.violence",
        "image.votecount",
    )

/** The same with the voices of each one. The API has no field for the voices of a character. */
internal val LINKED_VN_VOICES: FieldSet =
    fieldSetOf(LINKED_VN.value, "va.note,va.character.id,va.staff.name,va.staff.original")
```
`VnDetailsRemoteDataSource.kt`:
```kotlin
/** One `POST /character` with [CHARACTER_DETAILS] and [CharacterIdFilter], 1 result. Null when it is empty. */
suspend fun fetchCharacter(id: CharacterId): CharacterDto?

/** One `POST /release` with [RELEASE_DETAILS] and [ReleaseIdFilter], 1 result. Null when it is empty. */
suspend fun fetchRelease(id: ReleaseId): ReleaseDto?

/** `POST /vn` with [LINKED_VN_VOICES] and [VnWithCharacterFilter], sort `released`, 100 results per page. */
fun vnsOfCharacter(id: CharacterId): Flow<VndbPage<LinkedVnDto>>

/** `POST /vn` with [LINKED_VN] and [VnWithReleaseFilter], sort `released`, 100 results per page. */
fun vnsOfRelease(id: ReleaseId): Flow<VndbPage<LinkedVnDto>>
```
`LinkedVnDto` has the members of `LINKED_VN_VOICES`, each one nullable with a null default except `id` and `title`, and `va: List<VoiceActorDto> = emptyList()`.

### 6. The Repository and the use cases
`VnDetailsRepository`:
```kotlin
/** The stored page of the character [id], or null without a copy that can be read. It emits after every change. */
fun observeCharacterPage(id: CharacterId): Flow<CharacterPage?>
fun observeReleasePage(id: ReleaseId): Flow<ReleasePage?>

/** As `refreshDetails`, with two requests one after the other. Throws [CharacterNotFoundException]. */
suspend fun refreshCharacterPage(id: CharacterId, maxAgeSeconds: Long)

/** The same for a release. Throws [ReleaseNotFoundException]. */
suspend fun refreshReleasePage(id: ReleaseId, maxAgeSeconds: Long)
```
`refreshCharacterPage` keeps, in `voices`, the entries of `va` whose character is `id`. Nothing is stored before both requests have answered.

`:domain:vndetails`, three files:
```kotlin
// VnDetailsPart.kt
/** What is asked from VNDB, and stored, in one go. */
enum class VnDetailsPart { Details, Characters, Releases }

// RefreshVnDetailsUseCase.kt (changed)
suspend operator fun invoke(id: VnId, part: VnDetailsPart, force: Boolean)

// RefreshCharacterPageUseCase.kt and RefreshReleasePageUseCase.kt, with the same constructor
suspend operator fun invoke(id: CharacterId, force: Boolean)
suspend operator fun invoke(id: ReleaseId, force: Boolean)
```
The maximal age is 0 with `force`. Without it, it is `detailsFreshSeconds` for `Details`, `Characters` and the page of a character, and `releasesFreshSeconds` for `Releases` and the page of a release. `vnDetailsDomainModule` declares the three with `factoryOf`.

### 7. The age of the releases: `:data:config`
The remote key `vndb_releases_fresh_seconds`, an integer of at least 3,600, default 259,200 (72 hours). `RemoteConfig` and `ConfigValues` get `releasesFreshSeconds` after `detailsFreshSeconds`, in the same places and with the same shape as [L8, block 1](../L8/contracts.md#1-the-age-of-the-details-dataconfig). The comments that count the keys count one more.

### 8. The preferences: `:data:preferences`
`UserPreferences` gets three members after `violenceLevel`:
```kotlin
/** The section of the sexual tags is open when a page opens. */
val openSexualTags: Boolean,
/** The codes of the languages and platforms that the tab Releases keeps when a page opens. Empty: all of them. */
val defaultReleaseLanguages: Set<Language>,
val defaultReleasePlatforms: Set<Platform>,

// UserPreferences.Default
openSexualTags = false,
defaultReleaseLanguages = emptySet(),
defaultReleasePlatforms = emptySet(),
```
```kotlin
// PreferenceKeys
val OPEN_SEXUAL_TAGS = booleanPreferencesKey("open_sexual_tags")
val RELEASE_LANGUAGES = stringSetPreferencesKey("release_languages")
val RELEASE_PLATFORMS = stringSetPreferencesKey("release_platforms")

// PreferencesRepository. The stored values are the codes of VNDB.
suspend fun setOpenSexualTags(value: Boolean)
suspend fun setDefaultReleaseLanguages(value: Set<Language>)
suspend fun setDefaultReleasePlatforms(value: Set<Platform>)
```
`:data:preferences` gets `api(projects.support.vndbmodel)`. A stored code that the app does not know is read as `Unrecognised` and kept.

### 9. The entries of a set of visual novels: `:data:vnlist`
```kotlin
// VnListRepository
/** The entries of the visual novels [ids] that are in the list. An id that is absent from the map is not in it. */
fun observeEntries(ids: Set<VnId>): Flow<Map<VnId, VnListEntry>>

// VnListDao, with the columns of `observeEntry` and `u.vn_id AS vn_id`, and `WHERE u.vn_id IN (:vnIds)`
fun observeEntries(vnIds: List<Int>): Flow<List<VnListLinkedEntryRow>>
```
It is a cold flow with `distinctUntilChanged` and `flowOn(dispatchers.io)`. An empty set gives an empty map without a query.

### 10. The shared texts and the shared card: `:domain:vnformatting`
`:domain:vnformatting` gets `api(projects.data.preferences)`. File `VnCards.kt`:
```kotlin
/**
 * The card of a visual novel, the same on every screen. [vote] and [labels] are those of the entry of the user, null
 * and empty when the visual novel is not in the list. [note] ends the information line.
 */
fun vnCardUi(
    id: VnId,
    titles: DisplayTitles,
    released: Released?,
    lengthBand: LengthBand?,
    image: VnImage?,
    vote: Int?,
    labels: List<LabelId>,
    labelNames: Map<LabelId, String>,
    preferences: UserPreferences,
    note: UiText? = null,
): VnCardUi

```
`info` and `compactInfo` are the non-null parts among the year, the length and [note], through `dotted`, with the full length for `info` and its name alone for `compactInfo`. The private functions `nameAndHoursText`, `infoText` and `customLabelUi` move with the card and stay private. `cardUi` of `VnListPresentation.kt` is deleted and its caller uses `vnCardUi`. The strings `vnlist_length_1` to `vnlist_length_5` and `vnlist_date_and_length` move with the names `vnformatting_length_hours_1` to `vnformatting_length_hours_5` and `vnformatting_dot_pair`.

File `ReleaseDates.kt` gets `dateText`, and file `TextParts.kt` is created with `dotted`:
```kotlin
/** "28 April 2004", "April 2004", "2004" or "TBA". Null for a date that the app does not understand. */
fun Released.dateText(): UiText?

/** [parts] separated by " • ". Null when it is empty. */
fun dotted(parts: List<UiText>): UiText?
```
`dotted` nests `UiText.Composed(R.string.vnformatting_dot_pair, …)` from the left: the first two parts, then the result and the third one. The names of the months are twelve strings, `vnformatting_month_1` "January" to `vnformatting_month_12` "December". `vnformatting_day_month` is "%1$s %2$s" (the day without a leading zero, then the month) and `vnformatting_month_year` is "%1$s %2$s" (the day and month, or the month, then the year). `fun dayMonthText(month: Int, day: Int?): UiText?`, in the same file, gives "13 May", or "May" without a day, and null for a month outside 1 to 12. A day outside 1 to 31 counts as absent.

`isCompactList` and `COMPACT_LIST_WIDTH` move from `VnListContent.kt` to `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/card/CompactCards.kt`, public, as `@Composable fun areCardsCompact(width: Dp): Boolean`.

### 11. The shared components: `:domain:designsystem` and `:core:ui`
`core/ui/src/main/kotlin/org/vndba/core/ui/sheet/PaneSheet.kt`:
```kotlin
/**
 * A sheet at the bottom of the pane that holds it, and not of the window. It is drawn in the tree of its caller, so the
 * caller puts it last in a `Box` that fills the pane. A tap on the scrim, a swipe down and Back call [onDismiss].
 * [topInset] stays free above the sheet, and [bottomInset] is added under the content.
 */
@Composable
fun PaneSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    topInset: Dp,
    bottomInset: Dp,
    content: @Composable ColumnScope.() -> Unit,
)
```
Its body is in [the sheet](behaviour.md#the-sheet-page-options). In `:domain:designsystem`:
```kotlin
// components/SectionHeader.kt
/** The head of a section that opens and closes. [count] and [detail] are ready to show. */
@Composable
fun SectionHeader(
    title: String,
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    count: String? = null,
    detail: String? = null,
)

// components/NoticeLine.kt
/** A line that says what is hidden or filtered, with a word that changes it. The whole line is the button. */
@Composable
fun NoticeLine(
    icon: AppIcon,
    text: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
)

// chip/OutlinedTextChip.kt
/** A name in an outline. With [isFalse], the outline is dashed and the name is struck through. */
@Composable
fun OutlinedTextChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    isFalse: Boolean = false,
)

// chip/MarkChip.kt
/** A short neutral mark, such as "Patch". */
@Composable
fun MarkChip(text: String, modifier: Modifier = Modifier)
```
`AppIcon` gets `Tune`, with the drawable `ds_ic_tune`: the icon "tune" of Material Symbols, outlined, 24 dp, whose addition the owner agreed to (Q5).

The colours, in this order of the two levels (`UI-12`):

| Token of `ExtendedColors` | Light | Dark |
|---|---|---|
| `accuracyHighest` | `green600` | `green220` |
| `accuracyHigh` | `lime590` | `lime200` |
| `accuracyMedium` | `amber600` | `amber180` |
| `accuracyLow` | `orange600` (new, `0xFF984700`) | `orange240` (new, `0xFFFFA25C`) |
| `accuracyLowest` | `crimson600` (new, `0xFFB3261E`) | `crimson320` (new, `0xFFFF7A70`) |

### 12. The pages: `:feature:vndetails`
`VnDetailsKey.kt`, `CharacterKey.kt` and `ReleaseKey.kt`:
```kotlin
/** The details of the VN [id], opened on [tab]. */
@Serializable
data class VnDetailsKey(
    val id: VnId,
    val tab: VnDetailsTab = VnDetailsTab.Summary,
) : NavKey

/** It stays in `VnDetailsUiState.kt`. The order is the one of the capsule. */
enum class VnDetailsTab { Summary, Tags, Relations, Characters, Releases, Covers, Staff }

/**
 * The page of a character. [from] is the visual novel whose tab opened it, and [spoilers] the level that its page had.
 * Both are null for a link.
 */
@Serializable
data class CharacterKey(
    val id: CharacterId,
    val from: VnId? = null,
    val spoilers: SpoilerChoice? = null,
) : NavKey

@Serializable
data class ReleaseKey(
    val id: ReleaseId,
    val from: VnId? = null,
) : NavKey

/** `SpoilerChoice.kt`. The entries are in the order of the segments of the sheet. */
enum class SpoilerChoice { Hide, Minor, All }
```
The two enums have no annotation: `kotlinx.serialization` stays on a `NavKey` (architecture test 17), and its plugin writes an enum by its name.

`VnDetailsEntries.kt`. The three entries have `ListDetailSceneStrategy.detailPane()`:
```kotlin
fun EntryProviderScope<NavKey>.vnDetailsEntries(
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenPage: (NavKey) -> Unit,
)
```
`:app` passes `navigator.navigateOnce(it)` as `onOpenPage`. `vnDetailsFeatureModule` adds `viewModelOf(::CharacterViewModel)` and `viewModelOf(::ReleaseViewModel)`; `koinViewModel` takes the key with `parametersOf(key)`.

The constructor of `VnDetailsViewModel` gets one parameter, `remoteConfigRepository: RemoteConfigRepository`, for the genres, after `preferencesRepository`. Its new functions, called by the Route:
```kotlin
/** The pager rests on [tab]. */
fun onTabShown(tab: VnDetailsTab)
fun onSelectSpoilers(choice: SpoilerChoice)
fun onSelectOrder(isNewestFirst: Boolean)
/** Null is the chip "All", which empties the selection. Otherwise the code is added or removed. */
fun onToggleLanguage(code: String?)
fun onTogglePlatform(code: String?)
/** "Retry" of [tab], for its part only. */
fun onRetryTab(tab: VnDetailsTab)
```
`VnDetailsScreen` gets one parameter after `onRefresh`, `tabs: VnDetailsTabActions`, and `initialTab: VnDetailsTab` after `uiState`. The Route creates it with `remember(viewModel, onOpenPage)`, turns each identifier into its key with `parse`, and ignores an identifier that `parse` refuses:
```kotlin
/** `VnDetailsTabActions.kt`. */
data class VnDetailsTabActions(
    val onTabShown: (VnDetailsTab) -> Unit,
    val onSelectSpoilers: (SpoilerChoice) -> Unit,
    val onSelectOrder: (isNewestFirst: Boolean) -> Unit,
    val onToggleLanguage: (code: String?) -> Unit,
    val onTogglePlatform: (code: String?) -> Unit,
    val onRetry: (VnDetailsTab) -> Unit,
    val onOpenVn: (id: String) -> Unit,
    val onOpenCharacter: (id: String) -> Unit,
    val onOpenRelease: (id: String) -> Unit,
)
```
The two other pages, each with its Route of the same shape as `VnDetailsRoute`:
```kotlin
@Composable
fun CharacterScreen(
    uiState: CharacterUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSpoilers: (SpoilerChoice) -> Unit,
    onOpenVn: (id: String) -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
)

@Composable
fun ReleaseScreen(
    uiState: ReleaseUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenVn: (id: String) -> Unit,
    onOpenLink: (String) -> Unit,
    onSaveImage: (url: String, target: String) -> Unit,
    onOpenSavedImage: (address: String) -> Unit,
    onShareImage: (url: String, fileName: String) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
)

class CharacterViewModel(
    private val key: CharacterKey,
    private val detailsRepository: VnDetailsRepository,
    private val refreshCharacterPage: RefreshCharacterPageUseCase,
    private val parseDescription: ParseDescriptionUseCase,
    vnListRepository: VnListRepository,
    preferencesRepository: PreferencesRepository,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel()     // onRefresh(), onSelectSpoilers(choice)

class ReleaseViewModel(
    private val key: ReleaseKey,
    private val detailsRepository: VnDetailsRepository,
    private val refreshReleasePage: RefreshReleasePageUseCase,
    private val parseDescription: ParseDescriptionUseCase,
    vnListRepository: VnListRepository,
    preferencesRepository: PreferencesRepository,
    private val downloadImage: DownloadImageUseCase,
    private val shareImage: ShareImageUseCase,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel()     // onRefresh(), onSaveImage, onShareImage, onOpenImageFailed, onImageShared, onMessageShown
```
The state is in `VnDetailsUiState.kt` and, for the tabs, in `VnDetailsTabsUiState.kt`. `isUpdating` is replaced by `updatingTabs`:
```kotlin
// VnDetailsUiState
/** The tabs whose content is shown while VNDB is asked again without a pull. */
val updatingTabs: ImmutableSet<VnDetailsTab> = persistentSetOf(),
val tags: TagsTabUi? = null,
val relations: ImmutableList<RelationGroupUi>? = null,
val characters: SectionUi<CharactersTabUi> = SectionUi.Loading,
val releases: SectionUi<ReleasesTabUi> = SectionUi.Loading,
val covers: SectionUi<ImmutableList<CoverUi>> = SectionUi.Loading,
val staff: StaffTabUi? = null,
val options: PageOptionsUi = PageOptionsUi(SpoilerChoice.Hide, releases = null),

// VnDetailsTabsUiState.kt
/** A tab that has its own request. */
@Immutable
sealed interface SectionUi<out T> {
    data object Loading : SectionUi<Nothing>
    data class Failed(val failure: VnDetailsFailureUi) : SectionUi<Nothing>
    /** [failure] is the one of a refresh that left [value] as it was. */
    data class Content<T>(val value: T, val failure: VnDetailsFailureUi? = null) : SectionUi<T>
}

data class SpoilerLineUi(val text: UiText, val areAllShown: Boolean)

enum class AccuracyUi { Highest, High, Medium, Low, Lowest, Unknown }
/** [isFalse] is true at "Spoil me!" only: below it, a false tag has no mark. The same for [TraitUi]. */
data class TagUi(val id: String, val name: String, val accuracy: AccuracyUi, val isFalse: Boolean)
enum class TagSectionKind { Genres, Popular, Content, Technical, Sexual }
data class TagSectionUi(
    val kind: TagSectionKind,
    val title: UiText,
    val count: String,
    val isOpenAtFirst: Boolean,
    val tags: ImmutableList<TagUi>,
)
data class TagsTabUi(val spoilers: SpoilerLineUi?, val sections: ImmutableList<TagSectionUi>)

data class RelationGroupUi(
    val id: String,
    val title: UiText,
    val count: String,
    val cards: ImmutableList<VnCardUi>,
)

data class CharacterItemUi(
    val id: String,
    val name: String,
    val otherName: String?,
    val facts: UiText?,
    val image: PortraitUi?,
)
/** [aspectRatio] is the width divided by the height. */
data class PortraitUi(val url: String, val isHidden: Boolean, val aspectRatio: Float)
data class CharacterGroupUi(
    val id: String,
    val title: UiText,
    val count: String,
    val characters: ImmutableList<CharacterItemUi>,
)
data class CharactersTabUi(val spoilers: SpoilerLineUi?, val groups: ImmutableList<CharacterGroupUi>)

data class ReleaseItemUi(
    val id: String,
    val title: String,
    val info: UiText?,
    val platforms: ImmutableList<PlatformUi>,
    val languages: ImmutableList<LanguageUi>,
    val marks: ImmutableList<UiText>,
)
/** [detail] is null without an active filter. */
data class ReleaseLineUi(val text: UiText, val detail: UiText?)
data class ReleasesTabUi(
    val line: ReleaseLineUi?,
    val total: Int,
    val releases: ImmutableList<ReleaseItemUi>,
    /** One label for each release, for the fast scroller. */
    val indexLabels: ImmutableList<UiText>,
)

data class CoverUi(val image: VnDetailsImageUi, val thumbnail: String, val date: UiText?, val detail: UiText?)

data class StaffPersonUi(val name: String, val note: String?)
data class StaffRoleUi(val title: UiText, val people: ImmutableList<StaffPersonUi>)
data class StaffEditionUi(
    val id: String,
    val title: UiText,
    val detail: UiText?,
    val count: String,
    val isOpenAtFirst: Boolean,
    val roles: ImmutableList<StaffRoleUi>,
)
data class VoiceUi(
    /** Null when the character is not known or not loaded: the card is not a button. */
    val characterId: String?,
    val title: String,
    val detail: UiText?,
    val image: PortraitUi?,
)
/** [voices] is null while the characters are awaited. */
data class StaffTabUi(
    val spoilers: SpoilerLineUi?,
    val original: StaffEditionUi?,
    val voices: ImmutableList<VoiceUi>?,
    val voiceCount: String,
    val editions: ImmutableList<StaffEditionUi>,
)

data class PageOptionsUi(val spoilers: SpoilerChoice, val releases: ReleaseOptionsUi?)
/** [code] is null for "All". */
data class OptionUi(val code: String?, val text: UiText, val isSelected: Boolean)
data class ReleaseOptionsUi(
    val isNewestFirst: Boolean,
    val languages: ImmutableList<OptionUi>,
    val platforms: ImmutableList<OptionUi>,
)
```
The states of the two pages, in `CharacterUiState.kt` and `ReleaseUiState.kt`:
```kotlin
data class FactUi(val label: UiText, val value: UiText)

data class CharacterUiState(
    val status: VnDetailsStatus,
    val isRefreshing: Boolean = false,
    val isUpdating: Boolean = false,
    val failure: VnDetailsFailureUi? = null,
    val content: CharacterContentUi? = null,
    val spoilers: SpoilerChoice = SpoilerChoice.Hide,
)
data class CharacterContentUi(
    val name: String,
    val otherName: String?,
    val image: PortraitUi?,
    /** Sex, birthday and blood type, beside the image. */
    val identity: ImmutableList<UiText>,
    val facts: ImmutableList<FactUi>,
    val description: FormattedTextUi?,
    val spoilerLine: SpoilerLineUi?,
    val traits: ImmutableList<TraitGroupUi>,
    val traitCount: String,
    /** Null while they are awaited. */
    val visualNovels: ImmutableList<CharacterVnsUi>?,
    val visualNovelCount: String,
)
data class TraitUi(val id: String, val name: String, val isFalse: Boolean)
data class TraitGroupUi(val title: String, val traits: ImmutableList<TraitUi>)
data class CharacterVnsUi(val role: UiText, val cards: ImmutableList<VnCardUi>)

data class ReleaseUiState(
    val status: VnDetailsStatus,
    val isRefreshing: Boolean = false,
    val isUpdating: Boolean = false,
    val failure: VnDetailsFailureUi? = null,
    val content: ReleaseContentUi? = null,
    val message: VnDetailsMessageUiState? = null,
    val sharedImage: String? = null,
)
data class ReleaseContentUi(
    val title: String,
    val otherTitle: String?,
    val images: ImmutableList<VnDetailsImageUi>,
    val platforms: ImmutableList<PlatformUi>,
    val languages: ImmutableList<LanguageUi>,
    val marks: ImmutableList<UiText>,
    val facts: ImmutableList<FactUi>,
    val notes: FormattedTextUi?,
    val areSpoilersShown: Boolean,
    /** Null while they are awaited. */
    val visualNovels: ImmutableList<VnCardUi>?,
    val visualNovelCount: String,
    val links: ImmutableList<LinkUi>,
)
```
Every `id` is a `String`, the text of the identifier as VNDB writes it, because a UI class takes no type of `:support` (`ARCH-STATE-24`).

Guarantees:
1. Lot L10 finds the panel, the entry and the page as lot L8 left them: this lot changes nothing in `EntryPanel.kt`.
2. Lot L18 replaces the plain names of `StaffPersonUi`, `VoiceUi`, the fact "Voiced by" and the facts "Developer" and "Publisher" by links. Lot L19 does it for `TagUi` and `TraitUi`, which already carry their identifier.
3. Lot L11 uses `vnCardUi`, and shows nothing for a visual novel without a label or outside the list (Q10).

### 13. The links: `:app`
`deepLinkKey(link: String): NavKey?` keeps its signature, and answers as [the table of the addresses](behaviour.md#the-addresses) says. `VndbLinks` of the manifest gets the paths of the same table.

### 14. The preferences screen: `:feature:preferences`
`PreferencesChoices` gets, after `violenceLevel`:
```kotlin
val openSexualTags: Boolean,
val releaseLanguages: MultiChoiceUi,
val releasePlatforms: MultiChoiceUi,

/** [summary] is the line of the row. [options] are in the order of the sheet. */
data class MultiChoiceUi(val summary: UiText, val options: ImmutableList<ChoiceOptionUi>)
data class ChoiceOptionUi(val code: String, val text: UiText, val isSelected: Boolean)
```
`PreferenceChange` gets `OpenSexualTags(enabled: Boolean)`, `ReleaseLanguages(codes: ImmutableSet<String>)` and `ReleasePlatforms(codes: ImmutableSet<String>)`. The module gets `implementation(projects.domain.vnformatting)`.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L9-I1 | Two requests of one page are never in flight together | `VnDetailsViewModelTest.theRequestsFollowEachOther` in [tests](tests.md#test-list) |
| L9-I2 | The characters and the releases are not asked before a tab that needs them is shown | `VnDetailsViewModelTest.aTabAsksForItsPartOnly` in [tests](tests.md#test-list) |
| L9-I3 | Releases and Covers share one request, and so do Characters and the voices of Staff | `VnDetailsViewModelTest.aTabAsksForItsPartOnly` in [tests](tests.md#test-list) |
| L9-I4 | No element above the spoiler level of the page reaches the UI state, and the line counts every element that is held back | `TagsPresentationTest.theLevelComesFirst`, `CharactersPresentationTest.theLevelHidesACharacter` and `StaffPresentationTest.aHiddenCharacterHidesTheVoice` in [tests](tests.md#test-list) |
| L9-I5 | A tag is in one section only | `TagsPresentationTest.aTagAppearsOnce` in [tests](tests.md#test-list) |
| L9-I6 | The level and the filters chosen on a page change no preference, and are forgotten with the page | `VnDetailsViewModelTest.theChoicesStayInThePage` in [tests](tests.md#test-list) |
| L9-I7 | A failure never hides a content that is shown | `VnDetailsViewModelTest.aFailureOfATabKeepsItsContent` in [tests](tests.md#test-list) |
| L9-I8 | The line of the releases is shown when a filter hides one of them | `ReleasesPresentationTest.theLine` in [tests](tests.md#test-list) |
| L9-I9 | The intent filter claims only addresses that `deepLinkKey` opens | `DeepLinkFlowTest.theAppClaimsItsPagesOnly` in [tests](tests.md#test-list) |
| L9-I10 | With the sheet open, Back closes the sheet and nothing else | `VnDetailsTabsFlowTest.theSheetClosesInThreeWays` in [tests](tests.md#test-list) |
| L9-I11 | The cache holds at most 100 pages of characters and releases | `EntityPageCacheTest.theOldestPagesLeave` in [tests](tests.md#test-list) |
| L9-I12 | A cover or a portrait above the image levels of the user is blurred, in a card and on a page | `ReleasesPresentationTest.theCovers` and `CharactersPresentationTest.thePortrait` in [tests](tests.md#test-list) |
