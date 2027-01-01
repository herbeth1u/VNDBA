# ADR 0039: A description is formatted as on VNDB, and a link to a page of VNDB opens in the app

Purpose: record how the texts of VNDB are read and shown, which links open in the app, and how a link from another app enters it and leaves it.
Status: Accepted. Amends [0036](0036-details-page-gallery-and-shared-components.md). Amended by [0041](0041-tabs-entity-pages-and-the-sheet-of-a-pane.md)
Date: 2026-12-31

## Context
- [ADR 0036](0036-details-page-gallery-and-shared-components.md) shows the description as plain text with the spoilers hidden, and left its format open.
- The API returns a description with its tags, and real texts hold tags that are never closed, literal brackets and relative links (`API-PIT-10`).
- Every link opened in a custom tab (`SEC-12`), also a link to a visual novel that the app can show.
- The project does not own `vndb.org`, so Android cannot verify the links of the app. From Android 12, the user allows them in a system page.
- `pathAdvancedPattern` of an intent filter exists from API 31 only. Before, Android ignores it.

## Decision
Status: Decided by the project owner on 2026-12-30 (Q1 to Q9 of the [specification](../specs/LP/README.md#questions-answered)).

**The description.**
- Lot LP does not stop at the parser: it also shows the formatted description in Summary, with a shared composable that lot L9 uses for the characters (Q1).
- A tag that is never closed applies to the end of the text, as on VNDB (Q2).
- A spoiler is a button in the text, "Show spoiler" then "Hide spoiler", in red with the look of `ChoiceChip`. The passage appears after it on a neutral background with rounded corners (Q3).
- The spoilers start shown only when the spoiler level of the VN is "Spoil me!", which includes "Spoil me if finished" on a finished VN (`PREF-5`). Hide and Minor start hidden. The button works in all cases (Q4).
- Bare ids and bare addresses become links, as on VNDB. An address is written in full (Q7).

**The links.**
- A link to a visual novel opens its page in the app, every other link in a custom tab. The app also takes the links to visual novels that are opened from another app, from Android 12 (Q5).
- A row of Preferences opens the system page about the links of the app, from Android 12 only (Q6).

**The tests.**
- The parser is evaluated on 300 visual novels and 100 characters, read live by a contract test, on demand and never in CI. No text of VNDB is in the repository (Q8).
- Instrumented Compose tests in CI cover the spoiler, the link of a description, the links from outside and the row of Preferences, with one journey. No Robolectric (Q9).

Status: Decided by the project owner on 2026-12-31 (Q10 to Q13 of the same table).
- `MainActivity` receives a link from outside, with the default launch mode and no other Activity between the browser and it (Q10).
- The app claims only the addresses that it can open, with and without `www`. Android 8 to 11 cannot tell `/v17` from the other pages of VNDB, so the app takes no link from outside there (Q11).
- Lot LP identifies all the other addresses of VNDB and gives each one its lot, in [the addresses of VNDB](../product/vndb-links.md). The tabs of a visual novel are specified and done in lot L9. What the API can feed and no lot had is planned in the three lots L17, L18 and L19, delivered in 5.0.0 before L16 ([roadmap](../roadmap.md), review of the pull request 234) (Q12).
- On the page of a link from outside, Back returns to the app that held the link. The button of the top bar goes up to My VN list, with one pane and with two (Q13).

Status: Decided, by the merge of the specification, for the choices of the architect.
- One function, `deepLinkKey` of `:app`, serves the links from inside and from outside. It is the only one that knows which addresses are pages of the app.
- An alias of `MainActivity` carries the intent filter, and a resource enables it from API 31: a filter cannot be switched off for a version of Android, and an alias can.
- The page of a link is on top of the stack of My VN list, so the saved stacks restore it and the link is opened once.

## Alternatives considered
The full list is in the [references of lot LP](../specs/LP/references.md#rejected-options).

| Alternative | Why it was not retained |
|---|---|
| An unclosed tag becomes a text | Rejected by the owner (Q2): VNDB applies it to the end |
| A spoiler that opens on a tap on a blurred or a masked text, or without a button to hide it again | Rejected by the owner (Q3): nothing says that it is a spoiler, or that a second tap hides it |
| A passage with a red tint behind it | Not kept by the owner (Q3): the neutral background reads better |
| All links in a custom tab | Rejected by the owner (Q5) |
| A corpus of texts of VNDB in the repository | Rejected by the owner (Q8): it gets old, and these texts belong to their authors |
| `android:autoVerify` | Impossible: it needs a file on `vndb.org` |
| `LinkActivity`, an Activity without a screen that passes the link to `MainActivity` in an extra | Rejected by the owner (Q10): it asks for an extra, `onNewIntent` and a link in the state of `AppViewModel`, for what the default launch mode does with the saved stack |
| `launchMode="singleTask"` on `MainActivity` | A tap on the icon closes the custom tab that is open above the app |
| `launchMode="singleTop"` on `MainActivity` | A link over the running app stacks its page on the former screens, so Back shows them and not the app that held the link (Q13) |
| The filter in `MainActivity` without an alias | It cannot be switched off before API 31 |
| Nine `pathPattern` (`/v1.*` to `/v9.*`), which work on API 26 | Rejected by the owner (Q11): they claim `/v17/chars` and `/v17.3`, which the app cannot open |
| A page below a visual novel that opens the visual novel | Rejected by the owner (Q11) |
| `UriDeepLinkMatcher` of Navigation 3 | It works on `android.net.Uri`, so the rule would not be tested on the JVM (not verified). One expression and `VnId.parse` are enough |
| The contract test in a `:data` module with the VNDB client | `:data` cannot use the parser (`ARCH-DEP-5`) |
| Koin or the ViewModel for the start of each spoiler | It is a pure UI state (`ARCH-STATE-2`) |

## Consequences
- This record amends [ADR 0036](0036-details-page-gallery-and-shared-components.md): the description of Summary is formatted, and its spoilers can be shown.
- `ARCH-NAV-15` is created in [navigation and adaptive](../architecture/navigation-and-adaptive.md), and `ARCH-NAV-3` and `ARCH-NAV-6` name its exception. `SEC-12` in [security and privacy](../architecture/security-and-privacy.md), `API-PIT-10` in [pitfalls](../api/pitfalls.md), `API-TEST-3` in [fixtures and tests](../api/fixtures-and-tests.md) and `ARCH-MOD-7` in [modules](../architecture/modules.md) are amended.
- `SPEC-21` is created in [writing specifications](../process/writing-specs.md): every later lot says which addresses of VNDB show its content, and whether they open in the app (owner, 2026-12-31, review of the pull request 231).
- A lot that opens another address adds its case to `deepLinkKey`, its path to the intent filter and their tests, and updates [the addresses of VNDB](../product/vndb-links.md).
- LP needs L8, and L9 needs LP: LP is on the critical path of the [roadmap](../roadmap.md).
- L16 also needs L17 (quotes), L18 (producer pages) and L19 (tag and trait pages, link to the list of the user). `/quote`, `/producer`, `/tag` and `/trait` are used by 5.0.0.
- `MainActivity` is exported, so another app can send any address to it. The address only goes through `deepLinkKey`, and is never opened, logged or shown.
- Accepted: until the user allows `vndb.org`, and always on Android 8 to 11, the links of other apps open in the browser.
- Accepted: a browser can ask Android to close the screens of the running app before it opens a link, as Chrome does. The page then takes their place.

## Evidence summary
Measured with throwaway prototypes, which are not in the repository, on emulators with API 26 and API 37.2, indicative. The details are in the [references of lot LP](../specs/LP/references.md#prototypes-and-measurements).
- Parser: 0 difference with the code of VNDB on 21,449 texts, and 0 visible tag in the 385 texts of the contract test.
- Filter: exact on API 37.2. On API 26, `pathAdvancedPattern` is ignored, and no address is offered once the alias is disabled.
- Back: with `finish()` alone, Back over the running app shows its former screen. With `moveTaskToBack` before, it returns to the app that held the link (API 37.2).
- Not verified: the card of the recent apps after Back, the end of the process on the page of a link, a link opened without `FLAG_ACTIVITY_NEW_TASK`, Chrome with the alias, an update of Android 11 to 12 with the app installed, a release build.

## Open points
- What does the card of the recent apps open after Back on the page of a link? Lot LP, in its pull requests.
- Which tabs of a visual novel, and which pages of characters, releases and staff, open in the app? Answered by [ADR 0041](0041-tabs-entity-pages-and-the-sheet-of-a-pane.md).
- Does the address of a search on VNDB open Search? Lot L11.
- What do the pages of quotes, producers, tags and traits show, and how does the user reach them? Lots L17, L18 and L19.
