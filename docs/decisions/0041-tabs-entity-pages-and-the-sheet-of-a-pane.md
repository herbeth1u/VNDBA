# ADR 0041: The tabs load by part, a character and a release have their page, and a pane has its sheet

Purpose: record what the tabs of a visual novel show, how their data are asked and stored, which pages and modules a character and a release get, and how the options of a page are changed.
Status: Accepted. Amends [0036](0036-details-page-gallery-and-shared-components.md) and [0039](0039-formatted-descriptions-and-vndb-links.md)
Date: 2027-01-01

## Context
- [ADR 0036](0036-details-page-gallery-and-shared-components.md) built the page of a visual novel with one tab filled, and left the content of the five others open.
- [ADR 0039](0039-formatted-descriptions-and-vndb-links.md) opens a link to a visual novel in the app, and left open which tabs and which other pages open there.
- The preferences hold a spoiler level and two image levels (`PREF-4`, `PREF-5`). Nothing let the user change them for one page.
- `API-CLI-5` loaded the tabs one after the other. No reason was recorded for it, and a pull was ignored while another part was loading.
- `:data:vndetails` held the requests on `/vn`, `/character` and `/release`. A module owns its entities (`ARCH-DEP-7`), and a feature never knows another one (`ARCH-MOD-8`).
- The modal sheet of Material covers the whole window, and the details are in one pane of two from 600 dp (`UI-3`).

