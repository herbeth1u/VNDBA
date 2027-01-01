# Lot L9 - Contracts
Purpose: define exactly what lot L9 consumes and what it exposes, so that the later lots depend on these names and on nothing else.
Status: draft, last reviewed 2027-01-01

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L1, L7 | `EmptyState`, `ErrorState`, `OfflineState`, `StatusBanner`, `StateAction`, `ShimmerBox`, `LoadingBar`, `FastScroller`, `VnCard`, `NetworkImage` | [L7, block 1](../L7/contracts.md#1-the-images-coremedia-new-module), [L7, block 6](../L7/contracts.md#6-the-card-of-a-visual-novel-domaindesignsystem) and `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem` |
| L2 | `VndbApi`, `VndbFilter`, `vnQuery`, `characterQuery`, `releaseQuery` | `support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient` |
| L6 | `UserPreferences`, `PreferencesRepository`, `blursImage`, `spoilerLevelFor` | [L6, block 1](../L6/contracts.md#1-the-model-of-datapreferences-new-module) |
| L8 | `VnDetailsKey`, `VnDetailsRepository`, `RefreshVnDetailsUseCase`, `CollapsingHeaderState`, the glass, the gallery (moved by this lot), `RoundIconButton`, the parts of a panel | [L8, exposes](../L8/contracts.md#exposes) |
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

### 3. The models: `:data:character`, `:data:release` and `:data:vndetails`
Two modules are created with the plugins and the dependencies of `:data:vndetails`. The code below moves to them with its tests and its fixtures, and changes its package only:

| Module, package | What it takes from `:data:vndetails` |
|---|---|
| `:data:character`, `org.vndba.data.character` | `VnCharacter`, `CharacterTrait`, `CharacterVn`, `CharacterReleaseRef`, `Birthday`, `CharacterRole`, `CharacterSex`, `CharacterGender`, `BloodType`, their DTOs, records and mappers, `CHARACTER_DETAILS`, `characterPages` |
| `:data:release`, `org.vndba.data.release` | `VnRelease`, `ReleaseLanguage`, `ReleaseMedium`, `ReleaseVn`, `ReleaseProducer`, `Resolution`, `Medium`, `Voicing`, `ReleaseType`, their DTOs, records and mappers, `RELEASE_DETAILS`, `releasePages` |
| `:support:vndbmodel` | `Spoiler`, `ExtLink` and `ExtLinkDto` with its mapper, which two data modules or more use |

A record that two modules need, such as the one of a link, is written in each of them: the records are `internal`. `:data:vndetails` keeps the details and the requests on `/vn`. The new members:
```kotlin
// :data:vndetails. Relation: two members after `devstatus`, and one computed value.
val length: Int?,
val lengthMinutes: Int?,
// in the body
val lengthBand: LengthBand? = LengthBand.of(length, lengthMinutes)

// :data:character. CharacterTrait: one member after `lie`.
/** True for a trait that VNDB marks as sexual. Null when the API does not say it. */
val sexual: Boolean?,

// :data:release. VnRelease: one member after `extlinks`.
val images: List<ReleaseImage>,

/** An image of a release. [vn] is null when it concerns every visual novel of the release. */
data class ReleaseImage(
    val image: VnImage,
    val type: ReleaseImageType?,
    val photo: Boolean?,
    val vn: VnId?,
    val languages: List<Language>,
)

// :data:vndetails, LinkedVn.kt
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

data class CharacterVns(
    val visualNovels: List<LinkedVn>,
    val voices: List<CharacterVoice>,
)
```
The identifiers become typed (`ARCH-DATA-18`): `VnCharacter.id` and `VoiceActorCharacter.id` are a `CharacterId`; `VnRelease.id`, `ScreenshotRelease.id` and `CharacterReleaseRef.id` are a `ReleaseId`. The DTOs take the same types, as `RelationDto.id` takes `VnId`.

The codes:

| Type | Change |
|---|---|
| `RelationType.Known`, in `:data:vndetails` | In this order, which is the one of VNDB: `Sequel` `seq`, `Prequel` `preq`, `SameSetting` `set`, `Alternative` `alt`, `SharesCharacters` `char`, `SideStory` `side`, `ParentStory` `par`, `SameSeries` `ser`, `Fandisc` `fan`, `OriginalGame` `orig` |
| `ReleaseImageType`, in `:data:release` (new, sealed as the others, `code: String`) | `PackageFront` `pkgfront`, `PackageBack` `pkgback`, `PackageContents` `pkgcontent`, `PackageSide` `pkgside`, `Media` `pkgmed`, `Digital` `dig` |

Two exceptions, built as `VnNotFoundException`, each one in the package `model` of its module: `CharacterNotFoundException(id: CharacterId)` and `ReleaseNotFoundException(id: ReleaseId)`.

### 4. The caches: one table of blobs for each data module
The three modules have the same table, each one under its own name. In `:data:character`:
```kotlin
@Entity(tableName = "character_blob", primaryKeys = ["kind", "owner_id"])
class CharacterBlobEntity(
    val kind: Int,
    /** The number of what the row is about: see the kinds. */
    @ColumnInfo(name = "owner_id") val ownerId: Int,
    val format: Int,
    @ColumnInfo(name = "layout_hash") val layoutHash: String,
    /** Epoch seconds of the end of the fetch. */
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "last_accessed_at") val lastAccessedAt: Long,
    val body: ByteArray,
)
```

| Table, entity, DAO | Kinds, with what `owner_id` is |
|---|---|
| `character_blob`, `CharacterBlobEntity`, `CharacterDao` | 0 the characters of a visual novel (`VnId`); 1 a character (`CharacterId`) |
| `release_blob`, `ReleaseBlobEntity`, `ReleaseDao` | 0 the releases of a visual novel (`VnId`); 1 a release (`ReleaseId`) |
| `vn_details_blob`, `VnDetailsBlobEntity`, `VnDetailsDao` | 0 the details (`VnId`); 1 the visual novels of a character, with its voices (`CharacterId`); 2 the visual novels of a release (`ReleaseId`) |

`VnDetailsBlobEntity` takes these columns in place of `vn_id` and `section`, and `VnDetailsAccessEntity` with its table `vn_details_access` is deleted. The three DAOs have the same functions. Every query lists its columns (`ARCH-DATA-15`):
```kotlin
suspend fun blob(kind: Int, ownerId: Int): CharacterBlobEntity?
fun observeBlob(kind: Int, ownerId: Int): Flow<CharacterBlobEntity?>
@Upsert suspend fun upsert(blob: CharacterBlobEntity)
suspend fun touch(kind: Int, ownerId: Int, now: Long)
suspend fun delete(kind: Int, ownerId: Int)
/**
 * Keeps, for this [kind], [ceiling] rows: the one of [keptOwnerId] first, whatever its access time, then those with
 * the highest `last_accessed_at`; on a tie, the highest `owner_id` (`ARCH-DATA-19`).
 */
suspend fun trim(kind: Int, keptOwnerId: Int, ceiling: Int)
suspend fun deleteAll()
/** `upsert`, then `trim` of its kind, which keeps the row just written, in one transaction. */
@Transaction suspend fun store(blob: CharacterBlobEntity, ceiling: Int)
```
`AppDatabase` lists the three entities, and `AppModule` gives the three DAOs to Koin. Its version stays 1 and `1.json` is generated again (`ARCH-DATA-10`).

Each module has its `*DatabaseDataSource`, its `internal enum` of the kinds with their `code`, and `CACHE_CEILING: Int = 100`, for each kind. The container, the format, the layout hash and the null for a row that cannot be read are those of lot L8. A flow compares the rows by `fetched_at` and `body` before it decodes one, because `touch` writes in the table that it observes. A corrupt row throws `CorruptDetailsCacheException` in `:data:vndetails`, `CorruptCharacterCacheException` and `CorruptReleaseCacheException` in the two others, each with its kind and its number.

### 5. The requests: `:data:character`, `:data:release` and `:data:vndetails`
```kotlin
// :data:vndetails. VN_RELATIONS: one more line.
"relations.length,relations.length_minutes",

// :data:character. CHARACTER_DETAILS: one more field.
"traits.sexual",

// :data:release. RELEASE_DETAILS: two more lines.
"images.id,images.url,images.dims,images.thumbnail,images.thumbnail_dims,images.sexual,images.violence",
"images.votecount,images.type,images.photo,images.vn,images.languages",

// :data:vndetails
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
```kotlin
// CharacterRemoteDataSource, with `characterPages` of lot L8
/** One `POST /character` with [CHARACTER_DETAILS] and [CharacterIdFilter], 1 result. Null when it is empty. */
suspend fun fetchCharacter(id: CharacterId): CharacterDto?

// ReleaseRemoteDataSource, with `releasePages` of lot L8
/** One `POST /release` with [RELEASE_DETAILS] and [ReleaseIdFilter], 1 result. Null when it is empty. */
suspend fun fetchRelease(id: ReleaseId): ReleaseDto?

// VnDetailsRemoteDataSource
/** `POST /vn` with [LINKED_VN_VOICES] and [VnWithCharacterFilter], sort `released`, 100 results per page. */
fun vnsOfCharacter(id: CharacterId): Flow<VndbPage<LinkedVnDto>>

/** `POST /vn` with [LINKED_VN] and [VnWithReleaseFilter], sort `released`, 100 results per page. */
fun vnsOfRelease(id: ReleaseId): Flow<VndbPage<LinkedVnDto>>
```
`LinkedVnDto` has the members of `LINKED_VN_VOICES`, each one nullable with a null default except `id` and `title`, and `va: List<VoiceActorDto> = emptyList()`.

### 6. The Repositories and the use cases
Every `observe*` gives null without a copy that can be read, and emits after every change. Every `refresh*` works as `refreshDetails` of lot L8, and throws what it throws.
```kotlin
class CharacterRepository {            // :data:character, `characterDataModule`
    fun observeCharacters(id: VnId): Flow<List<VnCharacter>?>
    suspend fun refreshCharacters(id: VnId, maxAgeSeconds: Long)
    fun observeCharacter(id: CharacterId): Flow<VnCharacter?>
    /** Throws [CharacterNotFoundException]. */
    suspend fun refreshCharacter(id: CharacterId, maxAgeSeconds: Long)
    suspend fun clearCharacterCache()
}

class ReleaseRepository {              // :data:release, `releaseDataModule`
    fun observeReleases(id: VnId): Flow<List<VnRelease>?>
    suspend fun refreshReleases(id: VnId, maxAgeSeconds: Long)
    fun observeRelease(id: ReleaseId): Flow<VnRelease?>
    /** Throws [ReleaseNotFoundException]. */
    suspend fun refreshRelease(id: ReleaseId, maxAgeSeconds: Long)
    suspend fun clearReleaseCache()
}

class VnDetailsRepository {            // it loses its four functions on the characters and the releases
    fun observeVnsOfCharacter(id: CharacterId): Flow<CharacterVns?>
    suspend fun refreshVnsOfCharacter(id: CharacterId, maxAgeSeconds: Long)
    fun observeVnsOfRelease(id: ReleaseId): Flow<List<LinkedVn>?>
    suspend fun refreshVnsOfRelease(id: ReleaseId, maxAgeSeconds: Long)
}
```
`refreshVnsOfCharacter` keeps, in `voices`, the entries of `va` whose character is `id`. `LogInUseCase` and `LogOutUseCase` of `:domain:session` call the three functions that clear a cache where they call `clearDetailsCache` today.

`:domain:vndetails`, which gets the two new data modules with `api`, because it asks for the three parts of the page of a visual novel:
```kotlin
// VnDetailsPart.kt
/** What is asked from VNDB, and stored, in one go. */
enum class VnDetailsPart { Details, Characters, Releases }

// RefreshVnDetailsUseCase.kt (changed)
suspend operator fun invoke(id: VnId, part: VnDetailsPart, force: Boolean)
```
Two JVM modules are created for the two other pages, with the plugins of `:domain:vndetails`: `:domain:character`, which gets `:data:character`, `:data:vndetails` and `:data:config` with `api`, and `:domain:release`, which gets `:data:release` and the two same ones. Neither knows `:domain:vndetails`. In `:domain:character`:
```kotlin
// CharacterPage.kt
/** [visualNovels] is null without a copy of them. */
data class CharacterPage(
    val character: VnCharacter,
    val visualNovels: List<LinkedVn>?,
    val voices: List<CharacterVoice>,
)

// ObserveCharacterPageUseCase.kt
/** Null without a copy. Until the character has its own copy, the one of the visual novel [from] takes its place. */
operator fun invoke(id: CharacterId, from: VnId?): Flow<CharacterPage?>

// RefreshCharacterPageUseCase.kt
suspend operator fun invoke(id: CharacterId, force: Boolean)
```
In `:domain:release`, with the same guarantees:
```kotlin
// ReleasePage.kt
/** [visualNovels] is null without a copy of them. */
data class ReleasePage(val release: VnRelease, val visualNovels: List<LinkedVn>?)

// ObserveReleasePageUseCase.kt
operator fun invoke(id: ReleaseId, from: VnId?): Flow<ReleasePage?>

// RefreshReleasePageUseCase.kt
suspend operator fun invoke(id: ReleaseId, force: Boolean)
```
A `Refresh*PageUseCase` runs its two requests at the same time, in a `supervisorScope`: the one of the entity, and the one of its visual novels. Each Repository stores its own answer. When both have ended, it throws the failure of the entity, otherwise the one of the visual novels.

The maximal age is 0 with `force`. Without it, it is `detailsFreshSeconds` for `Details`, `Characters` and the page of a character, and `releasesFreshSeconds` for `Releases` and the page of a release. `vnDetailsDomainModule` also includes `characterDataModule` and `releaseDataModule`. `characterDomainModule` and `releaseDomainModule` each include the Koin modules of their three data modules, and declare their two use cases with `factoryOf`.

### 7. The age of the releases: `:data:config`
The remote key `vndb_releases_fresh_seconds`, an integer of at least 3,600, default 259,200 (72 hours). `RemoteConfig` and `ConfigValues` get `releasesFreshSeconds` after `detailsFreshSeconds`, in the same places and with the same shape as [L8, block 1](../L8/contracts.md#1-the-age-of-the-details-dataconfig). The comments that count the keys count one more.

### 8. The preferences: `:data:preferences`
`UserPreferences` gets two members after `violenceLevel`:
```kotlin
/** The codes of the languages and platforms that the tab Releases keeps when a page opens. Empty: all of them. */
val defaultReleaseLanguages: Set<Language>,
val defaultReleasePlatforms: Set<Platform>,

// UserPreferences.Default
defaultReleaseLanguages = emptySet(),
defaultReleasePlatforms = emptySet(),
```
```kotlin
// PreferenceKeys
val RELEASE_LANGUAGES = stringSetPreferencesKey("release_languages")
val RELEASE_PLATFORMS = stringSetPreferencesKey("release_platforms")

// PreferencesRepository. The stored values are the codes of VNDB.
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
`:domain:vnformatting` gets `:data:preferences`, `:data:character` and `:data:release` with `api`, and `:core:network` with `implementation`. File `VnCards.kt`:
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

Four more files hold what two features show. They are called by ViewModels only, and their strings have the prefix `vnformatting_`:
```kotlin
// PageOptions.kt
/** The three levels of a page that opens, from the preferences. */
fun pageOptionsUi(preferences: UserPreferences, isFinished: Boolean): PageOptionsUi
/** The preferences with the two image levels of the page, for `vnCardUi` and `blursImage`. */
fun UserPreferences.with(options: PageOptionsUi): UserPreferences
fun Spoiler?.isShown(choice: SpoilerChoice): Boolean
/** The line of a list. Null when the list holds neither a spoiler nor a sexual element. */
fun hiddenLineUi(
    hiddenSpoilers: Int,
    hiddenSexual: Int,
    hasSpoilers: Boolean,
    hasSexual: Boolean,
    areTraits: Boolean = false,
): HiddenLineUi?

// Names.kt: the two names of "The names" in the behaviour. The second one is null when they are equal.
fun namesOf(name: String?, original: String?, language: TitlesLanguage): Pair<String?, String?>

// CharacterTexts.kt: the sex, the gender, the birthday and the blood type of a character, and its portrait
// ReleaseTexts.kt: the age, the marks, the publishers, the platforms and the languages of a release

// PageFailures.kt: `DetailsFailure`, `failureOf` and `toUi` of `VnDetailsViewModel.kt`, with their strings
// Each page has its own texts for what is not saved on this device.
enum class FailedPage { VisualNovel, Character, Release }
fun pageFailureUi(exception: Exception, page: FailedPage, hasCopy: Boolean): PageFailureUi
```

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
Its body is in [the sheet](behaviour.md#the-sheet-page-options).

`core/ui/src/main/kotlin/org/vndba/core/ui/components/LevelSlider.kt` takes the body of `LevelPreference` of `:feature:preferences`, without its padding, with its KDoc and its semantics:
```kotlin
/** A discrete slider with one stop per label. [description] is under the title, and is read on its own. */
@Composable
fun LevelSlider(
    title: String,
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
)

/** A label that shrinks to fit: with a large font, a long word would break in the middle. */
@Composable
fun OneLineLabel(text: String, style: TextStyle, modifier: Modifier = Modifier, textAlign: TextAlign? = null)
```
`LevelPreference` keeps its signature and calls `LevelSlider` with its padding of 16 x 8 dp, and `ChoicePreference` uses the `OneLineLabel` that moved: the screen Preferences does not change.

`core/ui/src/main/kotlin/org/vndba/core/ui/scroller/FastScroller.kt` gets two functions, for the two grids. They have the thumb, the bubble, the semantics and the other parameters of the existing one:
```kotlin
@Composable
fun FastScroller(state: LazyGridState, indexLabel: (Int) -> String?, modifier: Modifier = Modifier)

@Composable
fun FastScroller(state: LazyStaggeredGridState, indexLabel: (Int) -> String?, modifier: Modifier = Modifier)
```
`ScrollerState` works on what the three states have in common: a position from 0 to 1, a number of items, and a function that scrolls to an item. The position, with both ends exact as today, `part` being the part of the first visible item that has scrolled out of view:

| Layout | Position |
|---|---|
| list, unchanged | `(firstIndex + part) / (total - 1)` |
| grid | `(firstIndex + part * itemsInRow) / (total - 1)`, `itemsInRow` being the number of visible items in the row of the first one |
| staggered grid | `(firstIndex + part) / (total - 1)`, for the visible item with the lowest index |
 In `:domain:designsystem`, the small components:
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
The gallery leaves `:feature:vndetails`, because three features open it. `VnDetailsGallery.kt` becomes `gallery/ImageGallery.kt`, public, with the same behaviour and its strings under the prefix `ds_`:

| Before, in `:feature:vndetails` | After, in the folder `gallery` of `:domain:designsystem` |
|---|---|
| `VnDetailsGallery`, `GalleryActions`, `rememberImageSaver`, `JPEG` | `ImageGallery`, and the three same names |
| `VnDetailsImageUi` | `GalleryImageUi` |
| `VnDetailsMessageUiState` | `GalleryMessageUiState` |

What the three pages share is in the folder `page` of the same module:
```kotlin
// page/PageUi.kt. `VnDetailsStatus` and `VnDetailsFailureUi` of lot L8 take these names.
enum class PageStatus { Loading, Failed, NotFound, Content }
data class PageFailureUi(val isOffline: Boolean, val title: UiText, val message: UiText)
/** What the options of the page hold back in a list. */
data class HiddenLineUi(val text: UiText, val areAllShown: Boolean)
data class FactUi(val label: UiText, val value: UiText)
data class LinkUi(val text: String, val url: String)        // moved from `VnDetailsUiState.kt`
/** [aspectRatio] is the width divided by the height. */
data class PortraitUi(val url: String, val isHidden: Boolean, val aspectRatio: Float)

// page/PageOptions.kt. The entries are in the order of the stops of the slider.
enum class SpoilerChoice { Hide, Minor, All }
enum class SexualChoice { Safe, Suggestive, Explicit }
enum class ViolenceChoice { Safe, Violent, Brutal }
data class PageOptionsUi(
    val spoilers: SpoilerChoice,
    val sexual: SexualChoice,
    val violence: ViolenceChoice,
)
data class PageOptionsActions(
    val onSelectSpoilers: (SpoilerChoice) -> Unit,
    val onSelectSexual: (SexualChoice) -> Unit,
    val onSelectViolence: (ViolenceChoice) -> Unit,
)
/** The content of the sheet "Page options". */
@Composable
fun ColumnScope.PageOptionsContent(options: PageOptionsUi, actions: PageOptionsActions)

// page/EntityPage.kt
/** The layout of a page that has one list: the round buttons, the fade, the states, the banner and the sheet. */
@Composable
fun EntityPage(
    status: PageStatus,
    isRefreshing: Boolean,
    isUpdating: Boolean,
    failure: PageFailureUi?,
    notFoundTitle: String,
    notFoundMessage: String,
    options: PageOptionsUi,
    optionsActions: PageOptionsActions,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    loading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.(isNarrow: Boolean, onOpenOptions: () -> Unit) -> Unit,
)

// page/PageParts.kt
@Composable fun FactRow(fact: FactUi, isNarrow: Boolean, modifier: Modifier = Modifier)
@Composable fun LinkButtons(links: ImmutableList<LinkUi>, onOpenLink: (String) -> Unit, modifier: Modifier = Modifier)
@Composable fun Portrait(portrait: PortraitUi?, modifier: Modifier = Modifier)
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

### 12. The pages: `:feature:vndetails`, `:feature:character` and `:feature:release`
The two last modules are created, each one with its entry, its Koin module, its Route, its Screen, its ViewModel and its strings. A feature does not know another one (`ARCH-DEP-1`): each one gives its keys and calls a function, and `:app` makes the key of the other one.
```kotlin
// :feature:vndetails, VnDetailsKey.kt
/** The details of the VN [id], opened on [tab]. */
@Serializable
data class VnDetailsKey(
    val id: VnId,
    val tab: VnDetailsTab = VnDetailsTab.Summary,
) : NavKey

/** It stays in `VnDetailsUiState.kt`. The order is the one of the capsule. */
enum class VnDetailsTab { Summary, Tags, Relations, Characters, Releases, Covers, Staff }

// :feature:character, CharacterKey.kt
/**
 * The page of a character. [from] is the visual novel whose tab opened it, and the three levels are those that its page
 * had. They are null for a link: the page then starts from the preferences.
 */
@Serializable
data class CharacterKey(
    val id: CharacterId,
    val from: VnId? = null,
    val spoilers: SpoilerChoice? = null,
    val sexual: SexualChoice? = null,
    val violence: ViolenceChoice? = null,
) : NavKey

// :feature:release, ReleaseKey.kt: the same with `id: ReleaseId`
```
The enums have no annotation: `kotlinx.serialization` stays on a `NavKey` (architecture test 17), and its plugin writes an enum by its name.

Each module has its entries, with `ListDetailSceneStrategy.detailPane()`:
```kotlin
fun EntryProviderScope<NavKey>.vnDetailsEntries(
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenVn: (VnId) -> Unit,
    onOpenCharacter: (id: CharacterId, from: VnId, options: PageOptionsUi) -> Unit,
    onOpenRelease: (id: ReleaseId, from: VnId, options: PageOptionsUi) -> Unit,
)

fun EntryProviderScope<NavKey>.characterEntries(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenVn: (VnId) -> Unit,
)

fun EntryProviderScope<NavKey>.releaseEntries(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenVn: (VnId) -> Unit,
)
```
`:app` passes `navigator.navigateOnce(…)` with the key. `characterFeatureModule` and `releaseFeatureModule` declare their ViewModel with `viewModelOf`, and include the Koin modules that it needs, `characterDomainModule` and `releaseDomainModule` among them. `koinViewModel` takes the key with `parametersOf(key)`, and Koin adds the `SavedStateHandle`.

The constructor of `VnDetailsViewModel` gets four parameters: `characterRepository`, `releaseRepository` and `remoteConfigRepository` (for the genres) after `preferencesRepository`, and `savedStateHandle: SavedStateHandle` after `key`. Its new functions, called by the Route:
```kotlin
/** The pager rests on [tab]. */
fun onTabShown(tab: VnDetailsTab)
fun onSelectSpoilers(choice: SpoilerChoice)
fun onSelectSexual(choice: SexualChoice)
fun onSelectViolence(choice: ViolenceChoice)
fun onSelectOrder(isNewestFirst: Boolean)
/** Null is the chip "All", which empties the selection. Otherwise the code is added or removed. */
fun onToggleLanguage(code: String?)
fun onTogglePlatform(code: String?)
/** "Retry" of [tab], for its part only. */
fun onRetryTab(tab: VnDetailsTab)
```
`VnDetailsScreen` gets three parameters: `initialTab: VnDetailsTab` after `uiState`, then `optionsActions: PageOptionsActions` and `tabs: VnDetailsTabActions` after `onRefresh`. The Route creates the two last ones with `remember`, turns each identifier into its type with `parse`, and ignores an identifier that `parse` refuses:
```kotlin
/** `VnDetailsTabActions.kt`. */
data class VnDetailsTabActions(
    val onTabShown: (VnDetailsTab) -> Unit,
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
    optionsActions: PageOptionsActions,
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
    savedStateHandle: SavedStateHandle,
    observeCharacterPage: ObserveCharacterPageUseCase,
    private val refreshCharacterPage: RefreshCharacterPageUseCase,
    private val parseDescription: ParseDescriptionUseCase,
    vnListRepository: VnListRepository,
    preferencesRepository: PreferencesRepository,
    private val downloadImage: DownloadImageUseCase,
    private val shareImage: ShareImageUseCase,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel()     // onRefresh(), the three onSelect*, and the five functions on the images of `VnDetailsViewModel`
```
`ReleaseScreen` and `ReleaseViewModel` have the same signatures, with `ReleaseUiState`, `ReleaseKey` and the two use cases of a release.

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
/** Null until the preferences are read: the round button is then not shown. */
val options: PageOptionsUi? = null,

// VnDetailsTabsUiState.kt
/** A tab that has its own request. */
@Immutable
sealed interface SectionUi<out T> {
    data object Loading : SectionUi<Nothing>
    data class Failed(val failure: PageFailureUi) : SectionUi<Nothing>
    /** [failure] is the one of a refresh that left [value] as it was. */
    data class Content<T>(val value: T, val failure: PageFailureUi? = null) : SectionUi<T>
}

enum class AccuracyUi { Highest, High, Medium, Low, Lowest, Unknown }
/** [isFalse] is true at "Spoil me!" only: below it, a false tag has no mark. The same for [TraitUi]. */
data class TagUi(val id: String, val name: String, val accuracy: AccuracyUi, val isFalse: Boolean)
enum class TagSectionKind { Genres, Popular, Content, Technical, Sexual }
data class TagSectionUi(
    val kind: TagSectionKind,
    val title: UiText,
    val count: String,
    val tags: ImmutableList<TagUi>,
)
data class TagsTabUi(val line: HiddenLineUi?, val sections: ImmutableList<TagSectionUi>)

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
data class CharacterGroupUi(
    val id: String,
    val title: UiText,
    val count: String,
    val characters: ImmutableList<CharacterItemUi>,
)
data class CharactersTabUi(val line: HiddenLineUi?, val groups: ImmutableList<CharacterGroupUi>)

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
/** [line] and [options] are null when VNDB has no release for this visual novel. */
data class ReleasesTabUi(
    val line: ReleaseLineUi?,
    val options: ReleaseOptionsUi?,
    val releases: ImmutableList<ReleaseItemUi>,
    /** One label for each release, for the fast scroller. */
    val indexLabels: ImmutableList<UiText>,
)

data class CoverUi(
    val image: GalleryImageUi,
    val thumbnail: String,
    val date: UiText?,
    val detail: UiText?,
    /** For the fast scroller. */
    val year: UiText,
)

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
    val line: HiddenLineUi?,
    val original: StaffEditionUi?,
    val voices: ImmutableList<VoiceUi>?,
    val voiceCount: String,
    val editions: ImmutableList<StaffEditionUi>,
)

/** [code] is null for "All". */
data class OptionUi(val code: String?, val text: UiText, val isSelected: Boolean)
data class ReleaseOptionsUi(
    val isNewestFirst: Boolean,
    val languages: ImmutableList<OptionUi>,
    val platforms: ImmutableList<OptionUi>,
)
```
The states of the two pages, in `CharacterUiState.kt` of `:feature:character` and `ReleaseUiState.kt` of `:feature:release`:
```kotlin
data class CharacterUiState(
    val status: PageStatus,
    val isRefreshing: Boolean = false,
    val isUpdating: Boolean = false,
    val failure: PageFailureUi? = null,
    val content: CharacterContentUi? = null,
    val options: PageOptionsUi,
    val message: GalleryMessageUiState? = null,
    val sharedImage: String? = null,
)
data class CharacterContentUi(
    val name: String,
    val otherName: String?,
    /** The portrait, which the gallery shows alone. */
    val image: GalleryImageUi?,
    /** Sex, birthday and blood type, beside the image. */
    val identity: ImmutableList<UiText>,
    val facts: ImmutableList<FactUi>,
    val description: FormattedTextUi?,
    val areSpoilersShown: Boolean,
    val line: HiddenLineUi?,
    val traits: ImmutableList<TraitGroupUi>,
    val traitCount: String,
    /** Null while they are awaited. */
    val visualNovels: ImmutableList<CharacterVnsUi>?,
    val visualNovelCount: String,
)
data class TraitUi(val id: String, val name: String, val isFalse: Boolean)
data class TraitGroupUi(val title: String, val traits: ImmutableList<TraitUi>)
data class CharacterVnsUi(val role: UiText, val cards: ImmutableList<VnCardUi>)

/** With the members of `CharacterUiState`, and this content. */
data class ReleaseContentUi(
    val title: String,
    val otherTitle: String?,
    val images: ImmutableList<GalleryImageUi>,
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
`SectionUi` has `@Immutable` because the compiler never infers the stability of an interface. Its three nested classes are stable without it, which the step 1 makes a condition of `ARCH-STATE-12`.

Every `id` is a `String`, the text of the identifier as VNDB writes it, because a UI class takes no type of `:support` (`ARCH-STATE-24`).

Guarantees:
1. Lot L10 finds the panel, the entry and the page as lot L8 left them: this lot changes nothing in `EntryPanel.kt`.
2. Lot L18 replaces the plain names of `StaffPersonUi`, `VoiceUi`, the fact "Voiced by" and the facts "Developer" and "Publisher" by links. Lot L19 does it for `TagUi` and `TraitUi`, which already carry their identifier.
3. Lot L11 uses `vnCardUi`. The card of a visual novel without a label, or outside the list, is shown as usual: no chip and no text says so (Q10).

### 13. The links: `:app`
`deepLinkKey(link: String): NavKey?` keeps its signature, and answers as [the table of the addresses](behaviour.md#the-addresses) says. `VndbLinks` of the manifest gets the paths of the same table.

### 14. The preferences screen: `:feature:preferences`
`PreferencesChoices` gets, after `violenceLevel`:
```kotlin
val releaseLanguages: MultiChoiceUi,
val releasePlatforms: MultiChoiceUi,

/** [summary] is the line of the row. [options] are in the order of the sheet. */
data class MultiChoiceUi(val summary: UiText, val options: ImmutableList<ChoiceOptionUi>)
data class ChoiceOptionUi(val code: String, val text: UiText, val isSelected: Boolean)
```
`PreferenceChange` gets `ReleaseLanguages(codes: ImmutableSet<String>)` and `ReleasePlatforms(codes: ImmutableSet<String>)`. The module gets `implementation(projects.domain.vnformatting)`.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L9-I1 | Two requests for the same part are never in flight together, and a part never waits for another one | `VnDetailsViewModelTest.thePartsLoadTogether` in [tests](tests.md#test-list) |
| L9-I2 | The characters and the releases are not asked before a tab that needs them is shown | `VnDetailsViewModelTest.aTabAsksForItsPartOnly` in [tests](tests.md#test-list) |
| L9-I3 | Releases and Covers share one request, and so do Characters and the voices of Staff | `VnDetailsViewModelTest.aTabAsksForItsPartOnly` in [tests](tests.md#test-list) |
| L9-I4 | No element above the levels of the page reaches the UI state, and the line counts once every element that is held back | `TagsPresentationTest.theLevelComesFirst`, `TagsPresentationTest.theSexualTagsNeedExplicit`, `CharacterPresentationTest.theTraits`, `CharactersPresentationTest.theLevelHidesACharacter` and `StaffPresentationTest.aHiddenCharacterHidesTheVoice` in [tests](tests.md#test-list) |
| L9-I5 | A tag is in one section only | `TagsPresentationTest.aTagAppearsOnce` in [tests](tests.md#test-list) |
| L9-I6 | The levels and the filters chosen on a page change no preference, survive the end of the process, and are forgotten with the page | `VnDetailsViewModelTest.theChoicesStayInThePage` in [tests](tests.md#test-list) |
| L9-I7 | A failure never hides a content that is shown | `VnDetailsViewModelTest.aFailureOfATabKeepsItsContent` in [tests](tests.md#test-list) |
| L9-I8 | The line of the releases is shown as soon as the visual novel has one release | `ReleasesPresentationTest.theLine` in [tests](tests.md#test-list) |
| L9-I9 | The intent filter claims only addresses that `deepLinkKey` opens | `DeepLinkFlowTest.theAppClaimsItsPagesOnly` in [tests](tests.md#test-list) |
| L9-I10 | With the sheet open, Back closes the sheet and nothing else | `VnDetailsTabsFlowTest.theSheetClosesInThreeWays` in [tests](tests.md#test-list) |
| L9-I11 | Each kind of row of the three caches holds at most 100 rows | `CharacterCacheTest.theOldestRowsLeave`, and the same test of the two other modules, in [tests](tests.md#test-list) |
| L9-I12 | An image above the image levels of the page is blurred, in the header, the gallery, a card, a portrait and a cover | `ReleasesPresentationTest.theCovers`, `CharactersPresentationTest.thePortrait` and `VnDetailsViewModelTest.theLevelsBlurEveryImage` in [tests](tests.md#test-list) |
