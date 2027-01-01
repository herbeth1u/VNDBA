# ADR 0036: The details page folds under its tabs, and its parts are shared

Purpose: record how the page of a visual novel is built, how it reads and refreshes its data, how an original image is saved and shared, and which components the later lots reuse.
Status: Accepted. Amends [0024](0024-local-sorting-and-filtering-and-the-details-cache.md) and [0033](0033-my-vn-list-selection-panel-and-covers.md). Amended by [0039](0039-formatted-descriptions-and-vndb-links.md) and [0041](0041-tabs-entity-pages-and-the-sheet-of-a-pane.md)
Date: 2026-12-29

## Context
- [ADR 0024](0024-local-sorting-and-filtering-and-the-details-cache.md) stores the details of a VN and exposes them with `cached*` and `refresh*`, which return a value with its time. It left the age of a copy to the lot that shows the data.
- [ADR 0033](0033-my-vn-list-selection-panel-and-covers.md) gave `VnCard` a round vote badge, and left open what a tap on a card opens.
- The previous UI showed a popularity in percent. VNDB deprecated the field `popularity` (`API-PIT-19`).
- Three gestures share the finger on the page: the header that folds, the pull-to-refresh, and the zoom inside the pager of the gallery.
- The app starts at API 26 and requests no storage permission (`SEC-11`).
- The lots L9, L10 and L11 show the same votes, labels, platforms, languages and panels.

