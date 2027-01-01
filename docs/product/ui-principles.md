# UI principles

Purpose: record the UI ideas kept from the previous UI, the flaws to avoid, and the cross-cutting UI rules of 5.0.0.
Status: draft for 5.0.0, last reviewed 2026-12-16

The 3.x UI (dark theme, edge-to-edge, accent `#2979FF`; 5.0.0 also has a light and a dynamic scheme, see the [overview](overview.md)) is inspiration and a behaviour reference, not a pixel specification. Do not copy it strictly when something better exists; keep the general ideas. Its screenshots, described screen by screen, are in the [UI reference](ui-reference/README.md).

## Ideas to keep
- A content-first look with the colours of the app icon: an indigo accent, lilac, navy text on cream in the light scheme and cream text on navy in the dark one (owner, 2026-12-31). The light scheme and the dynamic colours (API 31 and above) are new, and the default follows the system setting ([overview](overview.md)).
- List cards: cover on the left, readable title, a compact info line, chips for status and labels, the vote as a tile in the corner of the cover.
- A floating panel at the bottom of My VN list ("Advanced filters") and of VN details ("Edit your lists"), whose header stays visible when the panel is closed.
- VN details with a collapsing header, a swipeable tab row, a carousel (cover then screenshots) and a full-screen gallery.
- Tags as outlined chips with a colour from green to red according to accuracy.
- Platform chips coloured by platform family, languages with their flag, information tiles in the Summary tab (release date, length, votes).

## Known flaws of the previous UI to avoid
| Flaw | Rule for 5.0.0 |
|---|---|
| A card title stayed readable behind the status bar and the search bar | Insets are handled on every screen. A list that scrolls behind a bar fades under it. |
| "1 visual novels found" | Plural forms use Android plural resources, never string concatenation. |
| The list filter field took focus at launch and opened the keyboard (observed on API 26) | No automatic focus on any text field at launch. |
| Anime cards in the Relations tab | The kana API has no anime data. Relations show VN relations only. |

