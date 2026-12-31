# Lot LP - Contracts
Purpose: define exactly what lot LP consumes and what it exposes, so that later lots depend on these names and on nothing else.
Status: draft, last reviewed 2026-12-31

## Consumes
| Source lot | Contract used | Where it is defined |
|---|---|---|
| L1 | `AppNavigator`, `NavigationState`, `VndbaTheme` | `app/src/main/kotlin/org/vndba/app/navigation` and `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/theme/Theme.kt` |
| L2 | `VnId.parse` | `support/vndbmodel/src/main/kotlin/org/vndba/support/vndbmodel/VnId.kt` |
| L6 | `PreferencesRepository.preferences`, `UserPreferences.spoilerLevelFor(isFinished)`, `SpoilerLevel` | [L6, block 1](../L6/contracts.md#1-the-model-of-datapreferences-new-module) and [block 2](../L6/contracts.md#2-the-rules-of-datapreferences) |
| L6 | `PreferencesScreen`, `PreferencesRoute`, `PreferenceSection`, `LinkPreference` | [L6, block 7](../L6/contracts.md#7-the-preferences-screen-featurepreferences-new-module), and `feature/preferences/src/main/kotlin/org/vndba/feature/preferences/PreferenceControls.kt` |
| LT | the Welcome screen as the first value of `AppScreen`, `ConsentTestRule`, `Context.openCustomTab` | [LT, block 12](../LT/contracts.md#12-the-welcome-screen-featurewelcome-new-module), [block 16](../LT/contracts.md#16-the-rules-for-the-instrumented-tests-of-app), and `domain/web/src/main/kotlin/org/vndba/domain/web/CustomTab.kt` |
| L8 | `VnDetailsKey`, `VnListRepository.observeEntry`, `LabelId.BuiltIn.Finished` | [L8, block 2](../L8/contracts.md#2-one-entry-of-the-list-datavnlist), [block 3](../L8/contracts.md#3-the-types-of-vndb-supportvndbmodel) and [block 8](../L8/contracts.md#8-the-details-featurevndetails-new-module) |
| L8 | `ParseDescriptionUseCase`, `DescriptionPart`, the section "Description" of Summary, `FakeVndb.Details` | `domain/descriptionparser/src/main/kotlin/org/vndba/domain/descriptionparser`, `feature/vndetails/src/main/kotlin/org/vndba/feature/vndetails/VnDetailsSummary.kt` and [L8, block 10](../L8/contracts.md#10-the-shared-code-of-the-instrumented-tests-of-app) |

## Exposes
One block per contract: the module, the file path from the repository root, the exact code, then the guarantees. Every public declaration also gets a KDoc of one sentence.

### 1. The parser: `:domain:descriptionparser`
File `domain/descriptionparser/src/main/kotlin/org/vndba/domain/descriptionparser/DescriptionPart.kt`.
```kotlin
enum class DescriptionStyle { Bold, Italic, Underline, Strikethrough, Quote, Code }

sealed interface DescriptionPart {
    data class Text(
        val text: String,
        val styles: Set<DescriptionStyle> = emptySet(),
        val link: String? = null,
    ) : DescriptionPart

    data class Spoiler(
        val texts: List<Text>,
    ) : DescriptionPart
}
```
File `domain/descriptionparser/src/main/kotlin/org/vndba/domain/descriptionparser/ParseDescriptionUseCase.kt`.
```kotlin
class ParseDescriptionUseCase {
    operator fun invoke(raw: String): List<DescriptionPart>
}
```
Internal files of the same package:
```kotlin
// PieceReader.kt
internal data class Piece(
    val text: String,
    val styles: Set<DescriptionStyle>,
    val link: String?,
    val block: Int,
    val spoiler: Int?,
)

internal class PieceReader(private val raw: String) {
    fun read(): List<Piece>
}

// Parts.kt
internal fun partsOf(pieces: List<Piece>): List<DescriptionPart>
```
`DescriptionParserDomainModule.kt` does not change: `factoryOf(::ParseDescriptionUseCase)`.

Guarantees:
1. The result follows [the rules of the parser](behaviour.md#reading-the-tags) for any text. No text throws.
2. `link` is a whole address: it starts with `https://` or `http://`, in the case of the source.
3. No `Text` is empty, and no `Spoiler` is empty or blank. A text without a visible character gives an empty list.
4. Two neighbour `Text` of one group (the top level between two spoilers, or one spoiler) never have the same styles and the same link.
5. The class is pure: no state, no dispatcher, no input or output. The caller chooses the thread.

### 2. The formatted text: `:domain:designsystem`
File `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/text/FormattedTextUi.kt`.
```kotlin
@Immutable
data class FormattedTextUi(
    val passages: ImmutableList<TextPassageUi>,
)

data class TextPassageUi(
    val runs: ImmutableList<TextRunUi>,
    val isSpoiler: Boolean = false,
)

data class TextRunUi(
    val text: String,
    val styles: ImmutableSet<TextStyleUi> = persistentSetOf(),
    val link: String? = null,
)

enum class TextStyleUi { Bold, Italic, Underline, Strikethrough, Quote, Code }
```
File `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/text/FormattedText.kt`.
```kotlin
@Composable
fun FormattedText(
    text: FormattedTextUi,
    areSpoilersShown: Boolean,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    onShowSpoiler: () -> Unit = {},
    onTextLayout: (TextLayoutResult) -> Unit = {},
)
```
File `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/text/FormattedTextPreview.kt`: two private previews with `@PreviewLightDark`, `FormattedTextStyles` (one run per style, one link) and `FormattedTextSpoilers` (one spoiler, `areSpoilersShown = true`).

New strings of `domain/designsystem/src/main/res/values/strings.xml`: `ds_show_spoiler` = "Show spoiler", `ds_hide_spoiler` = "Hide spoiler".

`UiText.Joined` and its branch in `asString` are deleted from `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/message/UiText.kt`: the description was their only user.

Guarantees:
1. The look and the behaviour are those of [the formatted text](behaviour.md#the-formatted-text). Lot L9 uses this composable for the characters, without a change.
2. A hidden spoiler is absent from the text of the screen, so also from the accessibility tree. After a tap on "Hide spoiler", this is true at the end of its animation.
3. `areSpoilersShown` is only the start: each spoiler has its button in both cases. A change of `text` or of `areSpoilersShown` puts every spoiler back to the start.
4. `onOpenLink` receives `TextRunUi.link` unchanged. The composable opens nothing itself.
5. `onShowSpoiler` is called after a tap that shows a spoiler, and never after a tap that hides one.

### 3. The description of the page: `:feature:vndetails`
File `feature/vndetails/src/main/kotlin/org/vndba/feature/vndetails/VnDetailsPresentation.kt`: `descriptionUi` replaces the private `descriptionText`.
```kotlin
internal fun descriptionUi(parts: List<DescriptionPart>): FormattedTextUi?
```
File `feature/vndetails/src/main/kotlin/org/vndba/feature/vndetails/VnDetailsUiState.kt`: two properties.
```kotlin
// VnDetailsUiState, after summary
val areSpoilersShown: Boolean = false,

// VnDetailsSummaryUi, in the place of description: UiText?
val description: FormattedTextUi?,
```
Files `VnDetailsEntries.kt` and `VnDetailsRoute.kt` of the same folder:
```kotlin
fun EntryProviderScope<NavKey>.vnDetailsEntries(
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLink: (String) -> Unit,
)

@Composable
fun VnDetailsRoute(
    key: VnDetailsKey,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
)
```
Guarantees:
1. `onOpenLink` receives a whole address and opens it. The feature does not know whether it opens in the app or in a custom tab: `appEntryProvider` of `AppShell.kt` decides, once for every entry.
2. `descriptionUi` returns null for an empty list. Consecutive `Text` are one passage, and each `Spoiler` is one passage with `isSpoiler = true`.
3. The string `vndetails_spoiler` is deleted.

### 4. The deep links: `:app`
File `app/src/main/kotlin/org/vndba/app/navigation/DeepLinks.kt`.
```kotlin
internal fun deepLinkKey(link: String): NavKey?
```
Files `AppNavigator.kt` and `NavigationState.kt` of `app/src/main/kotlin/org/vndba/app/navigation`:
```kotlin
// AppNavigator
fun openLink(link: String): Boolean

@Stable
class NavigationState(
    val startKey: NavKey,
    currentTopLevelKey: MutableState<NavKey>,
    val backStacks: Map<NavKey, MutableList<NavKey>>,
    val isFromLink: Boolean = false,
) {
    val atLink: Boolean
}

@Composable
fun rememberNavigationState(link: String?): NavigationState
```
The other members of `NavigationState` do not change.

File `app/src/main/kotlin/org/vndba/app/LinkTask.kt`.
```kotlin
internal fun Activity.leaveLink()

internal fun Activity.openStart()
```
The alias `.VndbLinks` of `app/src/main/AndroidManifest.xml` and its resource are in [the links from outside](behaviour.md#a-link-from-outside). `MainActivity`, `AppViewModel`, `AppUiState`, `AppRoute` and the signature of `AppShell` do not change.

Guarantees:
1. `deepLinkKey` is the only place that knows which addresses are pages of the app. A link of a description and a link from outside both go through it.
2. The intent filter claims only addresses that have a key in `deepLinkKey`.
3. A lot that opens another address of VNDB adds, in the same pull request: its case to `deepLinkKey`, its path to the intent filter, a line in `DeepLinksTest` and in `DeepLinkFlowTest.theAppClaimsThePagesOfVisualNovelsOnly`, and its state in `docs/product/vndb-links.md`. For example lot L9 for `/v<id>/chars`.
4. `openLink` never stacks the page that is already on top (`ARCH-NAV-5`).
5. `atLink` is true only when the page of a link from outside is on top of the start destination.

### 5. The system page of the links: `:core:ui`
File `core/ui/src/main/kotlin/org/vndba/core/ui/applinks/AppLinks.kt`. The two functions hold nothing of VNDB, and another app could use them as they are (`ARCH-DEP-3`).
```kotlin
fun areAppLinkSettingsAvailable(): Boolean

fun Context.openAppLinkSettings()
```
Guarantees:
1. `areAppLinkSettingsAvailable` is `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` (API 31).
2. `openAppLinkSettings` does nothing below API 31, and never throws when the page does not exist.

### 6. The row of Preferences: `:feature:preferences`
File `feature/preferences/src/main/kotlin/org/vndba/feature/preferences/PreferencesScreen.kt`: two parameters without a default value, placed after `dynamicColorsAvailable` and after `onOpenPrivacyPolicy`.
```kotlin
@Composable
fun PreferencesScreen(
    uiState: PreferencesUiState,
    dynamicColorsAvailable: Boolean,
    appLinkSettingsAvailable: Boolean,
    onChange: (PreferenceChange) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAppLinkSettings: () -> Unit,
    onMessageShown: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
)
```
New strings of `feature/preferences/src/main/res/values/strings.xml`:
```xml
<string name="preferences_section_links">Links</string>
<string name="preferences_vndb_links">Open VNDB links in the app</string>
<string name="preferences_vndb_links_description">In the system settings, tap “Add link” and choose vndb.org</string>
```

Guarantees:
1. The row stores nothing: it is not a preference, and `UserPreferences` does not change.

## Invariants
| ID | Invariant (always true) | Tested by |
|---|---|---|
| LP-I1 | The parser never throws, whatever the text | `ParseDescriptionFuzzTest.anyTextIsParsed` in [tests](tests.md#test-list) |
| LP-I2 | The parser loses no visible character that is not part of a tag, and adds none | `ParseDescriptionFuzzTest.anyTextIsParsed` in [tests](tests.md#test-list) |
| LP-I3 | Outside code, a group never holds two spaces in a row or three line breaks in a row. The whole text and each spoiler start and end with a visible character | `ParseDescriptionFuzzTest.anyTextIsParsed` in [tests](tests.md#test-list) |
| LP-I4 | No tag is visible in a description of VNDB that has no `[raw]` and no `[code]` | `DescriptionContractTest.theRealDescriptionsAreReadWhole` in [tests](tests.md#test-list) |
| LP-I5 | The text of a hidden spoiler is not on the screen. It replaces `L8-I5` | `VnDetailsFlowTest.aSpoilerIsShownThenHidden` in [tests](tests.md#test-list) |
| LP-I6 | The spoilers of a description start shown only when the spoiler level of the VN is "Spoil me!" | `VnDetailsViewModelTest.theSpoilersStartShownAtSpoilMeOnly` in [tests](tests.md#test-list) |
| LP-I7 | An address gives a page of the app only when its scheme is `https` or `http`, its host is `vndb.org` or `www.vndb.org`, and its path is the id of a visual novel and nothing else | `DeepLinksTest.onlyThePagesOfVisualNovelsHaveAKey` in [tests](tests.md#test-list) |
| LP-I8 | From API 31, Android offers the app for the pages of visual novels, and for no other address. Before, for no address | `DeepLinkFlowTest.theAppClaimsThePagesOfVisualNovelsOnly` in [tests](tests.md#test-list) |
| LP-I9 | A link from outside is opened once: a recreated Activity does not open it again | `DeepLinkFlowTest.aLinkIsOpenedOnce` in [tests](tests.md#test-list) |
| LP-I10 | Back on the page of a link from outside never shows another screen of the app | `DeepLinkFlowTest.aLinkLeavesTheRunningAppAsItWas` in [tests](tests.md#test-list) |
