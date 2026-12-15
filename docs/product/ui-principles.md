# UI principles

Purpose: record the UI ideas kept from the previous UI, the flaws to avoid, and the cross-cutting UI rules of 5.0.0.
Status: draft for 5.0.0, last reviewed 2026-12-15

The 3.x UI (dark theme, edge-to-edge, accent `#2979FF`; 5.0.0 also has a light and a dynamic scheme, see the [overview](overview.md)) is inspiration and a behaviour reference, not a pixel specification. Do not copy it strictly when something better exists; keep the general ideas.

## Ideas to keep
- A content-first look with the blue accent `#2979FF`. The dark scheme is the 3.x look; the light scheme and the dynamic colours (API 31 and above) are new, and the default follows the system setting ([overview](overview.md)).
- List cards: cover on the left, readable title, a compact info line, chips for status and labels, a round vote badge.
- A floating panel at the bottom of My VN list ("Advanced filters") and of VN details ("Edit your lists"), whose header stays visible when the panel is closed.
- VN details with a collapsing header, a swipeable tab row, a carousel (cover then screenshots) and a full-screen gallery.
- Tags as outlined chips with a colour from green to red according to accuracy.
- Platform chips coloured by platform family, round language flags, round information bubbles in the Summary tab (release date, length, votes).

## Known flaws of the previous UI to avoid
| Flaw | Rule for 5.0.0 |
|---|---|
| A card title scrolled under the status bar and the search bar | Insets are handled on every screen. Content never draws under the system bars without padding. |
| "1 visual novels found" | Plural forms use Android plural resources, never string concatenation. |
| The list filter field took focus at launch and opened the keyboard (observed on API 26) | No automatic focus on any text field at launch. |
| Anime cards in the Relations tab | The kana API has no anime data. Relations show VN relations only. |

## Rules
| ID | Rule | Status |
|---|---|---|
| UI-1 | Edge-to-edge on every screen. Every screen handles the system bar insets itself (an earlier experiment lost taps under the status bar for lack of `statusBarsPadding`). | Decided |
| UI-2 | Two adaptive cases only: width below 600 dp and width of 600 dp or more. There is no "two columns" goal. | Decided |
| UI-3 | From 600 dp, list-detail with two panes (list pane and detail pane). Cards must stay readable inside the list pane. | Decided |
| UI-4 | Navigation: bottom bar below 600 dp, navigation rail from 600 dp. | Measured |
| UI-5 | Every long list has a fast scroller (a draggable scrollbar). | Decided |
| UI-6 | Every screen backed by a cache has pull-to-refresh, which forces the refresh of its own data (details, tabs, rankings, statistics, Explore sections). | Decided |
| UI-7 | Text screens cap their content width (the experiment gave 608 dp of usable width with a 640 dp cap, centred). | Measured |
| UI-8 | Formatting of numbers, dates and plurals is never done inside composables. See [state and ViewModels](../architecture/state-and-viewmodels.md). | Decided |
| UI-9 | Every screen has a presentable loading state. | Decided |
| UI-10 | Accessibility (TalkBack, content descriptions, font scale, contrast): to specify in lot L16. Content descriptions of navigation items are needed from lot L1. | Open |

## Colour tokens
The light and dark schemes are constants in `:domain:designsystem` (`ColorSchemes.kt`), derived from the seed `#2979FF` with the Material 3 tonal palette rules: the seed is hue 268.5, chroma 70.1, tone 53.4 in HCT; primary uses the seed hue and chroma, secondary chroma 16, tertiary hue + 60 and chroma 24, neutral chroma 4, neutral variant chroma 8; tones are those of the Material 3 baseline scheme. The error roles are the published Material baseline values. The values were computed once with a throwaway program that is not part of the repository, which round-trips the seed to `#2979FF`. A JVM test checks a contrast of at least 4.5 to 1 for every text pair of both schemes. Dynamic colours (API 31 and above) come from the system and are not constants. Status: Measured (contrast); Decided (token values approved by the owner from the preview screenshots, 2026-12-15).

## Icon set
The icon set is closed: `AppIcon` in `:domain:designsystem` lists it, and each entry is a vector drawable of that module, in the style of Material Symbols (Apache-2.0). Entries: My VN list, Search, Explore, Settings, Back, Clear, Close, Error, Offline. There is no icon library. A new icon is added to the enum and needs the owner's agreement. Status: Decided (owner, 2026-12-15).

## Fast scroller
The Compose libraries have no fast scroller. It is built by hand as a shared component of the design system (`:domain:designsystem`). To prototype in lot L1: the mapping between scroller position and list index with variable item heights, an index bubble that depends on the active sort, TalkBack behaviour, and a measurement on 3,000 items. Status: Open (hypothesis to test).

## Open points
- The switches for dark mode and dynamic colours: lot L6. The app icon artwork and licence: provided by the owner for lot L1 (Open); lot L16 produces the store image.
- None for the token values: approved by the owner on 2026-12-15 (see "Colour tokens"). The icon vectors are typed from the Material Symbols outlines (Apache-2.0); the owner accepted their provenance on the same date.
- Shape of the Explore previews: to specify in lot L14.
- Card design for a list pane of about 520 dp shared between the rail and two panes at a 600 dp window: to measure in lot L1 and L7 (see [navigation and adaptive](../architecture/navigation-and-adaptive.md)).
- Accessibility: lot L16.
