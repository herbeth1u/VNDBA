# Lot L8 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-29

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The percentage of 3.x can be computed without the deprecated field | One formula gives the field for every VN read | Confirmed: `min(100, votecount / 150)`, 855 VNs, 0 difference (2026-12-29). Measured |
| H2 | A rank can replace the percentage without a cost | One request below 100 ms | False: 100 to 120 ms, against a limit of 1 s of execution per minute. Rejected by the owner (Q2) |
| H3 | The bounds 1 % and 10 % separate the VNs | The three groups are not empty and the green one is rare | Confirmed: of 41,591 VNs with a vote, 238 have at least 10 % and 2,152 at least 1 %. Measured |
| H4 | A header can fold with a nested scroll, and let the pull start only at its top | The header folds first, and the indicator appears only when it is expanded | Confirmed on API 37.2 (P2). On API 26, the folding only |
| H5 | An image can be zoomed and flung without a library, inside its bounds | After a fling the image goes on and stops at its bound | Confirmed on API 37.2 and API 26 (P3). Measured |
| H6 | The original file can be saved from the disk cache of Coil without a second compression | The saved file has the size of the file of the server | Confirmed (P4): 361,353 bytes on both sides. Measured on one image |
| H7 | The enumerations of VNDB give a name for each platform and language | `GET /schema` lists them | Confirmed: 48 platforms and 57 languages (2026-12-29). The name `ta` is "Tagalog" there |
| H8 | The selected tab stays readable on the fade | A contrast of 4.5 on the worst image | Confirmed with the progressive fade: 7.6 in dark, 4.5 in light, on a white or a black image. A linear fade gives 3.1 and 2.3. Computed |
| H9 | The tones of the votes are readable on their tile | A contrast of at least 3.8, the bound of lot L7 | Confirmed: 4.14 in light and 4.66 in dark at the least. The platform chips: 4.77 and 6.18. Computed |
| H10 | The page is usable at the font scale 2 on 320 x 640 dp, and in a pane of 248 dp | No control is cut or covered | Confirmed on the images (P1), after the change to one column of tiles and to stacked controls |
| H11 | VNDB marks the spoiler images | A field of the image says so | False: the cover and the screenshots have `sexual` and `violence` only. The rule of Q4 waits for a source |
| H12 | Every external link of VNDB is an `https` address | No `http` address in the links of the VNs read | False: the entry of CLANNAD on howlongtobeat is an `http` address. `openCustomTab` accepts both |

## Prototypes and measurements
The prototype was a Git worktree outside the project, on `v5` at `726b2e9b`. It is not committed. The images were rendered with `android preview render`, with `VndbaTheme(dynamicColor = false)` and drawn covers. The instrumented runs were made on emulators, indicative, on API 37.2 first (`TEST-14`), then on API 26.

### P1. The page, the panel and the card
Rendered in light and dark: three headers, three fades, three styles of values, three looks of the panel, two invitations to log in, three votes for the header and for `VnCard`, then the whole page at 360 and 411 dp, in a pane of 248 dp, and at the font scale 2. The folder `images` holds the last version.

The four images with the dynamic colours (`*-dynamic*.png`) come from a second prototype, on `495c4974`, written again for the review of the pull request: `VndbaTheme(dynamicColor = true)`, API 36, `Wallpapers.GREEN_DOMINATED_EXAMPLE` and `Wallpapers.RED_DOMINATED_EXAMPLE`. They show the colours; for a size or a position, the other images are the reference.

### P2. The header (H4)
Run in the app on API 37.2: the folding, the pull, the rotation, the landscape. On API 26: the folding and the rotation. The pull was not run on API 26.

### P3. The zoom (H5)
Five instrumented tests: pinch, bounds, double taps, fling, swipe of the pager at the scale 1. API 37.2: 5 tests, 0 failed, one run; a fling moved the image from (-300, 200) to (-882.9, 488.3) pixels for a bound of 1,008 pixels. API 26: 5 tests, 0 failed, one run. A first run on API 26 had ended with "BUILD SUCCESSFUL" and 0 test, because the installation had failed.

### P4. The gallery and the files (H6)
API 37.2: the commands and the status bar hide and come back, a rotation keeps the image, Back shows the last image in the carousel, the document saved has 361,353 bytes, and the share sheet receives the file. API 26: the same without the share sheet, which was not run.

### P5. The numbers of VNDB (H1, H3)
Read on 2026-12-29 with the public API, without a token. Of 21,872 VNs with a rating, 4,432 have at least 70 and 20,987 at least 50, so the bounds 4 and 7 of the votes leave most VNs yellow.

### Not checked
TalkBack; the versions from API 27 to API 37.1; two panes on a device; the predictive animation of Back.

## Rejected options
- Only the Summary tab until lot L9: rejected by the owner (Q1), the header would change its shape later.
- The popularity removed, or replaced by a rank: rejected by the owner (Q2). A rank costs a request that the documentation of VNDB advises against.
- The whole cover on a blurred background, in place of the cropped cover: rejected by the owner (Q5).
- A fade of one slope: rejected, the text of the tabs fails on a light image (H8).
- Round bubbles as in 3.x: replaced by tiles (Q6), a text of two words does not fit in a circle at the font scale 2.
- The panel without its controls in read mode: rejected by the owner (Q7), lot L10 would change the design.
- The round badge of the vote cut by the corner of the card: replaced by the tile on the cover (Q7).
- A bar behind the buttons of the gallery: rejected by the owner (Q8).
- A title in the collapsed header: rejected by the owner (Q9).
- The gallery as a Navigation 3 destination: rejected. With two panes it would need a scene of its own, and its state is only the position of an image.
- A library for the zoom: rejected, `ZoomState` has one file and no library is validated (`DEPS-5`).
- `transformable` of Compose for the zoom: rejected, it gives no velocity at the end of the gesture, so no inertia.
- `MediaStore` for the download: rejected, `CreateDocument` needs no permission on API 26 (`SEC-11`).
- The bitmap compressed again as JPEG: rejected, the file of VNDB is already in the cache.
- One query that gives the entry with the public data of the VN: rejected by the owner (Q11). It mixes two sources, and the details already hold these data.
- `cached*` and `refresh*` that return a value with its time, as lot L3 built them, with the age compared in the ViewModel: replaced by a flow and a refresh without a result (Q11), the pattern of `VnListRepository`.
- The names from `GET /schema`: rejected, 17 KB and one more cache for two short lists, and an unknown code shows its text.
- A `LazyColumn` for Summary: rejected, the content is bounded and its height is needed by the header.

## Sources
- `popularity`, `votecount`, the limits, the images and `extlinks`: `https://api.vndb.org/kana`, read on 2026-12-29.
- The names of the platforms and of the languages: `https://api.vndb.org/kana/schema`, read on 2026-12-29.
- The formatting codes of the descriptions: `https://vndb.org/d9`, section 4, read on 2026-12-29. `[raw]` and `[code]` leave their content as it is, and only `[url]` takes a value.
- Host names that never resolve: RFC 2606, `https://www.rfc-editor.org/rfc/rfc2606`.
- The icons: typed from the outlines of Material Symbols and Material Icons (Apache-2.0), as the existing ones. The original files were not downloaded; the owner saw the shapes on the images (Q7, Q8).
- Project documents: [ADR 0024](../../decisions/0024-local-sorting-and-filtering-and-the-details-cache.md), [ADR 0033](../../decisions/0033-my-vn-list-selection-panel-and-covers.md), [ADR 0035](../../decisions/0035-generic-compose-code-in-core-ui.md), [UI reference](../../product/ui-reference/README.md).
