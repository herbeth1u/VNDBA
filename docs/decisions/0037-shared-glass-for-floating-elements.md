# ADR 0037: Floating elements over content share one glass, drawn by a shader from API 33

Purpose: record which elements are in glass, how the glass is drawn, and where its code and its styles live.
Status: Accepted. Amends [0033](0033-my-vn-list-selection-panel-and-covers.md). Amended 2026-12-30 (a shader draws the glass from API 33)
Date: 2026-12-29

## Context
- The page of a visual novel puts its tabs, a back button and a counter over an image, and the gallery puts its buttons there too ([ADR 0036](0036-details-page-gallery-and-shared-components.md)). In My VN list, the cards scroll behind an opaque search field ([ADR 0033](0033-my-vn-list-selection-panel-and-covers.md)).
- The app starts at API 26. `RenderEffect` needs API 31 and `RuntimeShader` needs API 33.
- Generic Compose code lives in `:core:ui` ([ADR 0035](0035-generic-compose-code-in-core-ui.md)), which cannot use a token of VNDBA (`ARCH-DEP-1`).

## Decision
Status: Decided by the project owner on 2026-12-29 (Q14 of the [specification](../specs/L8/README.md#questions-answered), review of the pull request 223).
- In glass: the search field of My VN list, the tabs of the details as a floating capsule with a fade of 32 dp under it, the back button of the page and of the gallery, the counters and the controls of the gallery.
- Never in glass: the status bar, which keeps its fade, and the panels, the bottom bar and the rail, which stay opaque. An element with nothing behind it is not in glass either, such as the field of the Search screen.
- From API 33, a shader draws the glass (`RuntimeShader` in a `RenderEffect`). Below, the first technique stays: layers, clips and scales. Amended by the owner on 2026-12-30, in the review of the pull request 229. Before: that technique on every API from 26, without a version check.
- Up to API 28, the glass keeps the old background when only an image behind it changes, until the next scroll or change of page. The owner accepts it (2026-12-30): the correction needed a signal from every image to the glass.
- The logic is shared, and every later specification considers glass (`UI-13`, `SPEC-20`).

Status: Decided, by the merge of the specification, for the choices of the architect.
- The drawing is in `:core:ui`, without a colour or an element of VNDBA. `glass` is the only place that checks the version. The shader blurs what is behind the element, then bends it, tints it and draws its edge in one pass. The layers record it, reduce it, average it, then enlarge it in rings that bend its edge.
- The styles are in `GlassStyle` of `:domain:designsystem`, the only place that gives a size or a tint to a glass element. A feature uses `glassSurface` or a shared component, never `glass`.
- There is one backdrop per window. The gallery is a dialog, so it has its own.
- A glass element is a sibling drawn after its source, never a descendant of it. `observeContent` reads the states that move the source.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| The glass by layers on every API | Chosen first (Q14), because a shader needs a second look below API 33. Replaced on 2026-12-30: the owner accepts two looks |
| A signal from every image to the glass, for the versions up to API 28 | Rejected by the owner (2026-12-30): too invasive for the images, the cards and the page |
| `RenderEffect` without the shader on API 31 and 32 | Not retained: a third look, for two versions |
| Glass on the status bar and on the panels | Rejected by the owner (Q14) |
| The capsule of the tabs without a fade under it | Replaced: the owner asked for a small fade between the header and the content (Q14) |
| A library for the glass | Three small files are enough, and no library is validated (`DEPS-5`) |

## Consequences
- This record amends [ADR 0033](0033-my-vn-list-selection-panel-and-covers.md): the search field of My VN list is no longer opaque. Its place and its movement do not change.
- The contrast of a text on the glass depends on the image behind it. The look that the owner validated is kept, and lot L16 owns the contrast (`UI-10`).
- There are two looks: the edge of the layers shows its rings, the one of the shader is smooth. A change of the glass is checked on both, with `GlassPreview` and `LayeredGlassPreview`.
- The glass has a cost at each frame of a scroll: the shader blurs and reads what is behind each element, and the layers draw it nine times reduced and fourteen times enlarged. The owner scrolls My VN list and the page on a physical device before the merge of the pull requests that bring them.
- A new kind of glass element adds one entry to `GlassStyle`, and needs the agreement of the owner (`SPEC-20`).
- Rules created with this record: `UI-13` in [UI principles](../product/ui-principles.md) and `SPEC-20` in [writing specs](../process/writing-specs.md). `SPEC-20` applies to the specifications written after it.

## Evidence summary
Measured with throwaway prototypes, which are not in the repository, on emulators with API 26 and API 37, indicative. The details are in the [references of lot L8](../specs/L8/references.md#p6-the-glass-h13-to-h15).
- The same code runs on both versions, and the glass followed a new image and a scroll, one run each.
- Median cost of a frame while the list scrolls: 97 ms on API 26 and 113 ms on API 37 without glass; 113 ms and 97 ms with the layers; 150 ms on API 37 with a shader. These emulators are too slow for a conclusion.
- Contrast, computed from the tint alone and without the blur, on a plain black image in light and on a plain white one in dark: the lowest is 2.59, for the selected tab in light.
- An image that arrives behind the glass, with the layers, five runs per version, measured on 2026-12-30: the glass keeps the old background in 5 of 5 on API 26, 27 and 28, and in 0 of 5 on API 29, 30, 31 and 37.2.
- The same test with the shader: 0 of 5 on API 33 and on API 37.2.
- Not tested: the glass on a physical device, and on API 32 and from API 34 to API 36.1.

## Open points
- Does the glass need a contrast of 4.5 on every image? Lot L16.
- Is the scroll of My VN list and of the page fluid on a physical device? Lot L8: the owner decides before the merge of the pull requests 3 and 5 of the lot.