## Decision
Status: Decided by the project owner from 2026-12-31 to 2027-01-01 (Q1 to Q23 of the [specification](../specs/L9/README.md#questions-answered)).

**The tags.**
- A tag is in one section only: Genres, then Popular with the 10 best rated of the others, then the categories of the API, Content, Technical and Sexual (Q1, Q2). Genres, Popular, Content and Technical are open at first (Q8).
- The sexual tags are shown at the level "Explicit" only, in the section Sexual, the last one, which is open too. Popular picks its 10 tags with the sexual ones, before they are hidden. The sexual traits follow the same rule (Q4). The traits are grouped under the root group that the API gives (Q3).
- Only its own spoiler level hides a false tag or a false trait. It has a mark at "Spoil me!" only (Q6).
- The accuracy has five equal steps, from green at 2.4 to red below 0.6 (Q7).

**The options of a page.**
- One sheet, "Page options", holds the spoilers, the sexual content and the violent content, with the sliders of the screen Preferences. It is the same on the pages of a visual novel, of a character and of a release, and it stays inside the detail pane. The levels start at the preferences and change none. They survive the end of the process and are forgotten with the page (Q5).
- The filters of the releases have their own sheet, "Release options", opened by a line that is always shown, and two preferences give the default languages and platforms (Q13). When no release matches, the line stays and the empty state has a button that opens the filters (Q14).

**The other tabs.**
- The relations are grouped by type, with the card of My VN list, its vote and its labels (Q9). The card of a visual novel that is not in the list is shown as usual, and no chip and no text says that it is not in it, in lot L11 too (Q10).
- The characters are cards by role (Q11). The releases are one list by date (Q12). The staff is grouped by role, for each edition (Q15).
- A tab Covers, between Releases and Staff, shows the images of the releases in their own shape (Q19).
- On a large screen, the grids take the whole detail pane, with as many columns as it can hold. The texts keep their 640 dp (Q23).

**The pages and their addresses.**
- A character and a release each have a page. The one of a release shows everything that the API gives, images included (Q11, Q12). A person gets a page in lot L18, with the producers: until then, the names are plain texts (Q16).
- All the addresses of the tabs, of a character and of a release open in the app (Q18).

**The data and the modules.**
- `/character` is read by `:data:character` and `/release` by `:data:release`. The requests on `/vn` stay in `:data:vndetails`, and a use case combines them. There is no rule for the other endpoints. Each page has its feature module, `:feature:character` and `:feature:release`, and its use cases have theirs, `:domain:character` and `:domain:release`. The gallery is shared, and a tap on a portrait opens it (Q21).
- Two requests of a page run together when they are for different parts. `API-CLI-5` is amended (Q22).
- The releases are kept 72 hours, with the remote key `vndb_releases_fresh_seconds` (Q17).

**The tests.** Instrumented Compose tests and journeys. No Robolectric (Q20).

Status: Decided, by the merge of the specification, for the choices of the architect.
- Each of the three data modules has one table of blobs of its own, with a kind and the number of what the row is about, and keeps 100 rows for each kind. The cleanup never evicts the row just written (`ARCH-DATA-19`, owner, 2027-01-01).
- The gallery, the options and the parts of a page are in `:domain:designsystem`, because three features use them.
- `PaneSheet`, a sheet drawn in the tree of its caller, and `LevelSlider`, the slider that leaves the screen Preferences, are in `:core:ui`: another app could use them (`ARCH-MOD-7`).
- The shared card of a visual novel is built by `vnCardUi` of `:domain:vnformatting`, which gets an edge to `:data:preferences`: a card depends on the language of the titles and on the image levels.

## Alternatives considered
The full list is in the [references of lot L9](../specs/L9/references.md#rejected-options).

| Alternative | Why it was not retained |
|---|---|
| A button "Show N spoilers", a side sheet, or an icon of an eye for the spoilers | Rejected by the owner (Q5): they do not hold the other options too |
| One sheet for the levels and the filters of the releases | Rejected by the owner (Q5, Q13): the same button would open two contents, and the filters would be empty before the releases are loaded |
| Popular filled up to 10 when the sexual tags are hidden | Rejected by the owner (Q4): a tag would change its section with the level |
| The categories of the database dumps for the tags | Rejected by the owner (Q2): a different order does not justify a dump |
| The characters in cards that unfold, or in a grid | Rejected by the owner (Q11): an address needs a page |
| Every release shown when none matches the filters | Rejected by the owner (Q14) |
| The releases kept 24 hours | Rejected by the owner (Q17): they change less often than the votes |
| The two pages, their use cases and their requests in the modules of the page of a visual novel | Rejected by the owner (Q21): each one has its feature, domain and data module |
| One data module for each endpoint of VNDB, as a rule | Rejected by the owner (Q21) |
| One table of blobs shared by the three data modules | A module owns its entities (`ARCH-DEP-7`), and a shared database module is not allowed |
| The requests of a page one after the other, with a `Mutex` | Rejected by the owner (Q22): the client already keeps the limits of VNDB |
| The grids of cards at most 640 dp wide | Rejected by the owner (Q23): most of a large pane stayed empty |

## Consequences
- This record amends [ADR 0036](0036-details-page-gallery-and-shared-components.md): the page has seven tabs and not six, the gallery leaves `:feature:vndetails`, and the characters and the releases leave `VnDetailsRepository`.
- This record amends [ADR 0039](0039-formatted-descriptions-and-vndb-links.md): `deepLinkKey` also answers for the tabs, a character and a release.
- Six modules are created: `:data:character`, `:data:release`, `:domain:character`, `:domain:release`, `:feature:character` and `:feature:release`. No library is added.
- `API-CLI-5` in [client rules](../api/client-rules.md), `API-PIT-2` and `API-PIT-9` in [pitfalls](../api/pitfalls.md), `UI-7` in [UI principles](../product/ui-principles.md), `ARCH-DATA-3` in [data layer](../architecture/data-layer.md) and `ARCH-STATE-12` in [state and ViewModels](../architecture/state-and-viewmodels.md) are amended. `ARCH-STATE-12` now allows `@Immutable` on a sealed interface of stable classes (owner, 2027-01-01).
- The page of a visual novel can have three requests in flight. They share the token bucket of the client (`API-CLI-2`).
- The cache of an installed development build is lost: the version of the database stays 1, so its data are cleared (`ARCH-DATA-10`).
- `BottomSheet` of Material 3 is an experimental API. Only `PaneSheet.kt` uses it, so an update that changes it changes this file only.
- Lot L18 turns the names of people and producers into links, and lot L19 the chips of the tags and the traits.
- Accepted: the "Other instances" of a character are not shown, because the API does not give them.

## Evidence summary
Measured on 2026-12-31 and 2027-01-01 with throwaway prototypes, which are not in the repository. The details are in the [references of lot L9](../specs/L9/references.md#prototypes-and-measurements).
- Sheet (debug build, emulator, API 37.2, indicative): it closes with a tap on the scrim, Back and a swipe, the page stays, and it stays open after a rotation. With two panes, it was only rendered.
- Covers: the main image of the visual novel is among the images of its releases, 8 of 8.
- Voices: `/character` does not give them. `POST /vn` filtered on the character, with `va`, does.
- Releases: 3 of the 60 most voted visual novels have more than 100, and 0 of 60 taken at random.
- Saved choices: a nullable enum and a nullable set of texts come back from the same `SavedStateHandle`, in a JVM test.
- Stability: `checkComposeStability --strict` refuses a sealed interface of stable classes without `@Immutable`, and accepts it with the annotation.
- Not verified: the order of the Back handlers after a recreation on a page opened by a link, the end of a real process, and the time to read the largest list of releases with its images.

## Open points
- Does Back close the sheet before the page, after a rotation on a page opened by a link? Lot L9, step 4, with its fallback.
- How long does the read of 171 releases with their images take? Lot L9, step 9 (M1).
