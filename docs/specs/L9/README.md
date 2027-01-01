# Lot L9 - VN details: tabs
Purpose: fill the tabs of a visual novel, and give a character and a release their own page, from the data of VNDB and within one spoiler level.
Status: draft, last reviewed 2027-01-01

## Identification
- Needs: L8 and LP, merged into `v5`. Base: `v5`.
- Consumes: the page, the cache and the glass of L8, the formatted text and the links of LP, the preferences of L6, the card of L7, the client of L2, the remote configuration of LT. The table is in [contracts](contracts.md#consumes).
- Exposes: the keys of a character and of a release, the typed identifiers, the shared card, the sheet of a pane. The signatures are in [contracts](contracts.md#exposes).
- Risk: medium, the number of states of the page: seven tabs, three parts that load one after the other, and one spoiler level over all of them.

## Scope
In, in order:
1. ADR 0041 and the documents (step 1).
2. The characters and the releases with their typed identifiers, the requests and the cache of their pages, the age of the releases (step 2).
3. The three preferences, the shared card, the sheet and the components (step 3).
4. The requests by part, the sheet "Page options", Tags and Relations (step 4).
5. Releases with its filters, Covers, Characters and Staff (step 5).
6. The page of a character and the page of a release (step 6).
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
| `:support:vndbmodel` | two identifiers | none |
| `:support:vndbclient` | four filters | none |
| `:data:vndetails` | typed identifiers and codes, new fields, the table of the pages | none |
| `:data:config` | one key | none |
| `:data:preferences` | three preferences | adds `:support:vndbmodel` (`api`) |
| `:data:vnlist` | the entries of a set | none |
| `:domain:vndetails` | the parts, two use cases | none |
| `:domain:vnformatting` | the shared card, the dates | adds `:data:preferences` (`api`) |
| `:domain:designsystem` | four components, an icon, five colours | none |
| `:core:ui` | `PaneSheet` | none |
| `:feature:vndetails` | the tabs and the two pages | none |
| `:feature:vnlist` | the card that moves | none |
| `:feature:preferences` | two sections | adds `:domain:vnformatting` |
| `:app` | the entity, the navigation, the addresses, the tests | none |

No library and no module is added. Any other module or library: stop.

## Rules applied
- Product and UI: `PROD-5`, `PROD-7`, `PREF-1`, `PREF-4`, `PREF-5`, `PREF-6`, `UI-1`, `UI-5` to `UI-9`, `UI-12`, `UI-13`, `UI-14`. Owners: [overview](../../product/overview.md), [preferences](../../product/preferences.md), [UI principles](../../product/ui-principles.md).
- API: `API-CLI-5`, `API-CLI-7`, `API-CLI-8`, `API-CLI-10`, `API-PIT-2`, `API-PIT-9`. Owners: [client rules](../../api/client-rules.md), [pitfalls](../../api/pitfalls.md).
- Modules and data: `ARCH-DEP-1`, `ARCH-DEP-7`, `ARCH-DEP-10`, `ARCH-MOD-7`, `ARCH-DATA-5`, `ARCH-DATA-10`, `ARCH-DATA-15`, `ARCH-DATA-16`, `ARCH-DATA-18`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md), [data layer](../../architecture/data-layer.md).
- State: `ARCH-STATE-5` to `ARCH-STATE-13`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-21` to `ARCH-STATE-24`. Owner: [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Navigation: `ARCH-NAV-5`, `ARCH-NAV-6`, `ARCH-NAV-8`, `ARCH-NAV-9`, `ARCH-NAV-10`, `ARCH-NAV-15`. Owner: [navigation and adaptive](../../architecture/navigation-and-adaptive.md).
- Tests: `TEST-3`, `TEST-8`, `TEST-11`, `TEST-12`, `TEST-13`, `TEST-14`, `QUAL-10`. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Can a tag appear in two sections? | No. Genres first, then Popular with the 10 best rated of the others, then the categories | owner, 2026-12-31 |
| Q2 | Which categories? | Those of the API: Content, Technical, Sexual. The database dumps of VNDB stay out | owner, 2026-12-31 |
| Q3 | How are the traits grouped? | Under the root group that the API gives | owner, 2026-12-31 |
| Q4 | Where do the sexual tags go? | In their own section, the last one, closed. A preference, off by default, opens it. Never in Popular | owner, 2026-12-31 |
| Q5 | How is the spoiler level changed on the page? | One level for the whole page, forgotten with it, applied before the sections. A round button and the word "Change" of each tab open the sheet "Page options", inside the detail pane | owner, 2026-12-31 |
| Q6 | How is a false tag shown? | As on VNDB: only its own spoiler level hides it. Below "Spoil me!" it is shown without a mark. At "Spoil me!" it is struck through, with a dashed outline. The same for a trait | owner, 2026-12-31 |
| Q7 | Which colours for the accuracy? | Five equal steps, from green at 2.4 to red below 0.6 | owner, 2026-12-31 |
| Q8 | Which sections of tags are open? | Genres, Popular, Content and Technical | owner, 2026-12-31 |
| Q9 | How are the relations shown? | By type, with the card of My VN list, its vote and its labels | owner, 2026-12-31 |
| Q10 | What does a card say of a visual novel that is not in the list? | Nothing, in this lot and in lot L11 | owner, 2026-12-31 |
| Q11 | How is a character shown? | A card by role in the tab, and a page per character | owner, 2026-12-31 |
| Q12 | How are the releases shown? | One list by date, and a page per release with everything that the API gives, images included | owner, 2027-01-01 |
| Q13 | Where are the filters of the releases? | In the sheet, with a line from 10 releases, and two preferences for the default languages and platforms | owner, 2027-01-01 |
| Q14 | What if no release matches? | The line stays, and the empty state has a button that opens the filters | owner, 2027-01-01 |
| Q15 | How is the staff shown? | By role, for each edition | owner, 2027-01-01 |
| Q16 | Does a person have a page? | Yes, in lot L18, with the producers. In this lot, "Voiced by" is a plain text | owner, 2027-01-01 |
| Q17 | How long are the releases kept? | 72 hours, with their own remote key | owner, 2027-01-01 |
| Q18 | Which addresses open in the app? | All those of the tabs, of a character and of a release | owner, 2027-01-01 |
| Q19 | Is there a tab Covers? | Yes, between Releases and Staff, from the images of the releases, in their own shape, in cards | owner, 2027-01-01 |
| Q20 | Which tests on a device? | Instrumented Compose tests and journeys. No Robolectric | owner, 2027-01-01 |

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
Stop and ask the owner if: a field of the block 5 of [contracts](contracts.md#5-the-requests-datavndetails) is refused by the API; the sheet leaves its pane or the predictive Back closes the page under it, and the fallback does not correct it; `:data:preferences` cannot depend on `:support:vndbmodel`; a module or a library outside the table is needed; a test on a device needs a real account.

## Open points
- Confirm at implementation: Back after a rotation on a page opened by a link, with the sheet open. Rule: the sheet closes first. Fallback: `PaneSheet` is composed after the first frame (step 4).
- Deferred to L18: the links from the names of the staff, the voices, the developers and the publishers. Until then: plain texts.
- Deferred to L19: the tap on a tag or on a trait. Until then: the chips are not buttons.