## Decision
Status: Decided by the project owner on 2026-12-29 (Q1 to Q13 of the [specification](../specs/L8/README.md#questions-answered); Q14 is in [ADR 0037](0037-shared-glass-for-floating-elements.md)).

**The page.**
- The six tabs exist from lot L8. The five others than Summary show "Not available yet" until lot L9 (Q1).
- The header is the cover cropped on the full width, with the tabs over it (Q5). Collapsed, it is a strip of the image without a title (Q9).
- Summary also holds the description, as plain text with the spoilers hidden, and the external links (Q3).
- The values are tiles. The votes and the popularity are tinted and have a level bar. The votes are red below 4, yellow from 4 and green from 7. The popularity is green from 10 %, yellow from 1 % and neutral below (Q6).
- The popularity is computed in the app from `votecount`: votes / 150, at most 100, "<1%" below 1. No request asks for a rank (Q2).

**The images.**
- A hidden image is always blurred in the carousel. In the gallery, "Show image" reveals this image only, until the gallery closes, and saving and sharing wait for it (Q4).
- The gallery has round buttons over the image. A tap hides or shows them. A zoomed image that is flung goes on with inertia. A double tap zooms twice, and the third resets (Q8).
- Two use cases of `:core:media` save and share an image, `DownloadImageUseCase` and `ShareImageUseCase`. The app does not purge the shared copies (Q12).

**The panel "Edit your lists".**
- In read mode it shows the final controls, inactive. The vote is a tile in its header, and in the corner of the cover of `VnCard`. A user who is not logged in sees an invitation with an icon (Q7).
- "Exact vote" is the vote between a minus and a plus button that change it by 0.1. It always shows the vote, also a whole one, and "None" only without a vote. It has no cross. The buttons are inactive in lot L8 and active in lot L10 (Q13).

**The data.**
- The public data come from `VnDetailsRepository` as a `Flow`, the entry of the user comes from `VnListRepository`, and nothing of one is in the other. `refreshDetails` compares the age, asks VNDB when needed and returns nothing. `Cached` is removed (Q11).
- The three sections change together: `observe*` reads, and `refresh*(id, maxAgeSeconds)` brings the copy up to date.

**The tests** (Q10). Six instrumented Compose tests and two journeys go beyond the JVM. No Robolectric.

Status: Decided, by the merge of the specification, for the choices of the architect.
- `RefreshVnDetailsUseCase` of `:domain:vndetails`, a new pure JVM module, gives the age to the Repository. The age is the remote key `vndb_details_fresh_seconds`, 86,400 by default.
- The gallery is a dialog of the page and not a destination.
- The original file of an image is taken from the disk cache of Coil, or downloaded into it on a miss. It is never compressed again. It is shared through a `FileProvider` of `:core:media`. The two use cases stay in `:core` because they are generic (`ARCH-DEP-3`).
- The header and the zoom are written in `:core:ui`, `CollapsingHeaderState` and `ZoomState`, without a library.
- The shared parts of the panels, of the votes and of the names of the labels, lengths, platforms and languages are in `:domain:designsystem`. The names are in the code, and an unknown code shows its text.

## Alternatives considered
The full list is in the [references of lot L8](../specs/L8/references.md#rejected-options).

| Alternative | Why it was not retained |
|---|---|
| Only the Summary tab until lot L9 | Rejected by the owner (Q1): the header would change its shape later |
| The popularity removed, or replaced by a rank | Rejected by the owner (Q2). A rank costs a request that the documentation of VNDB advises against |
| The whole cover on a blurred background | Rejected by the owner (Q5) |
| Round bubbles as in 3.x | Replaced by tiles (Q6): a text of two words does not fit in a circle at the font scale 2 |
| The panel without its controls in read mode | Rejected by the owner (Q7): lot L10 would change the design |
| The round badge of the vote cut by the corner of the card | Replaced by the tile on the cover (Q7) |
| A bar behind the buttons of the gallery | Rejected by the owner (Q8) |
| A title in the collapsed header | Rejected by the owner (Q9) |
| One query that gives the entry with the public data of the VN | Rejected by the owner (Q11): it mixes two sources, and the details already hold these data |
| `cached*` and `refresh*` that return a value with its time, the age being compared in the ViewModel | Replaced by a flow and a refresh without a result (Q11), the pattern of `VnListRepository` |
| The gallery as a Navigation 3 destination | With two panes it would need a scene of its own, and its state is only the position of an image |
| A library for the zoom | `ZoomState` has one file, and no library is validated (`DEPS-5`) |
| `transformable` of Compose for the zoom | It gives no velocity at the end of the gesture, so no inertia |
| `MediaStore` for the download | `CreateDocument` needs no permission on API 26 (`SEC-11`) |
| The bitmap compressed again as JPEG | The file of VNDB is already in the cache |
| The names from `GET /schema` | 17 KB and one more cache for two short lists |
| A `LazyColumn` for Summary | The content is bounded, and the header needs its height |

## Consequences
- This record amends [ADR 0024](0024-local-sorting-and-filtering-and-the-details-cache.md): `cached*` is replaced by `observe*`, and `refresh*` receives a maximal age.
- This record amends [ADR 0033](0033-my-vn-list-selection-panel-and-covers.md): a tap on a card opens the details, and the vote badge is replaced by a tile.
- The page makes at most one request when it opens, and none when the copy is young enough.
- Lot L9 fills the five other tabs under the same header, and reads the characters and the releases with `observeCharacters` and `observeReleases`. Lot L10 activates the controls of the panel. Lot L11 reuses the card and the names.
- A shared copy of an image stays in `cacheDir/shared` until Android or the user deletes it.
- A new platform or language of VNDB shows its code until a release adds its name.
- VNDB does not mark the spoiler images, so the rule of Q4 covers only the images above the levels of the user.
- Documents changed with this record: [field sets](../api/field-sets.md), [API overview](../api/overview.md), [pitfalls](../api/pitfalls.md), [filters and sorting](../api/filters-and-sorting.md), [data layer](../architecture/data-layer.md), [modules](../architecture/modules.md), [glossary](../product/glossary.md), [navigation and screens](../product/navigation-and-screens.md), [preferences](../product/preferences.md), [scope](../product/scope.md), [UI principles](../product/ui-principles.md), [UI reference](../product/ui-reference/README.md), [telemetry operations](../telemetry/operations.md), [lots](../process/lots.md).

## Evidence summary
Measured with throwaway prototypes, which are not in the repository, on emulators with API 26 and API 37.2, indicative. The details are in the [references of lot L8](../specs/L8/references.md#prototypes-and-measurements).
- Popularity: `min(100, votecount / 150)` gives the field `popularity` for the 855 VNs read on 2026-12-29, with 0 difference. A request for a rank takes 100 to 120 ms.
- Header: it folds first, and the pull starts only when it is expanded, on API 37.2. On API 26, only the folding and the rotation were run.
- Zoom: five instrumented tests pass on both versions, one run each. After a fling the image goes on and stops at its bound.
- Original file: the saved file has the 361,353 bytes of the file of the server, for one image. The share sheet received the file on API 37.2 and was not run on API 26.
- Names: `GET /schema` lists 48 platforms and 57 languages (2026-12-29).
- Not tested: TalkBack, the versions from API 27 to API 37.1, two panes on a device, and the predictive animation of Back.

## Open points
- What do the five other tabs show? Answered by [ADR 0041](0041-tabs-entity-pages-and-the-sheet-of-a-pane.md).
- How is the description formatted? Answered by [ADR 0039](0039-formatted-descriptions-and-vndb-links.md).
- How are the controls of the panel edited, how is a vote removed, and what do the minus and plus buttons do without a vote and at the bounds? Lot L10.
- Do the tones of the votes need a contrast of 4.5, and how does TalkBack read the whole page? Lot L16.
- Do the pull gesture and the share sheet behave on API 26 as on API 37.2? Lot L8, with its instrumented tests and its journeys.
