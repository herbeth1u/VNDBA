# Lot L7 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-28

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The information line of the wide card fits on one line in every list pane | It does not wrap at 298, 320 and 360 dp | False (P1): it wraps at 298 dp and fits at 320 dp. Measured: hence the compact card below 310 dp |
| H2 | A fade is enough to hide the titles behind the field | The text of the field stays readable over a scrolled list | Confirmed on the images (P2). Decided (Q3) |
| H3 | One component can follow the four gestures of Q12 | Six gesture tests pass | Confirmed on API 37.2 and API 26 (P3). Measured |
| H4 | The content of the panel knows at the start of a gesture whether it was at its top | A swipe that scrolls back to the top does not collapse the panel | Confirmed (P3), with `awaitFirstDown` in the `Initial` pass. Measured |
| H5 | `Modifier.blur` blurs on every version of the app | The documentation gives no minimum version | False: it does nothing below API 31, and the app starts at API 26 |
| H6 | A cover decoded on a few pixels hides its subject | No shape is recognisable at 80 x 116 dp | Confirmed (P4): 10 x 15 pixels. 16 x 24 let shapes through, 6 x 9 lost the colours. Decided on the image |
| H7 | The host of the images answers without a redirect | 200 for a full image and for its thumbnail | Confirmed: `t.vndb.org` answered 200 with 0 redirect for the cover of `v4`, 127 KB in full and 37 KB for the thumbnail of 256 x 384 pixels. Measured on one image |
| H8 | The client of `:core:network` works in the loader of Coil 3.7.0 | The real thumbnail is decoded, sharp and blurred | Confirmed on API 37.2 and API 26 (P6): 256 x 384 and 10 x 15 pixels. Measured |
| H9 | The screen is usable at the font scale 2 on 320 x 640 dp | No control is cut or covered | False at first (P5): three defects, corrected in the text. Measured |
| H10 | A `BackHandler` composed when the panel expands acts before the one of `AppShell` | Back collapses, and the next Back finishes the Activity | Confirmed on API 37.2 and API 26 (P6). Measured |
| H11 | A test can replace one Koin definition and keep the DataStore | Another instance of the first, the same instance of the second | Confirmed (P6). Measured |
| H12 | A cleared `ViewModelStore`, then `recreate()`, gives new ViewModels | The text of the Login field is lost, while it survives `recreate()` alone | Confirmed (P6). Measured |
| H13 | The label colours of the images reach a contrast of 4.5 on their chips | The computed ratio | False for six of the ten cases on a card (P7). The owner validated the colours on the images; Open for lot L16 |
| H14 | The field can follow the scroll and come back at any place of the list, without consuming the scroll | The field and the list move by the same distance | Confirmed on API 37.2 and API 26 (P9). Measured |
| H15 | A tap under the fade reaches the card | The card receives the click, also beside the field | Confirmed on API 37.2 and API 26 (P9). Measured |
| H16 | The stretch of the overscroll, from API 31, does not separate the field from the list | After a pull past an end of the list, then a scroll back in the same gesture, both move by the same distance | Confirmed on API 37.2 (P9). Measured |

## Prototypes and measurements
The prototype was a Git worktree outside the project, on `v5` at `cd65ccdf`. It is not committed. The images were rendered with `android preview render`, with `VndbaTheme(dynamicColor = false)`. The instrumented tests ran first on API 26, then on API 37.2 (`TEST-14`; 1344 x 2992 pixels at 480 dpi, gesture navigation), on emulators, indicative. Each paragraph gives the counts of API 26 first, and the replay on API 37.2 after them.

### P1. The card
Three designs were drawn, then two of them again with the badge on the bottom-start corner. The wide card was rendered at 298, 320 and 360 dp of list width. These widths come from the list panes of lot L1: 248 dp for a window of 600 dp, 298 dp for 700 dp, 360 dp for 840 dp. 310 dp is between the width that fails and the first that works.

### P2. The top of the screen
Rendered: the title bar with the field under it, the field alone, the cards that stop under the field, the cards that pass behind it with and without a fade. The owner chose the field alone, then the fade.

### P3. The gestures of the panel (H3, H4)
`ProtoSwipeTest`, 6 tests, 0 failed, one run: a tap toggles; a swipe up on the header expands; a swipe down on the header collapses while the content is scrolled; a swipe down in a content at its top collapses; a swipe down in a scrolled content scrolls to the top and does not collapse, and the next one does; a swipe up in the content scrolls. The fling threshold was 300 pixels per second at 420 dpi, which is 114 dp per second, written as 115. Replay on API 37.2: 6 tests, 0 failed, one run, with the same 300 pixels per second, which is 100 dp per second at 480 dpi.

### P4. The blur (H6)
`ProtoBlurTest`, 1 test, 0 failed: the same cover at 80 x 116 dp, sharp, then decoded on widths of 16, 10 and 6 pixels, with `FilterQuality.High`. Replay on API 37.2: 1 test, 0 failed, and the image leads to the same choice, 10 pixels.

### P5. The screen at the font scale 2 (H9)
The first images showed the placeholder on two lines, a panel that covered the field because its height was a constant, and chips of 64 dp. The corrections are in the text: one line with an ellipsis, measured heights, and the formula of the height of a chip (32 dp at the scale 1, 52 dp at the scale 2).

### P6. Back, the image loader and a simulated restart (H10 to H12)
`ProtoBackTest`, 2 tests, 0 failed, and `ProtoRestartTest`, 2 tests, 0 failed, one run each, on the real shell of the app. `ProtoRequestTest`, 1 test on the JVM, 0 failed: a request of Coil can be built and read with a relaxed mock of `Context`.
Replay on API 37.2: `ProtoBackTest`, 3 tests, and `ProtoRestartTest`, 2 tests, 0 failed, one run each. The third test of `ProtoBackTest` is new: it sends the Back action of the system instead of a call to the dispatcher, with the same result. The first Back collapses, the second finishes the Activity. The predictive animation of a slow back gesture was not looked at.

