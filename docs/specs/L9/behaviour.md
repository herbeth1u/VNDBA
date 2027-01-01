# Lot L9 - Behaviour
Purpose: state what the tabs of a visual novel, the page of a character and the page of a release do, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2027-01-01

## Behaviour
Each image shows the light theme, then the dark theme. The image of a tab shows its content alone, without the header, the capsule and the panel of the page. The covers and the portraits are drawings, and the glass of the round buttons is drawn as a plain translucent disc. An image whose name ends with `-large` shows a whole window of 1280 x 800 dp, and one that ends with `-extra-large` a window of 1920 x 1080 dp, the light theme above the dark one. Where an image and this text differ, the text wins.

### The page and its seven tabs
The page of lot L8 keeps its header, its gallery and its panel. The pager has seven tabs, in the order of `VnDetailsTab`: Summary, Tags, Relations, Characters, Releases, Covers, Staff. `VnDetailsKey.tab` is the tab shown first. After that the pager owns the position: `rememberPagerState` is saveable, so the tab comes back after a rotation, after a page opened over this one, and after the system has ended the process. `tab` is then no longer read.

Three things are added over the content:
1. The round button "Page options", `RoundIconButton(AppIcon.Tune, …)`, in glass as the back button (`UI-13`: it floats over the cover and the page). Its target ends 4 dp from the end edge and starts 4 dp under the status bar. It is shown on every tab, in every state except `NotFound`, and with the same content everywhere.
2. [The sheet "Page options"](#the-sheet-page-options) and [the sheet "Release options"](#the-sheet-release-options), not in glass, because they are panels (`UI-13`).
3. The fast scroller (`UI-5`), on the tabs Relations, Characters, Releases, Covers and Staff, between the capsule and the header of the panel. Its bubble shows the year on Releases and Covers ("TBA", or "?" without a date), and the title of the section of the item on the three others. Tags has no fast scroller: its list has six items at most.

The layouts, each one with 12 dp of padding on the sides, 8 dp between the items, `CAPSULE_HEIGHT + 8.dp` above and `sizes.covered + 16.dp` below:

| Tab | Layout | Columns | Width |
|---|---|---|---|
| Summary | the one of lot L8 | one | at most 640 dp, centred (`UI-7`) |
| Tags | `LazyColumn` | one | at most 640 dp, centred: its chips are read as a text |
| Relations, Characters, Releases | `LazyVerticalGrid` | `GridCells.Adaptive(320.dp * fontScale)` | the whole pane |
| Staff | `LazyVerticalStaggeredGrid`, because the cards of the roles have very different heights | `StaggeredGridCells.Adaptive(320.dp * fontScale)` | the whole pane |
| Covers | `LazyVerticalStaggeredGrid` | `StaggeredGridCells.Adaptive(136.dp)` | the whole pane |

The columns follow the width of the pane and not the one of the window (`ARCH-NAV-9`). A phone has one column of cards and two of covers; the detail pane of a window of 1280 dp has two and five; the one of a window of 1920 dp has four and ten. The banner, the line, the header of a section and the empty state take the whole width of the grid. The cards of a row of a `LazyVerticalGrid` keep their own height, aligned to the top.

`key` is the identifier of the item, with the prefix of its kind, and `contentType` is an enum of the layouts, `TabContentType { Banner, Line, Header, Chips, Card, Placeholder }` (`ARCH-STATE-23`).

A tab shows, in this order: the banner of a failure, its line, its content. `StatusBanner` is the one of Summary.

### The sections
A section has a `SectionHeader`: 48 dp high at least, the title in `titleMedium`, `primary`, the count in `bodyMedium`, `onSurfaceVariant`, after a gap of 8 dp, and a chevron of 24 dp at the end, the drawable `ui_ic_expand_more` of `:core:ui` (not an entry of `AppIcon`, as for the floating panel), turned by 180° when the section is open. `detail` is a second line in `bodySmall`, `onSurfaceVariant`. The whole row is the button. TalkBack reads a heading, with the state "Expanded" or "Collapsed".

The open sections are UI state: one `rememberSaveable` map from the id of the section to a boolean, which holds only the sections that the user has touched. The others follow `isOpenAtFirst`. They come back to it when the page is left.

### The sheet "Page options"
| On the page | With two panes |
|---|---|
| ![The sheet](images/page-options.png) | ![The sheet in the detail pane](images/page-options-two-panes.png) |

![The sheet at the font scale 2](images/page-options-font-scale-2.png)

It is the same on the page of a visual novel, of a character and of a release. It opens with the round button, and with "Change" or the whole line of Tags, Characters, Staff and the page of a character. Title "Page options", `titleLarge`, a heading. Then three groups, 16 dp apart, each one with its name in `bodyLarge`, its text in `bodySmall`, `onSurfaceVariant`, and its levels:

| Group | Text | Levels |
|---|---|---|
| "Spoilers" | none | "Hide", "Minor", "Spoil me!" |
| "Sexual content" | "Images above this level are blurred. “Explicit” also shows the sexual tags and traits." | "Safe", "Suggestive", "Explicit" |
| "Violent content" | "Images above this level are blurred." | "Safe", "Violent", "Brutal" |

A group is a `LevelSlider`, the slider of the screen Preferences ([L6](../L6/behaviour.md#the-slider)), so a level is chosen in the same way on both: three stops, the thumb on the level of the page, and the labels in `labelMedium` under the slider. When the width between the side paddings is below 300 dp multiplied by the font scale, the labels no longer fit at their size: the levels are then a `PanelChipRow` of `FilterPanelChip`, 8 dp lower, with the semantics of a radio group. A level applies at once, also during a drag, and the sheet stays open.

A sheet closes with a tap on the scrim, a swipe down and Back, and it covers the panel "Edit your lists" and nothing outside the pane. `PaneSheet` is built so:
```kotlin
val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
LaunchedEffect(isOpen) { if (isOpen) state.show() else state.hide() }
if (!isOpen && !state.isVisible) return
val alpha by animateFloatAsState(if (isOpen && state.targetValue != SheetValue.Hidden) SCRIM_ALPHA else 0f)
Box(Modifier.fillMaxSize()) {
    Box(
        Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }.background(MaterialTheme.colorScheme.scrim)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss() } },
    )
    BottomSheet(
        modifier = Modifier.align(Alignment.TopCenter).padding(top = topInset),
        state = state,
        onDismissRequest = onDismiss,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp + bottomInset),
            content = content,
        )
    }
}
```
The page of a visual novel holds the sheet that is open in a `rememberSaveable` value of an enum, `OpenSheet { None, PageOptions, ReleaseOptions }`, so that a rotation keeps the sheet and two sheets are never open together. The two other pages hold a boolean.

### The levels of the page
Three levels for the whole page: spoilers, sexual content and violent content. They start at the preferences: `spoilerLevelFor(isFinished)`, `sexualLevel` and `violenceLevel` (`PREF-4`, `PREF-5`). With "Spoil me!" in the preferences, the page opens at "Spoil me!", and the slider shows this level. Each level follows the preferences until the user chooses it in the sheet: the choice then replaces it, and changes no preference.

| Level | What it decides on the page |
|---|---|
| Spoilers | the tags, the traits, the characters, the voices and the visual novels that are shown, and how the spoilers of the texts start |
| Sexual content | the images that are blurred: the header, the gallery, the cards, the portraits and the covers. The sexual tags and the sexual traits are shown at "Explicit" only |
| Violent content | the images that are blurred |

A choice is a value of `SavedStateHandle`: it survives a rotation and the end of the process, and is forgotten with the page. See [the state of the options](#the-state-of-the-options).

Tags, Characters, Staff and the page of a character have a `NoticeLine` at their top when they hold at least one spoiler or one sexual element, whatever the levels. A spoiler is an element whose own level is neither null nor 0. A false element that is not a spoiler does not count. The line: `AppIcon.VisibilityOff`, the text, "Change"; the icon is `AppIcon.Visibility` when nothing is held back.

| What is held back | Text |
|---|---|
| spoilers | "1 spoiler hidden", "34 spoilers hidden" |
| sexual elements | "1 sexual tag hidden", "12 sexual tags hidden", or "sexual traits" on the page of a character |
| both | "34 spoilers and 12 sexual tags hidden" |
| nothing | "Spoilers shown", "Sexual tags shown" or "Spoilers and sexual tags shown", with what the list holds |

An element that both levels hide counts once, as a spoiler: the two counts are never for the same element.

`NoticeLine`: `surfaceContainerHigh`, radius 12 dp, 48 dp high at least, padding 12 x 8 dp, gaps of 12 dp, the icon of 24 dp in `onSurfaceVariant`, the text in `bodyMedium`, the detail in `bodySmall`, the action in `labelLarge`, `primary`.

### Tags
| At "Hide" and "Safe" | At "Spoil me!" and "Explicit" |
|---|---|
| ![Tags](images/tags.png) | ![Tags, all shown](images/tags-all-shown.png) |

The second image shows a shortened list of another visual novel, with a false tag and the section Sexual. The sections, in this order, all open, an empty one being absent:

| Section | Content |
|---|---|
| "Genres" | the tags whose name is in `genres` of the remote configuration |
| "Popular" | the 10 best rated of the others, the sexual ones included |
| "Content" | the rest of this category, and of an unknown one |
| "Technical" | the rest of this category |
| "Sexual" | the rest of this category |

A sexual tag is shown at the level "Explicit" only, in every section. Popular picks its 10 tags before the sexual ones are hidden, so it can show fewer than 10: a tag never enters or leaves Popular because of this level. The spoilers are left out before, because the count of a section must not reveal them.

A tag is an `OutlinedTextChip`: outline of 1 dp, radius 8 dp, padding 12 x 7 dp, `labelLarge`, in a `FlowRow` with gaps of 6 dp. Its colour is the one of its accuracy, for the text and the outline:

| Rating | Token | TalkBack |
|---|---|---|
| 2.4 and above | `accuracyHighest` | "Accuracy: very high" |
| 1.8 to below 2.4 | `accuracyHigh` | "Accuracy: high" |
| 1.2 to below 1.8 | `accuracyMedium` | "Accuracy: medium" |
| 0.6 to below 1.2 | `accuracyLow` | "Accuracy: low" |
| below 0.6 | `accuracyLowest` | "Accuracy: very low" |
| null | `onSurfaceVariant` | nothing |

Only its own spoiler level hides a false tag (`lie`), as for any tag. Below "Spoil me!" it is shown like the others, without a mark. At "Spoil me!" its name is struck through, its outline is dashed (dash 4 dp, gap 3 dp), and TalkBack adds "false". The chips are not buttons: lot L19 opens the page of a tag.

### Relations
![Relations](images/relations.png)

| 1280 x 800 dp | 1920 x 1080 dp |
|---|---|
| ![Relations on a tablet](images/relations-large.png) | ![Relations on a desktop](images/relations-extra-large.png) |

One section per type, in the order of `RelationType.Known`, an unknown type last under "Other relations", all open. The cards are `VnCard`, the one of My VN list with its vote and its labels, compact when `areCardsCompact` says so for the width of a column. With two columns or more it never does, because a column has at least 320 dp multiplied by the font scale. The card of a visual novel that is not in the list, or has no label, is shown as usual, without a chip or a text in their place (Q10). "Unofficial" ends the information line of a relation that is not official. In a section, the official ones come first, then the release date, oldest first, a date that is unknown last, then the title. A tap opens the page of the visual novel over this one (`ARCH-NAV-5`).

### Characters
| Characters | In a narrow pane |
|---|---|
| ![Characters](images/characters.png) | ![Characters in a pane of 248 dp](images/characters-compact.png) |

| 1280 x 800 dp | 1920 x 1080 dp |
|---|---|
| ![Characters on a tablet](images/characters-large.png) | ![Characters on a desktop](images/characters-extra-large.png) |

One section per role, in the order Protagonist, Main, Side, Appears, an unknown or absent role last under "Other characters", with its count, all open. In a section, the characters follow their shown name, without regard to case.

A card is a `CardShell`: the portrait at the start, 80 dp wide, or 56 dp when `areCardsCompact` says so for the width of the column, the whole height, `ContentScale.Crop` aligned to the top, on `surfaceContainerHighest`, which stays plain when there is none; then a column with 12 dp of padding and gaps of 4 dp: the name in `titleMedium`, the other name in `bodyMedium`, `onSurfaceVariant`, and "Female • 13 May • Blood type A" in `bodySmall`, `onSurfaceVariant`. The card is 96 dp high at least. A tap opens the page of the character, with the visual novel as `from` and the three levels of the page.

### The page of a character
| The page | Its end |
|---|---|
| ![A character](images/character-page.png) | ![End of the page](images/character-page-end.png) |

![A character at the font scale 2](images/character-page-font-scale-2.png)

A `LazyColumn` with the padding of a tab, 16 dp on the sides, at most 640 dp wide. Over it, in glass, the round back button and the round button "Page options", placed as on the page of a visual novel, and `TopFade`. The first item starts 8 dp under these buttons. In this order, an item without a value being left out:
1. The banner of a failure.
2. The portrait, 140 x 168 dp, radius 12 dp, blurred when it is hidden, and beside it, 16 dp further, a column with gaps of 6 dp: the name (`titleLarge`, a heading), the other name (`bodyLarge`, `onSurfaceVariant`), the lines of `identity` (`bodyMedium`). When the width between the side paddings is below 300 dp multiplied by the font scale, the page is narrow: the column is then under the portrait. A tap on the portrait opens the gallery of lot L8 with this image alone: its description for TalkBack is "Portrait of <name>", and its file name is `<character>.jpg`.
3. The facts, in the order of the table below, in rows with gaps of 4 dp: the label in `bodyMedium`, `onSurfaceVariant`, 120 dp wide multiplied by the font scale, then the value in `bodyMedium`. On a narrow page, the label takes the whole width and the value is under it. TalkBack reads the label and its value together.
4. The description, `FormattedText`, whole, in `bodyMedium`. Its spoilers start shown at "Spoil me!" only.
5. The line of [the levels](#the-levels-of-the-page), which counts the traits and the visual novels that are held back.
6. The section "Traits" with its count, open. A sexual trait (`sexual` true) is shown at "Explicit" only. One block per root group of VNDB, in the order of the API: its name in `labelMedium`, `onSurfaceVariant`, then, 6 dp lower and in the order of the API too, chips in `onSurface` with an outline in `outline`. 12 dp between two blocks. A false trait follows the rule of a false tag.
7. The section "Visual novels" with its count, open: for each role, its name in `labelMedium`, `onSurfaceVariant`, then the cards, oldest first. The roles are in the order of the tab Characters. The section is absent until its cards are there.

| Fact | Value |
|---|---|
| `identity` | the sex; "Birthday 13 May"; "Blood type A" |
| "Aliases", at "Spoil me!" only | joined with ", " |
| "Voiced by" | the names without repetition, joined with ", ", a note in brackets after its name |
| "Gender" | "Man", "Woman", "Non-binary" or "Ambiguous" |
| "Age" | "17" |
| "Height", "Weight" | "160 cm", "45 kg" |
| "Measurements" | "83-57-82 cm", only with the three values |
| "Cup size" | "C" |

The sex is the apparent one, `sex[0]`. At "Spoil me!" it is the real one, `sex[1]`, when VNDB gives it. The gender follows the same rule. The aliases wait for "Spoil me!" because VNDB gives them no level, and an alias can be the secret of the story.

### Releases
| Releases | No release matches |
|---|---|
| ![Releases](images/releases.png) | ![No release](images/releases-empty.png) |

| 1280 x 800 dp | 1920 x 1080 dp |
|---|---|
| ![Releases on a tablet](images/releases-large.png) | ![Releases on a desktop](images/releases-extra-large.png) |

A flat list by date, row after row with two columns or more. Above it, always, a `NoticeLine` with `AppIcon.Filter` and "Change", which opens [the sheet "Release options"](#the-sheet-release-options): "1 release", "71 releases", or "12 of 71 releases" with the detail "English or French • Windows": the values of a group in the order of the sheet, joined with ", " and the last one with " or " ("English, French or Italian"), then the groups joined with " • ". The order is not in the detail and is not a filter. The line is absent only when VNDB has no release. An item is a `CardShell` with 12 dp of padding and gaps of 4 dp:
1. the title, `titleMedium`, 2 lines at most;
2. "28 April 2004 • All ages • Key", `bodySmall`, `onSurfaceVariant`: the date, the age, the publishers, or the developers without a publisher;
3. 4 dp lower, a `FlowRow` with gaps of 6 dp: one `PlatformChip` per platform, one `LanguageChip` per language, one `MarkChip` per mark. The marks, in this order: "Unofficial", "Partial" or "Trial", "Patch", "Freeware".

A tap opens the page of the release, with the visual novel as `from` and the three levels of the page. When no release matches, the line stays with "0 of 71 releases", and under it `EmptyState` with `AppIcon.Filter`, "No release found", "No release of this visual novel matches the filters." and the button "Change the filters", which opens the sheet.

### The sheet "Release options"
![The sheet of the releases](images/release-filters.png)

It opens from the line of Releases and from "Change the filters", so its filters are always those of releases that are loaded. Title "Release options", `titleLarge`, a heading, then, with `PanelGroupTitle`, `PanelChipRow` and `FilterPanelChip`:
1. "Order": "Oldest first", selected at first, and "Newest first".
2. "Language": "All (71)", then the languages of the releases by name, with their flag and their count, "🇬🇧 English (18)".
3. "Platform": "All (71)", then the platforms in the order of `Platform.Known`, with their count.

More than one value can be selected in a group. A release matches with at least one value of each group that has a selection. "All" is selected when nothing else is, and a tap on it empties the group. The count of a value, and the one of "All", take the selection of the other group into account, not the one of their own group: with "English" selected, the platforms start with "All (18)". A selected value that no release has keeps its chip, with "(0)". The selection starts with the two [preferences](#the-preferences), is kept and forgotten as [the levels](#the-levels-of-the-page) are, and changes no preference. The brackets are there because a name can end with a digit ("PlayStation 4 (4)").

### The page of a release
| The page | Its end |
|---|---|
| ![A release](images/release-page.png) | ![End of the page](images/release-page-end.png) |

![A release at the font scale 2](images/release-page-font-scale-2.png)

The layout of the page of a character, with its two buttons, its sheet and its fade. In this order, an item without a value being left out:
1. The banner of a failure.
2. The images, in a `LazyRow` that goes from edge to edge of the page, with a content padding of 16 dp on the sides and gaps of 8 dp: 200 dp high, their own ratio, radius 12 dp, blurred when they are hidden, and their type under them in `bodySmall`, `onSurfaceVariant`. A tap opens the gallery of lot L8 on this image. Its description for TalkBack is its type, its file name is `<release>-<n>.jpg`, `n` from 1, and its ratio without a size is 2:3. An image without a `url` is left out.
3. The title (`titleLarge`, a heading), then the other title (`bodyLarge`, `onSurfaceVariant`).
4. The chips of a release, in the order of the list. A machine translation says so: "English (machine translation)".
5. The facts, with the rows of a character, in the order of the table below.
6. The notes, `FormattedText`, `bodyMedium`. Their spoilers start shown at "Spoil me!" only.
7. The section "Visual novels" with its count, open, with `VnCard`.
8. The section "Links" with its count, open, with the buttons of "External links" of Summary.

| Fact | Value |
|---|---|
| "Released" | the full date |
| "Titles" | the titles of the languages that differ from the two above, without repetition, one per line |
| "Age rating" | "All ages" for 0, otherwise "18+" |
| "Erotic content" | "No"; "Yes"; "Yes, censored" when `uncensored` is false; "Yes, uncensored" when it is true |
| "Developer", "Publisher" | the names, joined with ", " |
| "Medium" | "3 DVDs", joined with ", ". A quantity that is absent or below 1 is 1. "Internet download", "Download card" and "Other" have no number |
| "Voiced" | "Not voiced", "Only ero scenes voiced", "Partially voiced" or "Fully voiced" |
| "Resolution" | "1920x1080" |
| "Engine", "Catalog number", "Barcode" | the text of VNDB |

### Covers
![Covers](images/covers.png)

| 1280 x 800 dp | 1920 x 1080 dp |
|---|---|
| ![Covers on a tablet](images/covers-large.png) | ![Covers on a desktop](images/covers-extra-large.png) |

An item is a `CardShell`: the cover without a margin at the top, the start and the end, in its own ratio, then a caption with a padding of 12 x 8 dp: the date of the release in `labelMedium`, and "🇯🇵 Windows" in `bodySmall`, `onSurfaceVariant`, 2 lines at most. A cover that is hidden is blurred. A tap opens the gallery on this cover, with the covers as its images. The options of the releases do not apply here. Without a cover: `EmptyState`, "No cover".

### Staff
![Staff](images/staff.png)

| 1280 x 800 dp | 1920 x 1080 dp |
|---|---|
| ![Staff on a tablet](images/staff-large.png) | ![Staff on a desktop](images/staff-extra-large.png) |

1. "Original edition": the entries without an edition. One `CardShell` per role, in the order of `StaffRole.Known`, an unknown role last: padding 12 dp, gaps of 8 dp, the role in `labelMedium`, `onSurfaceVariant`, then each person in `bodyLarge` with their note in `bodySmall`, `onSurfaceVariant`, in the order of their shown name, without regard to case.
2. "Voice actors": one `CardShell` per entry. The portrait of the character, 56 x 64 dp, at the start edge, then the name of the character in `bodyLarge` and "Voiced by Nakamura Takumi" in `bodySmall`, with a padding of 12 x 8 dp. A note is in brackets after the name. A tap opens the page of the character.
3. One section per edition, in the order of the API, closed. Its title is the name of the edition, otherwise its language, otherwise "Edition". Its detail is "English • Official" or "English • Unofficial".

The two first sections are open. The count of a section is its number of distinct people. The names are not buttons: lot L18 opens the page of a person.

### The preferences
| Preferences | The sheet of the languages | The sheet of the platforms |
|---|---|---|
| ![Preferences](images/preferences.png) | ![Default languages](images/preferences-languages.png) | ![Default platforms](images/preferences-platforms.png) |

One section of the screen Preferences, "Releases", after "Images" and before "My VN list", with two rows, "Default languages" and "Default platforms". The second line of a row is the names joined with ", ", or "All languages" and "All platforms".

The text of the section "Images" says what "Explicit" does now: "Images above these levels are blurred. “Explicit” also shows the sexual tags and traits". It replaces the one of lot L6.

A row opens a `PaneSheet` over the screen: the title of the row in `titleLarge`, with the `TextButton` "Clear" at the end when a value is selected; the line "Releases in any of these", or "None selected: every release is shown", in `bodyMedium`, `onSurfaceVariant`; then one `FilterPanelChip` per value. The languages are in the order of their names, the platforms in the one of `Platform.Known`. Each tap is stored at once.

### The addresses
Both forms of each address, with and without a final `/`, and any query. An unknown fragment is ignored.

| Address | Opens in the app |
|---|---|
| `/v<id>`, with or without `#main`, `/v<id>/scr`, `/v<id>#screenshots` | `VnDetailsKey(id)`, on Summary: the screenshots are in its header |
| `/v<id>/tags`, with or without `#tags` | the tab Tags |
| `/v<id>/rg` | the tab Relations |
| `/v<id>/chars`, with or without `#chars` | the tab Characters |
| `/v<id>/releases` | the tab Releases |
| `/v<id>/cv`, with or without `#cv` | the tab Covers |
| `/v<id>/staff`, `/v<id>#staff` | the tab Staff |
| `/c<id>` | `CharacterKey(id)` |
| `/r<id>` | `ReleaseKey(id)` |
| `/s<id>` | not in the app: lot L18 makes the page of a person |

A link inside a text goes through the same table (`ARCH-NAV-15`). A link to another tab of the visual novel that is shown opens a new page over it, because its key is another one. For a link from outside, Back and Up leave as lot LP says ([contracts of lot LP](../LP/contracts.md#4-the-deep-links-app)): `NavigationState.atLink` accepts any key.

### The strings
The prefix of a name says its module: `vndetails_` is `:feature:vndetails`, `character_` is `:feature:character`, `release_` is `:feature:release`, `ds_` is `:domain:designsystem`, `vnformatting_` is `:domain:vnformatting` and `preferences_` is `:feature:preferences`. The five strings `vndetails_not_available_*` and `vndetails_not_available_title` are deleted. The strings of the gallery and of the failures of lot L8 keep their text and take the prefix of their new module.

| Name | English text |
|---|---|
| `vndetails_tab_covers` | Covers |
| `ds_options`, `ds_change` | Page options; Change |
| `ds_spoilers`, `ds_spoilers_hide`, `ds_spoilers_minor`, `ds_spoilers_all` | Spoilers; Hide; Minor; Spoil me! |
| `ds_sexual`, `ds_sexual_hint`, `ds_violence`, `ds_violence_hint` | Sexual content; Violent content, with the two texts of [the sheet](#the-sheet-page-options) |
| `ds_level_safe`, `ds_sexual_suggestive`, `ds_sexual_explicit`, `ds_violence_violent`, `ds_violence_brutal` | Safe; Suggestive; Explicit; Violent; Brutal |
| `vnformatting_spoilers`, `vnformatting_sexual_tags`, `vnformatting_sexual_traits` (plurals) | one: `%1$s` spoiler; `%1$s` sexual tag; `%1$s` sexual trait. other: `%1$s` spoilers; `%1$s` sexual tags; `%1$s` sexual traits |
| `vnformatting_hidden`, `vnformatting_hidden_both` | `%1$s` hidden; `%1$s` and `%2$s` hidden |
| `vnformatting_spoilers_shown`, `vnformatting_sexual_tags_shown`, `vnformatting_sexual_traits_shown` | Spoilers shown; Sexual tags shown; Sexual traits shown |
| `vnformatting_both_tags_shown`, `vnformatting_both_traits_shown` | Spoilers and sexual tags shown; Spoilers and sexual traits shown |
| `vndetails_tags_genres`, `vndetails_tags_popular`, `vndetails_tags_content`, `vndetails_tags_technical`, `vndetails_tags_sexual` | Genres; Popular; Content; Technical; Sexual |
| `vndetails_accuracy_highest`, `vndetails_accuracy_high`, `vndetails_accuracy_medium`, `vndetails_accuracy_low`, `vndetails_accuracy_lowest` | Accuracy: very high; Accuracy: high; Accuracy: medium; Accuracy: low; Accuracy: very low |
| `ds_false` | false |
| `vndetails_relation_seq`, `vndetails_relation_preq`, `vndetails_relation_set`, `vndetails_relation_alt`, `vndetails_relation_char` | Sequel; Prequel; Same setting; Alternative version; Shares characters |
| `vndetails_relation_side`, `vndetails_relation_par`, `vndetails_relation_ser`, `vndetails_relation_fan`, `vndetails_relation_orig`, `vndetails_relation_other` | Side story; Parent story; Same series; Fandisc; Original game; Other relations |
| `vnformatting_unofficial`, `vndetails_official` | Unofficial; Official |
| `vndetails_characters_main`, `vndetails_characters_primary`, `vndetails_characters_side`, `vndetails_characters_appears`, `vndetails_characters_other` | plurals on the count. one: Protagonist; Main character; Side character; Makes an appearance; Other character. other: Protagonists; Main characters; Side characters; Make an appearance; Other characters |
| `character_role_main`, `character_role_primary`, `character_role_side`, `character_role_appears`, `character_role_other` | Protagonist; Main character; Side character; Makes an appearance; Other role |
| `vnformatting_sex_m`, `vnformatting_sex_f`, `vnformatting_sex_b`, `vnformatting_sex_n` | Male; Female; Both; Sexless |
| `vnformatting_blood_type` | Blood type `%1$s` |
| `character_gender_m`, `character_gender_f`, `character_gender_o`, `character_gender_a` | Man; Woman; Non-binary; Ambiguous |
| `character_birthday`, `character_portrait` | Birthday `%1$s`; Portrait of `%1$s` |
| `character_fact_aliases`, `character_fact_voiced_by`, `character_fact_gender`, `character_fact_age`, `character_fact_height`, `character_fact_weight`, `character_fact_measurements`, `character_fact_cup` | Aliases; Voiced by; Gender; Age; Height; Weight; Measurements; Cup size |
| `character_centimetres`, `character_kilograms`, `character_measurements` | `%1$s` cm; `%1$s` kg; `%1$s-%2$s-%3$s` cm |
| `vnformatting_with_note` | `%1$s (%2$s)` |
| `character_traits`, `ds_visual_novels` | Traits; Visual novels |
| `vndetails_releases_count` (plurals), `vndetails_releases_filtered` (plurals on the total) | one: `%1$s` release; other: `%1$s` releases. one: `%1$s` of `%2$s` release; other: `%1$s` of `%2$s` releases |
| `vndetails_release_options`, `vndetails_order`, `vndetails_oldest_first`, `vndetails_newest_first` | Release options; Order; Oldest first; Newest first |
| `vndetails_language`, `vndetails_platform`, `vndetails_all`, `vndetails_option_count` | Language; Platform; All; `%1$s (%2$s)` |
| `vnformatting_mark_partial`, `vnformatting_mark_trial`, `vnformatting_mark_patch`, `vnformatting_mark_freeware`, `vnformatting_machine_translation` | Partial; Trial; Patch; Freeware; `%1$s` (machine translation) |
| `vnformatting_all_ages`, `vnformatting_age` | All ages; `%1$s+` |
| `release_fact_released`, `release_fact_titles`, `release_fact_age_rating`, `release_fact_ero`, `release_fact_developer`, `release_fact_publisher`, `release_fact_medium` | Released; Titles; Age rating; Erotic content; Developer; Publisher; Medium |
| `release_fact_voiced`, `release_fact_resolution`, `release_fact_engine`, `release_fact_catalog`, `release_fact_gtin` | Voiced; Resolution; Engine; Catalog number; Barcode |
| `release_ero_no`, `release_ero_yes`, `release_ero_censored`, `release_ero_uncensored` | No; Yes; Yes, censored; Yes, uncensored |
| `release_voiced_1`, `release_voiced_2`, `release_voiced_3`, `release_voiced_4` | Not voiced; Only ero scenes voiced; Partially voiced; Fully voiced |
| `release_medium_<code>` (plurals), each form starting with `%1$s` and a space | blr Blu-ray disc, Blu-ray discs; mrt Cartridge, Cartridges; cas Cassette tape, Cassette tapes; cd CD, CDs; dvd DVD, DVDs; flp Floppy, Floppies; gdr GD-ROM, GD-ROMs; mem Memory card, Memory cards; nod Nintendo Optical Disc, Nintendo Optical Discs; umd UMD, UMDs |
| `release_medium_dc`, `release_medium_in`, `release_medium_otc` | Download card; Internet download; Other |
| `vndetails_or` | `%1$s or %2$s` |
| `release_image_front`, `release_image_back`, `release_image_contents`, `release_image_side`, `release_image_media`, `release_image_digital`, `release_image_other` | Front; Back; Contents; Side; Media; Digital; Image |
| `release_links` | Links |
| `vndetails_staff_original`, `vndetails_staff_voices`, `vndetails_staff_edition`, `vndetails_voiced_by` | Original edition; Voice actors; Edition; Voiced by `%1$s` |
| `vndetails_staff_<code>`, one for each code of `StaffRole.Known`, and `vndetails_staff_other` | scenario Scenario; director Director; chardesign Character design; art Artist; music Composer; songs Vocals; translator Translator; editor Editor; qa Quality assurance; staff Staff; other Other role |
| `vndetails_no_tags_title`, `vndetails_no_tags_message` | No tag; VNDB has no tag for this visual novel. |
| `vndetails_no_relations_title`, `vndetails_no_relations_message` | No relation; VNDB has no relation for this visual novel. |
| `vndetails_no_characters_title`, `vndetails_no_characters_message` | No character; VNDB has no character for this visual novel. |
| `vndetails_no_releases_title`, `vndetails_no_releases_message` | No release; VNDB has no release for this visual novel. |
| `vndetails_no_covers_title`, `vndetails_no_covers_message` | No cover; VNDB has no cover for the releases of this visual novel. |
| `vndetails_no_staff_title`, `vndetails_no_staff_message` | No staff; VNDB has no staff for this visual novel. |
| `vndetails_no_match_title`, `vndetails_no_match_message`, `vndetails_no_match_action` | No release found; No release of this visual novel matches the filters.; Change the filters |
| `vndetails_all_hidden_message` | Everything here is hidden by the options of this page. |
| `vndetails_part_offline_message`, `vndetails_part_failed_message` | This part is not saved on this device. Connect to the internet to load it.; This part is not saved on this device. Try again later. |
| `vnformatting_vn_offline_message`, `vnformatting_vn_failed_message` | This visual novel is not saved on this device. Connect to the internet to load it.; This visual novel is not saved on this device. Try again later. |
| `vnformatting_character_offline_message`, `vnformatting_character_failed_message` | This character is not saved on this device. Connect to the internet to load it.; This character is not saved on this device. Try again later. |
| `vnformatting_release_offline_message`, `vnformatting_release_failed_message` | This release is not saved on this device. Connect to the internet to load it.; This release is not saved on this device. Try again later. |
| `character_not_found_title`, `character_not_found_message` | Character not found; VNDB has no character with this identifier. |
| `release_not_found_title`, `release_not_found_message` | Release not found; VNDB has no release with this identifier. |
| `ds_loading_part` | Loading |
| `preferences_section_releases`, `preferences_release_languages`, `preferences_release_platforms`, `preferences_all_languages`, `preferences_all_platforms` | Releases; Default languages; Default platforms; All languages; All platforms |
| `preferences_images_description` (changed) | the text of [the preferences](#the-preferences) |
| `preferences_clear`, `preferences_any_of_these`, `preferences_none_selected` | Clear; Releases in any of these; None selected: every release is shown |

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `releasesFreshSeconds` | 259,200 | seconds, at least 3,600 | the age from which the releases and the page of a release are asked again | remote key `vndb_releases_fresh_seconds` |
| `detailsFreshSeconds` | 86,400 | seconds, at least 3,600 | the same for the details, the characters and the page of a character | remote key of lot L8 |
| `genres` | the list of lot LT | names | the tags of the section Genres | remote key of lot LT |
| `defaultReleaseLanguages`, `defaultReleasePlatforms` | empty | codes of VNDB | the filters of a page that opens | preferences `release_languages`, `release_platforms` |
| `POPULAR_TAG_COUNT` | 10 | tags | the section Popular | constant, `TagsPresentation.kt` |
| `HIGHEST_FROM`, `HIGH_FROM`, `MEDIUM_FROM`, `LOW_FROM` | 2.4, 1.8, 1.2, 0.6 | rating of 0 to 3, inclusive lower bounds | the colour of a tag | constants, `TagsPresentation.kt` |
| `CACHE_CEILING` | 100 | rows for each kind | what each cache keeps | a constant in the DataSource of each of the three modules |
| `CARD_MIN_WIDTH` | 320 | dp, multiplied by the font scale | the columns of Relations, Characters, Releases and Staff | constant, `TabList.kt` |
| `COVER_MIN_WIDTH` | 136 | dp | the columns of Covers | constant, `CoversTab.kt` |
| `SCRIM_ALPHA` | 0.32 | alpha | the scrim of the sheet | constant, `PaneSheet.kt` |

The two ages are remote keys because they are a load on VNDB (SPEC-16). The number of popular tags and the bounds of the accuracy define what the screen means, and the owner chose them on images (Q1, Q7). The ceiling is a size on the device that costs VNDB nothing. The other values are drawing.

## States
| State | Behaviour |
|---|---|
| Loading | Shimmer while a tab or a page has nothing to show, because its shape is known (`UI-9`): see [the shimmers](#the-shimmers). `LoadingBar` under the header, as in lot L8, when the tab that is shown has content and VNDB is asked again without a pull (`updatingTabs`). On the pages of a character and of a release, the bar is at the top, under the status bar, also while their visual novels are awaited |
| Empty | `EmptyState` with `AppIcon.Info` and the two texts of the tab. When the levels hide every element, the line stays, with the title of the tab and `vndetails_all_hidden_message`. An unknown character or release: `ErrorState` with its two texts, without a button |
| Error | Without a copy of the part: `ErrorState` with the title of the failure, `vndetails_part_failed_message` and "Retry", on the tabs of this part only. With a copy: the banner of lot L8 above it. Staff without the characters: see [the voices](#the-voices) |
| Offline | The same with `OfflineState` and `vndetails_part_offline_message`. A character or a release opened from its visual novel is shown from the copy of this visual novel, without "Visual novels" and "Voiced by", under the banner |
| Read-only | No difference: nothing in this lot writes to VNDB |
| First run | The tabs work without a session. The cards then have no vote and no label |

`NotFound` shows the state of lot L8 on the seven tabs, and no part is asked.

### The empty states
![The empty states of the tabs](images/tabs-empty.png)

The titles above each state are labels of the image, and not of the app. `EmptyState` takes the place of the content, centred, without a button. On Covers, the state is also the one of a visual novel whose releases have no image. The last one is the tab Tags when the options of the page hide everything: its line opens them. The state of Releases when the filters hide everything is in [Releases](#releases).

### The shimmers
![Loading: Tags, then the page of a character](images/tab-loading.png)

`ShimmerBox`, in the layout of the tab: below, "the full width" is the one of a column. TalkBack reads `ds_loading_part` once.

| Tab or page | Blocks |
|---|---|
| Tags | 2 times: a title of 40 % x 24 dp, then 8 chips of 88 x 34 dp, radius 8 dp, in a `FlowRow` with gaps of 6 dp |
| Relations | `VnCardPlaceholder`, 4 times |
| Characters | 6 blocks of the full width x 96 dp, radius 12 dp |
| Releases | 6 blocks of the full width x 104 dp, radius 12 dp |
| Covers | 6 blocks of the width of a column, radius 12 dp, with the heights 200, 160, 180, 200, 160 and 180 dp |
| Staff | 5 blocks of the full width x 72 dp, radius 12 dp. While the voices alone are awaited, 3 of them under their title |
| Character | a portrait of 140 x 168 dp beside 3 lines of 60 % x 20 dp, then 6 lines of 100 % x 20 dp |
| Release | 2 blocks of 140 x 200 dp in a row, a title of 70 % x 28 dp, then 6 lines of 100 % x 20 dp |

## Data and API
The requests, each with at most 100 results per page (`API-CLI-8`):

| Part | Request | When |
|---|---|---|
| Details | `fetchDetails` of lot L8, with the two new fields of the relations | the page opens |
| Characters | `characterPages` | Characters or Staff is shown |
| Releases | `releasePages`, with the images | Releases or Covers is shown |
| Page of a character | `fetchCharacter` and `vnsOfCharacter`, at the same time | the page opens |
| Page of a release | `fetchRelease` and `vnsOfRelease`, at the same time | the page opens |

They follow `API-CLI-5`, which this lot amends, and `API-CLI-7`. Each data module has [its table of blobs](contracts.md#4-the-caches-one-table-of-blobs-for-each-data-module). Room stays at the version 1 (`ARCH-DATA-10`).

| Item | Before | After | Unexpected form |
|---|---|---|---|
| The rows of `vn_details_blob` and `vn_details_access` | the tables of lot L8 | three tables. The version of the database stays 1, so the data of the app of lot L8 is cleared first with `adb -s emulator-5554 shell pm clear org.vndba.app` (`ARCH-DATA-10`) | a row that cannot be read is discarded and asked again |
| The identifiers of the DTOs | `String` | `CharacterId`, `ReleaseId` | another letter throws a `SerializationException`: the request fails as `Unexpected` |
| `images.type`, `relation`, `role` | text | typed (`ARCH-DATA-18`) | the unknown value is kept |
| `release_languages`, `release_platforms` | absent | codes | an unknown code is kept, filters, and is shown as its code |

The errors are those of lot L8: `NetworkException` gives the title, and any other exception gives "This page could not be loaded".

## Specification
### The requests of the page
`VnDetailsViewModel` replaces `loading` by `running: MutableStateFlow<Set<VnDetailsPart>>` and `failure` by `failures: MutableStateFlow<Map<VnDetailsPart, DetailsFailure>>`, and adds `asked: MutableStateFlow<Set<VnDetailsPart>>` and `shownTab: MutableStateFlow<VnDetailsTab>`. Different parts are asked at the same time, and a part has one request at a time. The limits of VNDB are kept by the client of lot L2, which all the requests share.
```
partOf(tab) = Characters for Characters and Staff
              Releases for Releases and Covers
              null for Summary, Tags and Relations

init: load(Details, force = false)

onTabShown(tab):                       // LaunchedEffect(pager.settledPage)
    shownTab = tab
    part = partOf(tab) ?: return
    if isMissing: return
    isFirst = part not in asked
    asked += part
    if isFirst or part in failures: load(part, force = false)

onRefresh():                           // the pull, and "Retry" of Summary, Tags and Relations
    if refreshing: return
    parts = Details + (partOf(shownTab) if not null)
    showsIndicator = a copy of the details is shown
    refreshing = showsIndicator
    for each of parts: load(part, force = true)      // a part that is already in running keeps its request
    launch(exceptionHandler + dispatchers.io) {
        if showsIndicator: delay(REFRESH_INDICATOR_MIN)
        running.first { it holds none of parts }
        refreshing = false
    }

onRetryTab(tab): part = partOf(tab); if null onRefresh() else load(part, force = true)

load(part, force):
    if part was already in running (getAndUpdate { it + part }): return
    launch(exceptionHandler + dispatchers.io) {
        try {
            failures -= part
            if part == Details: isMissing = false
            refreshVnDetails(key.id, part, force)
        } catch (CancellationException) { throw }
        catch (VnNotFoundException)     { isMissing = true }
        catch (Exception e)             { failures += part to failureOf(e); errorReporter.capture(e) }
        finally                         { running -= part }
    }
```
So a pull always answers: it is no longer ignored because another part is loading.

Every coroutine is in `viewModelScope` with the exception handler of lot L8 and `dispatchers.io` (`ARCH-STATE-18`, `ARCH-STATE-19`). Leaving the page cancels them.

The characters and the releases are read from the database only once their part is in `asked`: `asked.map { part in it }.distinctUntilChanged().flatMapLatest { if (it) observe… else flowOf(null) }`, with the `keepLast` of lot L8. A section is `Content` with a copy, `Failed` without a copy and with a failure, `Loading` otherwise.

`updatingTabs` holds, while `refreshing` is false, every tab that shows content and has a part in `running`: Details for Summary, Tags, Relations and Staff; Characters for Characters and Staff; Releases for Releases and Covers.

Each tab has its intermediate flow (`ARCH-STATE-21`), built by pure functions in `TagsPresentation.kt`, `RelationsPresentation.kt`, `CharactersPresentation.kt`, `ReleasesPresentation.kt` and `StaffPresentation.kt`. One flow `tabs` gathers them with `combineMore`, and `uiState` combines it with those of lot L8. The flow of the releases also uses [the state of the options](#the-state-of-the-options). `display` also compares the two new preferences.

### The state of the options
In the three ViewModels, `savedStateHandle.getMutableStateFlow` takes the place of `MutableStateFlow`, and nothing else changes (`ARCH-STATE-5`, `ARCH-STATE-14`):
```kotlin
private val spoilers = savedStateHandle.getMutableStateFlow<SpoilerChoice?>("page_spoilers", null)
private val sexual = savedStateHandle.getMutableStateFlow<SexualChoice?>("page_sexual", null)
private val violence = savedStateHandle.getMutableStateFlow<ViolenceChoice?>("page_violence", null)

// VnDetailsViewModel only. The codes of VNDB.
private val isNewestFirst = savedStateHandle.getMutableStateFlow("releases_newest_first", false)
private val languages = savedStateHandle.getMutableStateFlow<Set<String>?>("releases_languages", null)
private val platforms = savedStateHandle.getMutableStateFlow<Set<String>?>("releases_platforms", null)
```
Null means that the user has chosen nothing. On the pages of a character and of a release, `isFinished` is false for the level of the preferences:
```
level    = chosen ?: the level of the key (a character or a release) ?: the one of the preferences
selected = chosen ?: the codes of the preferences            // "All" chooses the empty set
```
An enum and a `Set<String>` are saved as they are ([references](references.md#prototypes-and-measurements)). If a value needs a converter or a second copy at implementation, its flow is a plain `MutableStateFlow`, and the choice is lost with the process (owner, 2027-01-01).

The levels reach the cards and the images as preferences: `preferences.with(options)` copies the two image levels, so `blursImage` and `vnCardUi` do not change.

### The levels applied to an element
```
isShown = when spoiler:
              null         -> true
              Known        -> its value <= level.value
              Unrecognised -> level == All
isFalse = lie and level == All          // a tag or a trait; it never hides the element
isSexualShown = not sexual, or the sexual level is Explicit
                                        // sexual: the category Sexual of a tag, `sexual == true` of a trait
hiddenSpoilers = the elements where not isShown
hiddenSexual   = the elements where isShown and not isSexualShown
```
The spoilers are left out first, before any section, count or limit: a hidden spoiler never takes a place in Popular. `isFinished` is read from the entry of the visual novel, so a choice made by hand stays when the entry becomes Finished.

### The tags
```
allowed = tags.filter(isShown).sortedBy(rating descending, null last; then name)
genres  = allowed where name is in config.genres, without regard to case
rest    = allowed - genres
popular   = rest, first POPULAR_TAG_COUNT
content   = rest - popular, category not in (Sexual, Technical)
technical = rest - popular, Technical
sexual    = rest - popular, Sexual
then, in each section: keep isSexualShown
```
Below "Explicit", the section Sexual is empty, so it is absent.

### The role of a character
For the visual novel `v`, `entries` are the members of `character.vns` whose `id` is `v`. A character without an entry has no role and no spoiler.
1. `allowed` are the entries that `isShown` accepts. Without one, the character is hidden and counts for 1 in the line.
2. The role is the first of `allowed` in the order Protagonist, Main, Side, Appears, unknown.
3. On the page of a character, the same rule runs for each visual novel. One that is hidden has no card, its voices are not in "Voiced by", and it counts for 1.

### The voices
```
for each voice actor:
    character = its character in the section Characters
    if level == All, or voice.character is null: card with what the details give
    else if the characters are awaited:          voices = null, the placeholders
    else if the characters have failed, or character is absent from them:
                                                 title = the actor, no portrait, no tap
    else if character is hidden:                 no card, counts for 1
    else:                                        card
```
A card without a character has the actor as its title, and no detail. The cards follow the role of the character, then its shown name; those without a character come last.

### The covers
1. The images of every release whose type is `PackageFront` or `Digital`, and whose `vn` is null or the visual novel of the page, with a `url`.
2. In the order of the releases, oldest first. An image already met, by its `id`, or by its `url` without an `id`, is left out.
3. The languages of the caption are those of the image, or those of the release when it has none. Each one gives its flag, then come the names of the platforms of the release, joined with ", ".
4. The name of the file is `<visual novel>-cover-<n>.jpg`, `n` from 1. The description for TalkBack is the title of the release.

### The order of the releases
VNDB sorts them by date, and this order is kept: oldest first, "TBA" last. "Newest first" is the reverse. The Repository returns the pages in the order of the API.

### The pages of a character and of a release
```
ObserveCharacterPageUseCase(id, from):
    character = observeCharacter(id) ?: observeCharacters(from) find id     // null without `from`
    vns       = observeVnsOfCharacter(id)
    CharacterPage(character, vns?.visualNovels, vns?.voices or empty), null without a character

RefreshCharacterPageUseCase(id, force):
    at the same time: refreshCharacter(id, maxAge), refreshVnsOfCharacter(id, maxAge)
    when both have ended: throw the failure of the first one, otherwise the one of the second one
```
The release follows the same steps. So the page shows, in this order: its own copy; otherwise the copy of the visual novel that opened it; otherwise the shimmer. `visualNovels` is null while the request runs without a copy of them, and the section is left out after a failure. The pull gesture and the failures follow `VnDetailsViewModel` of lot L8: one refresh of the page at a time.

The cards come from `vnCardUi` with `VnListRepository.observeEntries` for the identifiers that are shown, and with the names of `observeLabels`. They start without an entry, so that a slow read of the list does not hold the page back.

### The names
With "Language of titles" on "Original", the name of a character, of a person and of a producer is `original`, or `name` without it, and the other name is the other one. Two equal names are shown once.

### The address of a link
```kotlin
private val PAGE = Regex("(?i:https?://(?:www\\.)?vndb\\.org)/([^/?#]+)(?:/([^/?#]+))?/?(?:\\?[^#]*)?(?:#(.*))?")
```
```
(entity, page, fragment) = PAGE.matchEntire(link) ?: return null
VnId.parse(entity)?.let { id ->
    tab = when (page) {
        null -> if (fragment == "staff") Staff else Summary
        "scr" -> Summary;  "tags" -> Tags;  "rg" -> Relations;  "chars" -> Characters
        "releases" -> Releases;  "cv" -> Covers;  "staff" -> Staff
        else -> return null
    }
    return VnDetailsKey(id, tab)
}
if (page != null) return null
return CharacterId.parse(entity)?.let { CharacterKey(it) } ?: ReleaseId.parse(entity)?.let { ReleaseKey(it) }
```
The alias `.VndbLinks` of the manifest gets one `<data android:pathAdvancedPattern>` for each form below, and a second one with a final `/`: `/v[1-9][0-9]{0,6}` followed by `/scr`, `/tags`, `/rg`, `/chars`, `/releases`, `/cv` and `/staff`, then `/c[1-9][0-9]{0,6}` and `/r[1-9][0-9]{0,6}`. That is 18 new lines.
