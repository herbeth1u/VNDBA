# Lot LP - Behaviour
Purpose: state what the lot does, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-31

## Behaviour
### The description in Summary
The section "Description" keeps its title, its place and its fold of lot L8 ([the Summary tab](../L8/behaviour.md#the-summary-tab)): six lines at most, then the button "Show more" or "Show less". What changes:
- The text is a `FormattedText`: styles, links and spoilers.
- `Description` takes `text: FormattedTextUi`, `areSpoilersShown: Boolean` and `onOpenLink: (String) -> Unit`. `SummaryContent` takes `areSpoilersShown` after `summary`, and passes its `onOpenLink`.
- A tap on "Show spoiler" also unfolds the description (`onShowSpoiler = { isExpanded = true }`), so that the passage is never cut by the fold. "Hide spoiler" folds nothing.
- "Show more", "Show less" and both buttons of a spoiler change the height with an animation ([the formatted text](#the-formatted-text)).
- A description without a visible character has no section, as before.

| Collapsed, light | Collapsed, dark | Spoiler shown, light | Spoiler shown, dark |
|---|---|---|---|
| ![Collapsed, light](images/description-collapsed-light.png) | ![Collapsed, dark](images/description-collapsed-dark.png) | ![Shown, light](images/description-shown-light.png) | ![Shown, dark](images/description-shown-dark.png) |

At a font scale of 2, on 320x640 dp:

| Collapsed, light | Collapsed, dark | Spoiler shown, light |
|---|---|---|
| ![Font scale 2, light](images/description-font-scale-2-light.png) | ![Font scale 2, dark](images/description-font-scale-2-dark.png) | ![Font scale 2, shown](images/description-shown-font-scale-2-light.png) |

### The formatted text
One `Text` draws the whole `FormattedTextUi`, in `bodyMedium` and `onSurface`, with an ellipsis when `maxLines` cuts it.

| Element | Look |
|---|---|
| Bold, italic | `FontWeight.Bold`, `FontStyle.Italic` |
| Underline, strikethrough | `TextDecoration.Underline`, `TextDecoration.LineThrough`, combined when a run has both |
| Quote | italic, in `onSurfaceVariant` |
| Code | `FontFamily.Monospace` |
| Link | `primary` and underlined, over the styles of its run. A `LinkAnnotation.Clickable` whose tag is the address |
| Hidden spoiler | the button "Show spoiler", and nothing else |
| Shown spoiler | the button "Hide spoiler", one space, then the passage on a `surfaceContainerHighest` background |

| Styles, light | Styles, dark |
|---|---|
| ![Styles, light](images/styles-light.png) | ![Styles, dark](images/styles-dark.png) |

The button of a spoiler has the look of `ChoiceChip`, in `error`, inside the line of text (`InlineTextContent`):
- label in `labelMedium` and `error`, on one line, centred;
- corners of 8 dp and a border of 1 dp;
- "Show spoiler": no background, border of `error` at an alpha of 0.5;
- "Hide spoiler": background of `error` at an alpha of 0.24, border at an alpha of 0.8;
- 2 dp of empty space on its left and on its right, inside the placeholder;
- `Modifier.clickable(role = Role.Button)`. Its text is its label for accessibility: no content description.

The placeholder of the button is 24 sp high, centred on the line (`PlaceholderVerticalAlign.Center`), and as wide as the measured label plus 1 dp, two paddings of 8 dp and two margins of 2 dp, converted to sp. Its alternate text is one space. When the text holds a spoiler, the line height of the whole text is 26 sp; without one it stays that of `bodyMedium`.

The background of a shown passage covers each of its lines from the first to the last visible character, 4 dp wider on each side, from the top to the bottom of the line. The rectangles of one passage are one path (`PathOperation.Union`) with corners rounded at 6 dp (`PathEffect.cornerPathEffect`), drawn behind the text (`drawWithCache`, `onDrawBehind`). Nothing is drawn before the first layout, or for a passage that ends after the end of the text of the last layout.

The text takes the whole width. Its changes are animated (E6):
- A change of its height is animated with the default spring of `animateContentSize`: "Show more", "Show less", "Show spoiler" and "Hide spoiler". The clip of the animation leaves 4 dp on each side for the backgrounds.
- When `maxLines` gets smaller, the text keeps its lines until the end of the animation, and the ellipsis comes then. So `onTextLayout` can give more lines than `maxLines`: `Description` shows its button when `hasVisualOverflow` is true or when there are more than six lines.
- A passage that the user shows is written progressively, character by character and at a constant speed, with its background, and the text that follows moves with it. "Hide spoiler" removes it in the same way, from its end. The animation takes 4 ms per character of the passage, at least 200 ms and at most 1,000 ms. The label of the button changes at the tap. A tap during the animation goes back from where it is. A passage that is shown at the start, or again after a recreation of the Activity, is complete at once.
- Without the animations of the system, every change is immediate.

### A link of a description
1. The tap calls `onOpenLink` of `VnDetailsRoute` with the address.
2. `onOpenLink` of `:feature:vndetails` is one function of `appEntryProvider`, in `AppShell.kt`. It calls `AppNavigator.openLink`, which opens the page when the address is the page of a visual novel. The page is stacked on the current one, and Back returns to it.
3. For any other address, the same function calls `Context.openCustomTab`, as for the links of "External links". Those links use the same callback, so an external link to a page of a visual novel on `vndb.org` also opens in the app.

### A link from outside
Android can offer the app for the address of a visual novel, and for no other address:
- Up to Android 11 (API 30), the app is never offered (Q11). `pathAdvancedPattern` exists from API 31 only. Before, Android ignores it, and the filter would claim every page of `vndb.org`.
- From Android 12 (API 31), the browser opens, until the user allows `vndb.org` in the system page about the links of the app. `www.vndb.org` is a second entry of this page. The project does not own `vndb.org`, so the link cannot be verified: no `android:autoVerify`.

`MainActivity` receives the link, with the default launch mode (Q10). An alias carries the filter, because a filter cannot be switched off for a version of Android, and an alias can. In `app/src/main/AndroidManifest.xml`, after `MainActivity`:
```xml
<activity-alias
  android:name=".VndbLinks"
  android:enabled="@bool/vndb_links_enabled"
  android:exported="true"
  android:targetActivity=".MainActivity">
  <intent-filter>
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />
    <data android:scheme="https" />
    <data android:scheme="http" />
    <data android:host="vndb.org" />
    <data android:host="www.vndb.org" />
    <data android:pathAdvancedPattern="/v[1-9][0-9]{0,6}" />
    <data android:pathAdvancedPattern="/v[1-9][0-9]{0,6}/" />
  </intent-filter>
</activity-alias>
```
- `vndb_links_enabled` is `false` in `app/src/main/res/values/links.xml` and `true` in `app/src/main/res/values-v31/links.xml`. A comment in the first one says why.
- An id of VNDB has at most 7 digits: that is the rule of its own addresses ([sources](references.md#sources)). So every address that the filter claims has a page in the app.
- `www.vndb.org` is a redirection to `vndb.org` with the same path, for `http` and `https`.

What the user sees:
- The page opens over My VN list, which is the start of its stack. With two panes, the list and the page are side by side.
- Back on this page returns to the app that held the link. The pages opened from it are left one by one before.
- The button of the top bar of this page goes up to My VN list, with one pane and with two. The former screens of the app are closed, and Back then leaves the app.
- When the app was already running, what happens to its screens depends on the app that holds the link. Chrome asks Android to close them, and the page takes their place. With an app that asks only for a new task, they stay as they were: Back on the page does not show them, and the icon of the launcher does.
- The Welcome screen has no answer yet: the link waits, and its page opens after the answer.
- After a rotation, or the end of the process, the app shows the screen it had. The link is not opened a second time.
- The icon of the launcher, while the page of a link is open, opens My VN list over it, and Back returns to the page. That is what Android does with the default launch mode.

### The row of the links
A new section "Links" of Preferences, between "My VN list" and "Privacy", with one `LinkPreference`, whose title is `preferences_vndb_links` and whose description is `preferences_vndb_links_description` ([texts](contracts.md#6-the-row-of-preferences-featurepreferences)). It is shown only when `appLinkSettingsAvailable` is true (API 31 or more): before, the system has no such page. A tap opens the system page about the links of the app. When the user comes back, the row is the same: it shows no state.

| Light | Dark | Font scale 2 |
|---|---|---|
| ![Preferences, light](images/preferences-light.png) | ![Preferences, dark](images/preferences-dark.png) | ![Preferences, font scale 2](images/preferences-font-scale-2.png) |

Glass (`UI-13`, `SPEC-20`): not applicable, no element of this lot floats over content. The button of a spoiler is inside the text and scrolls with it.

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `SITE` | `https://vndb.org` | address | what a relative link and a bare id start with | constant in `PieceReader.kt` |
| `MAX_BREAKS` | 2 | line breaks | the longest run of line breaks outside code | constant in `Parts.kt` |
| `DESCRIPTION_LINES` | 6 | lines | the fold of the description, unchanged | constant in `VnDetailsSummary.kt` |
| `vndb_links_enabled` | `false`, and `true` from API 31 | boolean | the app can be offered for the links of VNDB | resource in `links.xml` of `:app` |
| the sizes and the alphas of [the formatted text](#the-formatted-text) | as written there | dp, sp, alpha | the look of the spoilers | private constants in `FormattedText.kt` |

None is a remote key (`SPEC-16`):
- `SITE` and the grammar follow the code of VNDB. A change there needs new code and new tests, not a value.
- `MAX_BREAKS`, `DESCRIPTION_LINES`, the sizes and the alphas are design choices of the owner, with no reason to change between two versions.
- `vndb_links_enabled` and the paths of the intent filter belong to the manifest, which Android reads itself: no remote value can change them.

## States
| State | Behaviour |
|---|---|
| Loading | Not applicable: the lot adds no loading. The parsing is part of the page, whose shimmer is that of [lot L8](../L8/behaviour.md#states). `areSpoilersShown` is false until the preferences and the entry are read, so a spoiler is never shown too early |
| Empty | A null description, or one without a visible character, has no section "Description" |
| Error | A tag that is not closed, not known or not allowed is not an error: see [the rules](#reading-the-tags). A link that no app can open does nothing. A link from outside that is not a page of the app only opens the app. When the system page of the links does not exist, the page of the app in the system settings opens. A failure of the preferences or of the list goes to the exception handler of the ViewModel, and the page keeps its last state: `areSpoilersShown` stays false when nothing was read |
| Offline | The description comes from the copy of the page and is formatted as online. A link to a visual novel without a copy opens its page, with the offline state of lot L8. Another link opens the browser, which shows its own error |
| Read-only | Not applicable: the lot edits nothing |
| First run | The Welcome screen comes first. A link from outside waits for the answer, then opens |

## Data and API
No request, field, cache or table changes: `description` is already in the copy of the page (lot L2 and lot L8). The raw text stays in the cache, and it is parsed each time the page is shown, so a correction of the parser applies to the copies that exist.

The parser follows the code of VNDB, `VNDB::BBCode`, and not only the manual of its editor ([sources](references.md#sources)). The API returns the text with its tags (`API-PIT-10`).

## Specification
### Reading the tags
`ParseDescriptionUseCase` removes every `\r` of the text, gives the rest to `PieceReader.read`, then its result to `partsOf`.

`PieceReader` finds the tokens from the left to the right with one expression, `TOKEN`. What is between two tokens is plain text.
```kotlin
private const val WORD = "\\p{L}\\p{M}\\p{N}\\p{Pc}"

private val TOKEN =
    Regex(
        "\\[/?(?i:b|i|u|s|spoiler|quote|code|url|raw)[^ \\t\\n\\x0B\\f\\]]*]" +
            "|d[1-9][0-9]*#[1-9][0-9]*(?:\\.[1-9][0-9]*)?" +
            "|[tdvprcswgi][1-9][0-9]*\\.[1-9][0-9]*" +
            "|[tdvprcswgiu][1-9][0-9]*" +
            "|https?://[^><\" \\t\\n\\x0B\\f\\]\\[]+[$WORD=/-]",
    )

private val LINK_TAG = Regex("\\[url=((?:https?://|/)[^\\]>]+)]", RegexOption.IGNORE_CASE)
```
The reader keeps the list of the open tags. The last one opened is the top. It decides which tags can open:

| Top | Tags that can open |
|---|---|
| none, `[quote]` | all |
| `[b]`, `[i]`, `[u]`, `[s]`, `[spoiler]` | `[b]`, `[i]`, `[u]`, `[s]`, `[spoiler]`, `[raw]`, `[url=...]` |
| `[url=...]` | `[raw]` |
| `[code]`, `[raw]` | none |

A token that starts with `[`:
```
if the token is the closing tag of the top, in any case:      close the top
else if it is an opening tag that the top allows, in any case: open it
else:                                                          write the token as text
```
- An opening tag is exactly `[b]`, `[i]`, `[u]`, `[s]`, `[spoiler]`, `[quote]`, `[code]`, `[raw]`, or a token that matches `LINK_TAG` whole. `[url]` without an address is a text.
- A closing tag that is not that of the top is a text: `[b]a[i]b[/b]c` gives "a" in bold, then "b[/b]c" in bold and italic.
- A tag that is never closed applies to the end of the text (Q2).
- The address of `[url=...]` that starts with `/` gets `SITE` in front. Another address stays as it is.

Any other token, a bare id or a bare address:
```
if the top does not allow [url=...]:  write it as text
else if it starts with "http":        write it with itself as link
else if it stands alone:              write it with "$SITE/<token>" as link
else:                                 write it as text
```
- An id stands alone when the character before it and the character after it are not in `[$WORD-]`. The start and the end of the text count as alone.
- The text of the link is the id or the address in full (Q7).

Each written text becomes a `Piece`, except an empty one:
- `styles`: the styles of the open tags. `[raw]`, `[spoiler]` and `[url=...]` have none.
- `link`: the address of the open `[url=...]`, or that of the bare id or address, or null.
- `block`: a number that starts at 0 and grows by 1 each time a `[quote]` or a `[code]` opens, and each time one closes.
- `spoiler`: null outside a spoiler, else the number of the outermost open `[spoiler]`, which starts at 1 and grows by 1 each time a `[spoiler]` opens outside any other. A nested spoiler belongs to the outermost, and two spoilers side by side stay two.

### Building the parts
A group is the texts between two spoilers, or the texts of one spoiler. `partsOf` fills one group after the other:
```
filled = the numbers of the spoilers that have a piece with a visible character
groups = [group outside a spoiler], block = 0
for each piece:
    if piece.spoiler is not null and not in filled: skip the piece, and leave block as it is
    isNewBlock = piece.block != block; block = piece.block
    if isNewBlock: start a line
    if the spoiler of the last group != piece.spoiler: add a group for piece.spoiler
    write piece.text to the last group, without its first "\n" when isNewBlock
```
Start a line:
```
last = the last group
if last is a spoiler:                                   add a group outside a spoiler, and write "\n" to it
else if last is not empty and does not end with "\n":   write "\n" to last
```
The line break is written without a style and without a link.

Write a text to a group, character by character:
1. Outside code, a space (U+0020) that follows a space of the same group is dropped.
2. Outside code, a line break that follows two line breaks of the same group is dropped.
3. In code, every character is kept. It still counts as the last character of the group, and its line breaks count up to 2.
4. A character joins the last text of the group when the styles and the link are the same, else it starts a new text.

At the end, blank texts and spaces are removed (`isBlank`, `trimStart`, `trimEnd`) at the start and at the end of each spoiler, at the start of the first group, and at the end of the last group. The groups outside a spoiler give their texts one by one, and each spoiler gives one `DescriptionPart.Spoiler`.

### Showing a spoiler
`FormattedText` keeps the indexes of the passages that the user has toggled, as a pure UI state (`ARCH-STATE-2`): `rememberSaveable(text, areSpoilersShown) { mutableStateOf(listOf<Int>()) }`. It survives a rotation and the end of the process.
```
isShown(index) = (index in toggled) != areSpoilersShown
text = for each passage, in order:
    not a spoiler:      its runs
    spoiler, hidden:    the button "Show spoiler"
    spoiler, shown:     the button "Hide spoiler", " ", its runs
tap on a button:
    wasShown = isShown(index)
    add the index to toggled, or remove it when it is there
    if not wasShown: onShowSpoiler()
```
The identifier of an inline content is `show<index>` or `hide<index>`, so that the width of the placeholder follows its label.

### The spoiler level of the description
In `VnDetailsViewModel`, a private flow of its own (`ARCH-STATE-21`), which is a fifth source of the `combine` of `uiState`:
```kotlin
private val areSpoilersShown: Flow<Boolean> =
    combine(preferencesRepository.preferences, vnListRepository.observeEntry(key.id)) { preferences, entry ->
        val isFinished = LabelId.BuiltIn.Finished in entry?.labels.orEmpty()
        preferences.spoilerLevelFor(isFinished) == SpoilerLevel.All
    }.onStart { emit(false) }.distinctUntilChanged()
```
- The level is that of `PREF-5`: "Spoil me if finished" on a VN with the label Finished gives "Spoil me!".
- "Hide" and "Minor" both start hidden: VNDB gives no level to a `[spoiler]` of a text (Q4).
- The flow is part of `uiState`, so it runs in `viewModelScope` with the exception handler of the ViewModel, on `AppDispatchers.io` through the existing `flowOn` (`ARCH-STATE-18`, `ARCH-STATE-19`). A failure of a source goes to the handler, like that of the other sources.
- The parsing stays where it is, in the flow of the page, on the same dispatcher.

`descriptionUi` maps `DescriptionStyle` to `TextStyleUi` with an exhaustive `when`, so that a new style does not compile without its look.

### Opening a link of the app
```kotlin
private val PAGE = Regex("(?i:https?://(?:www\\.)?vndb\\.org)/([^/?#]+)/?(?:[?#].*)?")

internal fun deepLinkKey(link: String): NavKey? {
    val page = PAGE.matchEntire(link)?.groupValues?.get(1) ?: return null
    return VnId.parse(page)?.let(::VnDetailsKey)
}
```
`AppNavigator.openLink` returns false when `deepLinkKey` returns null, else it calls `navigateOnce(key)` and returns true. It serves the links from inside the app, on every version of Android.

| Address | Result |
|---|---|
| `https://vndb.org/v17`, `http://vndb.org/v17`, `HTTPS://VNDB.ORG/v17`, `https://www.vndb.org/v17`, `http://www.vndb.org/v17` | the page of v17 |
| `https://vndb.org/v17/`, `https://vndb.org/v17?view=1#top`, `https://vndb.org/v17#staff` | the page of v17, on Summary |
| `https://vndb.org/v17/chars`, `https://vndb.org/v17/tags`, `https://vndb.org/v17.3`, `https://vndb.org/v17//` | null |
| `https://vndb.org/c17`, `https://vndb.org/v`, `https://vndb.org/v0`, `https://vndb.org/v017`, `https://vndb.org/V17`, `https://vndb.org/` | null |
| `https://vndb.org/v99999999999` (over `Int.MAX_VALUE`) | null |
| `https://beta.vndb.org/v17`, `https://vndb.org.example/v17`, `ftp://vndb.org/v17`, `/v17` | null |

- Deferred to L9: which tabs of a visual novel, and which pages of characters, releases and staff, open in the app? Until then: `deepLinkKey` returns null for them, their links open in a custom tab, and the intent filter does not claim them.
- Deferred to L11: does the address of a search on VNDB open Search? Until then: `deepLinkKey` returns null for it, its link opens in a custom tab, and the intent filter does not claim it.

### Back and Up on the page of a link
1. `AppShell` reads the link in the intent of its Activity. It exists only on `AppScreen.Main`, so the link waits on the Welcome screen.
```kotlin
val activity = LocalActivity.current
val state = rememberNavigationState(link = activity?.intent?.dataString)
```
2. In `rememberNavigationState`, `linkKey` is `remember { link?.let(::deepLinkKey) }`. It starts the stack of My VN list with `rememberNavBackStack(StartKey, linkKey)` when `linkKey` is not null. The stacks are saved, so a recreated Activity restores them and does not open the link again. `isFromLink` is `rememberSaveable { linkKey != null }`.
3. `NavigationState` knows when the page of the link is on top. The details are stacked (`ARCH-NAV-5`), so the size of the stack is enough:
```kotlin
val atLink: Boolean
    get() = isFromLink && topLevelKey == startKey && backStacks.getValue(startKey).size == 2
```
4. In `AppShell`, the button of the page is `onBack = { if (state.atLink) activity?.openStart() else navigator.goBack() }`. After the `BackHandler` of `atBase` (`ARCH-NAV-6`) comes a second one: `BackHandler(enabled = state.atLink) { activity?.leaveLink() }`.
5. The two functions of `LinkTask.kt`:
```kotlin
internal fun Activity.leaveLink() {
    val isInItsOwnTask = intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0
    if (isInItsOwnTask && !isTaskRoot) moveTaskToBack(true)
    finish()
}

internal fun Activity.openStart() {
    startActivity(
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClass(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )
    finish()
}
```
   `moveTaskToBack` is for the page that lies over the former screens of the app: without it, Back would show them, and not the app that held the link. The action and the category of `openStart` are those of the icon, so that the icon brings back the same task.

The lot starts no coroutine (`SPEC-17`).

`MainActivity` is exported, so another app can send any address to it. The address only goes through `deepLinkKey`, which gives a page or null: it is never opened, logged or shown. With null, the app starts as usual.

### The addresses of VNDB
Every address that the code of VNDB serves ([sources](references.md#sources), read on 2026-12-31), with what the app does of it. `<id>` is a number. Step 1 copies this section to `docs/product/vndb-links.md`, which each lot then keeps up to date. An address goes to the intent filter only in the pull request that opens it in the app (Q11).

**This lot.** `/v<id>` and `/v<id>/`, with any query and any fragment. The fragment (`#main`, `#staff`, `#stats`, `#screenshots`) is ignored until lot L9.

**Lot L9**, each one with its tab:

| Address | In the app |
|---|---|
| `/v<id>/chars`, `/v<id>/chars#chars` | the tab Characters |
| `/v<id>/tags` | the tab Tags |
| `/v<id>/releases` | the tab Releases |
| `/v<id>/staff`, which VNDB redirects to `/v<id>#staff` | the tab Staff |
| `/v<id>#staff`, `/v<id>/scr` and `/v<id>#screenshots`, `/v<id>/rg` (relations), `/v<id>/cv` (covers) | a question of the lot: a tab, the gallery, or the browser |
| `/c<id>`, `/r<id>`, `/s<id>` | a question of the lot: which ones have a page in the app |

**Lot L11**, a question of the lot: the search of visual novels `/v?q=<text>&f=<filters>`, and the lists `/v`, `/v/all` and `/v/<letter>`.

**Lots L17, L18 and L19**, which step 1 adds to the roadmap:

| Address | Content | API | Lot |
|---|---|---|---|
| `/v<id>/quotes`, `/v/quotes` | the quotes of a visual novel, and all of them | `POST /quote`, which answers with the quotes of v17 (measured) | L17 |
| `/p<id>`, `/p<id>/vn`, `/p<id>/rel`, `/p<id>/rg` | a producer, its visual novels, its releases, its relations | `POST /producer` | L18 |
| `/g<id>` | a tag and its visual novels | `POST /tag` | L19 |
| `/i<id>` | a trait and its characters | `POST /trait` | L19 |
| `/u<id>/ulist`, with `/u<id>/votes`, `/u<id>/list` and `/u<id>/wish`, which redirect to it | the list of a user: My VN list when it is the user of the app | `POST /ulist` | L19 |

**Never in the app**, because the API does not give them or because they are tasks of the site:

| Group | Addresses |
|---|---|
| Below a visual novel | `/v<id>/reviews`, `/v<id>/minireviews`, `/v<id>/fullreviews`, `/v<id>/votes`, `/v<id>/stats`, `/v<id>/lengthvotes`, `/v<id>/lengthvote`, `/v<id>/rgi`, `/v<id>/tagmod`, `/v<id>/addreview`, `/v<id>/addquote`, `/v<id>/addchar`, `/v<id>/add` |
| History and edition of an entry | `/<letter><id>.<revision>`, `/<letter><id>/hist`, `/<letter><id>/edit`, `/<letter><id>/copy`, `/v/add` and the same page of the other types |
| Lists of the site | `/c`, `/r`, `/p`, `/s`, `/g`, `/i`, `/w`, `/v/rand`, `/r/engines`, `/r/drm`, `/g/links`, `/g/list`, `/i/list` |
| Users, reviews, discussions, documents | `/u<id>` and its pages other than the list, `/u/<page>`, `/w<id>`, `/t`, `/t<id>`, `/t/<board>`, `/t/search`, `/d<id>` |
| Images | `/cv<id>`, `/ch<id>`, `/sf<id>`, `/img/<page>` |
| Site and tools | `/`, `/changes`, `/faq`, `/notes`, `/report/<page>`, `/feeds/<name>`, `/lockdown`, `/opensearch.xml`, `/api/<path>`, `/js/<path>`, the internal calls `/el<name>` |

### Opening the system page of the links
```
openAppLinkSettings():
    if API < 31: return
    page = the address "package:<packageName>"
    start ACTION_APP_OPEN_BY_DEFAULT_SETTINGS with page
    on ActivityNotFoundException: start ACTION_APPLICATION_DETAILS_SETTINGS with page
    on ActivityNotFoundException again: nothing
```
`PreferencesRoute` passes `areAppLinkSettingsAvailable()` and `{ context.openAppLinkSettings() }`.