### P7. The contrast of the coloured chips (H13)
Computed with the WCAG formula. "Card" is the text on the colour at 0.16 over `surfaceContainerHighest`, "panel" on `surfaceContainer`, "selected" on the colour at 0.24 over `surfaceContainer`.

| Colour | Card | Panel | Selected |
|---|---|---|---|
| Dark, `#4CD97B` | 4.90 | 9.01 | 5.29 |
| Dark, `#8FB4FF` | 4.38 | 7.93 | 4.79 |
| Dark, `#FFC400` | 5.41 | 10.28 | 5.74 |
| Dark, `#FF8A65` | 4.07 | 7.10 | 4.51 |
| Dark, `onSurfaceVariant` | 5.08 | 9.67 | 5.43 |
| Light, `#006D2F` | 4.03 | 5.59 | 3.91 |
| Light, `#0057CF` | 3.96 | 5.53 | 3.83 |
| Light, `#745B00` | 4.06 | 5.57 | 3.97 |
| Light, `#B3261E` | 3.96 | 5.62 | 3.81 |
| Light, `onSurfaceVariant` | 5.70 | 8.08 | 5.47 |

The text of the badge has 6.15 on red, 10.75 on amber and 9.42 on green. White on `#2979FF` has 3.98.

### P8. The header with the dynamic colours
The panel was rendered with `VndbaTheme(dynamicColor = true)`, API 35 and the green wallpaper of the preview tool, in the light and the dark theme: `primary` with `onPrimary` and `primaryContainer` with `onPrimaryContainer`. The owner chose the first pair (Q15).

### P9. The field, the scroll and the fade (H14, H15)
`ProtoFieldTest`, 4 tests, 0 failed, one run: the field moves by the distance of the list; it comes back at once after a long scroll; a jump to the top shows it, and the next scroll moves it again; a card under the fade and beside the field takes the tap. Three fades were rendered with the field out of the screen: one that shrinks, one that keeps its height, none. The owner chose the first (Q14).
Replay on API 37.2: 6 tests, 0 failed, one run. Two of them are new (H16): a pull of 300 pixels past the top, then 420 pixels back, moves the card by 144 pixels and the field by 143; the same at the end of the list moves both by 144. The difference of 1 pixel is the rounding of the offset. A first version of the test at the end of the list failed because it jumped there without a scroll, so the field was still shown, as the table of events says; it was corrected, not the design.

### Not measured
The versions from API 27 to API 37.1; the predictive animation of Back; the time to prepare 3,000 cards, which is M1 to M4 of [tests](tests.md#measurements); TalkBack.

## Rejected options
- A card with the text over the cover (design A): rejected by the owner (Q1).
- A vote badge with a border, or that overlaps the text: rejected by the owner (Q1).
- The hours of the length and the custom labels on the compact card: rejected by the owner in the review (Q16), the line and the chips took too much of a narrow card.
- A title bar above the field: rejected by the owner (Q2), it takes 64 dp from the list.
- `LoadingBar` under a title bar while the list loads: rejected by the owner in the review (Q17), the title bar disappeared and the content moved when the cards arrived.
- Cards that stop under the field: rejected by the owner (Q3).
- A field that is always visible: replaced by the owner in the review (Q18), it takes 72 dp from the list.
- A fade that keeps its height, or no fade, when the field is out: rejected by the owner (Q14). The first darkens a card that nothing covers, the second lets the titles mix with the clock.
- `enterAlwaysScrollBehavior` of Material 3: not retained. It is made for a `TopAppBar`, whose height it changes, while here the list keeps its padding.
- A bottom sheet of Material 3 for the panel: rejected. It is modal or it owns the whole scaffold, and its nested scroll collapses the sheet in the gesture that reaches the top, against Q12.
- `primaryContainer` for the header with the dynamic colours: rejected by the owner (Q15), it is less distinct from the content of the panel.
- `primary` in every theme: rejected, the static dark scheme has a pale `primary`, and the owner asked for the exact blue of 3.x (Q4).
- `Modifier.blur`: rejected (H5).
- A blur computed on the pixels: rejected, more code for the same result as P4.
- The sort and the filters in `:data:preferences`: rejected. They belong to one screen, their types are those of `:data:vnlist`, and `:data:preferences` would depend on it.
- The sort and the filters in the database: rejected. The logout erases the tables, and the sort must stay.
- A copy of the sort and the filters in the memory of the Repository, with its own scope for the writes: written first, then rejected in the review. It was a second source of truth beside the file, and a shape that no other DataStore of the project has.
- Filters that are never written while the reset is on: rejected with it. Erasing them at the start gives the user the same result.
- A debounce on the text: rejected. The filter runs on cards already in memory, and M3 checks its time.
- FTS5 for the text: rejected. It would need a table and a query, for a list that is already in memory (ADR 0024).
- Two chips, one per title: rejected, "Language of titles" already says which title the user reads.
- The image loader as a Koin definition: rejected. The singleton of Coil is already lazy, and the module needs nothing from Koin.
- Darker label colours in the light theme: not retained, they would change the colours that the owner validated (H13).

## Sources
- Coil, image loaders and singleton: https://coil-kt.github.io/coil/image_loaders/
- Coil 3.7.0, release notes: https://github.com/coil-kt/coil/releases/tag/3.7.0
- `Modifier.blur`, supported from Android 12: https://developer.android.com/develop/ui/compose/graphics/draw/modifiers
