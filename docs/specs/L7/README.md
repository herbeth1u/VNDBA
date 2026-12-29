# Lot L7 - My VN list
Purpose: show the list of the user as cards that they can sort, filter by text and filter with a panel, all on the device, so that the list of lot L5 becomes usable.
Status: draft, last reviewed 2026-12-28

## Identification
- Needs: L5, merged. It also builds on L1, L3, L4, L6 and LT, all merged. Base: `v5`.
- Consumes: the list and its pure functions, the synchronisation state, the session, the preferences and the design system. The table is in [contracts](contracts.md#consumes).
- Exposes: `NetworkImage`, `VnCard`, `VnCardPlaceholder`, `FloatingPanel`, `VnListCriteriaRepository`, `voteChip`, two icons, `withoutAutoFocus` and `ListCriteriaTestRule`. The signatures are in [contracts](contracts.md#exposes).
- Risk: medium. The gestures of the panel share the finger with the scroll of its content: a prototype proves them, and an instrumented test replays them.

## Scope
In, in order:
1. ADR 0033 and the amended documents (step 1).
2. The module `:core:media`: Coil, its own HTTP client, and the image that can be blurred (step 2).
3. The order of the status sort, the vote chips, and the stored sort and filters (step 3).
4. The card of a visual novel, the floating panel and its accent, three icons, the icon of the field (step 4).
5. The screen: the loading in the shape of the cards, the filter field, the cards under a fade, the panel "Advanced filters", the fast scroller, the empty result, the banner of an expired session (step 5).
6. Four instrumented tests, six journeys, the replay of the measurements of lot L3, the closing (steps 6 and 7).

Out:
- The details of a visual novel and the tap on a card: lot L8.
- The edit of an entry: lot L10. This lot writes nothing to VNDB.
- The search of all visual novels, whose results use the same card: lot L11.
- A grid, a second column, and the count of entries on a label: not planned in any lot.
- The full accessibility pass, with the focus of a hardware keyboard and the contrast of the chips: lot L16.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:core:media` (new, Android) | everything | `:core:network` |
| `:data:vnlist` | the order, the chips, the stored selection | adds `:data:preferences`, `:core:info`, `:core:logging` |
| `:core:ui` (new, Android) | the panel, and the generic code moved to it in step 5 ([errata](errata.md), E14) | none |
| `:domain:designsystem` | the card, the icons, the field | adds `:core:media` and `:core:ui` |
| `:feature:vnlist` | the screen | adds `:data:preferences` and `:core:ui` |
| `:feature:login`, `:feature:preferences` | the import of `LoadingBar` | adds `:core:ui` |
| `:app` | the image loader, the debug button, the tests | adds `:core:media` and `:core:ui` |

The libraries added are `coil-compose` and `coil-network-okhttp` 3.7.0, validated in [dependencies](../../architecture/dependencies.md). `androidx.datastore.preferences` and `androidx.activity.compose`, already in the catalog, reach one more module each. Any other module or library: stop.

## Rules applied
- Product and UI: `PROD-2`, `PROD-3`, `PROD-5`, `PROD-7`, `PREF-1`, `PREF-3`, `UI-1`, `UI-2`, `UI-3`, `UI-5`, `UI-6`, `UI-8`, `UI-9`, `UI-11`. Step 1 amends `UI-1`. Owners: [overview](../../product/overview.md), [preferences](../../product/preferences.md), [UI principles](../../product/ui-principles.md).
- Modules and data: `ARCH-DEP-1`, `ARCH-DEP-3`, `ARCH-MOD-4`, `ARCH-MOD-9`, `ARCH-MOD-12`, `ARCH-DATA-8`, `ARCH-DATA-14`, `ARCH-DATA-17`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md), [data layer](../../architecture/data-layer.md).
- State: `ARCH-STATE-2` to `ARCH-STATE-7`, `ARCH-STATE-9`, `ARCH-STATE-10`, `ARCH-STATE-12`, `ARCH-STATE-17`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-21`, `ARCH-STATE-22`. Owner: [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Navigation, libraries and security: `ARCH-NAV-8`, `ARCH-NAV-10`, `DEPS-1`, `DEPS-3`, `DEPS-7`, `DEPS-9`, `DEPS-10`, `SEC-6`. Owners: [navigation and adaptive](../../architecture/navigation-and-adaptive.md), [dependencies](../../architecture/dependencies.md), [security and privacy](../../architecture/security-and-privacy.md).
- Tests: `TEST-3`, `TEST-8`, `TEST-10`, `TEST-11`, `TEST-12`, `TEST-13`, `QUAL-2`, `QUAL-6`, `QUAL-10`. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Which card? | The cover at the start, a centred title and its chips; a compact card in a narrow list. The vote badge is cut by the bottom-start corner of the card and has no border. The threshold is left to the architect: 310 dp of list width | owner, 2026-12-28 |
| Q2 | What is at the top of the screen? | The filter field alone, in place of the title bar, with a filter icon and not a search icon. The screen stays edge-to-edge | owner, 2026-12-28 |
| Q3 | How do the cards pass behind the field? | They scroll behind the field and the status bar, under a fade at the top only, always drawn. The rule "Title text must never scroll under the status bar or the search bar" is deleted. Since 2026-12-29 the fade covers the status bar only (errata E10) | owner, 2026-12-28 |
| Q4 | What does the panel look like? | The images `panel` and `panel-end`: header in the blue of 3.x, `#2979FF`, with white text in both themes, unless the dynamic colours apply (Q15), replaced on 2026-12-29 by `primary` with `onPrimary` in every theme (errata E7); the number of active filters under the count; icons on "Sort by" and "Filter by"; built-in labels in their colours; rectangular vote chips | owner, 2026-12-28 |
| Q5 | Which votes does a chip select? | Those with the same first number: 8 is 8.0 to 8.9, 10 is 10 only. The chips combine with OR | owner, 2026-12-28 |
| Q6 | What does the text search? | The two titles. Not the notes | owner, 2026-12-28 |
| Q7 | What is the default sort? | Status, Playing first | owner, 2026-12-28 |
| Q8 | How are the entries of one status ordered? | The last changed first, in both directions | owner, 2026-12-28 |
| Q9 | Does a new sort reset the direction? | No, the direction is kept | owner, 2026-12-28 |
| Q10 | Is the typed text kept? | During the session only: it is empty at each new start | owner, 2026-12-28 |
| Q11 | Which tests go beyond the JVM? | Four instrumented Compose tests and one new journey. No Robolectric | owner, 2026-12-28 |
| Q12 | How does the panel open and close? | By a tap on its header, by a swipe on its header, and by a swipe down in its content when the content was at its top at the start of the gesture | owner, 2026-12-28 |
| Q13 | Which colours for the vote badge? | Three, the same in both themes: red below 4, amber from 4 to 6.9, green from 7 | owner, 2026-12-28 |
| Q14 | What happens to the fade when the field leaves? | It shrinks with the field, down to the status bar and 16 dp: replaced on 2026-12-29 by the height of the status bar at all times (errata E10) | owner, 2026-12-28 |
| Q15 | Which colours has the header with the dynamic colours? | `primary` for the background, `onPrimary` for the text and the icon. The blue of 3.x stays when the dynamic colours are off or unavailable: replaced on 2026-12-29 by the same pair in every theme (errata E7) | owner, 2026-12-28 |
| Q16 | What does the compact card leave out? | The hours of the length, "Medium" and not "Medium (10 - 30 hours)", and the custom labels. The wide card shows both | owner, 2026-12-28 |
| Q17 | What does the screen show while it loads? | A shimmer in the shape of the field and of the cards, at their place, for the first reading and for the first synchronisation. No linear bar | owner, 2026-12-28 |
| Q18 | Does the field stay when the list scrolls? | No. It leaves by the distance of the scroll, and it comes back as soon as the list scrolls the other way, wherever the list is | owner, 2026-12-28 |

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
- The gestures behave differently between the versions of Android: the prototype ran on API 37.2 and on API 26, not on the versions between them. `VnListFlowTest.theTextThenThePanelFilterTheList` runs on both CI versions; if it fails on one, the pull request 6 waits for the correction.
- Another Back handler becomes the last one added, and Back leaves the app with the panel expanded: the same test fails.
- A list of 3,000 entries is slow to prepare on an old device: M1 to M4 say it, and the owner decides.
- The host of the images answers with a redirect one day: the client follows none, the covers stay empty, and the app keeps working. The remedy is a parameter of `createOkHttpClient`.

## Stop conditions
Stop and ask the owner if: a module or a library outside the table above is needed; the scanner of the release APK reports Coil; a rule of `AGENTS.md` blocks a step; an image and the text differ on something that the text does not decide; the gestures of Q12 cannot be reproduced with the pseudo-code; one of M1 to M4 is above its threshold.

## Open points
- Deferred to L8: what does a tap on a card open? Until then: `VnListContent` gives no `onClick`, so the card is not clickable and has no ripple.
- Deferred to L8: when does the button of the debug build that opens a sample detail disappear? With the first real details, in lot L8, whose scope in [lots](../../process/lots.md#l8---vn-details-core) names the files to delete. Until then: the button is hidden (errata E12).
- Deferred to L16: how does a hardware keyboard reach a detail that opens beside the list, how does it move between the list and the panel, and do the coloured chips need a higher contrast? Until then: the scaffold does not move the focus (`ARCH-NAV-14`), the default focus order of Compose, and the colours of [behaviour](behaviour.md#the-card).
