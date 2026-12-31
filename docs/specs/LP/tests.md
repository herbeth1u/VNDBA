# Lot LP - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of lot LP.
Status: draft, last reviewed 2026-12-31

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | Planned | The existing rules run on the new classes without a change: `ArchitectureTest` (step 2, step 3, step 4 and step 5). Rules 24, 25 and 26 matter most: `:domain:designsystem` gets a text component that knows no type of the parser |
| Guards | Planned | `checkModuleGraph` accepts the lot without a new edge (step 2), and `checkComposeStability --strict` accepts the new types of the design system (step 3) |
| JVM unit tests | Planned | The parser by examples and with random texts (step 2), the presentation and the ViewModel of the page (step 3), the addresses and the navigator (step 4) |
| DAO tests on the JVM | Not planned | No table, query or DAO changes: the lot reads `description` and `observeEntry` as lot L8 left them, which `VnListDaoTest.observeEntryFollowsOneEntry` covers |
| Koin tests | Not planned | No Koin definition is added or changed: the parser and the two ViewModels keep their constructors. `AppModuleTest` keeps resolving them |
| Contract tests | Planned | `DescriptionContractTest` reads 400 real descriptions (step 2) |
| Robolectric tests | Not planned | Owner decision (Q9). What needs Android here is the layout of a text with buttons, the taps on it and the resolution of an intent: the instrumented tests run them on a real Android, in a blocking CI job |
| Instrumented Compose tests | Planned | Two tests of `VnDetailsFlowTest`, six of `DeepLinkFlowTest` and one of `PreferencesFlowTest` (step 6) |
| Journeys | Planned | `deep_links` (step 6). It covers what a test cannot do: allow `vndb.org` in the system page, then open a link from another app |

### Test list
The conventions are those of [testing](../../process/testing.md): JUnit 4, `runTest(UnconfinedTestDispatcher())`, the class under test from Koin (`TEST-13`), mocks for the Repositories of other modules (`TEST-12`). No test asserts on elapsed time (`TEST-11`). In the tables below, "the same" is the file of the row above.

