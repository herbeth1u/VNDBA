# Lot L8 - Contracts
Purpose: define exactly what lot L8 consumes and what it exposes, so that the later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-29

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L1 | `EmptyState`, `ErrorState`, `OfflineState`, `StatusBanner`, `StateAction`, `ShimmerBox`, `AppIcon`, `UiText`, `MessageEffect`; `LoadingBar` in `:core:ui` | `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem` and `core/ui/src/main/kotlin/org/vndba/core/ui` |
| L2 | `NetworkException`, the models `VnDetails`, `VnSummary`, `Screenshot`, `ExtLink`, `VnId`, `Released` | `core/network/src/main/kotlin/org/vndba/core/network/NetworkException.kt`, `data/vndetails/src/main/kotlin/org/vndba/data/vndetails/model/VnDetailsModels.kt` and `support/vndbmodel/src/main/kotlin/org/vndba/support/vndbmodel` |
| L3 | `VnDetailsRepository`, whose reads and refreshes change in [block 11](#11-the-details-and-their-refresh-datavndetails-and-domainvndetails-new-module), `VnListRepository.observeLabels` | [L3, block 4](../L3/contracts.md#4-datasource-repository-and-koin-module-of-datavnlist), `data/vndetails/src/main/kotlin/org/vndba/data/vndetails/VnDetailsRepository.kt` |
| L4 | `SessionRepository.session`, `LogOutUseCase`, which already clears the details cache | [L4, block 4](../L4/contracts.md#4-the-repository-and-the-koin-module-of-datasession) and [block 5](../L4/contracts.md#5-use-cases-of-domainsession) |
| L5 | `VnListRepository.syncState` | [L5, block 4](../L5/contracts.md#4-the-repository-of-datavnlist) |
| L6 | `PreferencesRepository`, `UserPreferences`, `TitlesLanguage`, `blursImage`, `LaunchEffectsRule`, `PreferencesTestRule` | [L6, blocks 1 to 4](../L6/contracts.md#1-the-model-of-datapreferences-new-module) |
| LT | `RemoteConfigRepository.config`, `ConsentTestRule`, the order of the test rules | [LT, block 8](../LT/contracts.md#8-the-remote-configuration-dataconfig-new-module) and [block 16](../LT/contracts.md#16-the-rules-for-the-instrumented-tests-of-app) |
| L7 | `NetworkImage`, `VnCard`, `FloatingPanel`, `ListCriteriaTestRule`, `FakeVndb.Entry` | [L7, block 1](../L7/contracts.md#1-the-images-coremedia-new-module), [block 6](../L7/contracts.md#6-the-card-of-a-visual-novel-domaindesignsystem), [block 7](../L7/contracts.md#7-the-floating-panel-coreui) and [block 10](../L7/contracts.md#10-the-shared-code-of-the-instrumented-tests-of-app) |

## Exposes
### 1. The age of the details: `:data:config`
The remote key `vndb_details_fresh_seconds`, an integer of at least 3,600, default 86,400. `RemoteConfig` and `ConfigValues` get the member `detailsFreshSeconds` after `listFullReadSeconds` (`Int` and `Int?`):
```kotlin
// ConfigKeys.kt
val DETAILS_FRESH_SECONDS = intPreferencesKey("vndb_details_fresh_seconds")

// ConfigValues.kt
private const val MIN_DETAILS_FRESH_SECONDS = 3_600
// in checked()
detailsFreshSeconds = detailsFreshSeconds?.atLeast(MIN_DETAILS_FRESH_SECONDS),
// in toRemoteConfig()
detailsFreshSeconds = detailsFreshSeconds ?: default.detailsFreshSeconds,

// RemoteConfig.Default
detailsFreshSeconds = 86_400,

// ConfigRemoteDataSource.kt
detailsFreshSeconds = flags.flag<Int>("vndb_details_fresh_seconds"),
```
`ConfigValues.Empty` and the two functions of `ConfigDataStoreDataSource.kt` that read and write the file get the member too. The comments that say 22 keys or 22 values say 23.

### 2. One entry of the list: `:data:vnlist`
The entry holds what the user wrote, and nothing about the VN itself: the public data come from [block 11](#11-the-details-and-their-refresh-datavndetails-and-domainvndetails-new-module). `VnListModels.kt`, `VnListRows.kt` and `VnListDao.kt`:
```kotlin
// VnListModels.kt
/** What the user wrote about one VN of the list. [vote] is raw, from 10 to 100. */
data class VnListEntry(
    val vote: Int?,
    val notes: String?,
    val labels: List<LabelId>,
)

// VnListRows.kt
data class VnListEntryRow(
    val vote: Int?,
    val notes: String?,
    @ColumnInfo(name = "label_ids") val labelIds: String?,
)

// VnListDao.kt
/** The row of one entry, or null when the VN is not in the list. */
@Query(
    """
    SELECT u.vote AS vote, u.notes AS notes,
           (SELECT group_concat(ul.label_id) FROM ulist_label ul WHERE ul.vn_id = u.vn_id) AS label_ids
    FROM ulist u
    WHERE u.vn_id = :vnId
    """,
)
fun observeEntry(vnId: Int): Flow<VnListEntryRow?>
```
`VnListDatabaseDataSource` and `VnListRepository`:
```kotlin
// VnListDatabaseDataSource. `labels` is read with `toLabels`, as in `observeCards`
fun observeEntry(id: VnId): Flow<VnListEntry?>

// VnListRepository
/** The entry of the VN [id], or null when it is not in the list. A cold flow that emits again after every change. */
fun observeEntry(id: VnId): Flow<VnListEntry?> = local.observeEntry(id).distinctUntilChanged().flowOn(dispatchers.io)
```
Its labels are typed by `LabelId` of [block 3](#3-the-types-of-vndb-supportvndbmodel), which is the only place that knows the ids 1 to 6 and the smallest id of a custom label. `VnListCard.labels`, `VnLabel.id`, `VnListStatus.label` and `WishlistGroup.label` use it too.

Guarantees:
1. Lot L10 reads the entry that it edits with `observeEntry`, and never writes through it. It adds to `VnListEntry` the members that it needs.

### 3. The types of VNDB: `:support:vndbmodel`
One file per type, in `support/vndbmodel/src/main/kotlin/org/vndba/support/vndbmodel`. The bounds of the length move from `VnListSelection.kt` of `:data:vnlist`, unchanged, and `LengthBandTest` moves with them.
```kotlin
/** A label of VNDB, as an entry of a list refers to it. */
sealed interface LabelId {
    val id: Int

    /** The labels 1 to 6, the same for every user (`API-PIT-26`). */
    enum class BuiltIn(override val id: Int) : LabelId { Playing(1), Finished(2), Stalled(3), Dropped(4), Wishlist(5), Blacklist(6) }

    /** A label that the user created, from the id 10 (`API-PIT-27`). */
    data class Custom(override val id: Int) : LabelId

    /** An id that is neither, such as 0 "No label" and 7 "Voted". The app does not show it. */
    data class Other(override val id: Int) : LabelId

    companion object { fun of(id: Int): LabelId }
}

enum class LengthBand {
    VeryShort, Short, Medium, Long, VeryLong;

    companion object {
        /** The band of the minutes when they are above 0, otherwise the one of the category 1 to 5. Null for another category. */
        fun of(length: Int?, lengthMinutes: Int?): LengthBand?
    }
}

/** `Known` has the 48 platforms of `GET /schema`. A code that the app does not know is `Unrecognised`. */
sealed interface Platform { val code: String; companion object { fun of(code: String): Platform } }

/** The same with the 57 languages. */
sealed interface Language { val code: String; companion object { fun of(code: String): Language } }
```
The models of `:data:vnlist`, `:data:vndetails` and `:data:vncards` use these types for the labels, the platforms, the languages and the original language, and have a `lengthBand`. The database, the cache of the details and the files keep the raw values (`ARCH-DATA-18`).

### 4. Numbers and links
`core/common/src/main/kotlin/org/vndba/core/common/Numbers.kt`:
```kotlin
/** 11748 gives "11,748". */
fun formatInteger(number: Int): String = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(number)
```
It replaces the private `numberText` of `VnListPresentation.kt`.

`openCustomTab` of `:domain:web` accepts the schemes `https` and `http`. Every other scheme stays ignored. VNDB gives at least one `http` link (H12 in [references](references.md#hypotheses)). Its KDoc says "an `https` or `http` address".

### 5. The images: `:core:media`
`NetworkImage` gets two parameters after `modifier`; its present callers do not change:
```kotlin
@Composable
fun NetworkImage(
    url: String?,
    isBlurred: Boolean,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = null,
)
```
Two use cases, one file each in `core/media/src/main/kotlin/org/vndba/core/media`: `DownloadImageUseCase.kt`, `ShareImageUseCase.kt`. They know nothing of VNDB, so they stay in `:core` (`ARCH-DEP-3`). What they share is `internal`, in `OriginalImage.kt`:
```kotlin
/** Writes the original file of an image in a document that the user chose. */
class DownloadImageUseCase(private val context: Context, private val dispatchers: AppDispatchers) {
    /** Writes the bytes of the image [url] in [target], a `content` address. Throws [ImageExportException]. */
    suspend operator fun invoke(url: String, target: String)
}

/** Prepares the original file of an image for another app. It does not open the share sheet. */
class ShareImageUseCase(private val context: Context, private val dispatchers: AppDispatchers) {
    /** Copies the image [url] under the name [fileName] and returns its `content` address. Throws [ImageExportException]. */
    suspend operator fun invoke(url: String, fileName: String): String
}

// OriginalImage.kt
/** The image could not be read or written: no connection, no space left. A normal outcome, so it is not reported. */
class ImageExportException(cause: Throwable?) : IOException("The image could not be exported", cause), ExpectedFailure

/** Writes the original bytes of the image [url] in [output], from the disk cache, or after a download into it. */
internal suspend fun copyOriginalImage(context: Context, url: String, output: OutputStream)

internal suspend fun <T> exporting(block: suspend () -> T): T

// MediaModule.kt
/** The Koin module of `:core:media` (ARCH-MOD-9). `:app` provides the `Context` and `AppDispatchers`. */
val mediaModule: Module =
    module {
        factoryOf(::DownloadImageUseCase)
        factoryOf(::ShareImageUseCase)
    }
```
The bodies are in [behaviour](behaviour.md#the-original-file-of-an-image). `core/media/src/main/AndroidManifest.xml` is created:
```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
  <application>
    <provider
      android:name="androidx.core.content.FileProvider"
      android:authorities="${applicationId}.files"
      android:exported="false"
      android:grantUriPermissions="true">
      <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/media_shared_paths" />
    </provider>
  </application>
</manifest>
```
`core/media/src/main/res/xml/media_shared_paths.xml` holds `<paths><cache-path name="shared" path="shared/" /></paths>`. `core/media/build.gradle.kts` gets `api(projects.core.common)` (`AppDispatchers` is in the public constructors), `implementation(projects.core.logging)`, `implementation(libs.androidx.core.ktx)`, `implementation(libs.koin.core)` and `implementation(libs.kotlinx.coroutines.core)`.

Guarantees:
1. No type of Coil and no `Uri` is visible outside the module.
2. The app declares no permission for it (`SEC-11`).

### 6. The generic components: `:core:ui`
Package `org.vndba.core.ui.glass`, file `Glass.kt`. It knows no colour, no size and no element of VNDBA:
```kotlin
/**
 * What is behind the glass elements of one window, recorded once and drawn again by each of them. [observe] reads the
 * states that move this content, for example a scroll.
 */
@Stable
class GlassBackdrop internal constructor(internal val layer: GraphicsLayer, internal val observe: State<() -> Any?>) {
    internal var position: Offset by mutableStateOf(Offset.Zero)
}

/** [observeContent] is called in the draw phase of each glass element: it reads the states, and its result is ignored. */
@Composable
fun rememberGlassBackdrop(observeContent: () -> Any?): GlassBackdrop

/** On the content that passes behind the glass, before its background. A glass element is never inside this content. */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier

/**
 * The shape of a glass. [radius] is the corner, [band] the width of the edge that bends the image, [power] the largest
 * shift of the image in this edge. The blur depends on the technique: [blur] is its radius in the shader, [shrink] the
 * reduction that blurs in the layers, where 4 dp blurs more than 2 dp.
 */
@Immutable
data class GlassLens(val radius: Dp, val band: Dp, val power: Dp, val shrink: Dp = 4.dp, val blur: Dp = 6.dp)

/** Draws the glass under the content of the element: the blurred and bent backdrop, then [tint], then an edge in [rim]. */
@Composable
fun Modifier.glass(backdrop: GlassBackdrop, tint: Color, rim: Color, lens: GlassLens): Modifier

/** One of the rings that bend the image: its distance from the edge in pixels, and the scale of the image inside it. */
internal data class GlassRing(val inset: Float, val scaleX: Float, val scaleY: Float)

internal const val GLASS_RINGS: Int = 14

internal fun glassRing(index: Int, size: Size, band: Float, power: Float): GlassRing
```
The drawing is in [the glass](behaviour.md#the-glass). `glass` draws with `shaderGlass` (`ShaderGlass.kt`, `RuntimeShader` and `RenderEffect`) from API 33, and with `layeredGlass` (`LayeredGlass.kt`, layers, clips and scales) below. It holds the only version check. `GlassRing` and its function are in `LayeredGlass.kt`.

`FloatingPanel` gets the parameter `trailing: @Composable () -> Unit = {}` between `modifier` and `content`. It is drawn at the end of the row of the header, after the title and the summary, also when the header is stacked. My VN list does not give it.

Package `org.vndba.core.ui.header`, file `CollapsingHeaderState.kt`:
```kotlin
/**
 * A header that folds before its content scrolls, and unfolds once the content is at its top: UI state only
 * (`ARCH-STATE-2`). All distances are in pixels.
 */
@Stable
class CollapsingHeaderState internal constructor(initialFoldedPx: Float) : NestedScrollConnection {
    /** The distance between the expanded and the collapsed header. Setting it holds [foldedPx] inside `0..rangePx`. */
    var rangePx: Float

    /** 0 when the header is expanded, [rangePx] when it is collapsed. */
    val foldedPx: Float

    /** The same, from 0 to 1. 0 when [rangePx] is 0. */
    val foldedFraction: Float
}

/** The position survives a recreated Activity and a change of destination. */
@Composable
fun rememberCollapsingHeaderState(): CollapsingHeaderState
```
Package `org.vndba.core.ui.zoom`, file `ZoomState.kt`:
```kotlin
/** The zoom and the place of one image inside its container: UI state only (`ARCH-STATE-2`). */
@Stable
class ZoomState internal constructor() {
    /** From 1 to 5. */
    val scale: Float

    /** The distance between the centre of the image and the centre of the container, in pixels. */
    val offset: Offset
    val isZoomed: Boolean

    /** The width of the image divided by its height. The caller sets it. */
    var aspectRatio: Float
}

@Composable
fun rememberZoomState(): ZoomState

/** The gestures, for the container of the image. [onTap] is called for a tap that is not the start of a double tap. */
@Composable
fun Modifier.zoomGestures(state: ZoomState, onTap: () -> Unit): Modifier

/** The scale and the offset, for the image itself. They are read in the draw phase. */
fun Modifier.zoomed(state: ZoomState): Modifier
```
The rules of both are in [the header](behaviour.md#the-collapsing-header) and [the zoom](behaviour.md#the-zoom).

Guarantees:
1. Lot L9 puts its tabs under the same header without a change of `CollapsingHeaderState`.
2. A later glass element needs no change of `Glass.kt`: it takes a style of [block 7](#7-the-shared-components-domaindesignsystem), or adds one there.

### 7. The shared components: `:domain:designsystem`
`AppIcon` gets four entries, after `Sort`: `Minus(R.drawable.ds_ic_minus)`, `Plus(R.drawable.ds_ic_plus)`, `Download(R.drawable.ds_ic_download)`, `Share(R.drawable.ds_ic_share)`. The other attributes of the drawables are those of `ds_ic_close.xml`.

| File | `viewportWidth` x `viewportHeight` | `pathData` |
|---|---|---|
| `ds_ic_minus.xml` | 24 x 24 | `M5,11h14v2H5z` |
| `ds_ic_plus.xml` | 24 x 24 | `M11,5h2v6h6v2h-6v6h-2v-6H5v-2h6z` |
| `ds_ic_download.xml` | 960 x 960 | `M480,640L280,440L336,382L440,486L440,160L520,160L520,486L624,382L680,440L480,640ZM240,800Q207,800 183.5,776.5Q160,753 160,720L160,600L240,600L240,720Q240,720 240,720Q240,720 240,720L720,720Q720,720 720,720Q720,720 720,720L720,600L800,600L800,720Q800,753 776.5,776.5Q753,800 720,800L240,800Z` |
| `ds_ic_share.xml` | 24 x 24 | `M18,16.08c-0.76,0 -1.44,0.3 -1.96,0.77L8.91,12.7c0.05,-0.23 0.09,-0.46 0.09,-0.7s-0.04,-0.47 -0.09,-0.7l7.05,-4.11c0.54,0.5 1.25,0.81 2.04,0.81 1.66,0 3,-1.34 3,-3s-1.34,-3 -3,-3 -3,1.34 -3,3c0,0.24 0.04,0.47 0.09,0.7L8.04,9.81C7.5,9.31 6.79,9 6,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3c0.79,0 1.5,-0.31 2.04,-0.81l7.12,4.16c-0.05,0.21 -0.08,0.43 -0.08,0.65 0,1.61 1.31,2.92 2.92,2.92 1.61,0 2.92,-1.31 2.92,-2.92s-1.31,-2.92 -2.92,-2.92z` |

Package `org.vndba.domain.designsystem.vote`, files `VoteUi.kt` and `VoteTile.kt`. `VoteTone` moves here from `VnCardUi.kt`, and `VoteUi` replaces `VnCardVoteUi`:
```kotlin
enum class VoteTone { Low, Medium, High }

/** A vote prepared by a ViewModel. [fraction] fills the bar, from 0 to 1. */
@Immutable
data class VoteUi(val text: String, val tone: VoteTone, val fraction: Float)

@Composable
@ReadOnlyComposable
fun VoteTone.color(): Color

/** The part of the colour of a tone that fills a tile, and the part that draws the track of a bar. */
const val TONE_TILE_ALPHA: Float = 0.16f
const val TONE_TRACK_ALPHA: Float = 0.24f

enum class VoteTileStyle { PanelHeader, Card, CompactCard }

/** The value over its bar. Without a content description: the value is a text. */
@Composable
fun VoteTile(vote: VoteUi, style: VoteTileStyle, modifier: Modifier = Modifier)

/** A bar of 80 % of the width. It has no semantics: a text beside it gives the value. */
@Composable
fun LevelBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 4.dp)
```
`VnCardUi.vote` becomes `VoteUi?`. `VoteTone.color` uses `labelDropped`, `labelStalled` and `labelPlaying`, so the tokens `voteLow`, `voteMedium`, `voteHigh`, `onVote` and the primitive `red360` are deleted.

`VnCardLabelUi` loses its `id`: `data class VnCardLabelUi(val text: UiText, val tone: LabelTone)`.

Package `org.vndba.domain.designsystem.panel`, file `PanelParts.kt`: the parts of the content of a `FloatingPanel`, moved from `AdvancedFilters.kt` with their bodies unchanged, and one new chip.
```kotlin
@Composable
fun PanelSectionTitle(icon: AppIcon, text: String, end: @Composable () -> Unit = {})

@Composable
fun PanelGroupTitle(text: String)

@Composable
fun PanelChipRow(content: @Composable () -> Unit)

/** Formerly `PlainChip` and `LabelChip`. */
@Composable
fun FilterPanelChip(text: String, isSelected: Boolean, minTextWidth: Dp = Dp.Unspecified, onClick: () -> Unit)

@Composable
fun FilterLabelChip(label: VnCardLabelUi, isSelected: Boolean, onClick: () -> Unit)

/** 32 dp, and more when the font is larger. */
@Composable
fun panelChipHeight(): Dp

/** A value of an entry of the list. Without [onClick], the chip is inactive: it shows its value and takes no touch. */
@Composable
fun ChoiceChip(
    text: String,
    isSelected: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
)
```
Package `org.vndba.domain.designsystem.glass`, file `GlassStyle.kt`: the only place that gives a size or a tint to a glass element. The values are in [the glass](behaviour.md#the-glass).
```kotlin
enum class GlassStyle(internal val lens: GlassLens, internal val tintAlpha: Float) { Field, Capsule, Counter, RoundButton }

/** Glass of the [style], tinted with [container] at the alpha of the style, with an edge in the token `glassRim`. */
@Composable
fun Modifier.glassSurface(backdrop: GlassBackdrop, style: GlassStyle, container: Color): Modifier
```
`domain/designsystem/build.gradle.kts`: `implementation(projects.core.ui)` becomes `api(projects.core.ui)`, because `GlassBackdrop` is in the public signatures.

`components/SearchField.kt`: `SearchField` gets a last parameter. Without it, the field is the one of today, and the Search screen does not give it.
```kotlin
/** With a [backdrop], the field is in glass over the content that scrolls behind it. */
backdrop: GlassBackdrop? = null,
```
`components/TopFade.kt`, moved from `VnListContent.kt`:
```kotlin
/**
 * Softens what scrolls behind the status bar, which stays visible through it. It covers the whole height of the bar,
 * also while the bar is hidden: it reads `statusBarsIgnoringVisibility`. [color] is the background of the screen.
 */
@Composable
fun TopFade(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surface)
```
`components/RoundIconButton.kt`:
```kotlin
/** A circle of glass of 40 dp in a target of 48 dp, over an image. A disabled button draws its icon at 0.38. */
@Composable
fun RoundIconButton(
    icon: AppIcon,
    contentDescription: String,
    backdrop: GlassBackdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
)
```
`components/GlassCounter.kt`:
```kotlin
/** "2 / 11" in glass, over an image. TalkBack reads [contentDescription] in place of [text]. */
@Composable
fun GlassCounter(
    text: String,
    contentDescription: String,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
)
```
Package `org.vndba.domain.designsystem.catalog`, files `Platforms.kt` and `LanguageUi.kt`:
```kotlin
enum class PlatformFamily { Windows, Apple, Android, Sony, Nintendo, Microsoft, Other }

@Immutable
data class PlatformUi(val name: UiText, val family: PlatformFamily)

@Composable
fun PlatformChip(platform: PlatformUi, modifier: Modifier = Modifier)

/** [flag] is an emoji, or null for a language without a country. */
@Immutable
data class LanguageUi(val name: UiText, val flag: String?)

/** TalkBack reads the name only. */
@Composable
fun LanguageChip(language: LanguageUi, modifier: Modifier = Modifier)
```
New primitives in `ColorPrimitives.kt`: `indigo610 = Color(0xFF4A4FB8)`, `indigo200 = Color(0xFFBEC2FF)`, `lime590 = Color(0xFF3F6B00)`, `lime200 = Color(0xFFA5D65A)`. New tokens in `ExtendedColors`:

| Token | Light | Dark |
|---|---|---|
| `platformWindows` | `blue600` | `blue270` |
| `platformApple` | `slate600` | `slate200` |
| `platformAndroid` | `green600` | `green220` |
| `platformSony` | `indigo610` | `indigo200` |
| `platformNintendo` | `coral600` | `coral300` |
| `platformMicrosoft` | `lime590` | `lime200` |
| `platformOther` | `blueGrey700` | `blueGrey200` |
| `galleryBackground` | `black` | `black` |
| `onGallery` | `white` | `white` |
| `galleryControl` | `grey830` | `grey830` |
| `glassRim` | `white` | `white` |

`ExtendedColors` is public, and every module reads its tokens with `theme/VndbaTheme.kt`:
```kotlin
/** The tokens that `MaterialTheme` does not have, for a composable under the theme of the same name (`UI-12`). */
object VndbaTheme {
    val colors: ExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalExtendedColors.current
}
```
`message/UiText.kt` gets a variant that assembles other texts, and a function for a callback outside the composition:
```kotlin
/** A string resource whose placeholders are filled by other texts, each looked up in its turn. */
data class Composed(@param:StringRes val id: Int, val args: ImmutableList<UiText>) : UiText

// Step 5
/** The [parts], one after the other and with nothing between them. */
data class Joined(val parts: ImmutableList<UiText>) : UiText

fun UiText.asString(resources: Resources): String
```
`:domain:vnformatting` (new module, `vndba.android.library`, `api` on `:domain:designsystem` and `:data:vnlist`), package `org.vndba.domain.vnformatting`. It has no composable and no Koin module, and only a ViewModel or a function that it calls uses it ([ADR 0038](../../decisions/0038-typed-vndb-values-and-one-formatting-module.md)). Its strings start with `vnformatting_`; those of the labels and of the names of the lengths come from `vnlist_label_*` and `vnlist_length_name_*`.
```kotlin
// Labels.kt
fun LabelId.BuiltIn.toUi(): VnCardLabelUi

// Lengths.kt
/** "Very short" to "Very long", without the hours. */
fun LengthBand.nameText(): UiText

// ReleaseDates.kt
/** The year or "TBA". Null for a date that the app does not understand. */
fun Released.yearText(): UiText?

// Votes.kt
/** [raw] is a vote of VNDB, from 10 to 100. */
fun voteUi(raw: Int): VoteUi

/** 100 gives "10" and 87 gives "8.7". */
fun voteText(raw: Int): String

/** Low below 40, Medium from 40 to 69, High from 70. */
fun voteTone(raw: Int): VoteTone

// Platforms.kt and Languages.kt. An unknown code gives its text as the name, the family `Other` and no flag.
fun Platform.toUi(): PlatformUi
fun Language.toUi(): LanguageUi
```
Guarantees:
1. Lot L10 makes a `ChoiceChip` active with `onClick` only.
2. Lot L9 names the platforms and the languages of a release, and lot L11 those of its filters, with `toUi` of `:domain:vnformatting`.
3. A component of this block formats nothing.
4. A later lot that puts an element in glass calls `rememberGlassBackdrop`, `glassSource` and `glassSurface` only. A new kind of element adds one entry to `GlassStyle`.

### 8. The details: `:feature:vndetails` (new module)
`feature/vndetails/build.gradle.kts`:
```kotlin
plugins {
    id("vndba.android.library")
    id("vndba.compose")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "org.vndba.feature.vndetails"
}

dependencies {
    implementation(projects.domain.descriptionparser)
    implementation(projects.domain.designsystem)
    implementation(projects.domain.vndetails)
    implementation(projects.domain.vnformatting)
    implementation(projects.domain.web)
    implementation(projects.data.vndetails)
    implementation(projects.data.vnlist)
    implementation(projects.data.session)
    implementation(projects.data.preferences)
    implementation(projects.core.common)
    implementation(projects.core.logging)
    implementation(projects.core.media)
    implementation(projects.core.network)
    implementation(projects.core.ui)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.compose.material3.adaptive.navigation3)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.koin.core)
    implementation(libs.koin.core.viewmodel)
    implementation(libs.koin.compose.viewmodel)

    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
```
Package `org.vndba.feature.vndetails`. `VnDetailsKey.kt`, `VnDetailsEntries.kt` and `VnDetailsFeatureModule.kt`:
```kotlin
/** The details of the VN [id] (`ARCH-NAV-1`). */
@Serializable
data class VnDetailsKey(val id: VnId) : NavKey

/** The detail pane of the list-detail scene (`ARCH-NAV-6`, `ARCH-NAV-11`). */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.vnDetailsEntries(
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
) {
    entry<VnDetailsKey>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
        VnDetailsRoute(key = key, onBack = onBack, onOpenLogin = onOpenLogin)
    }
}

val vnDetailsFeatureModule =
    module {
        includes(
            vnDetailsDomainModule,
            vnDetailsDataModule,
            vnListDataModule,
            sessionDataModule,
            preferencesDataModule,
            mediaModule,
        )
        viewModelOf(::VnDetailsViewModel)
    }
```
`VnDetailsUiState.kt`:
```kotlin
enum class VnDetailsStatus { Loading, Failed, NotFound, Content }

enum class VnDetailsTab { Summary, Tags, Relations, Characters, Releases, Staff }

data class VnDetailsUiState(
    val status: VnDetailsStatus,
    /** The pull gesture, or "Retry" above a content that is shown. */
    val isRefreshing: Boolean = false,
    /** An automatic refresh of a content that is shown. */
    val isUpdating: Boolean = false,
    val failure: VnDetailsFailureUi? = null,
    /** The cover, then the screenshots. Empty when the VN has no image. */
    val images: ImmutableList<VnDetailsImageUi> = persistentListOf(),
    /** Not null exactly when [status] is `Content`. */
    val summary: VnDetailsSummaryUi? = null,
    /** Null until the session and the list are read. */
    val panel: EntryPanelUi? = null,
    val message: VnDetailsMessageUiState? = null,
    /** The `content` address of an image that waits for the share sheet. */
    val sharedImage: String? = null,
)

data class VnDetailsFailureUi(val isOffline: Boolean, val title: UiText, val message: UiText)

/** [aspectRatio] is the width divided by the height. [fileName] is for the saved or shared file. */
data class VnDetailsImageUi(
    val url: String,
    val fileName: String,
    val description: UiText,
    val aspectRatio: Float,
    val isHidden: Boolean,
)

data class VnDetailsSummaryUi(
    val title: String,
    val otherTitles: String?,
    val aliases: UiText?,
    val developers: UiText?,
    /** Four tiles: release date or development status, length, votes, popularity. */
    val tiles: ImmutableList<InfoTileUi>,
    val description: UiText?,
    val platforms: ImmutableList<PlatformUi>,
    val languages: ImmutableList<LanguageUi>,
    val links: ImmutableList<LinkUi>,
)

data class InfoTileUi(val value: UiText, val label: UiText, val level: InfoLevelUi? = null)

/** Without a [tone], the tile keeps the neutral colours. */
data class InfoLevelUi(val fraction: Float, val tone: VoteTone?)

data class LinkUi(val text: String, val url: String)

enum class EntryPanelKind { NotLoggedIn, NotDownloaded, NotListed, Listed }

data class EntryPanelUi(
    val kind: EntryPanelKind,
    /** The end of the header: the status, or why there is none. */
    val summary: UiText,
    val vote: VoteUi? = null,
    /** The chips 1 to 10. The one of a whole vote is selected. */
    val voteNumbers: ImmutableList<EntryVoteUi> = persistentListOf(),
    val statuses: ImmutableList<EntryChoiceUi> = persistentListOf(),
    val wishlists: ImmutableList<EntryChoiceUi> = persistentListOf(),
    val customLabels: ImmutableList<EntryLabelUi> = persistentListOf(),
    val notes: String? = null,
)

data class EntryVoteUi(val text: String, val isSelected: Boolean)

/** A label 1 to 6. */
data class EntryChoiceUi(val label: VnCardLabelUi, val isSelected: Boolean)

data class EntryLabelUi(val id: Int, val name: String, val isSelected: Boolean)

sealed interface VnDetailsMessageUiState : MessageUiState {
    /** [address] is the document that holds the image: the action, "Open", opens it. */
    data class ImageSaved(val address: String) : VnDetailsMessageUiState

    // The three others have no action.
    data object SaveFailed : VnDetailsMessageUiState
    data object ShareFailed : VnDetailsMessageUiState
    data object OpenFailed : VnDetailsMessageUiState
}
```
`VnDetailsViewModel.kt`:
```kotlin
class VnDetailsViewModel(
    private val key: VnDetailsKey,
    private val detailsRepository: VnDetailsRepository,
    private val refreshVnDetails: RefreshVnDetailsUseCase,
    private val parseDescription: ParseDescriptionUseCase,
    vnListRepository: VnListRepository,
    sessionRepository: SessionRepository,
    preferencesRepository: PreferencesRepository,
    private val downloadImage: DownloadImageUseCase,
    private val shareImage: ShareImageUseCase,
    private val errorReporter: ErrorReporter,
    private val dispatchers: AppDispatchers,
) : ViewModel() {
    val uiState: StateFlow<VnDetailsUiState>

    /** The pull gesture and the "Retry" buttons. Ignored while a request runs. */
    fun onRefresh()

    /** [target] is the document that the user chose. */
    fun onSaveImage(url: String, target: String)

    fun onShareImage(url: String, fileName: String)

    /** The action of `ImageSaved` has found no app. */
    fun onOpenImageFailed()

    /** The share sheet has been asked for. */
    fun onImageShared()

    fun onMessageShown()
}
```
`VnDetailsRoute.kt` and `VnDetailsScreen.kt`:
```kotlin
@Composable
fun VnDetailsRoute(key: VnDetailsKey, onBack: () -> Unit, onOpenLogin: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<VnDetailsViewModel> { parametersOf(key) }
    // collects uiState, gives the callbacks, and holds ShareImageEffect of :core:ui
}

@Composable
fun VnDetailsScreen(
    uiState: VnDetailsUiState,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLink: (String) -> Unit,
    onRefresh: () -> Unit,
    onSaveImage: (url: String, target: String) -> Unit,
    onOpenSavedImage: (address: String) -> Unit,
    onShareImage: (url: String, fileName: String) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
)
```
The other files of the package, all `internal`, one per role:

| File | Content |
|---|---|
| `VnDetailsPresentation.kt` | the pure functions of [behaviour](behaviour.md#the-flows-of-the-viewmodel) |
| `VnDetailsHeader.kt` | the carousel, its two fades, the counter, the capsule of the tabs, the back button |
| `VnDetailsSummary.kt` | the Summary tab |
| `VnDetailsSkeleton.kt` | the shimmer |
| `EntryPanel.kt` | the header and the content of "Edit your lists" |
| `VnDetailsGallery.kt` | the gallery |

`:domain:descriptionparser` is a new pure JVM module, `domain/descriptionparser/build.gradle.kts`, with `libs.koin.core` and, for its tests, `libs.koin.test` and `libs.koin.test.junit4`. Package `org.vndba.domain.descriptionparser`, files `DescriptionPart.kt`, `ParseDescriptionUseCase.kt` and `DescriptionParserDomainModule.kt` (erratum E24):
```kotlin
sealed interface DescriptionPart {
    data class Text(val text: String) : DescriptionPart

    /** Stands in the place of a passage that is a spoiler. Its text is not given. */
    data object Spoiler : DescriptionPart
}

class ParseDescriptionUseCase {
    /** The parts of [raw], in order. Empty when nothing is left without the tags. */
    operator fun invoke(raw: String): List<DescriptionPart>
}

val descriptionParserDomainModule: Module
```
`vnDetailsFeatureModule` includes it. The module knows no UI type and no string: the presentation of the feature turns the parts into a `UiText`.

### 9. The app
`AppModule.kt`: `appModule` includes `vnDetailsFeatureModule` after `vnListFeatureModule`. `app/build.gradle.kts` gets `implementation(projects.feature.vndetails)`. `settings.gradle.kts` gets `include(":feature:vndetails")` after the line of `:feature:vnlist`.

`AppNavigator` does not change: the tap on a card uses `navigateOnce`, which stacks the details (`ARCH-NAV-5`, erratum E21).

`AppShell.kt`: `vnListEntries` gets `onOpenDetails = { navigator.navigateOnce(VnDetailsKey(it)) }`; after it, `vnDetailsEntries(onBack = { navigator.goBack() }, onOpenLogin = { navigator.navigateOnce(LoginKey) })`. The calls `debugEntries(navigator)` and `DebugShellOverlay(...)`, their imports and the two files `DebugShell.kt` are deleted.

`:feature:vnlist`: `vnListEntries(onOpenLogin: () -> Unit, onOpenDetails: (VnId) -> Unit)`. `VnListRoute`, `VnListScreen` and `VnListContent` get `onOpenDetails: (String) -> Unit` after `onOpenLogin`, with the id of the card; the entry converts it: `{ id -> VnId.parse(id)?.let(onOpenDetails) }`. `VnListContent` gives `onClick = { onOpenDetails(card.id) }` to `VnCard`. Its field is in glass since step 3, see [the field](behaviour.md#the-field-of-my-vn-list).

### 10. The shared code of the instrumented tests of `:app`
`FakeVndb` answers `POST /vn`, with or without a token, also when `isTokenRejected` is true:
```kotlin
/** The details of a VN. Its images are on the host `images.invalid`, which no network resolves (RFC 2606). */
data class Details(
    val id: Int,
    val title: String,
    val description: String = "A description.",
    /** The number of screenshots after the cover. */
    val screenshots: Int = 2,
    /** The positions of the images that are not safe: 0 is the cover. */
    val hiddenImages: Set<Int> = emptySet(),
)

@Volatile
var details: List<Details> = emptyList()

/** The number of `POST /vn` that were answered or refused since [reset]. */
val detailsRequests: Int
```
The id is the third element of the filter `["id","=","v4"]`; an id without details gives `{"results":[],"more":false}`. The JSON holds `id`, `title`, `description`, `image` (`id`, `url`, `thumbnail`, `dims` 821 x 1200, `thumbnail_dims` 256 x 374, `sexual`, `violence` 0, `votecount` 1), `screenshots` with the same members (`dims` 1024 x 576), `rating` 87.3, `votecount` 11748, `length_minutes` 4694, `released` "2004-04-28", `languages` `["en","ja"]`, `platforms` `["win"]`, and empty arrays for `titles`, `aliases`, `developers`, `tags`, `staff`, `va`, `relations`, `extlinks`, `editions`. `sexual` is 2 for a hidden image, 0 otherwise. `reset()` empties `details` and sets `detailsRequests` to 0.

`FakeVndb.Entry` gets `notes: String? = null`, which `POST /ulist` returns.

`SessionTestRule` calls `VnDetailsRepository.clearDetailsCache()` in `before` and in `after`, in `runBlocking`. Its function `logInAndSynchronise()` saves a session with every permission and waits for the end of the synchronisation.

### 11. The details and their refresh: `:data:vndetails` and `:domain:vndetails` (new module)
`VnDetailsRepository` gets the pattern of `VnListRepository`: a flow to observe the local copy, and one function that brings it up to date and returns nothing. The three sections change together, so that the class has one pattern. Removed: `cachedDetails`, `cachedCharacters`, `cachedReleases`, the three `refresh*` with one parameter, and the class `Cached`. Nothing outside the module and its tests calls them.
```kotlin
/** The stored details of the VN [id], or null when there is no copy that can be read. It emits after every change. */
fun observeDetails(id: VnId): Flow<VnDetails?>
fun observeCharacters(id: VnId): Flow<List<VnCharacter>?>
fun observeReleases(id: VnId): Flow<List<VnRelease>?>

/**
 * Brings the stored details up to date: nothing when the copy is younger than [maxAgeSeconds], otherwise one request,
 * whose answer is stored. 0 always asks VNDB. A failure is thrown and leaves the copy unchanged.
 * Throws [VnNotFoundException] when VNDB has no VN with this id; the copy stays.
 */
suspend fun refreshDetails(id: VnId, maxAgeSeconds: Long)

/** The same for the other sections, with every page of the answer. VNDB gives an empty list for an unknown VN. */
suspend fun refreshCharacters(id: VnId, maxAgeSeconds: Long)
suspend fun refreshReleases(id: VnId, maxAgeSeconds: Long)

// model/VnNotFoundException.kt
/** VNDB has no VN with this identifier: a normal outcome, so it is not reported. */
class VnNotFoundException(id: VnId) : Exception("VNDB has no VN $id"), ExpectedFailure
```
The constructor of the Repository gets `clock: Clock` after `dispatchers`. `VnDetailsDao` gets `observeBlob`, with the query of `blob`:
```kotlin
fun observeBlob(vnId: Int, section: Int): Flow<VnDetailsBlobEntity?>
```
`VnDetailsDatabaseDataSource` replaces `readDetails`, `readCharacters` and `readReleases`:
```kotlin
/** The stored section. Null without a row, with another `format` or `layout_hash`, or with a corrupt body. */
fun observeDetails(id: VnId): Flow<VnDetails?>
fun observeCharacters(id: VnId): Flow<List<VnCharacter>?>
fun observeReleases(id: VnId): Flow<List<VnRelease>?>

/**
 * The time of the fetch of a section that can be read, or null when a new fetch is needed. It decodes the body, and
 * throws [CorruptDetailsCacheException] when a row that matches cannot be read.
 */
suspend fun fetchedAt(id: VnId, section: DetailsSection): Instant?
```
The three `write*` functions return nothing. The bodies are in [the refresh](behaviour.md#the-refresh-of-the-details).

`:domain:vndetails` is a pure JVM module, `domain/vndetails/build.gradle.kts`:
```kotlin
plugins {
    id("vndba.jvm.library")
}

dependencies {
    // `api`: `VnDetailsRepository` is in the public constructor, and `VnId` in the public signature.
    api(projects.data.vndetails)
    // `api`: `RemoteConfigRepository` is in the public constructor.
    api(projects.data.config)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.koin.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(libs.mockk)
}
```
Package `org.vndba.domain.vndetails`, files `RefreshVnDetailsUseCase.kt` and `VnDetailsDomainModule.kt`:
```kotlin
/** Brings the details of a VN up to date, with the age of the remote configuration. */
class RefreshVnDetailsUseCase(
    private val vnDetailsRepository: VnDetailsRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    /** With [force], VNDB is always asked. The failures are those of `VnDetailsRepository.refreshDetails`. */
    suspend operator fun invoke(id: VnId, force: Boolean) {
        val maxAgeSeconds = if (force) 0L else remoteConfigRepository.config.first().detailsFreshSeconds.toLong()
        vnDetailsRepository.refreshDetails(id, maxAgeSeconds)
    }
}

val vnDetailsDomainModule: Module =
    module {
        includes(vnDetailsDataModule, configDataModule)
        factoryOf(::RefreshVnDetailsUseCase)
    }
```
`settings.gradle.kts` gets `include(":domain:vndetails")` after the line of `:domain:vnlist`.

The codes of the details, in step 5: `data/vndetails/src/main/kotlin/org/vndba/data/vndetails/model/VnDetailsCodes.kt`. Each type is a sealed interface with an enum `Known` and a data class `Unrecognised` that keeps the raw value, as `Platform` of [block 3](#3-the-types-of-vndb-supportvndbmodel), with `code` and `of(code)`.

| Type | Members that use it | `Known`, with the raw value | Source |
|---|---|---|---|
| `DevStatus` | `VnSummary.devstatus`, `Relation.devstatus` | `Finished` 0, `InDevelopment` 1, `Cancelled` 2 | documentation of the API |
| `RelationType` | `Relation.relation` | `Sequel` `seq`, `Prequel` `preq`, `SameSetting` `set`, `SharesCharacters` `char`, `SideStory` `side` | the five values seen (`API-PIT-9`) |
| `StaffRole` | `StaffEntry.role` | `Scenario` `scenario`, `Director` `director`, `CharacterDesign` `chardesign`, `Artist` `art`, `Composer` `music`, `Vocals` `songs`, `Translator` `translator`, `Editor` `editor`, `QualityAssurance` `qa`, `Staff` `staff` | `GET /schema`, read on 2026-12-30 |
| `CharacterRole` | `CharacterVn.role` | `Protagonist` `main`, `Main` `primary`, `Side` `side`, `Appears` `appears` | documentation of the API |
| `Medium` | `ReleaseMedium.medium` | `BluRay` `blr`, `Cartridge` `mrt`, `CassetteTape` `cas`, `Cd` `cd`, `DownloadCard` `dc`, `Dvd` `dvd`, `Floppy` `flp`, `GdRom` `gdr`, `InternetDownload` `in`, `MemoryCard` `mem`, `NintendoOpticalDisc` `nod`, `Umd` `umd`, `Other` `otc` | `GET /schema`, read on 2026-12-30 |
| `Voicing` | `VnRelease.voiced` | `NotVoiced` 1, `EroScenesOnly` 2, `PartiallyVoiced` 3, `FullyVoiced` 4 | documentation of the API |
| `ReleaseType` | `ReleaseVn.rtype` | `Trial` `trial`, `Partial` `partial`, `Complete` `complete` | documentation of the API |
| `DeveloperType` | `Developer.type` | `Company` `co`, `Individual` `in`, `AmateurGroup` `ng` | documentation of the API |
| `TagCategory` | `VnTag.category` | `Content` `cont`, `Sexual` `ero`, `Technical` `tech` | documentation of the API |
| `CharacterSex` | `VnCharacter.sex` | `Male` `m`, `Female` `f`, `Both` `b`, `Sexless` `n` | documentation of the API |
| `CharacterGender` | `VnCharacter.gender` | `Male` `m`, `Female` `f`, `NonBinary` `o`, `Ambiguous` `a` | documentation of the API |
| `BloodType` | `VnCharacter.bloodType` | `A` `a`, `B` `b`, `Ab` `ab`, `O` `o` | documentation of the API |
| `Spoiler` | `VnTag.spoiler`, `CharacterTrait.spoiler`, `CharacterVn.spoiler` | `None` 0, `Minor` 1, `Major` 2 | documentation of the API |

`code` is an `Int` for `DevStatus`, `Voicing` and `Spoiler`, a `String` for the others. A member that can be null stays nullable. `sex` and `gender` become `List<CharacterSex?>` and `List<CharacterGender?>`: a null element stays at its position (`API-PIT-2`). The DTOs and the records keep the raw value, so the layout of the cache does not change (`ARCH-DATA-18`).

No use case merges the details with the entry of the user: the page and the panel are two independent parts of the UI state, and the ViewModel combines them as it does for My VN list.

Guarantees:
1. Lot L9 shows the characters and the releases with `observeCharacters` and `observeReleases`, and refreshes them with a maximal age. It adds no function to the Repository for that.
2. Lot L10 edits the entry through `:data:vnlist` only: no edit touches the details.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| L8-I1 | Opening a page makes at most one request, and none when the copy is younger than `detailsFreshSeconds` | `VnDetailsRepositoryCacheTest.theAgeDecidesTheRequest` and `RefreshVnDetailsUseCaseTest.theAgeComesFromTheConfiguration` in [tests](tests.md#test-list) |
| L8-I2 | Two requests for the details never run together | `VnDetailsViewModelTest.aSecondRefreshIsIgnored` in [tests](tests.md#test-list) |
| L8-I3 | A failure never hides a copy that is shown | `VnDetailsViewModelTest.aFailureKeepsTheCopy` in [tests](tests.md#test-list) |
| L8-I4 | A hidden image is never drawn sharp, saved or shared before a tap on "Show image" in the gallery, and is hidden again when the gallery is opened again | `VnDetailsFlowTest.aHiddenImageIsShownOnRequestOnly` in [tests](tests.md#test-list) |
| L8-I5 | A spoiler passage of a description never reaches the screen | `ParseDescriptionUseCaseTest.aSpoilerIsHidden` in [tests](tests.md#test-list) |
| L8-I6 | The page makes no request to VNDB when the entry, the labels or the preferences change | `VnDetailsViewModelTest.aChangeOfTheEntryMakesNoRequest` in [tests](tests.md#test-list) |
| L8-I7 | A tap on a card stacks a detail, with one pane and with two, and Back returns to the previous one. The same detail is never twice in a row | `AppNavigatorTest.theDetailsAreStackedAndBackReturnsToThePreviousOne` in [tests](tests.md#test-list) |
| L8-I8 | The panel never says that a VN is not in the list before the list has been downloaded once | `VnDetailsViewModelTest.everyKindOfPanel` in [tests](tests.md#test-list) |
| L8-I9 | The merged manifest requests no storage permission | `VnDetailsFlowTest.theGalleryZoomsAndGoesBack` in [tests](tests.md#test-list) |
| L8-I10 | The zoom stays between 1 and 5, and no movement shows an empty area on a side where the image is larger than its container | `ZoomStateTest.theImageStaysInItsBounds` in [tests](tests.md#test-list) |
| L8-I11 | A glass element always shows what is behind it now, also after a scroll. Exception: up to API 28, an image that arrives is seen at the next scroll or change of page | `GlassTest.theGlassFollowsTheScroll` in [tests](tests.md#test-list) |
