# Lot L8 - Behaviour
Purpose: state what the page of a visual novel does, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-29

## Behaviour
### The way in
A tap on a card of My VN list opens `VnDetailsKey`. Below 600 dp, the page covers the list and the bottom bar stays. From 600 dp, the page is the detail pane beside the list, and a tap on another card stacks its page over it (`ARCH-NAV-5`). Back closes, in this order: the gallery, the expanded panel, the page, which shows the previous page if there is one. The round back button of the page calls `onBack`; it is shown with one pane and with two.

### The page
Each image shows the light theme, then the dark theme. The covers are drawings, and the clock and the bottom bar are drawn by the prototype. Where an image and this text differ, the text wins.

| Page | Whole content, header collapsed |
|---|---|
| ![Page](images/summary.png) | ![Whole content](images/summary-whole.png) |

| Scrolled | Window of 360 dp, panel expanded |
|---|---|
| ![Scrolled](images/collapsed.png) | ![Window of 360 dp](images/small-phone.png) |

| Detail pane of 248 dp | The same, panel expanded |
|---|---|
| ![Narrow pane](images/narrow.png) | ![Narrow pane with the panel](images/narrow-panel.png) |

| 320 x 640 dp, font scale 2 | The same, scrolled |
|---|---|
| ![Font scale 2](images/summary-font-scale-2.png) | ![Font scale 2, scrolled](images/summary-scrolled-font-scale-2.png) |

With the dynamic colours, which are on by default from API 31:

| Page, green wallpaper | Page, red wallpaper |
|---|---|
| ![Page with a green wallpaper](images/summary-dynamic.png) | ![Page with a red wallpaper](images/summary-dynamic-red.png) |

| Panel, green wallpaper | Not logged in, green wallpaper |
|---|---|
| ![Panel with a green wallpaper](images/panel-dynamic.png) | ![Not logged in with a green wallpaper](images/login-dynamic.png) |

The roles of the colour scheme follow the wallpaper: the surfaces, the fades, the tint of the glass, the tabs, the neutral tiles, the header of the panel, the buttons. The colours of the votes, the popularity, the platforms, the built-in labels and the gallery stay the same: they are tokens of `:domain:designsystem`.

