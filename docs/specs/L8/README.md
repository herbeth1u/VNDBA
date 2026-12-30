# Lot L8 - VN details: core
Purpose: open the page of a visual novel from its card, with its images, its summary and the entry of the user, also without a connection.
Status: draft, last reviewed 2026-12-29

## Identification
- Needs: L7, merged. It also builds on L1 to L6 and LT, all merged. Base: `v5`.
- Consumes: the details and their cache, the list, the session, the preferences, the remote configuration, the card and the floating panel. The table is in [contracts](contracts.md#consumes).
- Exposes: `VnDetailsKey`, `observeEntry`, `observeDetails`, `RefreshVnDetailsUseCase`, `CollapsingHeaderState`, `ZoomState`, the glass (`GlassBackdrop`, `glassSource`, `GlassStyle`, `glassSurface`), `DownloadImageUseCase`, `ShareImageUseCase`, and the shared parts of the votes, the panels, the platforms and the languages. The signatures are in [contracts](contracts.md#exposes).
- Risk: medium. Three gestures share the finger: the header with the pull, the zoom with the pager of the gallery. A prototype proves them, and instrumented tests replay them.

## Scope
In, in order:
1. ADR 0036 and ADR 0037, the amended documents, and the new rules UI-13 and SPEC-20 on glass (step 1).
2. The remote age of the details, their flow and their refresh, the read of one entry, the shared functions on numbers, lengths and links (step 2).
3. The shared glass and the shared components, the search field of My VN list in glass, and the vote of a card as a tile in the corner of its cover (step 3).
4. The header that folds, the zoom with inertia, the export of an original image (step 4).
5. The page: the carousel, the six tabs with Summary filled, the development status included, the panel "Edit your lists" in read mode, the gallery, the tap on a card, the end of the sample detail (step 5).
6. Seven instrumented tests, one of them in step 3, two journeys, the replay of one measurement of lot L3, the closing (steps 6 and 7).

Out:
- The content of Tags, Relations, Characters, Releases and Staff, and the formatted description: lot L9.
- The edit of an entry: lot L10. This lot writes nothing to VNDB.
- The results of the search, which reuse the card and the names: lot L11.
- The full accessibility pass: lot L16.
- Glass on the status bar and on the panels: rejected by the owner (Q14). The field of the Search screen keeps its look: nothing scrolls behind it.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:feature:vndetails` (new, Android) | everything | `:domain:descriptionparser`, `:domain:designsystem`, `:domain:vndetails`, `:domain:vnformatting`, `:domain:web`, `:data:vndetails`, `:data:vnlist`, `:data:session`, `:data:preferences`, `:core:common`, `:core:logging`, `:core:media`, `:core:network`, `:core:ui` |
| `:data:config` | one key | none |
| `:data:vnlist` | the read of one entry; typed labels, language and length; `lengthBand` leaves | none |
| `:data:vncards` | typed original language, `lengthBand` | none |
| `:domain:descriptionparser` (new, JVM) | `ParseDescriptionUseCase`, which removes the tags; lot LP extends it | none |
| `:domain:vndetails` (new, JVM) | `RefreshVnDetailsUseCase` | `:data:vndetails`, `:data:config` |
| `:data:vndetails` | the three sections as flows, the refresh with a maximal age, one comment, typed platforms, languages and length | none |
| `:domain:vnformatting` (new, Android) | the texts and the UI types of the values of VNDB, for ViewModels only | `:domain:designsystem`, `:data:vnlist` |
| `:support:vndbmodel` | `LabelId`, `LengthBand`, `Platform`, `Language` | none |
| `:domain:designsystem` | the shared components, the styles of the glass, the card, four icons | none; `:core:ui` becomes `api` |
| `:domain:web` | the scheme `http` | none |
| `:core:common` | `formatInteger` | none |
| `:core:ui` | the glass, the header, the zoom, the end of the header of the panel, the share sheet of an image, `Context.openImage` | none |
| `:core:media` | the two use cases of the original image, two parameters of `NetworkImage` | adds `:core:common`, `:core:logging` |
| `:feature:vnlist` | the shared components, the field in glass, the tap on a card, UI types for the panel | adds `:domain:vnformatting` |
| `:app` | the navigation, the Koin module, the tests | adds `:feature:vndetails` |

No library is added. `androidx.core.ktx` and `androidx.activity.compose`, already in the catalog, reach one or two more modules. Any other module or library: stop.

## Rules applied
- Product and UI: `PROD-2`, `PROD-3`, `PROD-5`, `PROD-7`, `PREF-1`, `PREF-3`, `UI-1`, `UI-2`, `UI-3`, `UI-6`, `UI-7`, `UI-8`, `UI-9`, `UI-12`. Step 1 amends `UI-1` and creates UI-13 and SPEC-20. Owners: [overview](../../product/overview.md), [preferences](../../product/preferences.md), [UI principles](../../product/ui-principles.md).
- API: `API-CLI-8`, `API-CLI-11`, `API-FLD-7`, `API-PIT-19`, `API-PIT-26`, `API-PIT-27`. Owners: [client rules](../../api/client-rules.md), [field sets](../../api/field-sets.md), [pitfalls](../../api/pitfalls.md).
- Modules and data: `ARCH-DEP-1`, `ARCH-DEP-3`, `ARCH-DEP-10`, `ARCH-MOD-7`, `ARCH-MOD-9`, `ARCH-DATA-1`, `ARCH-DATA-16`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md), [data layer](../../architecture/data-layer.md).
- State: `ARCH-STATE-1`, `ARCH-STATE-2`, `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-8` to `ARCH-STATE-13`, `ARCH-STATE-18` to `ARCH-STATE-22`. Owner: [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Navigation and security: `ARCH-NAV-1`, `ARCH-NAV-5`, `ARCH-NAV-6`, `ARCH-NAV-8`, `ARCH-NAV-10`, `ARCH-NAV-11`, `SEC-6`, `SEC-11`. Owners: [navigation and adaptive](../../architecture/navigation-and-adaptive.md), [security and privacy](../../architecture/security-and-privacy.md).
- Tests: `TEST-3`, `TEST-8`, `TEST-11`, `TEST-12`, `TEST-13`, `TEST-14`, `QUAL-2`, `QUAL-10`. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Which tabs exist at the end of the lot? | All six. The five others show "Not available yet" until lot L9 | owner, 2026-12-29 |
| Q2 | What becomes of the popularity in percent? | The same percentage, computed in the app from the number of votes: votes / 150, at most 100, "<1%" below 1. No request for a rank | owner, 2026-12-29 |
| Q3 | What does Summary hold? | Also the description, as plain text with the spoilers hidden, and the external links | owner, 2026-12-29 |
| Q4 | How is a hidden image shown? | It is always blurred in the carousel. In the gallery, the button "Show image" reveals this image only, until the gallery closes; saving and sharing wait for it. Never automatically. The same rule will hold for spoiler images | owner, 2026-12-29 |
| Q5 | Which header? | The cover cropped on the full width, the tabs over it. The fade of 80 dp of this answer is replaced by Q14 | owner, 2026-12-29 |
| Q6 | How are the values shown? | Tiles. Votes and popularity are tinted and have a level bar: red below 4, yellow from 4, green from 7; popularity green from 10 %, yellow from 1 %, neutral below | owner, 2026-12-29 |
| Q7 | What does the panel look like in read mode? | The final controls, inactive, ready for lot L10: exact vote between two separate buttons; the vote as a tile in the header, and in the corner of the cover of `VnCard`; an invitation to log in with an icon. The parts are shared in `:domain:designsystem` | owner, 2026-12-29 |
| Q8 | Which gallery? | Round buttons over the image, in glass since Q14, and the shared `TopFade`. A tap hides or shows them. Inertia when a zoomed image is flung; a double tap zooms twice, and the third resets | owner, 2026-12-29 |
| Q9 | What does the collapsed header show? | A strip of the image, without a title | owner, 2026-12-29 |
| Q10 | Which tests go beyond the JVM? | Six instrumented Compose tests and two journeys. No Robolectric | owner, 2026-12-29 |
| Q11 | How does the page read its data? | The public data from `VnDetailsRepository` as a `Flow`, the entry of the user from `VnListRepository`, and nothing of one in the other. `refreshDetails` compares the age, asks VNDB when needed and returns nothing; a use case reads the remote age. `Cached` is removed | owner, 2026-12-29, review of the pull request 223 |
| Q12 | Where is the code that saves and shares an image? | In two use cases of `:core:media`, `DownloadImageUseCase` and `ShareImageUseCase`. The app does not purge the shared copies: the cache directory is enough | owner, 2026-12-29, review of the pull request 223 |
| Q13 | How does "Exact vote" work? | A minus and a plus button of 0.1 around the vote, inactive in this lot and active in lot L10. The value always shows the vote, also a whole one, and "None" only without a vote. No cross: how a vote is removed is decided in lot L10 | owner, 2026-12-29 |
| Q14 | Which elements are in liquid glass, and with which technique? | The search field of My VN list, the tabs as a floating capsule with a fade of 32 dp under it, the back button of the page and of the gallery, the counters and the controls of the gallery. The version that draws the same on every API from 26; since 2026-12-30, a shader from API 33 (E30 of [errata](errata.md#errata)). The status bar and the panels stay as they are. The logic is shared, and every later specification considers glass | owner, 2026-12-29, review of the pull request 223 |

The other points that `docs/process/lots.md` asked to specify: the cache budget stays the one of lot L3, 100 visual novels; the panel is above the bottom bar below 600 dp and in the detail pane from 600 dp; the key is `VnDetailsKey`, given with `parametersOf(key)`.

## Reading order
| Order | File | Read when |
|---|---|---|
| 1 | [README.md](README.md) | always |
| 2 | [contracts.md](contracts.md) | always |
| 3 | [behaviour.md](behaviour.md) | always |
| 4 | [steps.md](steps.md) | always |
| 5 | [tests.md](tests.md) | always |
| 6 | [references.md](references.md) | only when a step or a criterion cites it |
| 7 | [errata.md](errata.md) | before correcting a document, and at the end of the lot |

## Known risks
- The gestures behave differently between the versions of Android: the prototype ran on API 37.2 and on API 26, not on the versions between them. The three tests of the gestures run on both CI versions.
- An instrumented run whose installation fails ends with "BUILD SUCCESSFUL" and 0 test, as seen on API 26: the criterion 3 reads the number of tests.
- At each frame, a glass element blurs what is behind it: with a shader from API 33, and below with nine reduced copies and fourteen enlarged ones. Its cost was measured on emulators only, without a conclusion (P6 of [references](references.md#prototypes-and-measurements)): the owner scrolls on a device before the merge of the pull requests 3 and 5.
- The glass lets the image through, so the contrast of its text depends on the image: see the open point.
- The gallery is a `Dialog` with its own window: its system bars are set on that window, not on the one of the Activity. A change of Compose could move the window; `VnDetailsFlowTest.theGalleryZoomsAndGoesBack` does not see the bars, the journey `vndetails_save_share` does.
- A long description or 57 languages make the page long: the column is not lazy, because its content is bounded by one visual novel.
- VNDB can change the enumeration of the platforms and of the languages: an unknown code shows its text, and the page keeps working.

## Stop conditions
Stop and ask the owner if: a module or a library outside the table above is needed; the scanner of the release APK reports the provider; a rule of `AGENTS.md` blocks a step; an image and the text differ on something that the text does not decide; a gesture cannot be reproduced with the text; the glass needs a third look for an API level; M1 is above its threshold.

## Open points
- Deferred to L9: what do the five other tabs show, and how is the description formatted? Until then: "Not available yet", and the plain text of [behaviour](behaviour.md#the-plain-description).
- Deferred to L10: how are the controls of the panel edited, how is a vote removed, and what do the minus and plus buttons do without a vote and at the bounds? The rules already decided for "Exact vote" are in [the panel](behaviour.md#the-panel-edit-your-lists). Until then: every control is inactive, and `ChoiceChip` has `onClick = null`.
- Deferred to L16: do the tones of the votes need a contrast of 4.5, and how does TalkBack read the whole page? Until then: at least 3.8 on their tile, and the descriptions of [behaviour](behaviour.md#behaviour).
- Deferred to L16: does the glass need a contrast of 4.5 on every image? Until then: the tints of [the glass](behaviour.md#the-glass), whose worst cases are in H13 of [references](references.md#hypotheses), the lowest being 2.59 for the selected tab on a black image in light.
- Confirm at implementation: the fluidity of the scroll of My VN list (pull request 3) and of the page (pull request 5) on a physical device. Rule: the owner scrolls both and sees no stutter that the version without glass does not have. Fallback: the pull request stays a draft and the owner decides.
- Confirm at implementation: on API 26, the glass follows an image that arrives after it was drawn. Rule: it looks as on API 37.2. It does not today: at the first opening of a page, the tabs, the back button and the counter keep the look of the empty header until the page or the carousel moves (3 openings of 3 on 2026-12-30, emulator; correct when the image is in the cache). `observeContent` reads the scrolls and the pages, and nothing says that an image has arrived. Fallback: the pull request 6 stays a draft and the owner decides where the correction goes, because it changes production code.
- Confirm at implementation: the pull gesture and the share sheet on API 26. Rule: both behave as on API 37.2. Fallback: the pull request stays a draft and the difference is shown to the owner.