## Rules
| ID | Rule | Status |
|---|---|---|
| UI-1 | Edge-to-edge on every screen. Every screen handles the system bar insets itself (an earlier experiment lost taps under the status bar for lack of `statusBarsPadding`). Both system bars are fully transparent, without a scrim, with every navigation mode (owner, 2026-12-25). A screen may let its list scroll behind the status bar when it draws a fade over it, as My VN list does (owner, 2026-12-28). The page of a VN draws its cover behind the status bar, under the same fade (owner, 2026-12-29). | Decided |
| UI-2 | Two adaptive cases only: width below 600 dp and width of 600 dp or more. There is no "two columns" goal. | Decided |
| UI-3 | From 600 dp, list-detail with two panes (list pane and detail pane). Cards must stay readable inside the list pane. | Decided |
| UI-4 | Navigation: bottom bar below 600 dp, navigation rail from 600 dp. | Measured |
| UI-5 | Every long list has a fast scroller (a draggable scrollbar). | Decided |
| UI-6 | Every screen backed by a cache has pull-to-refresh, which forces the refresh of its own data (details, tabs, rankings, statistics, Explore sections). | Decided |
| UI-7 | Text screens cap their content width (the experiment gave 608 dp of usable width with a 640 dp cap, centred). A grid of cards is not a text screen and takes the whole pane. | Measured; Decided (grids: owner, 2027-01-01) |
| UI-8 | Formatting of numbers, dates and plurals, and filtering, sorting or mapping of data, are never done inside composables or previews (`ARCH-STATE-11`, `ARCH-STATE-13`), and a composable sees no type of `:data` (`ARCH-STATE-24`). See [state and ViewModels](../architecture/state-and-viewmodels.md). | Decided |
| UI-9 | Every screen has a presentable loading state. When the screen has nothing to show yet and the shape of its content is known, it is a shimmer in that shape and at that place (`ShimmerBox`, `CardPlaceholder`, or the placeholder of the component), so that nothing moves when the content arrives. Otherwise, it is `LoadingBar`: the shape is not known, or content is already shown. A pull-to-refresh keeps its own indicator (owner, 2026-12-15 and 2026-12-28, review of the pull request 215). | Decided |
| UI-10 | Accessibility (TalkBack, content descriptions, font scale, contrast): to specify in lot L16. Content descriptions of navigation items are needed from lot L1. | Open |
| UI-11 | A screen with a text field keeps its content above the keyboard with, in this order, `padding(innerPadding)`, `consumeWindowInsets(innerPadding)`, `imePadding()`, then the scroll. `AppShell` already removes the bar and the rail of the app from the insets, and `MainActivity` declares `adjustResize`, so no screen corrects the insets itself (owner, 2026-12-25). | Decided |
| UI-12 | A colour is never written directly in the code. A literal exists only as an internal primitive of `:domain:designsystem` (`iris700`), a primitive is used only by a token (`primary = iris700` in `LightColors`), and the code uses tokens. A role that Material does not have is added to the tokens of the design system. `Color.Transparent` and `Color.Unspecified` are allowed. See [ADR 0034](../decisions/0034-colour-primitives-and-tokens.md) (owner, 2026-12-29, review of the pull request 219). | Decided |
| UI-13 | An element that floats over content that scrolls or over an image, and that is not a bar or a panel, is in glass: a search field, a capsule of tabs, a round button, a counter. It uses `glassSurface` with a `GlassStyle`, or a shared component that does, never its own blur. The status bar keeps its fade and the panels stay opaque (`FloatingPanel`, bottom bar, rail). An element with nothing behind it is not in glass. See [ADR 0037](../decisions/0037-shared-glass-for-floating-elements.md) (owner, 2026-12-29, review of the pull request 223). | Decided |
| UI-14 | Every text that the app writes is in a `strings.xml`: labels, names of VNDB such as the platforms, units, separators and signs for "no value". Kotlin holds no text of the UI, except a formatted number, a text that comes from VNDB or from the user, and the values of a preview. See [ADR 0038](../decisions/0038-typed-vndb-values-and-one-formatting-module.md) (owner, 2026-12-30, review of the pull request 226). | Decided |
| UI-15 | When a content is on the screen, a failure shows an error banner above it and the content stays. An error screen is only for a screen that had no content. Both have a "Retry" button. The technical side is `ARCH-STATE-25` in [state and ViewModels](../architecture/state-and-viewmodels.md#failures-of-a-source) (owner, 2027-01-01). | Decided |

A choice that belongs to one pane opens in `PaneSheet`, which stays in this pane ([ADR 0041](../decisions/0041-tabs-entity-pages-and-the-sheet-of-a-pane.md)).

## Colour tokens
The colours have two levels in `:domain:designsystem` (`UI-12`): the primitives (`ColorPrimitives.kt`), then the tokens, which are the schemes of Material (`ColorSchemes.kt`) and the roles that Material does not have (`ExtendedColors.kt`: the labels, whose colours are also those of the votes, the platform families, the gallery and the accuracy of a tag). A composable reads the first ones with `MaterialTheme.colorScheme` and the others with `VndbaTheme.colors`. The number of a primitive is 1000 minus ten times its tone, to the nearest ten.

The light and dark schemes are constants, derived from the seed `#2979FF` with the Material 3 tonal palette rules: the seed is hue 268.5, chroma 70.1, tone 53.4 in HCT; primary uses the seed hue and chroma, secondary chroma 16, tertiary hue + 60 and chroma 24, neutral chroma 4, neutral variant chroma 8; tones are those of the Material 3 baseline scheme. The error roles are the published Material baseline values. The values were computed once with a throwaway program that is not part of the repository, which round-trips the seed to `#2979FF`. A JVM test checks a contrast of at least 4.5 to 1 for every text pair of both schemes. Dynamic colours (API 31 and above) come from the system and are not constants. Status: Measured (contrast); Decided (token values approved by the owner from the preview screenshots, 2026-12-15).

The accuracy of a tag has five tokens, from the most accurate to the least (light, then dark): `accuracyHighest` (`green600`, `green220`), `accuracyHigh` (`lime590`, `lime200`), `accuracyMedium` (`amber600`, `amber180`), `accuracyLow` (`orange600`, `orange240`) and `accuracyLowest` (`crimson600`, `crimson320`). Four primitives are new: `orange600` `#984700`, `orange240` `#FFA25C`, `crimson600` `#B3261E` and `crimson320` `#FF7A70`. Each token needs a contrast of at least 4.5 to 1 on `surface`, in both themes, which a JVM test of lot L9 checks (colours: owner, 2026-12-31).

The header of a floating panel is `primary` with `onPrimary` in every theme (owner, 2026-12-29).

## Icon set
The icon set is closed: `AppIcon` in `:domain:designsystem` lists it, and each entry is a vector drawable of that module, in the style of Material Symbols (Apache-2.0). Entries: My VN list, Search, Explore, Settings, Back, Clear, Close, Error, Offline, Info, Visibility, VisibilityOff, Filter and Sort (owner, 2026-12-28), Minus, Plus, Download and Share (owner, 2026-12-29), and Tune (owner, 2026-12-31). The chevron of the floating panel is a drawable of `:core:ui`, not an entry. There is no icon library. A new icon is added to the enum and needs the owner's agreement. Status: Decided (owner, 2026-12-15).

## Fast scroller
The Compose libraries have no fast scroller. It is built by hand as a generic component: `FastScroller(state, indexLabel, modifier)` in `:core:ui`, delivered in lot L1 (pull request 5) and moved there in lot L7. The measurements are in the [specification of L1](../specs/L1.md#fast-scroller-results). Status: Measured, with one open point (H2).
- A caller puts it in a `Box` over the `LazyColumn` of its `LazyListState`, aligned to the end and inside the area that is clear of the system bars (the screen handles its insets, `UI-1`). It fills the height it is given. Two functions of the same name, with the same parameters, drive a grid (`LazyGridState`) and a staggered grid (`LazyStaggeredGridState`); another layout is not covered.
- The thumb follows the list. It shows while the list scrolls or is dragged, stays 1.5 s, then fades; it is shown when a list first appears; it is not shown when the list fits on the screen.
- Only the thumb (a 48 dp touch area) takes touches, and it excludes the system back gesture there while it is shown. The cards under the rest of the edge keep their touches. A faded thumb takes no touch.
- The position is the index of the first visible item plus the part of it that has scrolled out of view, divided by the number of items minus one, with both ends exact. In a grid, the part is multiplied by the number of visible items in the row of the first one. In a staggered grid, the first item is the visible one with the lowest index. It does not depend on the heights of items that are off screen, so it never moves backwards. Dragging moves the list to the item at the thumb with `scrollToItem` on every event.
- While the thumb is dragged, a bubble shows the label of the item at the thumb. The caller supplies `indexLabel`, which gives the label of an item index, or null for no bubble. It only looks up the resource of a `UiText` that the ViewModel prepared for the sort that is active, one at a time and in microseconds, so nothing is formatted in a composable (`ARCH-STATE-11`, `UI-8`).
- Accessibility: the scroller is a range from 0 to 1 at the position of the list, with the label as its state and a set-progress action that moves the list, so it is operable without touch. **The fade must be drawn, never a layer alpha**: Compose hides a node whose layer is fully transparent from accessibility services, and the node disappeared as soon as the thumb faded when it was a layer alpha (measured on the emulator). TalkBack itself was not driven: lot L16.
- H2 (frame time of a drag): on the emulator a drag costs about twice as much per frame as a plain scroll of the same list, and neither reaches 32 ms there. Emulator figures are only indicative; the owner tested on a physical device, saw no visible jank and validated the implementation as is (pull request 5).

## Open points
- The app icon artwork and licence: provided by the owner for lot L1 (Open); lot L16 produces the store image.
- None for the token values: approved by the owner on 2026-12-15 (see "Colour tokens"). The icon vectors are typed from the Material Symbols outlines (Apache-2.0); the owner accepted their provenance on the same date.
- Shape of the Explore previews: to specify in lot L14.
- Accessibility: lot L16.
- Shared transitions, the space on a narrow screen or with a large font scale, and the analysis of the whole UI: lot [L20](../process/lots.md#l20---ui-and-ux-optimisations).