From back to front:
1. The source of the glass, a `Box` that fills the page, with `glassSource(backdrop)` then the background `surface`. It holds the tabs, a `HorizontalPager` of six pages in the order of `VnDetailsTab`, then the cover over them: the carousel and its bottom fade. The Summary tab is [below](#the-summary-tab). The five others show `EmptyState` with "Not available yet", their own message and `AppIcon.Info`.
2. `TopFade()`, in `surface`, over the status bar.
3. The capsule of the tabs, then the counter, both in glass. They move with the header, see [the collapsing header](#the-collapsing-header).
4. The round back button, fixed, in glass: `RoundIconButton(AppIcon.Back, "Navigate back", backdrop)`. Its target starts 4 dp from the start edge and 4 dp under the status bar. The string is `ds_navigate_back`.
5. The panel "Edit your lists", at the bottom of the pane, not in glass. See [the panel](#the-panel-edit-your-lists).

The page has one `GlassBackdrop`. Its `observeContent` reads `header.foldedPx`, the value of the `ScrollState` of the current tab, and `currentPage` and `currentPageOffsetFraction` of both pagers.

![Tab that is not available yet](images/not-available.png)

### The header
- Carousel: a `HorizontalPager` over `images`. Each page is `NetworkImage` with `ContentScale.Crop` on the whole expanded header, on `surfaceContainerHigh`. An image that is hidden is blurred, always: the carousel has no button to show it. A tap opens the gallery on this image. Without an image, the header is a plain `surfaceContainerHigh` block, without a counter and without a tap.
- Bottom fade: 32 dp at the bottom of the cover, from the image to `surface`, inside the source of the glass. Its stops, from its top to its bottom, as the part of the height and the alpha: 0 0; 0.25 0.16; 0.5 0.5; 0.75 0.84; 1 1.
- Tabs: a capsule in `glassSurface(backdrop, GlassStyle.Capsule, surface)`, 48 dp high, with 8 dp of margin on both sides and 4 dp between it and the bottom of the header. Its content is clipped to its corners of 24 dp and has 8 dp of horizontal padding. It is a `PrimaryScrollableTabRow`, transparent, without a divider, `edgePadding` 0. The text of a tab has one line. The selected tab is `primary`, the others `onSurface`. A tap scrolls the pager with an animation, and a horizontal swipe of the content changes the tab too.
- Counter: `GlassCounter`, "2 / 11", 12 dp from the end and 12 dp above the capsule. It is shown when there is at least one image. Its alpha is `1 - foldedFraction`, read in a `graphicsLayer`. TalkBack reads "Image 2 of 11".

### The Summary tab
A column that scrolls, 16 dp of padding, 8 dp between the items, at most 640 dp wide and centred (`UI-7`). Its bottom padding also holds the height of the header of the panel. In this order, an item without a value is left out:
1. The failure banner, see [States](#states).
2. The title, `headlineSmall`, a heading for TalkBack.
3. The other titles, `bodyMedium`.
4. "Also known as: …", `bodyMedium`, `onSurfaceVariant`.
5. "Developed by …", `bodyMedium`, `onSurfaceVariant`.
6. The four tiles.
7. "Description", then the text in `bodyMedium`. Collapsed, it has at most 6 lines and an ellipsis. When it is cut (`TextLayoutResult.hasVisualOverflow`), a `TextButton` without horizontal padding shows "Show more"; once expanded, it shows "Show less". The state is kept with `rememberSaveable`. The text can be selected in neither state.
8. "Platforms", then one `PlatformChip` per platform.
9. "Languages", then one `LanguageChip` per language.
10. "External links", then one button per link. A tap opens the address with `openCustomTab`.

A section title is `titleSmall`, `onSurfaceVariant`, with 8 dp more above it, and is a heading for TalkBack. The chips of the sections 8 to 10 are in a `FlowRow` with gaps of 6 dp.

| Part | Look |
|---|---|
| Tile | radius 12 dp, padding 8 dp, centred; the value in `titleMedium`, the label in `bodySmall`, `onSurfaceVariant`. Neutral: `surfaceContainerHigh`, the value in `onSurface`. With a tone: the colour of the tone at 0.16, the value in the colour. A tile with a level has a `LevelBar` of 4 dp, 6 dp under the label |
| Grid | two columns with gaps of 8 dp, both tiles of a row at the same height. One column when the width of the grid is below 200 dp multiplied by the font scale |
| `LevelBar` | centred, 80 % of the width, radius 2 dp, the track in the colour at 0.24, the bar in the colour. A fraction above 0 draws at least a square of the height of the bar; 0 draws none. A neutral tile uses `onSurfaceVariant` |
| `PlatformChip` | the colour of the family on the same colour at 0.16, radius 6 dp, padding 8 x 4 dp, `labelMedium` |
| `LanguageChip` | `onSurface` on `surfaceContainerHigh`, the same shape |
| Link | outlined, 1 dp of `outline`, radius 8 dp, padding 12 x 8 dp, `primary`, `labelLarge`, one line with an ellipsis, a touch target of 48 dp |

### The panel "Edit your lists"
| Panel, whole | Panel of a VN that is not in the list |
|---|---|
| ![Panel](images/panel.png) | ![Empty panel](images/panel-empty.png) |

| Panel on a phone | Not logged in |
|---|---|
| ![Panel on a phone](images/panel-phone.png) | ![Not logged in](images/login.png) |

| Panel, font scale 2 | Not logged in, font scale 2 |
|---|---|
| ![Panel at font scale 2](images/panel-font-scale-2.png) | ![Not logged in at font scale 2](images/login-font-scale-2.png) |

`FloatingPanel(title = "Edit your lists")`, collapsed at first, on every tab and in every state of the page. It is the same panel as in My VN list: above the bottom bar below 600 dp, at the bottom of the detail pane from 600 dp. `maxHeight` is the height of the pane minus the collapsed header and the bottom inset. It is not drawn while `panel` is null.

Header: `summary` in `bodyLarge`, or `bodySmall` when it is stacked. `trailing` is 8 dp of space, then `VoteTile(vote, PanelHeader)`, when there is a vote.

Content for `NotLoggedIn`, a centred column with gaps of 8 dp and 12 dp of vertical padding:
1. A circle of 56 dp in `primaryContainer` with `AppIcon.MyVnList`, 28 dp, `onPrimaryContainer`.
2. "Keep track of this visual novel", `titleMedium`.
3. "Log in with your VNDB account to see its status, your vote, your labels and your notes here.", `bodyMedium`, `onSurfaceVariant`, at most 320 dp wide.
4. A button of the full width, 8 dp lower, "Log in to VNDB", which calls `onOpenLogin`.

Content for the three other kinds. Every control is inactive in this lot:
1. "Status": a `ChoiceChip` per label of `statuses`, the labels 1 to 4, in the colour of the label.
2. "Wishlist": the same for `wishlists`, the labels 5 and 6.
3. "Vote": ten chips, 1 to 10, from `voteNumbers`. The one of a whole vote is selected, in the colour of the vote. When the width of the group is at least 330 dp multiplied by the font scale, they are on one row with `Arrangement.SpaceBetween`; otherwise they wrap with gaps of 6 dp.
4. "Exact vote", `bodyMedium`, `onSurfaceVariant`, then the button minus, the value and the button plus, with gaps of 4 dp. The label is on the same row and the controls are at its end when the width is at least 280 dp multiplied by the font scale; otherwise it is above them and they are at the start. The visible edge of the outer button is aligned with the edge of the content: the row is moved by 4 dp towards that edge. A button is 40 dp in a target of 48 dp, radius 8 dp, with a border of 1 dp. The value is 96 dp wide, `max(40 dp, panelChipHeight())` high, `labelLarge`, one line. It always shows the vote, also a whole one, in the look of a selected chip: "8.7", or "9" for the raw vote 90. It shows "None", in the look of an inactive chip, only without a vote. It has no cross that erases the vote.
5. "Labels": a chip per custom label in the order of the ids, in `onSurfaceVariant`. Without a custom label, the group is not shown.
6. "Notes": the text in `bodyMedium`, `onSurface`, in a border of 1 dp of `outlineVariant`, radius 8 dp, padding 12 dp, or "None" in `onSurfaceVariant` at 0.6.

| `ChoiceChip` | Background | Border, 1 dp | Text |
|---|---|---|---|
| selected | the colour at 0.24 | the colour at 0.8 | the colour |
| not selected, inactive | none | the colour at 0.3 | the colour at 0.6 |
| not selected, with `onClick` (lot L10) | none | the colour at 0.5 | the colour |

Its radius is 8 dp, its horizontal padding 12 dp, its height `panelChipHeight()`, its text `labelLarge` on one line with an ellipsis. For TalkBack a chip is `selectable` with its state and, without `onClick`, disabled. The two buttons are disabled too, with the descriptions "Lower the vote" and "Raise the vote". The value has the description "Exact vote: 8.7".

What lot L10 activates in "Exact vote", decided with this design (Q13):
- Minus and plus change the vote by 0.1, which is 1 in the raw vote.
- The value and the ten chips show the same vote. At 8.9, a tap on plus gives 9, and the chip 9 becomes selected. One more tap gives 9.1, and no chip is selected.
- How a vote is removed is a question of lot L10, and so are the effect of the two buttons without a vote and at the bounds of the vote.

Step 1 copies these rules to the documents that lot L10 reads.

### The gallery
![Gallery: an image, the same zoomed, a screenshot without the commands, a hidden image](images/gallery.png)

![Gallery at the font scale 2](images/gallery-font-scale-2.png)

- It is a Compose `Dialog` over the whole window, also with two panes: `DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)`. It is not a destination. `VnDetailsScreen` holds the position of the opened image in a `rememberSaveable` value of the type `Int?`, so a rotation keeps the gallery open.
- Background `VndbaTheme.colors.galleryBackground`. One image per page of a `HorizontalPager`, `ContentScale.Fit`, centred, with its own `ZoomState` and the `aspectRatio` of the image. The pager takes a swipe only while the image is not zoomed (`userScrollEnabled = !isZoomed`). An image that leaves the screen goes back to the scale 1.
- On each settled page, the carousel goes to the same page without an animation: after Back, it shows the last image that was seen.
- Commands, in a row under the status bar with 8 dp of horizontal padding: back at the start; "2 / 11" centred in the space between, a `GlassCounter`; download and share at the end. The buttons are `RoundIconButton`. All are in glass, with `containerColor = colors.galleryControl` and `contentColor = colors.onGallery`, where `colors` is `VndbaTheme.colors`. Behind them, `TopFade(color = colors.galleryBackground)`, not in glass.
- The gallery has its own `GlassBackdrop`, because it has its own window. Its source is the pager with its background. Its `observeContent` reads `currentPage` and `currentPageOffsetFraction` of the pager, and `scale` and `offset` of the `ZoomState` of the current page.
- The commands and the fade are shown at first. A tap on the image hides them with the status bar, and the next tap shows them again: `AnimatedVisibility(fadeIn(), fadeOut())`. The place of the row does not depend on the visibility of the status bar: its padding is `WindowInsets.statusBarsIgnoringVisibility` united with `WindowInsets.displayCutout`. The state is kept with `rememberSaveable`.
- System bars: the window comes from `(LocalView.current.parent as DialogWindowProvider).window`. With `WindowCompat.getInsetsController(window, view)`, both bars have light icons (`isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` false), and `show` or `hide` of `statusBars()` follows the commands.
- A hidden image is blurred, with a card in its centre: `background` at 0.6, radius 16 dp, 24 dp of margin, 16 dp of padding, gaps of 12 dp, `AppIcon.VisibilityOff`, "This image is hidden by your content preferences." in `bodyMedium`, and the button "Show image". Before a tap on it, the zoom gestures, download and share are off; a tap outside the button still hides and shows the commands. The button reveals this image only, until the gallery closes. The revealed positions are a `rememberSaveable` list of the gallery.
- Download: `rememberLauncherForActivityResult(CreateDocument("image/jpeg"))` with the `fileName` of the image, then `onSaveImage(url, target)`. The `url` of the image waits in a `rememberSaveable` value while the system screen is open. Without a document, nothing happens. An `ActivityNotFoundException` at the launch shows the message `SaveFailed`: the screen passes an empty `target` to `onSaveImage`, which `DownloadImageUseCase` refuses.
- View the saved image: the message "Image saved" has an action, `vndetails_open_saved_image`. It calls `Context.openImage(address, "image/jpeg")` of `:core:ui`: `ACTION_VIEW` with the address of the document and `FLAG_GRANT_READ_URI_PERMISSION`, without a chooser, so the system follows the default app of the user. Without an app, the message is `OpenFailed`.
- Share: `onShareImage(url, fileName)`, then the [share sheet](#the-share-sheet).
- Messages: a `SnackbarHost` at the bottom of the gallery, above the navigation bar. While the gallery is closed, the host of the page shows them, above the header of the panel. One `MessageEffect` exists at a time.
- TalkBack: the image has its description, the state "Zoom 250 %" when it is zoomed, and the actions of the commands. The commands are never hidden while touch exploration is on: `AccessibilityManager.isTouchExplorationEnabled` is read at each tap.

### The field of My VN list
| At the top of the list | Over the cards |
|---|---|
| ![Field](images/field.png) | ![Field over the cards](images/field-cards.png) |

![Field at the font scale 2](images/field-font-scale-2.png)

These images show the cards without their vote.

- The field is `SearchField` with a `backdrop`. In place of its opaque container, it has `glassSurface(backdrop, GlassStyle.Field, surfaceContainerHigh)`, then a border of 0.5 dp in `outlineVariant` at 0.7, with corners of 28 dp. The container colours of the `TextField` are transparent. The placeholder and both icons are in `onSurface`, in place of `onSurfaceVariant`.
- In `VnListContent`, the backdrop is created beside `listState`, and its `observeContent` reads `firstVisibleItemIndex` and `firstVisibleItemScrollOffset`. The `LazyColumn` gets `glassSource(backdrop)`, then the background `surface`, so that the glass has a background where there is no card.
- Nothing else changes: the size and the place of the field, the way it leaves and comes back with the scroll, its focus, `TopFade`, the fast scroller, the panel and the placeholder of the loading.

### The card of My VN list
| Card | Compact card |
|---|---|
| ![Card](images/cards.png) | ![Compact card](images/cards-compact.png) |

![Compact card at the font scale 2](images/cards-font-scale-2.png)

The round badge of the vote is replaced by `VoteTile`, in the bottom-start corner of the cover, not cut. `badgeDiameter` is deleted from `VnCardSizes`. Its styles, over an opaque `surfaceContainerHigh`, the colour of the tone at 0.16:

| Style | Width, multiplied by the font scale held between 1 and 1.6 | Padding | Value | Gap, bar | Corners |
|---|---|---|---|---|---|
| `PanelHeader` | 60 dp | 8 x 6 dp | `titleMedium` | 4 dp, 4 dp high | 12 dp |
| `Card` | 48 dp | 4 dp | `titleSmall` | 2 dp, 3 dp high | bottom-start 12 dp, top-end 12 dp, 0 for the others |
| `CompactCard` | 40 dp | 4 dp | `labelMedium` | 2 dp, 3 dp high | the same as `Card` |

The value is in the colour of the tone, on one line. A tap on a card opens its details.

### The strings
In `feature/vndetails/src/main/res/values/strings.xml`:

| Name | English text |
|---|---|
| `vndetails_tab_summary`, `vndetails_tab_tags`, `vndetails_tab_relations`, `vndetails_tab_characters`, `vndetails_tab_releases`, `vndetails_tab_staff` | Summary; Tags; Relations; Characters; Releases; Staff |
| `vndetails_loading` | Loading the visual novel |
| `vndetails_not_available_title` | Not available yet |
| `vndetails_not_available_tags` | The tags of this visual novel will come in a later version. |
| `vndetails_not_available_relations` | The relations of this visual novel will come in a later version. |
| `vndetails_not_available_characters` | The characters of this visual novel will come in a later version. |
| `vndetails_not_available_releases` | The releases of this visual novel will come in a later version. |
| `vndetails_not_available_staff` | The staff of this visual novel will come in a later version. |
| `vndetails_counter`, `vndetails_counter_description` | `%1$s / %2$s`; Image `%1$s` of `%2$s` |
| `vndetails_cover`, `vndetails_screenshot`, `vndetails_open_image` | Cover; Screenshot `%1$s`; View the image |
| `vndetails_aliases`, `vndetails_developers` | Also known as: `%1$s`; Developed by `%1$s` |
| `vndetails_released`, `vndetails_length`, `vndetails_popularity`, `vndetails_unknown` | Released; Length; Popularity; Unknown |
| `vndetails_in_development`, `vndetails_cancelled`, `vndetails_no_release_date` | In development; Cancelled; No release date |
| `vndetails_votes` (plurals) | one: `%1$s` vote; other: `%1$s` votes |
| `vndetails_description`, `vndetails_show_more`, `vndetails_show_less` | Description; Show more; Show less |
| `vndetails_platforms`, `vndetails_languages`, `vndetails_links` | Platforms; Languages; External links |
| `vndetails_offline_title`, `vndetails_rate_limited_title`, `vndetails_server_title`, `vndetails_unexpected_title` | No connection; VNDB receives too many requests; VNDB has a problem; This page could not be loaded |
| `vndetails_offline_message` | This visual novel is not saved on this device. Connect to the internet to load it. |
| `vndetails_failed_message` | This visual novel is not saved on this device. Try again later. |
| `vndetails_outdated_message` | This page may be out of date. |
| `vndetails_retry` | Retry |
| `vndetails_not_found_title`, `vndetails_not_found_message` | Visual novel not found; VNDB has no visual novel with this identifier. |
| `vndetails_panel_title` | Edit your lists |
| `vndetails_panel_not_logged_in`, `vndetails_panel_not_downloaded`, `vndetails_panel_not_listed`, `vndetails_panel_listed` | Not logged in; List not downloaded; Not in your list; In your list |
| `vndetails_login_title`, `vndetails_login_message`, `vndetails_login_action` | the three texts of [the panel](#the-panel-edit-your-lists) |
| `vndetails_group_status`, `vndetails_group_wishlist`, `vndetails_group_vote`, `vndetails_group_labels`, `vndetails_group_notes` | Status; Wishlist; Vote; Labels; Notes |
| `vndetails_exact_vote`, `vndetails_exact_vote_description`, `vndetails_lower_vote`, `vndetails_raise_vote`, `vndetails_none` | Exact vote; Exact vote: `%1$s`; Lower the vote; Raise the vote; None |
| `vndetails_hidden_image`, `vndetails_show_image` | This image is hidden by your content preferences.; Show image |
| `vndetails_download`, `vndetails_share`, `vndetails_zoom` | Save the image; Share the image; Zoom `%1$s` % |
| `vndetails_image_saved`, `vndetails_open_saved_image`, `vndetails_save_failed`, `vndetails_share_failed`, `vndetails_open_failed` | Image saved; the word "open", with a capital; The image could not be saved; The image could not be shared; No app can open the image |

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `detailsFreshSeconds` | 86,400 | seconds, at least 3,600 | the age from which the opening of a page asks VNDB again | remote key `vndb_details_fresh_seconds`, [contracts](contracts.md#1-the-age-of-the-details-dataconfig) |
| `VOTES_PER_PERCENT` | 150 | votes | the number of votes for 1 % of popularity | constant, `VnDetailsPresentation.kt` |
| Bounds of the popularity | 1, 10 | %, inclusive lower bounds | neutral below 1, yellow from 1 to 9, green from 10 | constants, `VnDetailsPresentation.kt` |
| Bounds of the votes | 40, 70 | raw vote, inclusive lower bounds | red below 40, yellow from 40 to 69, green from 70 | constants, `Votes.kt` of `:domain:vnformatting` |
| `HEADER_MAX_HEIGHT`, `HEADER_FRACTION` | 368, 0.45 | dp, part of the height of the pane | the expanded header | constants, `VnDetailsHeader.kt` |
| `COLLAPSED_HEADER_HEIGHT` | 104 | dp, under the status bar | 8 + the back button 40 + 4 + the capsule 48 + 4 | constant, `VnDetailsHeader.kt` |
| `CAPSULE_HEIGHT`, `CAPSULE_GAP`, `COVER_FADE_HEIGHT` | 48, 4, 32 | dp | the capsule of the tabs, the gap under it, the fade of the cover | constants, `VnDetailsHeader.kt` |
| The four styles of the glass | [the glass](#the-glass) | dp and alpha | the shape and the tint of each kind of element | `GlassStyle.kt` |
| `GLASS_RINGS` | 14 | rings | the smoothness of the bent edge | constant, `Glass.kt` |
| `DESCRIPTION_LINES` | 6 | lines | the collapsed description | constant, `VnDetailsSummary.kt` |
| `ONE_COLUMN_WIDTH`, `VOTE_ROW_WIDTH`, `EXACT_VOTE_ROW_WIDTH` | 200, 330, 280 | dp, multiplied by the font scale | the three changes of layout | constants, `VnDetailsSummary.kt` and `EntryPanel.kt` |
| `MIN_SCALE`, `MIDDLE_SCALE`, `MAX_SCALE` | 1, 2.5, 5 | times | the zoom | constants, `ZoomState.kt` |
| `DOUBLE_TAP_MS` | 250 | ms | the animation of a double tap | constant, `ZoomState.kt` |
| `STOP_TIMEOUT_MS`, `REFRESH_INDICATOR_MIN` | 5,000, 500 | ms | the values of My VN list | constants, `VnDetailsViewModel.kt` |

Only the age is a remote key (SPEC-16): it is a load on VNDB that the owner could want to change without a release. The divisor and the bounds of the popularity and of the votes define what a displayed number means, and a remote value would change that meaning without a test. The sizes, the glass, the zoom and the durations of animation follow the images and the prototypes that the owner validated.

## States
| State | Behaviour |
|---|---|
| Loading | Shimmer, because the shape of the page is known (`UI-9`), until a copy or an answer is read: see [the shimmer](#the-shimmer). An automatic refresh of a page that is shown has a `LoadingBar` just under the header, outside the source of the glass, because content is already shown. A pull keeps its own indicator |
| Empty | VNDB has no VN with this identifier: `ErrorState` with "Visual novel not found" and its message, without a button. The pull gesture stays. A missing value inside a page follows [the texts](#the-texts-of-the-summary) |
| Error | Without a copy: `ErrorState` in the Summary tab with the title of the failure, `vndetails_failed_message` and "Retry". With a copy: the page, and a `StatusBanner` at the top of the Summary tab, tone `Error`, `AppIcon.Error`, the title of the failure, "This page may be out of date." and "Retry" |
| Offline | Without a copy: `OfflineState` with "No connection", its message and "Retry". With a copy: the page and the same banner with `AppIcon.Offline`. The images already loaded come from the disk cache of Coil |
| Read-only | No difference: every control of the panel is inactive in this lot, with or without `listwrite` |
| First run | The page works without a session. The panel shows the invitation to log in. After the login, the same page shows the entry as soon as the list is downloaded |

| Offline without a copy | Offline with a copy |
|---|---|
| ![Offline](images/offline.png) | ![Offline with a copy](images/offline-with-copy.png) |

| Not found | Offline, font scale 2 |
|---|---|
| ![Not found](images/not-found.png) | ![Offline at font scale 2](images/offline-font-scale-2.png) |

The states `Failed` and `NotFound` keep the header, with a plain `surfaceContainerHigh` block and no counter, the capsule of the tabs and the panel. The state is drawn above the header of the panel: its area has the height of that header as bottom padding, so its text scrolls and is never covered. The other tabs show "Not available yet" in every state.

### The shimmer
![Loading](images/loading.png)

The carousel is one `ShimmerBox` of the size of the header, with a square shape, under both fades and behind the glass. The back button, the capsule of the tabs and the panel are real. In the Summary tab, with 16 dp of padding and gaps of 8 dp:

| Block | Number | Size | Radius |
|---|---|---|---|
| title | 1 | 70 % x 32 dp | default of `ShimmerBox` |
| other titles, developer | 2 | 50 % x 20 dp, then 40 % x 20 dp | default |
| tiles | 4, in two columns with a gap of 8 dp | half of the width x 66 dp | 12 dp |
| section title | 1 | 96 x 20 dp, 8 dp more above | default |
| lines of the description | 4 | 100 %, 95 %, 100 % and 60 % x 16 dp | default |

TalkBack reads one text for the whole Summary tab, "Loading the visual novel", and none of the blocks.

## Data and API
- One request: `POST /vn` with the filter `["id","=","v4"]`, one result and the six field sets of `VN_DETAILS` (`API-CLI-8`). It does not change. `popularity` stays out of the field sets.
- Two sources, never mixed. The public data of the VN come from `VnDetailsRepository`: `observeDetails` gives the stored copy, and `RefreshVnDetailsUseCase` brings it up to date. The entry of the user comes from `VnListRepository`: `observeEntry`, `observeLabels` and `syncState`, all local. Nothing is written to VNDB.
- Cache: the table of lot L3. The Repository compares the time of the fetch with the injected `Clock`. The ceiling of 100 VNs does not change.
- The images come from the addresses that VNDB gives, through `:core:media`.

| Failure of `refreshDetails` | Title | Reported |
|---|---|---|
| `NetworkException.Offline` | `vndetails_offline_title`, `isOffline` true | no |
| `NetworkException.RateLimited` | `vndetails_rate_limited_title` | no |
| `NetworkException.Server` | `vndetails_server_title` | no |
| `VnNotFoundException` | none: the status is `NotFound` | no |
| any other `Exception` except `CancellationException` | `vndetails_unexpected_title` | given to `ErrorReporter.capture`, which filters (`ARCH-STATE-20`) |

The message is `vndetails_outdated_message` with a copy, `vndetails_offline_message` without a copy when `isOffline`, `vndetails_failed_message` without a copy otherwise.

## Specification
### The refresh of the details
In `VnDetailsRepository`; the two other sections follow the same code with their own section and pages:
```
observeDetails(id) = local.observeDetails(id).flowOn(dispatchers.io)

refreshDetails(id, maxAgeSeconds):  withContext(dispatchers.io)
    if (isFresh(id, Details, maxAgeSeconds)) return
    val details = fetchDetails(id) ?: throw VnNotFoundException(id)
    local.writeDetails(id, details)

isFresh(id, section, maxAgeSeconds):
    val fetchedAt = try { local.fetchedAt(id, section) }
        catch (corrupt: CorruptDetailsCacheException) { errorReporter.capture(corrupt); local.discard(id, section); null }
        ?: return false
    local.touch(id)
    return clock.epochSecond() - fetchedAt.epochSecond in 0 until maxAgeSeconds
```
In `VnDetailsDatabaseDataSource`, `observeDetails` maps `dao.observeBlob` with the checks and the decoding of the former `readDetails`, gives null for a corrupt body, and ends with `distinctUntilChanged()`: a write to the row of another VN runs the query again, and emits nothing.
- An age of exactly `maxAgeSeconds` is too old, and so is a negative age, after the clock of the device was moved back. With 0, no age is fresh.
- `touch` runs for every copy that can be read, also when it is too old: a page opened offline stays among the recent ones. It writes to the table of the accesses only, so it does not run the query of the flow again.
- A corrupt row is reported once, by the refresh that each opening makes. The flow stays silent about it, and the refresh then asks VNDB.

### The load
The private data of the ViewModel, one `MutableStateFlow` each: `isMissing: Boolean` (false), `loading: Boolean` (false), `refreshing: Boolean` (false), `failure: DetailsFailure?` (null), `message: VnDetailsMessageUiState?` (null), `sharedImage: String?` (null). `DetailsFailure` is a private enum: `Offline`, `RateLimited`, `Server`, `Unexpected`. The details are not copied in one of them: `stored` is the flow of the Repository.
```
private data class StoredDetails(val details: VnDetails?)

/** Null until the database has answered. */
stored: StateFlow<StoredDetails?> =
    detailsRepository.observeDetails(key.id).map(::keepLast)
        .stateIn(viewModelScope + exceptionHandler, WhileSubscribed(STOP_TIMEOUT_MS), null)

/** A logout and the ceiling erase the row of a page that is open: the page keeps what it shows. */
keepLast(details) = StoredDetails(details ?: stored.value?.details)

init: load(isManual = false)
onRefresh(): load(isManual = true)

load(isManual):
    if (!loading.compareAndSet(false, true)) return
    val showsIndicator = isManual && stored.value?.details != null
    refreshing.update { showsIndicator }
    viewModelScope.launch(exceptionHandler + dispatchers.io) {
        val indicator = if (showsIndicator) launch { delay(REFRESH_INDICATOR_MIN) } else null
        try {
            failure.update { null }
            isMissing.update { false }
            refreshVnDetails(key.id, force = isManual)
        } catch (e: CancellationException) { throw e }
        catch (e: VnNotFoundException) { isMissing.update { true } }
        catch (e: Exception) {
            failure.update { failureOf(e) }
            errorReporter.capture(e)
        } finally {
            withContext(NonCancellable) { indicator?.join() }
            refreshing.update { false }
            loading.update { false }
        }
    }
```
The result of a refresh arrives through `stored` only. A VN that VNDB no longer returns shows "Visual novel not found" even when a copy exists; the copy stays in the table until the ceiling removes it. A request made without a shown content, by a pull or by "Retry", goes back to the shimmer, so the pull indicator is for a shown content only. `indicator` is a child of the coroutine: when the ViewModel is cleared, it is cancelled and `join` returns.

### The coroutines
| Coroutine | Scope | Context and dispatcher | Failure |
|---|---|---|---|
| `load` | `viewModelScope` | `exceptionHandler + dispatchers.io` | UI state, then `ErrorReporter`; an exception of the `finally` goes to the handler |
| `onSaveImage`, `onShareImage` | `viewModelScope` | `exceptionHandler + dispatchers.io` | the message, then `ErrorReporter`, which ignores `ImageExportException` |
| `stored`, `uiState` | `stateIn(viewModelScope + exceptionHandler, WhileSubscribed(STOP_TIMEOUT_MS))` | `flowOn(dispatchers.io)` | the handler |
| `DownloadImageUseCase`, `ShareImageUseCase` | the caller | `withContext(dispatchers.io)` | thrown to the caller |
| fling, double tap | `rememberCoroutineScope()` of `zoomGestures` | the main thread, for the animation | none is expected |
| scroll of the tabs and of the carousel | `rememberCoroutineScope()` of `VnDetailsScreen` | the main thread | none is expected |

`exceptionHandler` is built as in `VnListViewModel`.

### The flows of the ViewModel
```
display = preferences.distinctUntilChangedBy { Triple(titlesLanguage, sexualLevel, violenceLevel) }
page    = combine(stored, display) { stored, preferences ->
              PageState(isRead = stored != null, content = stored?.details?.let { pageOf(key.id, it, preferences) })
          }
panel   = combine(session, observeEntry(key.id), observeLabels(), syncState.map { it.lastSyncedAt != null }.distinctUntilChanged(), ::panelOf)
request = combine(loading, refreshing, failure, isMissing, ::RequestState)
events  = combine(message, sharedImage, ::EventState)
uiState = combine(page, panel, request, events) { ... }
```
`page` and `panel` are the intermediate flows that hold the formatting (`ARCH-STATE-21`): a change of `request` prepares no text again. `panel` starts with null through `onStart { emit(null) }`, so a slow read of the list never holds the page back.

| `status` | Condition, in this order |
|---|---|
| `NotFound` | `isMissing` |
| `Content` | `page.content` is not null |
| `Failed` | `failure` is not null and `page.isRead`: the error never flashes before a copy that the database is about to give |
| `Loading` | otherwise |

`isRefreshing` is `refreshing` and `isUpdating` is `loading && !refreshing`; both are false unless the status is `Content`. While the copy is read at the opening, `loading` is true and the status is `Loading`: `isUpdating` starts with the content. `images` and `summary` are empty and null unless the status is `Content`. The initial value is `VnDetailsUiState(VnDetailsStatus.Loading)`.

The images: the cover when `image?.url` is not null, then each screenshot whose `url` is not null, in the order of VNDB. The file name is `<VN id>-<position from 1>.jpg`, for example `v17-1.jpg`. The aspect ratio is `size.width / size.height`, or 2 / 3 for a cover and 16 / 9 for a screenshot when the size is null or has a 0. `isHidden` is `preferences.blursImage(sexual, violence)`. The description is "Cover" or "Screenshot n", n counted from 1 over the screenshots that are shown.

### The texts of the Summary
| Text | Rule |
|---|---|
| Title | `displayTitles.original` when the preference "Language of titles" is `Original`, `displayTitles.romanized` otherwise |
| Other titles | the other one of `displayTitles`, then every `titles[].title` in the order of VNDB, without the title, without a repetition, joined with " • ". Null when none is left |
| Aliases, developers | joined with ", ". The name of a developer is `original ?: name` when the preference is `Original`, `name` otherwise. Null when the list is empty |
| Release date | `FullDate`, `YearAndMonth` and `YearOnly`: `toRaw()`, for example "2004-04-28". `Tba`: "TBA". Null and `Unrecognised`: "Unknown". Label "Released", unless the visual novel is in development or cancelled: see [the tile of the release](#the-tile-of-the-release) |
| Length | with `lengthMinutes` above 0: "45m" below 60 minutes, "2h" for a whole number of hours, "78h 14m" otherwise, and the label `summary.lengthBand.nameText()`. Without minutes above 0: the name of the category is the value, and the label is "Length". Neither, or a category outside 1 to 5: "Unknown" and "Length" |
| Votes | `hundredths = (rating * 10).roundToInt()`, shown as "8.73" (`%.2f`, `Locale.ENGLISH`). The tone is `voteTone(hundredths / 10)`, an integer division, and the fraction `rating / 100` held between 0 and 1. The label is the plural `vndetails_votes` with `formatInteger(votecount ?: 0)`. Without a rating: "–", without a level |
| Popularity | `percent = min(100, votecount / 150.0)`, null counting as 0. The text is "0%" for 0, "<1%" below 1, `percent.roundToInt()` and "%" otherwise. With the rounded number: tone `Medium` from 1 to 9, `High` from 10. Below 1, no tone. The fraction is `percent / 100` |
| Description | the [parts](#the-plain-description) of the description: a `Text` is a `UiText.Plain`, a `Spoiler` is the resource `vndetails_spoiler`, and two parts or more are a `UiText.Joined`. Null without a part |
| Links | the entries whose address starts with `https://` or `http://`, in any case, in the order of VNDB. The text is `label`, or `name`, or the host of the address, the first that is not blank. When the same text comes back, the second is followed by " 2", the third by " 3" |

An item of these lists that is blank is left out. Every text is prepared in `pageOf`, never in a composable (`ARCH-STATE-11`). The words, the units and the signs of this table are string resources (`UI-14`); "TBA" is the one of `:domain:vnformatting`. The platforms and the languages come from `toUi` of the same module.

### The tile of the release
The first tile shows the development status when `devstatus` is `InDevelopment` or `Cancelled`. `status` is "In development" or "Cancelled".

| `devstatus` | `released` | Value | Label |
|---|---|---|---|
| `Finished`, `Unrecognised` or null | any | the text of the release date | "Released" |
| `InDevelopment` or `Cancelled` | `FullDate`, `YearAndMonth`, `YearOnly` or `Tba` | the text of the release date | `status` |
| `InDevelopment` or `Cancelled` | null or `Unrecognised` | "No release date" | `status` |

The tile has no level and keeps the neutral colours in every case.

### The plain description
`ParseDescriptionUseCase` of `:domain:descriptionparser` removes the tags. Lot LP extends it, so that it keeps the formatting.
```
TAG = Regex("""\[(/?)(b|i|u|s|url|spoiler|quote|raw|code)]|\[url=[^\]]*]""", IGNORE_CASE)

parse(raw):
    out = StringBuilder(); spoilers = 0; verbatim: String? = null; position = 0
    for each match m of TAG in raw:
        if (spoilers == 0) out += raw[position until m.start]
        position = m.end
        isClosing = m.group(1) is "/"; name = m.group(2) in lower case, or "url" when the group is absent
        when:
            verbatim != null && !(isClosing && name == verbatim) -> if (spoilers == 0) out += the text of m
            name == "raw" || name == "code" -> verbatim = if (isClosing) null else name
            name == "spoiler" && !isClosing -> { if (spoilers == 0) out += HIDDEN; spoilers++ }
            name == "spoiler" -> spoilers = max(0, spoilers - 1)
            otherwise -> the tag is removed
    if (spoilers == 0) out += raw[position until the end]
    replace every run of 3 or more line breaks by 2, then trim
    return the pieces of out between the HIDDEN, each as Text, the empty ones left out, with Spoiler in the place of
           each HIDDEN
```
`HIDDEN` is the character U+E000, of the private use area. It is removed from `raw` first, and `\r\n` is replaced by `\n`. The string `vndetails_spoiler` is "(spoiler)" (`UI-14`). A `[spoiler]` that is never closed hides everything to the end. Inside `[raw]` and `[code]`, VNDB interprets no tag, so the tags stay as text. Only `[url]` takes a value: a bracket that is not one of these tags stays, for example "[Edited from …]" or "[quote=name]".

### The panel of an entry
```
panelOf(session, entry, labels, isDownloaded):
    if (session == NotConnected) return EntryPanelUi(NotLoggedIn, "Not logged in")
    kind = entry != null -> Listed; isDownloaded -> NotListed; else -> NotDownloaded
    summary = Listed: the text of the first LabelId.BuiltIn of entry.labels, or "In your list" without one
    statuses = VnListStatus.entries, wishlists = WishlistGroup.entries: label.toUi(), selected when entry.labels holds the label
    customLabels = labels whose id is a LabelId.Custom, by id, selected when entry.labels holds the id
    vote = entry?.vote?.let(::voteUi); voteNumbers = 1..10, selected when entry.vote == 10 * number
    notes = entry?.notes, null when it is blank
```
An expired session keeps the local list, so it is treated as a connected one. The labels 0, 7, 8 and 9 are not shown.

### The collapsing header
- `collapsed` = the height of the status bar + 104 dp. `expanded` = `max(min(368 dp, 0.45 x height of the pane), collapsed)`. `rangePx` = `expanded - collapsed`. In landscape on a phone the range can be 0: the header is then always collapsed, and the counter stays visible.
- `onPreScroll` with `available.y < 0`: folds by at most `-available.y` and consumes what it used. `onPostScroll` with `available.y > 0`: unfolds in the same way. Every other call consumes nothing. So the header folds before the content scrolls, and unfolds once the content is at its top.
- `header` = `expanded - foldedPx`, the bottom of the header, read in the layout phase. The capsule is placed at `header - 52 dp`, and the bottom of the counter is at `header - 64 dp`.
- The cover goes from the top of the pane to `header - 24 dp * foldedFraction`, clipped, with its fade at its bottom. The image inside it keeps the height `expanded` and is placed at `-foldedPx / 2`, so it moves at half of the speed. So the collapsed header is a strip of the image that ends in the middle of the capsule. It shows no title.
- The content passes behind the capsule, blurred. For this, the pager of the tabs is placed at `header - 48 dp`, has the height `pane - collapsed + 48 dp`, and each of its pages, in every state, has 48 dp more of top padding inside its scroll. At rest, the content starts at `header`, as if the pager started there.
- A vertical drag on the carousel or on the capsule scrolls the current tab: `Modifier.scrollable(<ScrollState of the current tab>, Orientation.Vertical, reverseDirection = true)`. The horizontal drag stays to the carousel.
- `PullToRefreshBox` is outside `Modifier.nestedScroll(header)`: the pull starts only when the header is expanded and the content at its top. Its indicator is under the status bar.
- Each tab keeps its own `ScrollState`. A change of tab does not move the header.
- The position is saved in a `rememberSaveable` value.

### The glass
The four styles, in `GlassStyle.kt`:

| `GlassStyle` | Radius | Band | Power | Shrink (layers) | Blur (shader) | Alpha of the tint | Colour of the tint |
|---|---|---|---|---|---|---|---|
| `Field` | 28 dp | 16 dp | 24 dp | 4 dp | 8 dp | 0.58 | `surfaceContainerHigh` |
| `Capsule` | 24 dp | 16 dp | 20 dp | 4 dp | 6 dp | 0.66 | `surface` |
| `Counter` | 16 dp | 10 dp | 12 dp | 2 dp | 3 dp | 0.55 | `surface`; `galleryControl` in the gallery |
| `RoundButton` | 20 dp | 12 dp | 12 dp | 2 dp | 2 dp | 0.55 | `surface`; `galleryControl` in the gallery |

`GlassCounter` has its text in `labelLarge`, on one line, with a padding of 12 x 6 dp.

`glassSource` stores its `positionInRoot()` in the backdrop with `onGloballyPositioned`, records its content in `backdrop.layer`, then draws this layer. `glass` stores its own position in the same way, and has two techniques.

From API 33, the shader. The backdrop is drawn in a layer of the size of the element, whose `RenderEffect` is a blur of `lens.blur` (`CLAMP`), then an AGSL shader. With `d` the distance to the edge, negative inside, and `n` the direction of the nearest edge:
```
t = clamp(1 + d / band, 0, 1); shift = -n * (1 - sqrt(1 - t * t)) * power
colour = the blurred image at c + shift, with 0.88 of the shift for the red and 1.12 for the blue
tint over the colour
facing = abs(dot(n, normalize(-0.5, -0.86)))
light = 0.55 * smoothstep(-1.6 dp, -0.2 dp, d) * (0.25 + 0.75 * facing) + 0.10 * t^3 * facing
colour + rim * light, cut at the rounded rectangle with an edge of 1.4 px
```
The effect is made again when the size, the style or a colour changes, not at each frame.

Below API 33, the layers, in `drawWithContent`:
```
backdrop.observe.value()                       // the reads make this element draw again when the content moves
if (size.minDimension <= 0) { drawContent(); return }
f = lens.shrink in pixels; low = the size divided by f, rounded up
small, offscreen, size low:  scale(1 / f, from the top left) { translate(backdrop.position - position) { drawLayer(backdrop.layer) } }
soft, offscreen, size low:   n = 0; for y in -1..1, for x in -1..1:
                                 n = n + 1; saveLayer(alpha = 1 / n) { translate(1.6 * x, 1.6 * y) { drawLayer(small) } }
r = min(lens.radius, size.minDimension / 2)
for i in 0 until 14:
    ring = glassRing(i, size, band, power)
    clip to the rounded rectangle at ring.inset from each edge, with the corner max(0, r - ring.inset):
        scale(ring.scaleX, ring.scaleY, from the centre) { scale(f, from the top left) { drawLayer(soft) } }
drawRoundRect(tint, corner r)
drawRoundRect(edge, stroke 1.2 dp, drawn inside the bounds, corner r - 0.6 dp)
drawContent()

glassRing(i, size, band, power):
    t = 1 - (i + 0.5) / 14
    k = if (i == 13) 0 else 1 - sqrt(1 - t * t)
    inset = band * i / 14
    scaleX = 1 / max(0.2, 1 - k * power / (size.width / 2)); scaleY = the same with the height
```
- `small` and `soft` are two `GraphicsLayer`s of the element, with `CompositingStrategy.Offscreen`. The 1.6 is in pixels of the reduced image. The nine copies with the alpha `1 / n` give their mean: this is the blur.
- In the layers, `edge` is a linear gradient of `rim` from the top left to the bottom right: alpha 0.75 at 0, 0.15 at 0.45, 0.15 at 0.6, 0.6 at 1.
- The glass takes no touch and has no semantics: they are those of its element.
- A glass element is a sibling drawn after its source, never a descendant of it: the layer would draw itself.
- What moves the source is read by `observeContent`. On API 26 and 37 the glass also followed a scroll without this read (P6 of [references](references.md#prototypes-and-measurements)), but an earlier prototype kept an old image on API 26, so the read is required.

### The zoom
With `content` the size of the image at the scale 1, fitted in the container by `aspectRatio`, and `bound(s) = max(0, (content * s - container) / 2)` on each axis:
- `transform(centroid, pan, zoom)`: the new scale is `scale * zoom` held between 1 and 5. The point of the image under the centroid stays under it, then `pan` is added, then each axis of the offset is held between `-bound` and `+bound`. An axis on which the image is smaller than the container stays centred.
- A drag moves the image only when it is zoomed or when two fingers are down, after the touch slop. The slop is passed by the sum of the pans, or by `abs(1 - product of the zooms) * 200` pixels. Before that, no event is consumed, so the pager keeps its swipe.
- At the end of a gesture on a zoomed image, the image goes on with the velocity of the drag: one `Animatable` per axis, `updateBounds(-bound, +bound)`, `animateDecay(velocity, splineBasedDecay)`. A new touch stops it.
- A double tap goes from 1 to 2.5, from 2.5 to 5, from 5 to 1, in 250 ms, around the tapped point, inside the bounds. From another scale it goes to the next higher of these steps, with a tolerance of 0.01. Two double taps zoom, the third resets.
- A change of the size of the container, for example a rotation, calls `transform` with no movement, which brings the offset back inside the new bounds.
- `zoomed` is a `graphicsLayer` with the scale and the translation.

### The original file of an image
```
DownloadImageUseCase(url, target):  withContext(dispatchers.io)
    exporting {
        val output = contentResolver.openOutputStream(target.toUri(), "wt") ?: throw IOException()
        output.use { copyOriginalImage(context, url, it) }
    }
    on a failure or a cancellation, also: DocumentsContract.deleteDocument(contentResolver, uri), whose own failure is ignored

ShareImageUseCase(url, fileName):  withContext(dispatchers.io)
    exporting {
        directory = File(cacheDir, "shared"); mkdirs()
        file = File(directory, fileName); file.outputStream().use { copyOriginalImage(context, url, it) }
        FileProvider.getUriForFile(context, context.packageName + ".files", file).toString()
    }

copyOriginalImage(context, url, output):
    val loader = SingletonImageLoader.get(context)
    if (loader.copyFromDisk(url, output)) return
    val request = ImageRequest(data = url, size 1 x 1, memoryCachePolicy DISABLED)
    val result = loader.execute(request)
    if (result is ErrorResult) throw ImageExportException(result.throwable)
    if (!loader.copyFromDisk(url, output)) throw ImageExportException(null)

copyFromDisk(url, output): diskCache?.openSnapshot(url)?.use { fileSystem.source(it.data).buffer().readAll(output.sink()) } != null

internal suspend fun <T> exporting(block: suspend () -> T): T
    an IOException, a SecurityException or an IllegalArgumentException becomes ImageExportException(cause); an ImageExportException and a CancellationException pass unchanged
```
The file is the one that VNDB serves, byte for byte: nothing is decoded and compressed again. `openSnapshot` holds the entry while it is read.

The app deletes no shared copy. The directory is in `cacheDir`, which Android empties when it needs the space and which the user can empty in the settings. The name of a file comes from the VN and the position of the image, so sharing the same image again replaces its copy.

### The share sheet
`onShareImage` calls `shareImage`, the `ShareImageUseCase`, and puts the address in `sharedImage`. `ShareImageEffect`, in the Route, is a `LaunchedEffect(uiState.sharedImage)`: when the address is not null, it calls `onImageShared()`, which sets it back to null, then `context.startActivity(Intent.createChooser(intent, null))`. The intent is `ACTION_SEND`, the type `image/jpeg`, `EXTRA_STREAM` with the address, `clipData = ClipData.newRawUri(null, uri)` and the flag `FLAG_GRANT_READ_URI_PERMISSION`. It is an action and not a message, so `MessageEffect` does not apply.

### The names of the platforms and of the languages
The codes are in `Platform.Known` of `:support:vndbmodel`. `Platforms.kt` of `:domain:vnformatting` gives each one its name, a string resource, and its family. The names are those of the enumeration of VNDB (H7 in [references](references.md#hypotheses)).

| Family | Codes and names |
|---|---|
| `Windows` | `win` Windows |
| `Apple` | `mac` Mac OS; `ios` Apple iProduct |
| `Android` | `and` Android |
| `Sony` | `ps1` PlayStation 1; `ps2` PlayStation 2; `ps3` PlayStation 3; `ps4` PlayStation 4; `ps5` PlayStation 5; `psp` PlayStation Portable; `psv` PlayStation Vita |
| `Nintendo` | `nes` Famicom; `sfc` Super Famicom; `gba` Game Boy Advance; `gbc` Game Boy Color; `nds` Nintendo DS; `n3d` Nintendo 3DS; `wii` Nintendo Wii; `wiu` Nintendo Wii U; `swi` Nintendo Switch; `sw2` Nintendo Switch 2 |
| `Microsoft` | `xb1` Xbox; `xb3` Xbox 360; `xbo` Xbox One; `xxs` Xbox X/S |
| `Other` | `lin` Linux; `web` Website; `tdo` 3DO; `bdp` Blu-ray Player; `dos` DOS; `dvd` DVD Player; `drc` Dreamcast; `fm7` FM-7; `fm8` FM-8; `fmt` FM Towns; `msx` MSX; `p88` PC-88; `p98` PC-98; `pce` PC Engine; `pcf` PC-FX; `smd` Sega Mega Drive; `scd` Sega Mega-CD; `sat` Sega Saturn; `vnd` VNDS; `x1s` Sharp X1; `x68` Sharp X68000; `mob` Other (mobile); `oth` Other |

The codes are in `Language.Known` of `:support:vndbmodel`. `Languages.kt` of `:domain:vnformatting` gives each one its name, a string resource, and the two letters of the country whose flag is shown. The flag is the emoji made of the two regional indicator symbols of these letters.

| Codes, names and countries |
|---|
| `ar` Arabic, none; `eu` Basque, none; `be` Belarusian, BY; `bg` Bulgarian, BG; `bs` Bosnian, BA; `ca` Catalan, none; `ck` Cherokee, none; `zh` Chinese, CN; `zh-Hans` Chinese (simplified), CN; `zh-Hant` Chinese (traditional), TW; `hr` Croatian, HR; `cs` Czech, CZ; `da` Danish, DK; `nl` Dutch, NL |
| `en` English, GB; `eo` Esperanto, none; `et` Estonian, EE; `fi` Finnish, FI; `fr` French, FR; `gl` Galician, none; `de` German, DE; `el` Greek, GR; `he` Hebrew, IL; `hi` Hindi, IN; `hu` Hungarian, HU; `ga` Irish, IE; `id` Indonesian, ID; `it` Italian, IT; `iu` Inuktitut, none; `ja` Japanese, JP |
| `kk` Kazakh, KZ; `ko` Korean, KR; `la` Latin, none; `lv` Latvian, LV; `lt` Lithuanian, LT; `mk` Macedonian, MK; `ms` Malay, MY; `ne` Nepali, NP; `no` Norwegian, NO; `fa` Persian, IR; `pl` Polish, PL; `pt-br` Portuguese (Brazil), BR; `pt-pt` Portuguese (Portugal), PT |
| `ro` Romanian, RO; `ru` Russian, RU; `gd` Scottish Gaelic, none; `sr` Serbian, RS; `sk` Slovak, SK; `sl` Slovene, SI; `es` Spanish, ES; `sv` Swedish, SE; `ta` Tagalog, PH; `th` Thai, TH; `tr` Turkish, TR; `uk` Ukrainian, UA; `ur` Urdu, PK; `vi` Vietnamese, VN |

The names are string resources (`UI-14`). TalkBack reads the name of a language without its flag.
