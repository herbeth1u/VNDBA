# Lot L7 - Behaviour
Purpose: state what My VN list does, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-28

## Behaviour
### The screen
The destination, its key and its entry do not change (`VnListKey`, `vnListEntries`). The product rules are in [navigation and screens](../../product/navigation-and-screens.md#my-vn-list-advanced-filters-panel).

| Dark | Light |
|---|---|
| ![List, dark](images/list-dark.png) | ![List, light](images/list-light.png) |
| ![Scrolled, dark](images/scrolled-dark.png) | ![Scrolled, light](images/scrolled-light.png) |
| ![Field half out](images/scrolled-half-dark.png) | |
| ![Panel, dark](images/panel-dark.png) | ![Panel, light](images/panel-light.png) |
| ![End of the panel, dark](images/panel-end-dark.png) | ![End of the panel, light](images/panel-end-light.png) |
| ![Panel, dynamic colours, dark](images/panel-dynamic-dark.png) | ![Panel, dynamic colours, light](images/panel-dynamic-light.png) |
| ![No result](images/no-result-dark.png) | ![Expired session](images/expired-dark.png) |
| ![Loading, dark](images/loading-dark.png) | ![Loading, light](images/loading-light.png) |
| ![First synchronisation](images/first-sync-dark.png) | |

| List pane of 298 dp | List, 320 x 640 dp, font scale 2 | Panel, 320 x 640 dp, font scale 2 |
|---|---|---|
| ![Narrow list](images/narrow-dark.png) | ![List at font scale 2](images/list-font-scale-2.png) | ![Panel at font scale 2](images/panel-font-scale-2.png) |

The images come from a prototype. The two images with the dynamic colours use the green wallpaper of the preview tool. The covers are gradients, and the clock and the bottom bar are drawn by the prototype. Where an image and this text differ, the text wins.

From top to bottom, when `status` is `Content`:
1. The filter field, in place of the title bar: `SearchField(state = query, placeholder = "Filter your VN list…", leadingIcon = AppIcon.Filter)`. It leaves and comes back with the scroll of the list, see [the field and the scroll](#the-field-and-the-scroll). It never asks for the focus. The search key of the keyboard clears the focus, which closes the keyboard.
2. The banners, in this order: token rejected, limited access, failure. Then the line of an incomplete list, then the cards, in one `LazyColumn`.
3. The floating panel "Advanced filters", above the bottom bar below 600 dp, at the bottom of the list pane from 600 dp. It is collapsed at first.

When `status` is `Loading` or `FirstSync`, the screen shows [the loading](#the-loading): neither a title bar nor a panel.

For the four other statuses, the title bar `AppTopBar(stringResource(R.string.vnlist_title))` is shown in place of the field, without a panel, and the screen of lots L4 and L5 does not change.

### The banners above the list
| Banner | Shown when | Title and message | Tone, icon | Action |
|---|---|---|---|---|
| Token rejected | the session is `Expired` and the list has an entry | `vnlist_rejected_title`, `vnlist_rejected_message` | `Error`, `AppIcon.Error` | `vnlist_log_in_again`, calls `onOpenLogin` |
| Limited access | as in lot L5 | as in lot L5 | as in lot L5 | as in lot L5 |
| Failure | as in lot L5 | as in lot L5 | as in lot L5 | as in lot L5 |

With the first banner, the two others are never shown and the pull gesture is absent: a request would fail with the rejected token.

The number and the age of the list that lot L5 showed (`ListSummary`) disappear. The time of the last synchronisation stays in one place, the message of the failure banner, where it says how old the list is. An incomplete list shows `vnlist_downloading_rest` or `vnlist_incomplete` on one line of its own, `bodySmall`, centred, `onSurfaceVariant`.

### The strings
In `feature/vnlist/src/main/res/values/strings.xml`. `vnlist_count` and `vnlist_first_sync_message` are deleted. In the information of a card, every space is `\u00A0`, except the one before the opening bracket, so that a line breaks only there.

| Name | English text |
|---|---|
| `vnlist_filter_placeholder` | Filter your VN list… |
| `vnlist_loading` | Loading your VN list |
| `vnlist_panel_title` | Advanced filters |
| `vnlist_found` (plurals) | one: `%1$s visual novel found`; other: `%1$s visual novels found` |
| `vnlist_active_filters` (plurals) | one: `%1$s active filter`; other: `%1$s active filters` |
| `vnlist_sort_by`, `vnlist_filter_by`, `vnlist_clear_all` | Sort by; Filter by; Clear all |
| `vnlist_sort_id`, `vnlist_sort_title`, `vnlist_sort_release_date`, `vnlist_sort_length`, `vnlist_sort_popularity`, `vnlist_sort_rating`, `vnlist_sort_status`, `vnlist_sort_vote` | ID; Title; Release date; Length; Popularity; Rating; Status; Vote |
| `vnlist_ascending`, `vnlist_descending` | Ascending; Descending |
| `vnlist_group_status`, `vnlist_group_wishlist`, `vnlist_group_votes`, `vnlist_group_labels` | Status; Wishlist; Votes; My labels |
| `vnlist_label_playing`, `vnlist_label_finished`, `vnlist_label_stalled`, `vnlist_label_dropped`, `vnlist_label_wishlist`, `vnlist_label_blacklist` | Playing; Finished; Stalled; Dropped; Wishlist; Blacklist |
| `vnlist_any_vote`, `vnlist_no_vote` | Any vote; No vote |
| `vnlist_no_result_title` | No visual novel found |
| `vnlist_no_result_message` | No visual novel of your list matches the text and the filters. |
| `vnlist_no_result_action` | Clear text and filters |
| `vnlist_length_1` to `vnlist_length_5` | Very short (&lt; 2 hours); Short (2 - 10 hours); Medium (10 - 30 hours); Long (30 - 50 hours); Very long (&gt; 50 hours) |
| `vnlist_date_length_1` to `vnlist_date_length_5` | `%1$s • ` followed by the text of `vnlist_length_1` to `vnlist_length_5` |
| `vnlist_length_name_1` to `vnlist_length_name_5` | Very short; Short; Medium; Long; Very long |
| `vnlist_date_length_name_1` to `vnlist_date_length_name_5` | `%1$s • ` followed by the text of `vnlist_length_name_1` to `vnlist_length_name_5` |

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| Sort of the list | Status, ascending | - | the order at the first start | `VnListCriteria.Default` |
| `COMPACT_LIST_WIDTH` | 310 | dp, multiplied by the font scale | below this width of the list, the compact card | constant, `VnListContent.kt` |
| `STACKED_HEADER_WIDTH` | 380 | dp, multiplied by the font scale | below this width of the panel, the header is on lines of its own | constant, `FloatingPanel.kt` |
| `PANEL_CONTENT_FRACTION` | 0.6 | part of the height of the pane | the largest height of the content of the panel | constant, `FloatingPanel.kt` |
| `PANEL_FLING_VELOCITY` | 115 | dp per second | the speed from which a swipe decides alone | constant, `FloatingPanel.kt` |
| `BLUR_WIDTH_PX`, `BLUR_HEIGHT_PX` | 10, 15 | pixels | the size on which a blurred cover is decoded | constants, `NetworkImage.kt` |
| Bounds of the vote colours | 40, 70 | raw vote, the lower bound of the next colour | red below 40, amber from 40 to 69, green from 70 | constants, `VnListPresentation.kt` |
| Bounds of the lengths | 120, 600, 1800, 3000 | minutes | unchanged, lot L3 | constants, `VnListSelection.kt` |
| `STOP_TIMEOUT_MS`, `REFRESH_INDICATOR_MIN` | 5,000, 500 | ms | unchanged, lot L5 | constants, `VnListViewModel.kt` |

None is a remote key (SPEC-16). The sizes and the colours follow the images that the owner validated, and a remote value would change a layout that no test has seen. The size of the blur protects the user from an image they do not want to see, so no server may weaken it. The default sort is a preference of the user after their first choice.

## States
| State | Behaviour |
|---|---|
| Loading | Shimmer, because the shape of the content is known (`UI-9`): the status `Loading` lasts until the session, the cards, the labels, the preferences and the sort are read. A refresh of a list that is shown keeps the pull indicator, and the list stays |
| Empty | An empty VNDB list keeps the state of lot L5. A list without a match shows the empty result inside the list, under the banners, with the field and the panel |
| Error | The failure banner of lot L5. A cover that cannot be loaded leaves its background, without a message and without a report |
| Offline | The list, the sort, the filters and the text work. The covers already loaded come from the disk cache of Coil, the others leave their background |
| Read-only | No difference: the lot writes nothing to VNDB. Without `listread`, the banner of lot L5 |
| First run | Without a session, the message of lot L4. After the login, the status `FirstSync` of lot L5, with the same shimmer and the line "Downloading your list", until the first entries are saved, then the list with the line "Downloading the rest of your list." |

## Data and API
- No endpoint, no field set and no table change. The covers are read from the host of `image.thumbnail`, `t.vndb.org`, without a token and with the default `User-Agent` of OkHttp. The card uses the thumbnail (256 x 384 pixels for `v4`), never the full image.
- The covers use the default caches of Coil (`ARCH-DATA-14`), in the cache directory of the app. They stay on the device after a logout: `SEC-6` names the token, the list and the details cache, and does not name the images. Android removes them with the cache of the app.
- The file `vnlist.preferences_pb`, in `AppInfo.dataStoreDirectory`, not encrypted, like the one of the preferences:

| Key | Type | Values | Missing or unknown value |
|---|---|---|---|
| `sort` | String | `id`, `title`, `release_date`, `length`, `popularity`, `rating`, `status`, `vote` | `status` |
| `direction` | String | `ascending`, `descending` | `ascending` |
| `status` | Int | 1 to 4 | no filter |
| `wishlist` | Int | 5, 6 | no filter |
| `votes` | Set of String | `any`, `none`, `1` to `10` | this value is ignored, the others are read |
| `custom_labels` | Set of String | whole numbers from 10 | this value is ignored, the others are read |

`TitleRomanized` and `TitleOriginal` are both written `title`, and `title` is read as `TitleRomanized`: the preference decides which one applies. A vote range that is not one of the ten chips is not written. A key without a value is removed from the file.

## Specification
### The flows of the ViewModel
`VnListViewModel` keeps its exception handler, `refreshing` and `onRefresh`. Every flow below is collected by `stateIn` in `viewModelScope + exceptionHandler` and runs on `dispatchers.io` through the `flowOn` of `uiState`. A failure of one of them goes to the handler, which reports it.

```
typedText = snapshotFlow { query.value.text.toString() }          // no debounce: the filter is in memory
display   = preferencesRepository.preferences
              .distinctUntilChangedBy { Triple(it.titlesLanguage, it.sexualLevel, it.violenceLevel) }

prepared  = combine(vnListRepository.observeCards(), vnListRepository.observeLabels(), display) -> Prepared
sorted    = combine(prepared, criteriaRepository.criteria) -> Sorted
shown     = combine(sorted, typedText) -> Shown
content   = combine(sessionRepository.session, vnListRepository.syncState, shown) -> ListContent
uiState   = combine(content, refreshing, remoteConfigRepository.config) -> VnListUiState
```
The number of entries is `prepared.cards.size`: `observeEntryCount()` is not used by this ViewModel any more. The constructor of `VnListUiState` is called once, in the last `combine` and in the initial value (`ARCH-STATE-22`).

```
prepare(cards, labels, preferences):
    names = labels.associate { id -> label }
    uiById = cards.associate { it.id -> cardUi(it, names, preferences) }
    return Prepared(cards, uiById, customLabels = labels.filter { it.id >= 10 } ordered by id, preferences.titlesLanguage, names)

sort(prepared, stored):
    known = ids of prepared.customLabels
    criteria = stored with
        sort = when stored.sort is TitleRomanized or TitleOriginal:
                   Original preference -> TitleOriginal, otherwise TitleRomanized
        customLabelIds = stored.customLabelIds intersect known
    return Sorted(prepared, criteria, cards = prepared.cards.applyCriteria(criteria))

show(sorted, text):
    cards = sorted.cards.filterByText(TextFilter.of(text))
    return Shown(
        total = sorted.prepared.cards.size,
        cards = cards mapped with uiById,
        labels = cards mapped with indexLabel(criteria.sort),
        selectionKey = criteria.toString() + "|" + text.trim(),
        panel = panelUi(criteria, sorted.prepared.customLabels, count = cards.size))

content(session, syncState, shown):
    NotConnected                     -> ListContent(NotConnected)
    Expired and shown.total == 0     -> ListContent(TokenRejected)
    Expired                          -> Content with showTokenRejected = true, canRefresh = false,
                                        showLimitedAccess = false, failure = null, incomplete = null
    Connected                        -> as in lot L5, with entryCount = shown.total,
                                        incomplete = null when lastSyncedAt is not null, otherwise
                                            isSyncing ? vnlist_downloading_rest : vnlist_incomplete
    cards, indexLabels, selectionKey and panel are filled only when the status is Content
```
A label id that VNDB no longer returns is ignored: it is not counted and not shown, and it stays in the file until the filters are cleared.

`onPanelAction` stores the result of one of the functions below. It writes as `PreferencesViewModel.onChange` does:
```
onPanelAction(action) = store { it.after(action) }

private val writes = Mutex()
private fun store(transform) {
    viewModelScope.launch(exceptionHandler) {                       // the main dispatcher asks for the lock
        writes.withLock { withContext(NonCancellable + dispatchers.io) { criteriaRepository.update(transform) } }
    }
}
```
The lock is asked on the main dispatcher, so fast taps are stored in their order (an exception to `ARCH-STATE-18`, [ADR 0031](../../decisions/0031-preferences-image-levels-and-theme-at-startup.md)). A write that has started ends, even when the screen is closed. A failure goes to `exceptionHandler`, which reports it once: the panel keeps showing the stored choice, and no message is shown.

| Action | New criteria |
|---|---|
| `SelectSort(option)` | `sort` of the option, `Title` being `TitleRomanized`. The direction is kept |
| `SelectDirection(direction)` | `direction` |
| `ToggleStatus(status)`, `ToggleWishlist(wishlist)` | the value, or null when it was already selected |
| `ToggleAnyVote`, `ToggleNoVote`, `ToggleVote(number)` | `AnyVote`, `NoVote` or `voteChip(number)` is added to `votes`, or removed when it was there |
| `ToggleLabel(id)` | the id is added to `customLabelIds`, or removed |
| `ClearFilters` | `withoutFilters()` |

`onClearTextAndFilters` calls `query.value.clearText()`, then `store { it.withoutFilters() }`.

### The text of a card
```
cardUi(card, names, preferences):
    title  = preferences.titlesLanguage == Original ? card.displayTitles.original : card.displayTitles.romanized
    date   = YearOnly, YearAndMonth, FullDate -> the year ; Tba -> "TBA" ; Unrecognised or null -> null
    band   = card.lengthBand
    info   = date and band known -> Resource(vnlist_date_length_<band>, date)
             band only           -> Resource(vnlist_length_<band>)
             date only           -> Plain(date)
             neither             -> null
    compactInfo = the same four cases, with vnlist_date_length_name_<band> and vnlist_length_name_<band>
    cover  = card.image?.thumbnail
    blur   = card.image != null and preferences.blursImage(card.image.sexual, card.image.violence)
    vote   = card.vote?.let { VnCardVoteUi(voteText(it), it < 40 ? Low : it < 70 ? Medium : High) }
    labels = card.labelIds in ascending order, for each id:
                 1 to 6              -> its string resource, with its tone
                 10 and above        -> Plain(names[id]), Neutral ; skipped when names has no such id
                 0, 7, 8, 9          -> skipped
    compactLabels = labels whose id is 1 to 6
```
`voteText(raw)` is `raw / 10` when `raw % 10` is 0, otherwise `raw / 10`, a full stop and `raw % 10`: 100 gives "10", 87 gives "8.7". The tones: 1 `Playing`, 2 `Finished`, 3 `Stalled`, 4 `Dropped`, 5 `Wishlist`, 6 `Neutral`. "TBA" is a term of VNDB and is written in the code as a constant.

### The labels of the fast scroller
One label per item, in the order of the list. The items above the cards (the banners and the line of an incomplete list) repeat the label of the first card, so that the indices match. A missing value gives "–". Without a card, the list of labels is empty.

| Sort | Label |
|---|---|
| Id | the id, for example `v97` |
| Title | the first code point of the shown title, in upper case with `Locale.ROOT` |
| Release date | the year, or "TBA" |
| Length | by band: "< 2 h", "2 - 10 h", "10 - 30 h", "30 - 50 h", "> 50 h" |
| Popularity | `votecount`, with the English number format |
| Rating | the rating divided by 10, with one decimal and `Locale.ENGLISH` |
| Status | the name of the label in `names` |
| Vote | `voteText` |

### The header of the panel
- `countNumber` is `NumberFormat.getIntegerInstance(Locale.ENGLISH)` of the number of cards shown, 0 included. `count` is the plural `vnlist_found` with this number. The composable resolves it, then writes the characters 0 to `countNumber.length` in `FontWeight.Bold`: both forms start with the number.
- The active filters are counted in the criteria after the unknown labels are ignored: 1 for the status, 1 for the wishlist, 1 for each value of `votes`, 1 for each custom label. The sort and the text are not counted. At 0, `activeFilters` is null, its line is absent and so is "Clear all".

### The stored sort and filters
The file is the source of truth, read and written as [data layer](../../architecture/data-layer.md#a-datastore-file) says: the DataStore lives in the scope `VNLIST_STORE_SCOPE`, on `dispatchers.io` and with the reporting handler, and the Repository launches nothing. A tap changes the file, then the file changes the panel and the cards.

```
private suspend resetOnce() = mutex.withLock {
    if (isStarted) return
    if (preferencesRepository.preferences.first().resetFiltersAtStartup) {
        try { local.update { it.withoutFilters() } }
        catch (IOException) { return }                  // the filters stay, and the next use tries again
    }
    isStarted = true
}
```
- "Startup" is the start of the process, that is the first use of the Repository in it. A recreated Activity, a change of destination and a return from the background keep the filters.
- The filters are always written. With "Reset filters at startup" on, they are in the file until the next start erases them.
- `resetOnce` runs before every read and every write, so a filter chosen in this process is never erased by the start.
- The preference is read once per process: a change of it applies at the next start.
- A failure of the reset is not reported there: the first choice of the user meets the same failure, and that one is reported.
- A read that fails gives the default and is not reported. A corrupted file is replaced by an empty one and reported once.

### The loading
`VnListSkeleton` draws the statuses `Loading` and `FirstSync`. Its parts have the place and the size of those of the list, so that nothing moves when the cards arrive.
```
Scaffold { inner ->
    LazyColumn(contentPadding = 12 on both sides, inner.top + 8 above, inner.bottom + 8 below ; gaps of 8 dp):
        ShimmerBox(padding(bottom = 8), fillMaxWidth, height = max(56.dp, 24.sp.toDp() + 32.dp), shape = CircleShape)
        FirstSync only: the banners, then vnlist_first_sync_title (bodySmall, centred, onSurfaceVariant)
        12 times VnCardPlaceholder(isCompact)
    TopFade()
}
```
The placeholder of the field scrolls with the cards: a `ShimmerBox` is translucent, so a fixed one shows the cards that pass under it.

| | `Loading` | `FirstSync` |
|---|---|---|
| Scroll | none, `userScrollEnabled = false` | yes |
| Pull gesture | none | that of lot L5, with the indicator of [the layout](#the-layout) |
| TalkBack | the list has the content description `vnlist_loading` | reads the banners and `vnlist_first_sync_title` |

- `isCompact` comes from the same rule as for the cards. The height of the field is the one of `SearchField` at every font scale.
- The list has its own `rememberLazyListState()`, so the saved position of the cards is not lost behind the placeholders.
- `VnCardPlaceholder` is a `CardShell` with the least height and the cover width of `VnCard`: a `ShimmerBox` on the cover, with `RectangleShape`, then three blocks with the padding of `VnCard` and gaps of 8 dp. The title: 80 % of the width by 20 dp, 16 dp when compact. The information: 50 % by 14 dp. The chip: 72 dp by 20 dp, corners of 6 dp. They are centred, or at the start when compact. It is hidden from accessibility with `clearAndSetSemantics {}`.
- When the session turns out to be absent, the skeleton is replaced by the message of lot L4. `VnListScreen` waits for nothing before it draws the skeleton.

### The layout
All the heights are measured. None is written as a constant.

```
fieldScroll = remember(listState) { FilterFieldScroll(topItemScroll) }
Scaffold(topBar = field in a Box { offset { IntOffset(0, fieldScroll.offsetPx) }, statusBarsPadding,
                                   padding(horizontal = 12, vertical = 8) }) { inner ->
    top = inner.calculateTopPadding() + 8.dp
    BoxWithConstraints(fillMaxSize, consumeWindowInsets(inner), imePadding, clipToBounds) {
        isCompact = maxWidth < 310.dp * fontScale
        list, with nestedScroll(fieldScroll) (in PullToRefreshBox when canRefresh, otherwise in a Box)
        fade, aligned to the top, height = WindowInsets.statusBars.getTop(density), no touch
        FastScroller, TopEnd, padding(top = inner.top, bottom = headerHeight + inner.bottom), absent without a card
        FloatingPanel, BottomCenter, maxHeight = this.maxHeight - inner.top - inner.bottom, bottomInset = inner.bottom
    }
}
```
- This order is the one of UI-11, except `padding(innerPadding)`: the list is drawn behind the field, so the top is a padding of the content and the bottom is drawn by the panel. With the keyboard, the header of the panel stays just above it, and the user sees the number change.
- The list: `LazyColumn` with `contentPadding` 12 dp on both sides, `top` above, and `headerHeight + inner.bottom + 8.dp` below, and `Arrangement.spacedBy(8.dp)`. Keys: `rejected`, `limited`, `failure`, `incomplete`, then the id of each card, or `no_result`. Content types (`ARCH-STATE-23`), from the enum `ListContentType`: one for the banners, one for the lines of text, one for the cards, one for the placeholders of the skeleton, one for a message such as the empty result. The banners lose their own outer padding. `StayAtTopWhenBannersChange` is kept and also follows `showTokenRejected` and `incomplete`.
- The empty result is one item, `EmptyState` with `AppIcon.Filter`, its title, its message and its action, in a `Box(Modifier.fillParentMaxHeight())`.
- The fade is always drawn, at the top only. Its height is the one of the status bar, whether the field is shown or not (errata E10). It has no pointer input, so a tap on a card under it reaches the card: only the field, where it is drawn, takes the touches. Its height is read in the layout phase.
- The gradient of the fade is vertical, in `MaterialTheme.colorScheme.surface`, with the alpha 0.94 at 0, 0.90 at 0.33, 0.6 at 0.7 and 0 at 1. In two panes it covers the list pane only.
- The pull indicator is `PullToRefreshDefaults.Indicator` with `Modifier.align(Alignment.TopCenter).padding(top = inner.top)`.
- When `selectionKey` changes, the list goes to its top with `requestScrollToItem(0)`, without an animation. The last key is kept with `rememberSaveable`, so a recreated Activity does not move the list.
- When `isExpanded` becomes true, `LocalFocusManager.current.clearFocus()` closes the keyboard.

### The field and the scroll
`FilterFieldScroll` holds the position of the field, a UI state that is never saved. The field moves by exactly the distance of the list, in both directions, and stops where the scroll stops: it has no animation and can stay half out.
```
travelPx = height of the box of the field, status bar included, minus its 8 dp at the bottom   // onSizeChanged
shift    = 0                                                   // mutable state, between -travelPx and 0
topItemScroll() = listState.firstVisibleItemIndex == 0 ? listState.firstVisibleItemScrollOffset : null
offsetPx = (topItemScroll() is null ? shift : max(shift, -topItemScroll())), at least -travelPx

onPreScroll(available, source):             shift = offsetPx ; return Zero
onPostScroll(consumed, available, source):  shift = (shift + consumed.y) held between -travelPx and 0 ; return Zero
show():                                     shift = 0
```
The connection consumes nothing and treats a drag and a fling in the same way. `offsetPx` is read in the layout phase.

| Event | Field |
|---|---|
| The list scrolls towards its end | leaves by the same distance, until it is out |
| The list scrolls towards its start, at any place | comes back by the same distance |
| The list is at its top, however it came there | entirely shown |
| New sort, filter or text | shown, because the list goes to its top |
| The thumb of the fast scroller | does not move, except at the top of the list: `scrollToItem` sends no scroll to the connection |
| The field gets the focus, for example from TalkBack | shown at once: `Modifier.onFocusChanged` calls `show()` |
| A list too short to scroll | never moves |
| A recreated Activity | shown |

The scroll changes neither the focus nor the keyboard. The panel, the pull indicator and the fast scroller keep the places of [the layout](#the-layout), computed with the field entirely shown, so they do not move with it.

### The card
`isCompact` chooses between two layouts of `VnCard`. Both use `CardShell`, then one `Row` with `IntrinsicSize.Min`, and merge their semantics in one node.

| Value | Wide, from 310 dp | Compact, below 310 dp |
|---|---|---|
| Width of the cover, full height of the card | 88 dp | 56 dp |
| Least height | 128 dp | 84 dp |
| Padding of the text, gap between its lines | 12 dp, 6 dp | 8 dp, 4 dp |
| Title, cut with an ellipsis | `titleMedium`, 2 lines, centred | `titleSmall`, 1 line, at the start |
| Information, `bodySmall`, `onSurfaceVariant` | `info`, centred | `compactInfo`, at the start |
| Divider, only when there is a chip | yes | no |
| Chips, in a `FlowRow` | every label, centred, gaps of 6 dp | the labels that are not custom, at the start, gaps of 4 dp |
| Diameter of the vote badge, before the font scale | 40 dp | 34 dp |

- A compact card whose labels are all custom has no chip. The filters and the panel do not change with the width: the custom labels stay in "My labels".
- A chip: `labelMedium`, one line with an ellipsis, padding 8 dp by 4 dp, corners of 6 dp, text in the colour of the tone, background in the same colour with the alpha 0.16.
- The vote badge: a circle on the bottom-start corner of the cover, shifted outside the card by 12 % of its diameter to the start and to the bottom, and cut by the shape of the card. No border. Its diameter is multiplied by the font scale, held between 1 and 1.6. The text is `labelMedium`, bold, `#1B1B1F`, centred on the whole circle, as on the images.
- The background of the cover is `surfaceContainerLow`, so that it stays distinct from the card, which is `surfaceContainerHighest`.
- The card has no action. Deferred to L8, see [README](README.md#open-points).

The colours of `LabelTone.color()`. They are the tokens of `ExtendedColors`, which `VndbaTheme` provides for its `darkTheme`, so that the theme chosen in the app decides.

| Tone | Dark | Light |
|---|---|---|
| `Playing`, `Wishlist` | `#4CD97B` | `#006D2F` |
| `Finished` | `#8FB4FF` | `#0057CF` |
| `Stalled` | `#FFC400` | `#745B00` |
| `Dropped` | `#FF8A65` | `#B3261E` |
| `Neutral` | `onSurfaceVariant` | `onSurfaceVariant` |

The badge has the same colours in both themes, also tokens of `ExtendedColors`: `Low` `#FF6B5E`, `Medium` `#FFC400`, `High` `#4CD97B`.

The owner validated these colours on the images. The text of a coloured chip has a contrast between 3.8 and 5.8 on its own background ([P7](references.md#p7-the-contrast-of-the-coloured-chips-h13)): the text also names the label, so the colour never carries the meaning alone. Lot L16 owns the contrast (`UI-10`).

### The cover and its blur
```
NetworkImage(url, isBlurred, modifier):
    if (url == null) { Box(modifier) ; return }
    request = remember(context, url, isBlurred) { imageRequest(context, url, isBlurred) }
    AsyncImage(model = request, contentDescription = null, modifier = modifier,
               contentScale = ContentScale.Crop,
               filterQuality = if (isBlurred) FilterQuality.High else FilterQuality.Low)

imageRequest(context, url, isBlurred):
    ImageRequest.Builder(context).data(url)
    if (isBlurred) .size(10, 15).scale(Scale.FILL).precision(Precision.EXACT).memoryCacheKey(url + "#blurred")
```
The key of the memory cache keeps the two versions apart. `Modifier.blur` is not used: it does nothing below API 31 ([P4](references.md#p4-the-blur-h6)). A change of the levels in Preferences changes `isCoverBlurred`, so the cover changes at once.

### The floating panel
Sizes:
- The header: the background is `primary`, the text and the icon are `onPrimary`, in every theme. Top corners of 12 dp, padding 12 dp by 4 dp, `heightIn(min = 64.dp)`. The chevron `ui_ic_expand_more`, 24 dp, points down when the panel is expanded and up when it is collapsed (rotation of 180 degrees, animated with `animateFloatAsState`). 8 dp after it, the title in `bodyLarge` bold.
- The summary: the count in `bodyLarge` and the active filters in `bodySmall`, aligned to the end. In a stacked header, it goes under the title, at the start, with the count in `bodySmall`.
- The content: `surfaceContainer`, padding 12 dp, gaps of 6 dp, with a vertical scroll. Its height is the smaller of its own height, 60 % of the height of the pane, and `maxHeight` minus the header, never below 0.
- `bottomInset` is a padding at the end of the scrolled content, and it is added to the two limits above: the content passes behind the navigation bar, and its end stops above it. When the panel collapses, the header stops above `bottomInset` and the content goes `bottomInset` further, so that this area shows only `surfaceContainer`. It takes the touches (errata E16).

`primary` and `onPrimary` have a contrast of at least 4.5 in both static schemes (`ColorSchemesTest`). The images still show the first choice, `#2979FF` with white text (errata E7). The preference "Dynamic colours" changes the header at once, as it changes the theme.

The position is an `AnchoredDraggableState`, with `Expanded` at 0 and `Collapsed` at the height of the content without `bottomInset`, updated with `updateAnchors` in `onSizeChanged`. The settled value is saved with `rememberSaveable`, by a `LaunchedEffect` that collects `snapshotFlow { draggable.settledValue }`, and the state is created from the saved value. Before the first anchors, the offset is `NaN` and counts as 0.

| Gesture | Effect |
|---|---|
| Tap on the header | goes to the other position |
| Swipe up on the header of a collapsed panel | expands |
| Swipe down on the header of an expanded panel | collapses, whatever the scroll of the content |
| Swipe down in the content, which was at its top when the finger touched it | collapses |
| Swipe down in the content, which was scrolled when the finger touched it | scrolls only, even when it reaches the top during the gesture |
| Swipe up in the content | scrolls |
| Back, while the panel is expanded | collapses, and the next Back acts as before |

```
header:  anchoredDraggable(draggable, Orientation.Vertical)
         clickable(role = Button) { scope.launch { draggable.animateTo(other position) } }
         semantics { stateDescription = "Expanded" or "Collapsed" }
content: onSizeChanged { updateAnchors }
         offset { bottomInset * offset / collapsed anchor }
         pointerInput(Unit) { awaitEachGesture {
             awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
             connection.startedAtTop = scroll.value == 0 } }
         nestedScroll(connection)
         verticalScroll(scroll)

connection.onPreScroll(available, source):
    source == UserInput and available.y < 0 and offset > 0 -> dispatchRawDelta(available.y), otherwise Zero
connection.onPostScroll(consumed, available, source):
    source == UserInput and available.y > 0 and startedAtTop -> dispatchRawDelta(available.y), otherwise Zero
connection.onPreFling(available):
    offset <= 0 -> Zero
    target = available.y > fling -> Collapsed ; available.y < -fling -> Expanded ; otherwise draggable.targetValue
    draggable.animateTo(target) ; return available

if (isExpanded) BackHandler { scope.launch { draggable.animateTo(Collapsed) } }
```
`scope` is `rememberCoroutineScope()`: the animations run on the main thread and end with the composition. The `BackHandler` is written inside the `if`, not with `enabled =`: the last handler that is added acts first, and the one of `AppShell` is already there ([P6](references.md#p6-back-the-image-loader-and-a-simulated-restart-h10-to-h12)).

### The content of the panel
In this order:
1. A row of at least 40 dp: `AppIcon.Sort` (20 dp), "Sort by" (`titleMedium`).
2. A `FlowRow` of eight `FilterChip`, in the order of `VnListSortOption`, one selected.
3. A `SingleChoiceSegmentedButtonRow` on the full width: "Ascending", "Descending", with `icon = {}`, one line with an ellipsis.
4. A divider, then a row of at least 40 dp: `AppIcon.Filter` (20 dp), "Filter by", and at the end the `TextButton` "Clear all" when a filter is active.
5. "Status": Playing, Finished, Stalled, Dropped.
6. "Wishlist": Wishlist, Blacklist.
7. "Votes": "Any vote", "No vote", 1 to 10. The numbers are centred in a box of at least 16 dp.
8. "My labels": the custom labels by id ascending, without a count. The group is absent when there is none.

The titles of the groups are `labelLarge`, `onSurfaceVariant`, with 6 dp above. The gaps between the chips are 6 dp in both directions. A chip has the height `max(32.dp, 20.sp.toDp() + 12.dp)` and no icon. The chips of the labels 1 to 6 have the colour of their tone: the text, the border with the alpha 0.5, and the background with the alpha 0.24 when selected. The others keep the colours of Material.

At the font scale 2 on 320 dp, the two segments show "Ascendi…" and "Descend…". This is accepted: the two words stay distinct and TalkBack reads them in full.
