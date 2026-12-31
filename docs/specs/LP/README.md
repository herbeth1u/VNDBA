# Lot LP - Description parser
Purpose: show a description as VNDB does, with its styles, its links and its spoilers, and open the links to visual novels in the app.
Status: draft, last reviewed 2026-12-31

## Identification
- Needs: L8, merged. It also builds on L1, L2, L6 and LT, all merged. Base: `v5`.
- Consumes: the page of a visual novel, the entry of the list, the preferences, the navigator, the custom tab. The table is in [contracts](contracts.md#consumes).
- Exposes: `ParseDescriptionUseCase` with its styles, links and spoilers, `FormattedText`, `deepLinkKey` and `AppNavigator.openLink`, `openAppLinkSettings`, and [the inventory of the addresses of VNDB](behaviour.md#the-addresses-of-vndb). The signatures are in [contracts](contracts.md#exposes).
- Risk: medium. The links from outside depend on the version of Android and on a setting of the user. Prototypes on API 26 and API 37.2 prove the design, and instrumented tests replay it.

## Scope
In, in order:
1. ADR 0039, the amended documents and the inventory of the addresses of VNDB (step 1).
2. The parser of the texts of VNDB, tested by examples, with random texts and on 400 real descriptions (step 2).
3. The formatted description in Summary, with a button to show and to hide each spoiler (step 3).
4. The links to visual novels that open in the app: from a description, from "External links" and, from Android 12, from another app (step 4).
5. The row of Preferences that lets the user allow these links (step 5).
6. Nine instrumented tests, one journey, the closing (step 6).

Out:
- The descriptions of the characters, the links to a tab of a visual novel (`/v17/chars`, `/v17/tags`, `/v17/releases`, `/v17/staff`) and to characters, releases and staff: lot L9, with the same parser, the same composable and the same function `deepLinkKey`.
- Every other address of VNDB: [the inventory](behaviour.md#the-addresses-of-vndb) gives the lot of each one, or says that the app never opens it. Until its lot, it opens in a custom tab or in the browser.
- The links from another app on Android 8 to 11 (Q11).
- The notes of the user in the panel "Edit your lists", which stay a plain text: lot L10 edits them.
- The full accessibility pass: lot L16.
- The verification of `vndb.org` by Android: it asks for a file on this site, which does not belong to the project.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:domain:descriptionparser` | the parser | none. `kotlinx-serialization-json`, already in the catalog, for its tests only |
| `:domain:designsystem` | `FormattedText`, its types, two strings; `UiText.Joined` leaves | none |
| `:core:ui` | the functions that open the system page about the links of an app | none |
| `:feature:vndetails` | the description, the start of its spoilers, `onOpenLink` | leaves `:domain:web` |
| `:feature:preferences` | the section "Links" | none: it already uses `:core:ui` |
| `:app` | the alias of `MainActivity` that takes the links, the deep links, Back and Up on the page of a link, the choice between the app and a custom tab, the tests | adds `:domain:web` |

No other edge and no library is added. Any other module or library: stop.

## Rules applied
- Product and UI: `PROD-5`, `PREF-5`, `UI-8`, `UI-9`, `UI-12`, `UI-13`, `UI-14`. Owners: [overview](../../product/overview.md), [preferences](../../product/preferences.md), [UI principles](../../product/ui-principles.md).
- API: `API-PIT-10`, `API-TEST-3`, `API-TEST-4`, `API-TEST-8`. Owners: [pitfalls](../../api/pitfalls.md), [fixtures and tests](../../api/fixtures-and-tests.md).
- Modules: `ARCH-DEP-1`, `ARCH-DEP-3`, `ARCH-DEP-5`, `ARCH-DEP-11`, `ARCH-MOD-7`, `ARCH-MOD-9`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md).
- State: `ARCH-STATE-2`, `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-9` to `ARCH-STATE-13`, `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-21`, `ARCH-STATE-22`, `ARCH-STATE-24`. Owner: [state and ViewModels](../../architecture/state-and-viewmodels.md).
- Navigation and security: `ARCH-NAV-3`, `ARCH-NAV-5`, `ARCH-NAV-6`, `ARCH-NAV-11`, `SEC-12`. Step 1 creates ARCH-NAV-15 and SPEC-21, and amends `SEC-12`. Owners: [navigation and adaptive](../../architecture/navigation-and-adaptive.md), [security and privacy](../../architecture/security-and-privacy.md), [writing specs](../../process/writing-specs.md).
- Tests: `TEST-8`, `TEST-9`, `TEST-11`, `TEST-12`, `TEST-13`, `TEST-14`, `QUAL-10`. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Does the lot stop at the parser? | No: it also shows the formatted description in Summary, with a shared composable that lot L9 uses for the characters | owner, 2026-12-30 |
| Q2 | What does a tag that is never closed do? | The same as on VNDB: it applies to the end of the text | owner, 2026-12-30 |
| Q3 | How is a spoiler shown? | A button in the text, "Show spoiler" then "Hide spoiler", in red with the look of `ChoiceChip`. The passage appears after it on a neutral background with rounded corners | owner, 2026-12-30 |
| Q4 | Does the spoiler level of the preferences apply? | Yes: the spoilers start shown only when the level of the VN is "Spoil me!", which includes "Spoil me if finished" on a finished VN. Hide and Minor start hidden. The button works in all cases | owner, 2026-12-30 |
| Q5 | Where does a link open? | A link to a visual novel opens its page in the app, every other link in a custom tab. The app also takes the links to visual novels that are opened from another app, from Android 12 (Q11). The other pages come with their lots (Q12) | owner, 2026-12-30 |
| Q6 | How does the user allow these links from Android 12? | With a row of Preferences, which opens the system page about the links of the app. It is shown from Android 12 only | owner, 2026-12-30 |
| Q7 | Do bare ids and bare addresses become links? | Yes, as on VNDB. An address is written in full | owner, 2026-12-30 |
| Q8 | On which texts is the parser evaluated? | On 300 visual novels and 100 characters, read live by a contract test, on demand and never in CI. No text of VNDB is in the repository | owner, 2026-12-30 |
| Q9 | Which tests need Android? | Instrumented Compose tests in CI for the spoiler, the link of a description, the links from outside and the row of Preferences, and one journey. No Robolectric | owner, 2026-12-30 |
| Q10 | Which Activity receives a link from outside? | `MainActivity`, with the default launch mode and no other Activity between the browser and it | owner, 2026-12-31 |
| Q11 | Which addresses does the app claim? | Only those it can open, with and without `www`. Android 8 to 11 cannot tell `/v17` from the other pages of VNDB, so the app takes no link from outside there | owner, 2026-12-31 |
| Q12 | What of the other addresses of VNDB? | This lot identifies them all and gives each one its lot. The tabs of a visual novel are specified and done in lot L9. What the API can feed and no lot had is planned in the lots L17 (quotes), L18 (producers) and L19 (tags, traits, list of the user), in 5.0.0 | owner, 2026-12-31 |
| Q13 | Where do Back and the button of the top bar go on the page of a link from outside? | Back returns to the app that held the link. The button goes up to My VN list, with one pane and with two | owner, 2026-12-31 |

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
- VNDB changes its grammar: the contract test finds a visible tag. Compare with the code of VNDB in [the sources](references.md#sources), then correct the parser and its examples in the same pull request.
- `FormattedText` recomposes without end when the composition reads the layout of its text: the instrumented tests of the page time out with "pending recompositions". Apply step 3 as written.
- The six tests of `DeepLinkFlowTest` were not prototyped with the final entry point. The same cases were run by hand on API 37.2 ([measurements](references.md#prototypes-and-measurements)). After the last Back no Activity of the app is resumed: a wait of Compose then never ends, so read the state as [the instrumented tests](tests.md#the-instrumented-tests) say.
- A browser can ask Android to close the screens of the running app before it opens a link: Chrome does. The page then takes their place, and the next start of the app is on My VN list. Accepted by the owner (2026-12-31): Chrome sends these flags, and the app follows them (Q10).
- A manufacturer has no system page about the links of an app: the page of the app in the system settings opens.
- The user does not allow `vndb.org`: from Android 12, the links of other apps open in the browser, as before the lot.

## Stop conditions
Stop and ask the owner if: a real text shows another result than on `vndb.org` and the correction contradicts Q2 or Q7; the filter of the manifest claims another address than the pages of visual novels on API 37.2, or any address on API 26; a link needs another entry point than `MainActivity`; the look of a spoiler cannot follow the images; a library or a module edge seems necessary.

## Open points
- Deferred to L9: which tabs of a visual novel, and which pages of characters, releases and staff, open in the app? Until then: `deepLinkKey` returns null for them, their links open in a custom tab, and the intent filter does not claim them.
- Deferred to L11: does the address of a search on VNDB open Search? Until then: `deepLinkKey` returns null for it, its link opens in a custom tab, and the intent filter does not claim it.
- Confirm at implementation: what the card of the recent apps opens after Back on the page of a link, which was not measured. Rule: the page of the link or My VN list are both accepted, and the pull request says which one. Fallback: stop and ask the owner when the app shows anything else, or crashes.