| Test | File | Verifies | Cites |
|---|---|---|---|
| `ParseDescriptionUseCaseTest`, ten tests | `domain/descriptionparser/src/test/kotlin/org/vndba/domain/descriptionparser/ParseDescriptionUseCaseTest.kt` | [the examples below](#the-examples-of-the-parser) | `API-PIT-10` |
| `ParseDescriptionFuzzTest.anyTextIsParsed` | `domain/descriptionparser/src/test/kotlin/org/vndba/domain/descriptionparser/ParseDescriptionFuzzTest.kt` | [random texts](#random-texts) | LP-I1, LP-I2, LP-I3 |
| `DescriptionContractTest.theRealDescriptionsAreReadWhole` | `domain/descriptionparser/src/test/kotlin/org/vndba/domain/descriptionparser/DescriptionContractTest.kt` | [the real descriptions](#the-real-descriptions) | LP-I4, `API-TEST-3`, `API-TEST-8` |
| `VnDetailsPresentationTest.theDescription` (rewritten) | `feature/vndetails/src/test/kotlin/org/vndba/feature/vndetails/VnDetailsPresentationTest.kt` | null without a part; one passage for two texts in a row; one passage per spoiler, in order; each of the six styles; the link | `ARCH-STATE-24` |
| `VnDetailsViewModelTest.theDescriptionIsParsed` (rewritten) | `feature/vndetails/src/test/kotlin/org/vndba/feature/vndetails/VnDetailsViewModelTest.kt` | "[b]a[/b] [spoiler]secret[/spoiler]" gives the passage "a" in bold then " ", and the spoiler "secret" | `ARCH-STATE-21` |
| `VnDetailsViewModelTest.theSpoilersStartShownAtSpoilMeOnly` | the same | `areSpoilersShown` is false for Hide and Minor and true for "Spoil me!"; with Hide and "Spoil me if finished": false without an entry, false with the label Playing, true with the label Finished, false again when the label leaves. No request is made | LP-I6, `PREF-5` |
| `DeepLinksTest.onlyThePagesOfVisualNovelsHaveAKey` | `app/src/test/kotlin/org/vndba/app/navigation/DeepLinksTest.kt` | every address of [the table of the addresses](behaviour.md#opening-a-link-of-the-app) | LP-I7 |
| `AppNavigatorTest.aLinkOfTheAppStacksItsPageOnce` | `app/src/test/kotlin/org/vndba/app/navigation/AppNavigatorTest.kt` | `openLink` returns true and stacks v17 on the current stack; the same link again returns true and adds nothing; v18 is stacked on v17; `https://vndb.org/c17` returns false and changes nothing | `ARCH-NAV-5` |
| `AppNavigatorTest.onlyThePageOfALinkIsAtTheLink` | the same | with `isFromLink` and the stack My VN list, v17: `atLink` is true; false after v18 is stacked, true again after `goBack`; false on another destination; false with My VN list alone. Without `isFromLink`, the same stack gives false | Q13 |
| `VnDetailsFlowTest.aSpoilerIsShownThenHidden` | `app/src/androidTest/kotlin/org/vndba/app/VnDetailsFlowTest.kt` | [the instrumented tests](#the-instrumented-tests) | LP-I5 |
| `VnDetailsFlowTest.aLinkOfTheDescriptionOpensItsPageAndBackReturns` | the same | the same section | `ARCH-NAV-5` |
| `DeepLinkFlowTest.aLinkStartsTheApp` | `app/src/androidTest/kotlin/org/vndba/app/DeepLinkFlowTest.kt` | the same section | Q13 |
| `DeepLinkFlowTest.aLinkLeavesTheRunningAppAsItWas` | the same | the same section | LP-I10 |
| `DeepLinkFlowTest.upOnALinkOpensMyVnList` | the same | the same section | Q13 |
| `DeepLinkFlowTest.aLinkWaitsForTheWelcomeAnswer` | the same | the same section | Q10 |
| `DeepLinkFlowTest.aLinkIsOpenedOnce` | the same | the same section | LP-I9 |
| `DeepLinkFlowTest.theAppClaimsThePagesOfVisualNovelsOnly` | the same | the same section | LP-I8 |
| `PreferencesFlowTest.theRowOfTheLinksIsShownFromAndroid12` | `app/src/androidTest/kotlin/org/vndba/app/PreferencesFlowTest.kt` | the same section | Q6 |
| Journey `deep_links` | `app/src/journeysTest/deep_links.journey.xml` | [the journey](#the-journey) | Q9 |

`ParseDescriptionUseCaseTest.aSpoilerIsHidden` and the three other tests of lot L8 are replaced by the new ones: the parser now gives the text of a spoiler, and the screen hides it (LP-I5).

#### The examples of the parser
Notation: `"text"` is a `Text`, followed by its styles and `-> link`; `Spoiler(...)` holds its texts; `\n` is a line break. `S` is `https://vndb.org`.

| Test | Source | Result |
|---|---|---|
| `theStylesAreKept` | `a [b]b[/b] c` | `"a "`, `"b"` Bold, `" c"` |
| the same | `[i]a[/i][u]b[/u][s]c[/s]` | `"a"` Italic, `"b"` Underline, `"c"` Strikethrough |
| the same | `[B]a[/b]` | `"a"` Bold |
| `theTagsNestAsOnVndb` | `[b][i]a[/i][/b]` | `"a"` Bold Italic |
| the same | `[b]a[i]b[/b]c` | `"a"` Bold, `"b[/b]c"` Bold Italic |
| the same | `[b][quote]a[/quote][/b]` | `"[quote]a[/quote]"` Bold |
| `anUnclosedTagAppliesToTheEnd` | `a [b]b c` | `"a "`, `"b c"` Bold |
| the same | `a [spoiler]b` | `"a "`, `Spoiler("b")` |
| the same | `[url=https://a.org/x]b` | `"b"` -> `https://a.org/x` |
| the same | `[From [url=https://a.org/[/url]A]` | `"[From "`, `"A]"` -> `https://a.org/[/url` |
| `aLinkHasAWholeAddress` | `[url=/c200]Sara[/url]` | `"Sara"` -> `S/c200` |
| the same | `[From [url=https://a.org/]A[/url]]` | `"[From "`, `"A"` -> `https://a.org/`, `"]"` |
| the same | `[url=/v1]v2 [b]x[/b][/url]` | `"v2 [b]x[/b]"` -> `S/v1` |
| `aBareIdIsALink` | `See v17, c1 and d9#4.2.` | `"See "`, `"v17"` -> `S/v17`, `", "`, `"c1"` -> `S/c1`, `" and "`, `"d9#4.2"` -> `S/d9#4.2`, `"."` |
| the same | `av17 v17a v17-x x-v17 _v17 év17 v0 v017` | one text, unchanged |
| `aBareAddressIsALink` | `See https://vndb.org/v17.` | `"See "`, `"https://vndb.org/v17"` -> itself, `"."` |
| the same | `see [url=https://a.org x` | `"see [url="`, `"https://a.org"` -> itself, `" x"` |
| `aSpoilerHoldsItsTexts` | `a [spoiler] [b]b[/b] c [/spoiler] d` | `"a "`, `Spoiler("b" Bold, " c")`, `" d"` |
| the same | `[spoiler]a[spoiler]b[/spoiler]c[/spoiler]` | `Spoiler("abc")` |
| the same | `[spoiler]a[/spoiler][spoiler]b[/spoiler]` | `Spoiler("a")`, `Spoiler("b")` |
| the same | `[spoiler] [/spoiler]a` | `"a"` |
| `rawAndCodeKeepTheirTags` | `[raw][b]x[/b] v17[/raw]` | `"[b]x[/b] v17"` |
| the same | `[code]a  [b]x[/b][/code]b` | `"a  [b]x[/b]"` Code, `"\nb"` |
| `aBlockIsOnItsOwnLine` | `a[quote]b[/quote]c` | `"a\n"`, `"b"` Quote, `"\nc"` |
| the same | `a\n[quote]\nb[/quote]\nc` | the same result |
| `theBlankSpaceIsReduced` | `  a  b\r\n\n\n\nc \n` | `"a b\n\nc"` |
| the same | the empty text, `  \n`, `[b][/b]` | the empty list |
| `anUnknownBracketIsAText` | `[sic] [url]a[/url] [url=a.org]b[/url] [/b]` | one text, unchanged |

#### Random texts
`ParseDescriptionFuzzTest` builds 20,000 texts with `Random(2026)`: each is 1 to 30 fragments, drawn from this list and put side by side:
```
[b] [/b] [i] [/i] [u] [/u] [s] [/s] [B] [/B] [spoiler] [/spoiler] [quote] [/quote] [code] [/code] [raw] [/raw]
[url=/c1] [url=https://a.org/b] [url= [/url] [url] [From [ ]
one space, two spaces, "\n", "\n\n\n", "\r\n", a, é, _, -, ., v17, v0, d9#4.2, https://vndb.org/v17, http://a.org.
```
For each text, the checks of `DescriptionChecks.kt` (same folder, shared with the contract test). The visible characters of a text are its characters without `isWhitespace()`. The tags are what matches `\[/?(?i:b|i|u|s|spoiler|quote|code|raw|url)[^ \t\n\x0B\f\]]*]`.
```kotlin
/** The visible text of the parts is in the source, in order, and only tags are missing. */
internal fun assertKeepsTheText(raw: String, parts: List<DescriptionPart>)

/** No empty text, no space or line break too many outside code, and both ends are visible. */
internal fun assertIsTidy(parts: List<DescriptionPart>)
```
1. `assertKeepsTheText`: the visible characters of the result are a subsequence of those of the source, and the visible characters of the source without its tags are a subsequence of those of the result.
2. `assertIsTidy`: no `Text` is empty; the list does not start or end with a space or a line break, and neither does a `Spoiler`; in a run of neighbour texts of one group, there are never two spaces in a row or three line breaks in a row, when no text of the run has the style `Code`.
3. A failure prints the source text. The result does not depend on the machine: the seed is fixed.

#### The real descriptions
`DescriptionContractTest` runs with `./gradlew contractTest`, never with `test`: the name of the class is enough (`ContractTestConventionPlugin`). It needs no token.
1. It sends four POST requests to `https://api.vndb.org/kana`, one after the other, with `java.net.http.HttpClient` of the JDK, `Content-Type: application/json`, `User-Agent: VNDBA-contract-test`, a connect timeout of 10 seconds and a request timeout of 15 seconds, and no retry:

   | Path | Body |
   |---|---|
   | `/vn` | `{"fields":"description","sort":"votecount","reverse":true,"results":100,"page":1}`, then the pages 2 and 3 |
   | `/character` | `{"fields":"description","sort":"id","results":100,"page":1}` |

2. Each answer has the status 200 and 100 results. At least 300 of the 400 descriptions are not null.
3. `kotlinx.serialization.json` reads `results`, `id` and `description` as a `JsonObject`, without a DTO.
4. Each description passes `assertKeepsTheText` and `assertIsTidy`. When it holds neither `[raw]` nor `[code]`, in any case, no text of the result matches the expression of the tags above.
5. A failure gives the ids and never stops at the first one. The person who runs the test then compares the text with its page on `vndb.org`: when VNDB shows the same tag, the id goes to the constant `MALFORMED: Set<String>` of the test, which is empty at the start and skips only the check on the visible tags. When VNDB shows another result, the parser is wrong.

It does not use the VNDB client of the app: `:domain` cannot use `:support:vndbclient` or `:support:vndbtesting` (`ARCH-DEP-1`, `ARCH-DEP-11`), and `:data`, which can, cannot use the parser (`ARCH-DEP-5`).

#### The instrumented tests
All run on the real graph over `FakeVndb`, at 320x640 dp in CI. A tap on a button of the text is `performSemanticsAction(SemanticsActions.OnClick)`: on this screen the panel can cover it.

| Test | Steps |
|---|---|
| `VnDetailsFlowTest.aSpoilerIsShownThenHidden` | The page "Alpha", whose description is "Before [spoiler]the secret[/spoiler] after.". No node has "the secret". "Show spoiler": "the secret" exists, "Show spoiler" does not. "Hide spoiler": back to the start |
| `VnDetailsFlowTest.aLinkOfTheDescriptionOpensItsPageAndBackReturns` | The page "Alpha", whose description is "See [url=/v18]the sequel[/url].". `performScrollTo().performFirstLinkClick()` on the description: the page "Beta" is displayed. Back: the page "Alpha" |
| `DeepLinkFlowTest.aLinkStartsTheApp` | No Activity runs. The intent of `https://www.vndb.org/v17` displays the page "Alpha". Back: the app is left |
| `DeepLinkFlowTest.aLinkLeavesTheRunningAppAsItWas` | Start the app with the intent of its icon and choose the destination Search. The intent of `https://vndb.org/v17`: the page "Alpha". Back: the app is left. The intent of the icon again: Search is selected |
| `DeepLinkFlowTest.upOnALinkOpensMyVnList` | The intent of v17, then a tap on "Navigate back": My VN list, with "You are not logged in", and the page "Alpha" does not exist. Back: the app is left |
| `DeepLinkFlowTest.aLinkWaitsForTheWelcomeAnswer` | `consent.repository.setCrashReports(Consent.Unknown)`, then the intent of v17: "Welcome to VNDBA", and the page "Alpha" does not exist. "Decline": the page "Alpha" |
| `DeepLinkFlowTest.aLinkIsOpenedOnce` | The intent of v17, then `recreate()` on the resumed Activity, and wait for the new one: the page "Alpha". Back: the app is left |
| `DeepLinkFlowTest.theAppClaimsThePagesOfVisualNovelsOnly` | `queryIntentActivities` for the package of the app. From API 31, a result for `https://vndb.org/v1`, `https://vndb.org/v17/`, `https://vndb.org/v9999999?view=1#top`, `http://vndb.org/v17` and `https://www.vndb.org/v17`; none for `/v`, `/v0`, `/v017`, `/v17.3`, `/v17/chars`, `/v/rand`, `/v12345678`, `/c17`, `/u17` and `/` of `https://vndb.org`, nor for `https://example.org/v17`. Below API 31, none for all of them |
| `PreferencesFlowTest.theRowOfTheLinksIsShownFromAndroid12` | In Preferences, the button with the text of `preferences_vndb_links` exists from API 31, and does not exist below |

- `theAppClaimsThePagesOfVisualNovelsOnly` and `theRowOfTheLinksIsShownFromAndroid12` have `@MinSdkTest`: the filter and the row depend on the version of Android. The seven others have none, and the five others of `DeepLinkFlowTest` cannot run on API 26, where no link reaches the app.
- "The app is left" means that every Activity of the app is stopped or destroyed (E9): `ActivityLifecycleMonitorRegistry`, read on the main thread, polled until `TIMEOUT_MILLIS` without a wait of Compose, as in `WelcomeFlowTest.backLeavesTheAppWithoutAChoice`.
- The intent of a link is `Intent(Intent.ACTION_VIEW, link.toUri())` with `CATEGORY_BROWSABLE`, `setPackage(<the app>)` and `FLAG_ACTIVITY_NEW_TASK`, started from the target context. The package avoids the choice of Android 12, which only the journey covers.
- `DeepLinkFlowTest` starts its Activity itself, so its Compose rule is `createEmptyComposeRule(ComposeUiTestConfig(effectContext = launchEffects.effectContext))` of `androidx.compose.ui.test.junit4.v2`, in order 4. The rules of orders 0 to 3 are those of `VnDetailsFlowTest`, without `ListCriteriaTestRule`.
- An `@After` calls `finishAndRemoveTask()`, on the main thread, on every Activity that `ActivityLifecycleMonitorRegistry` knows, in every `Stage`: no rule closes an Activity that the test starts itself.

#### The journey
`deep_links.journey.xml`, name "Deep links". Its description says: API 31 or more, a real network, the Welcome screen already answered, and `vndb.org` not allowed yet. Actions, in order:
1. In Settings, then Preferences, scroll to "Links" and tap its only row.
2. Verify that the system page of the app about the links opens. Tap "Add link", choose `vndb.org` and confirm.
3. Press Back until the app is shown, then verify that Preferences shows the section "Links".
4. Go to the launcher, start the settings of Android, then run `adb -s <emulator> shell am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d https://vndb.org/v8832`.
5. Verify that the app shows the page of this visual novel, and that its description shows links.
6. Tap a link of the description that names another visual novel. Verify that its page opens in the app. Press Back and verify that the first page is shown. Press Back again and verify that the settings of Android are shown.
7. Run the command of action 4 with `https://vndb.org/v20431`. Tap "Show more", then "Show spoiler", verify that the passage is on a neutral background, tap "Hide spoiler" and verify that the passage is gone. Tap the button "Navigate back" of the top bar and verify that My VN list is shown.
8. Run the command of action 4 with `https://vndb.org/v17/chars`, then with `https://vndb.org/c17`. Verify each time that the browser opens, and not the app.

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| Null, empty or blank description, or only tags | no section "Description" | `ParseDescriptionUseCaseTest.theBlankSpaceIsReduced`, `VnDetailsPresentationTest.theDescription` |
| Tag without its closing tag, as in v13802 | applies to the end of the text | `ParseDescriptionUseCaseTest.anUnclosedTagAppliesToTheEnd` |
| `[url=` without its bracket | a text, whose address is a link | `ParseDescriptionUseCaseTest.aBareAddressIsALink` |
| Closing tag inside the address of a link, as in v17863 | the address goes to the first `]`, as on VNDB, and the link applies to the end of the text | `ParseDescriptionUseCaseTest.anUnclosedTagAppliesToTheEnd` |
| Closing tag that does not match the top | a text | `ParseDescriptionUseCaseTest.theTagsNestAsOnVndb` |
| Literal brackets | a text | `ParseDescriptionUseCaseTest.anUnknownBracketIsAText` |
| Id next to a letter, a digit, `_` or `-` | a text | `ParseDescriptionUseCaseTest.aBareIdIsALink` |
| Two, then three spaces; two, then three line breaks | one space; two line breaks | `ParseDescriptionUseCaseTest.theBlankSpaceIsReduced` |
| Empty spoiler | nothing, no button | `ParseDescriptionUseCaseTest.aSpoilerHoldsItsTexts` |
| Spoiler below the sixth line | "Show more", then its button; the passage is never cut by the fold | journey `deep_links` |
| Level that changes while the page is open | every spoiler goes back to its start | `VnDetailsViewModelTest.theSpoilersStartShownAtSpoilMeOnly` |
| The link of the page that is already on top | nothing is added, one Back leaves it | `AppNavigatorTest.aLinkOfTheAppStacksItsPageOnce` |
| Id 0, id with a leading zero, id over `Int.MAX_VALUE` | not a page of the app | `DeepLinksTest.onlyThePagesOfVisualNovelsHaveAKey` |
| Page below a visual novel, revision, id of more than 7 digits | the app is not offered: the browser opens | `DeepLinkFlowTest.theAppClaimsThePagesOfVisualNovelsOnly` |
| Link from another app on Android 8 to 11 | the app is not offered: the browser opens | `DeepLinkFlowTest.theAppClaimsThePagesOfVisualNovelsOnly` |
| Link received on the Welcome screen | it waits for the answer | `DeepLinkFlowTest.aLinkWaitsForTheWelcomeAnswer` |
| Link received while the app runs | Back returns to the app that held the link, not to the former screen | `DeepLinkFlowTest.aLinkLeavesTheRunningAppAsItWas` |
| Activity recreated after a link | the link is not opened again | `DeepLinkFlowTest.aLinkIsOpenedOnce` |
| Visual novel that VNDB does not know | "Visual novel not found", the state of lot L8 | `VnDetailsFlowTest.aCardOpensThePageAndBackReturns` |

## Acceptance criteria
1. `./gradlew :domain:descriptionparser:test` passes, with the 20,000 random texts.
2. `./gradlew :domain:descriptionparser:contractTest` passes on a developer machine: 400 entries, no visible tag outside `MALFORMED`. The pull request gives the date and the number of descriptions read.
3. `./gradlew checkComposeStability --strict` reports no unstable parameter for `FormattedText`, `Description` and `SummaryContent`.
4. The description, the styles, the spoilers and the row of Preferences look like the images of [behaviour](behaviour.md#the-description-in-summary), light and dark, at a font scale of 1 and of 2.
5. A page whose description has a link is idle once it is drawn: the two tests of `VnDetailsFlowTest` end, which they cannot do when `FormattedText` recomposes without end.
6. The nine instrumented tests pass on API 37.2, and the two that have `@MinSdkTest` pass on API 26, in the two CI jobs.
7. The journey `deep_links` passes on API 37.2.
8. All the gates of [testing](../../process/testing.md) pass, as separate invocations.

## Measurements
| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| Not applicable: the cost of the parser was measured on texts over 20 times longer than the longest real one ([references](references.md#prototypes-and-measurements)), and it runs outside the main thread | - | - | - |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| Not applicable: `docs/roadmap.md` gives no gate to LP | - | - |
