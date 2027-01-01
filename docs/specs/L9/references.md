# Lot L9 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2027-01-01

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | A Material 3 `BottomSheet` drawn in the tree stays in the detail pane and handles Back | it closes with Back, a swipe and a tap outside, and the page stays | Measured: confirmed (P1). With two panes, only rendered |
| H2 | The covers of VNDB can be rebuilt from the images of the releases | the main image of a visual novel is among them | Measured: 8 of 8 (P2) |
| H3 | The API gives who voices a character | a request returns it | Measured: not on `/character`; yes through `POST /vn` filtered on the character, with `va` (P2) |
| H4 | The API gives the other instances of a character | a field returns them | Measured: refuted. `main`, `main_spoil` and `instances` answer 400, and the documentation lists them as missing |
| H5 | The releases of a visual novel fit in one page of 100 for nearly every visual novel | the share above 100 | Measured: 3 of the 60 most voted, 0 of 60 taken at random |
| H6 | The sheet still closes before the page after a recreation on a page opened by a link | Back closes the sheet first | Open: to confirm in step 4 |

## Prototypes and measurements
P1, the sheet. A throwaway worktree outside the project, debug build, emulator `Pixel_10_Pro_XL`, API 37.2, 2027-01-01. It opens with the round button, and closes with a tap on the scrim, the Back key, the Back gesture and a swipe down. Its content scrolls without closing it, it stays open after a choice and after a rotation, and it covers the expanded panel "Edit your lists". A second Back reaches the page. A debug build is enough: nothing is timed.

P2, the API. Anonymous requests on 2026-12-31 and 2027-01-01, one run each, the size being the one of the body:

| Request | Result |
|---|---|
| `POST /vn`, the visual novels of the release r711, fields of a card | 271 B, 178 ms |
| `POST /vn`, the visual novels of the character c190, with `va` | 5.3 KB, 147 ms |
| `POST /character`, c190 | 134 B, 150 ms |
| `POST /character`, c9999999 | an empty list, 715 ms |
| `POST /release`, r711, with its images | 363 B, 138 ms |
| `POST /vn`, the lengths of the relations of v4 | 2.1 KB, 144 ms; a value can be null |
| `POST /release`, the images of every release of one visual novel | 6 to 44 KB, 76 to 244 ms, 8 visual novels |

P3, the volumes, on the same dates:

| What | Figures |
|---|---|
| Releases | v4 71, v17 58, v11 79, v2002 171, v7 45. The 60 most voted: median 48.5, p90 71, maximum 171. 60 at random: median 3, p90 12, maximum 26 |
| Covers | v4 20, v17 16, v11 14, v97 11, v2002 69, v7 7, v67 34, v71586 1 |
| Tags | v4 130 (spoilers 0, 1, 2: 96, 20, 14), v17 203 with 5 false ones, v11 195 |
| Characters | v4 30, 8 of them with a spoiler level above 0, up to 94 traits |
| Relations | v4 19, v11 50 |
| Staff | v4 168 entries in 27 editions of which one is official, and 23 voices; v2002 242 entries |

P4, the screens. Every image of `images/` comes from Compose previews of the same worktree, with `VndbaTheme(dynamicColor = false)`. The prototype is deleted.

P7, `@Immutable` on `SectionUi`. `checkComposeStability --strict` on a throwaway composable with such a parameter, 2027-01-01: a sealed interface whose nested classes are all stable fails without the annotation, and passes with it.

P5, the saved choices. A JVM test in the same worktree, 2027-01-01: a ViewModel created by Koin with `parametersOf(key, SavedStateHandle())` and `getMutableStateFlow` gives back a nullable enum and a nullable `Set<String>` from the same handle, with lifecycle 2.11.1 and without a converter. The end of a real process is checked by the journey.

P6, the sexual content in the API. `POST /character` answers `traits.sexual`, 2027-01-01: on v7, 113 sexual traits, of which 2 are outside the groups named "(Sexual)", so the flag is read and not the name. c190 has 68 traits and none is sexual. v4 has no sexual tag, v17 has 1, v7 has 36. None is among the ten best rated of v4, v17, v11, v7, v97, v67 and v2002.

## Rejected options
- Spoilers: a button "Show N spoilers", a capsule in place, a panel under the button, a backdrop, a side sheet, an icon of an eye. Rejected by the owner (Q5): they do not hold the other options too.
- One sheet for the levels and the filters of the releases, on the tab Releases. Rejected by the owner (Q5, Q13): the same button would open two contents, and the filters would be empty before the releases are loaded.
- A preference that opens the section of the sexual tags, or a level of its own. Rejected by the owner (Q4): "Sexual content" says it already.
- Popular filled up to 10 when the sexual tags are hidden. Rejected by the owner (Q4): a tag would change its section with the level.
- The levels in a row of segments. Rejected by the owner (Q5): the same levels have sliders on the screen Preferences.
- The line of the releases from 10 releases only. Rejected by the owner (Q13).
- The categories and the order of the database dumps, for the tags. Rejected by the owner (Q2): a different order does not justify a dump.
- Accuracy in three colours, or in a continuous gradient. Rejected by the owner (Q7).
- Relations in one flat list, and cards of their own. Rejected by the owner (Q9): one card everywhere.
- Characters in cards that unfold, or in a grid. Rejected by the owner (Q11): an address needs a page.
- Releases in sections by language, chips of languages on the page, the complete table of filters of VNDB. Rejected by the owner (Q12, Q13).
- Every release shown when none matches the filters. Rejected by the owner (Q14).
- Staff by person. Rejected by the owner (Q15).
- Releases kept 24 hours. Rejected by the owner (Q17): they change less often than the votes.
- Covers in equal cropped tiles, or with a caption outside a card. Rejected by the owner (Q19): the caption seemed to belong to the next cover.
- `/cv` and `/rg` in the browser. Rejected by the owner (Q18).
- Robolectric. Rejected by the owner (Q20).
- The other instances of a character found by their name. Rejected: namesakes would be shown, an instance with another name would be missed, and an instance can be a spoiler whose level the API does not give.
- The pages of a character and of a release in `:feature:vndetails`, their use cases in `:domain:vndetails`, and their requests in `:data:vndetails`. Rejected by the owner (Q21): each one has its feature, domain and data module. What they share, the gallery, the options and the rows of facts, is in `:domain:designsystem`.
- One table of blobs shared by the three data modules. Rejected: a module owns its entities (`ARCH-DEP-7`), and a shared database module is not allowed.
- The requests of a page one after the other, with a `Mutex`. Rejected by the owner (Q22): no reason was recorded for it in `API-CLI-5`, the client already keeps the limits of VNDB, and a pull was ignored while another part was loading.
- The grids of cards at most 640 dp wide. Rejected by the owner (Q23): most of a large pane stayed empty.
- A rule "one data module for each endpoint of VNDB". Rejected by the owner (Q21).

## Sources
- The API of VNDB: https://api.vndb.org/kana
- The source code of VNDB, for the texts, the orders and the addresses: https://code.blicky.net/yorhel/vndb
- Bottom sheets of Material 3 for Compose: https://developer.android.com/develop/ui/compose/components/bottom-sheets
