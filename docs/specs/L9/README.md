# Lot L9 - VN details: tabs
Purpose: fill the tabs of a visual novel, and give a character and a release their own page, from the data of VNDB and within the levels that the user accepts.
Status: draft, last reviewed 2027-01-01

## Identification
- Needs: L8 and LP, merged into `v5`. Base: `v5`.
- Consumes: the page, the cache and the glass of L8, the formatted text and the links of LP, the preferences of L6, the card of L7, the client of L2, the remote configuration of LT. The table is in [contracts](contracts.md#consumes).
- Exposes: the keys of a character and of a release, the typed identifiers, the shared card, the shared gallery, the sheet of a pane and the options of a page. The signatures are in [contracts](contracts.md#exposes).
- Risk: medium, the number of states of the page: seven tabs, three parts with their own request, and three levels over all of them.

## Scope
In, in order:
1. ADR 0041 and the documents (step 1).
2. The data modules and the domain modules of the characters and of the releases, with their typed identifiers, their requests, their caches and the age of the releases (step 2).
3. The two preferences, the shared card, the shared gallery, the sheet and the components (step 3).
4. The requests by part, the sheets "Page options" and "Release options", Tags and Relations (step 4).
5. Releases with its filters, Covers, Characters and Staff (step 5).
6. The page of a character and the page of a release, each in its own feature module (step 6).
7. Their addresses, from inside and from outside (step 7).
8. The tests on a device, the journeys, the measurement (steps 8 and 9).

Out:
- The pages of a producer and of a person, and the links to them: lot L18. Their names are plain texts here.
- The pages of a tag and of a trait, and the tap on a chip: lot L19.
- The edition of the list: lot L10. The panel does not change.
- The "Other instances" of a character: the API does not give them ([references](references.md#rejected-options)).
- The quotes: lot L17.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:support:vndbmodel` | two identifiers; `Spoiler` and `ExtLink`, which three data modules use | none |
| `:support:vndbclient` | four filters | none |
| `:data:character` (new) | the characters of a visual novel, and a character | `:support:vndbmodel`, `:support:vndbclient`, `:core:common`, `:core:logging` |
| `:data:release` (new) | the releases of a visual novel, and a release | the same |
| `:data:vndetails` | loses the two above; the lengths of the relations; the visual novels of a character and of a release | none |
| `:data:config` | one key | none |
| `:data:preferences` | two preferences | adds `:support:vndbmodel` (`api`) |
| `:data:vnlist` | the entries of a set | none |
| `:domain:vndetails` | the parts | adds `:data:character` and `:data:release` (`api`) |
| `:domain:character` (new) | the page of a character: its model and its two use cases | `:data:character`, `:data:vndetails` and `:data:config` (`api`) |
| `:domain:release` (new) | the page of a release: its model and its two use cases | `:data:release`, `:data:vndetails` and `:data:config` (`api`) |
| `:domain:session` | the login and the logout clear three caches | adds `:data:character` and `:data:release` |
| `:domain:vnformatting` | the shared card, the dates, the texts that two features show | adds `:data:preferences`, `:data:character`, `:data:release` (`api`) and `:core:network` |
| `:domain:designsystem` | the gallery, the options and the parts of a page, four components, an icon, five colours | none |
| `:core:ui` | `PaneSheet`, `LevelSlider`, `FastScroller` for the grids | none |
| `:feature:vndetails` | the tabs | adds `:data:character`, `:data:release`, `:data:config` |
| `:feature:character` (new) | the page of a character | `:domain:character`, `:domain:vnformatting`, `:domain:designsystem`, `:domain:descriptionparser`, `:data:vnlist`, `:data:preferences`, `:core:common`, `:core:logging`, `:core:media`, `:core:ui` |
| `:feature:release` (new) | the page of a release | the same, with `:domain:release` in place of `:domain:character` |
| `:feature:vnlist` | the card that moves | none |
| `:feature:preferences` | one section; its slider moves to `:core:ui` | adds `:domain:vnformatting` |
| `:app` | the entities, the Koin modules, the navigation, the addresses, the tests | adds the two new data modules and the two new features |

The six new modules are in `settings.gradle.kts`. No library is added. Any other module or library: stop.

## Rules applied
- Product and UI: `PROD-5`, `PROD-7`, `PREF-1`, `PREF-4`, `PREF-5`, `PREF-6`, `UI-1`, `UI-5` to `UI-9`, `UI-12`, `UI-13`, `UI-14`. Owners: [overview](../../product/overview.md), [preferences](../../product/preferences.md), [UI principles](../../product/ui-principles.md).
- API: `API-CLI-5`, `API-CLI-7`, `API-CLI-8`, `API-CLI-10`, `API-PIT-2`, `API-PIT-9`. Owners: [client rules](../../api/client-rules.md), [pitfalls](../../api/pitfalls.md).
- Modules and data: `ARCH-DEP-1`, `ARCH-DEP-2`, `ARCH-DEP-6`, `ARCH-DEP-7`, `ARCH-DEP-10`, `ARCH-MOD-4`, `ARCH-MOD-7`, `ARCH-MOD-8`, `ARCH-MOD-9`, `ARCH-DATA-5`, `ARCH-DATA-10`, `ARCH-DATA-15`, `ARCH-DATA-16`, `ARCH-DATA-18`, `ARCH-DATA-19`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md), [data layer](../../architecture/data-layer.md).
- State: `ARCH-STATE-5` to `ARCH-STATE-14`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-21` to `ARCH-STATE-24`. Owner: [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Navigation: `ARCH-NAV-5`, `ARCH-NAV-6`, `ARCH-NAV-8`, `ARCH-NAV-9`, `ARCH-NAV-10`, `ARCH-NAV-15`. Owner: [navigation and adaptive](../../architecture/navigation-and-adaptive.md).
- Tests: `TEST-3`, `TEST-8`, `TEST-11`, `TEST-12`, `TEST-13`, `TEST-14`, `QUAL-10`. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Can a tag appear in two sections? | No. Genres first, then Popular with the 10 best rated of the others, then the categories | owner, 2026-12-31 |
| Q2 | Which categories? | Those of the API: Content, Technical, Sexual. The database dumps of VNDB stay out | owner, 2026-12-31 |
| Q3 | How are the traits grouped? | Under the root group that the API gives | owner, 2026-12-31 |
| Q4 | Where do the sexual tags go? | They are shown at the level "Explicit" only, in the section Sexual, the last one, open. Popular picks its 10 tags with the sexual ones, before they are hidden. The sexual traits follow the same rule | owner, 2027-01-01 |
| Q5 | How are the levels changed on the page? | One sheet, "Page options", inside the detail pane, the same on the three pages: spoilers, sexual content, violent content, from the preferences, with the same sliders as the screen Preferences. A round button and the word "Change" of a tab open it. The choices survive the end of the process and are forgotten with the page | owner, 2027-01-01 |
| Q6 | How is a false tag shown? | As on VNDB: only its own spoiler level hides it. Below "Spoil me!" it is shown without a mark. At "Spoil me!" it is struck through, with a dashed outline. The same for a trait | owner, 2026-12-31 |
| Q7 | Which colours for the accuracy? | Five equal steps, from green at 2.4 to red below 0.6 | owner, 2026-12-31 |
| Q8 | Which sections of tags are open? | Genres, Popular, Content and Technical | owner, 2026-12-31 |
| Q9 | How are the relations shown? | By type, with the card of My VN list, its vote and its labels | owner, 2026-12-31 |
| Q10 | What does a card say of a visual novel that is not in the list? | The card is shown as usual, and no chip and no text says that it is not in the list, in this lot and in lot L11 | owner, 2026-12-31 |
| Q11 | How is a character shown? | A card by role in the tab, and a page per character | owner, 2026-12-31 |
| Q12 | How are the releases shown? | One list by date, and a page per release with everything that the API gives, images included | owner, 2027-01-01 |
| Q13 | Where are the filters of the releases? | In their own sheet, "Release options", opened by a line that is always shown, and two preferences for the default languages and platforms | owner, 2027-01-01 |
| Q14 | What if no release matches? | The line stays, and the empty state has a button that opens the filters | owner, 2027-01-01 |
| Q15 | How is the staff shown? | By role, for each edition | owner, 2027-01-01 |
| Q16 | Does a person have a page? | Yes, in lot L18, with the producers. In this lot, "Voiced by" is a plain text | owner, 2027-01-01 |
| Q17 | How long are the releases kept? | 72 hours, with their own remote key | owner, 2027-01-01 |
| Q18 | Which addresses open in the app? | All those of the tabs, of a character and of a release | owner, 2027-01-01 |
| Q19 | Is there a tab Covers? | Yes, between Releases and Staff, from the images of the releases, in their own shape, in cards | owner, 2027-01-01 |
| Q20 | Which tests on a device? | Instrumented Compose tests and journeys. No Robolectric | owner, 2027-01-01 |
| Q21 | Where does the code of a character and of a release live? | `/character` in `:data:character` and `/release` in `:data:release`; the requests on `/vn` stay in `:data:vndetails`, and a use case combines them. No rule for the other endpoints. Each page has its feature module, and its use cases have theirs, `:domain:character` and `:domain:release`, and the gallery is shared. A tap on a portrait opens it | owner, 2027-01-01 |
| Q22 | Can two requests of a page run together? | Yes, for different parts. A pull is then never ignored because another part is loading. `API-CLI-5` is amended | owner, 2027-01-01 |
| Q23 | How wide are the tabs on a large screen? | The grids take the whole detail pane, with as many columns as it can hold. The texts keep their 640 dp. In a narrow pane, the portrait of a character is 56 dp wide | owner, 2027-01-01 |
| Q24 | Does each page have its own text when it is not saved on this device? | Yes: the visual novel, the character and the release each have theirs | owner, 2027-01-01 |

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
- `BottomSheet` of Material 3 is an experimental API: if an update changes it, only `PaneSheet.kt` changes.
- The order of the Back handlers after a recreation: step 4 confirms it, and has a fallback.
- A visual novel with more than 100 releases needs two requests, and its images make the answer larger: M1 measures the read of the largest one.
- VNDB adds a role, a type or a category: the unknown value has its place in every list, and no crash is possible.
- The `genres` list comes from the remote configuration, with its local default (`PREF-1`).

## Stop conditions
Stop and ask the owner if: a field of the block 5 of [contracts](contracts.md#5-the-requests-datacharacter-datarelease-and-datavndetails) is refused by the API; the sheet leaves its pane or the predictive Back closes the page under it, and the fallback does not correct it; `:data:preferences` cannot depend on `:support:vndbmodel`; a module or a library outside the table is needed; a test on a device needs a real account.

## Open points
- Confirm at implementation: Back after a rotation on a page opened by a link, with a sheet open. Rule: the sheet closes first. Fallback: `PaneSheet` is composed after the first frame (step 4).
- Deferred to L18: the links from the names of the staff, the voices, the developers and the publishers. Until then: plain texts.
- Deferred to L19: the tap on a tag or on a trait. Until then: the chips are not buttons.
