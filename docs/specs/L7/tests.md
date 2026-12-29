# Lot L7 - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of lot L7.
Status: draft, last reviewed 2026-12-28

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | Planned | The existing rules run on `:core:media` and on the new classes without a change: `ArchitectureTest` (step 2, step 3, step 4 and step 5) |
| Guards | Planned | `checkModuleGraph` accepts the new edges (step 2, step 3 and step 5), `checkComposeStability --strict` the new composables (step 4 and step 5), the scanner and the reproducible release accept Coil (step 2) |
| JVM unit tests | Planned | The order and the chips, the store on real files (step 3), the request of an image (step 2), the colours (step 4), the ViewModel and its texts (step 5) |
| DAO tests on the JVM | Not planned | No table, entity or query changes. The existing DAO tests of lot L3 cover `observeCards` and `observeLabels` |
| Koin tests | Planned | `VnListKoinControlTest` (step 3) and `AppModuleTest` (step 3 and step 5) |
| Contract tests | Not planned | No endpoint and no field set changes, and the existing contract test of `:data:vnlist` reads the same fields. The host of the images is not part of the API: the journey `vnlist_browse` loads real covers |
| Robolectric tests | Not planned | Owner decision (Q11). The instrumented Compose tests run the same screen on a real Android runtime, in a blocking CI job |
| Instrumented Compose tests | Planned | The four tests of `VnListFlowTest`, and `SyncFlowTest` adapted to the new screen (step 6) |
| Journeys | Planned | `vnlist_browse` is new; `login_expired`, `login_session`, `sync_first`, `sync_foreground` and `sync_offline` are adapted (step 6) |

### Test list
The conventions are those of [testing](../../process/testing.md): JUnit 4, `runTest(UnconfinedTestDispatcher())`, `MainDispatcherRule` for a ViewModel (`TEST-3`), a collection in `backgroundScope`, `declareMock` for the Repositories of other modules (`TEST-12`), the class under test from Koin (`TEST-13`). No test asserts on elapsed time (`TEST-11`).

`data/vnlist/src/test/kotlin/org/vndba/data/vnlist/TestSupport.kt` gets one helper, written as `preferencesLife` of `:data:preferences`:
```kotlin
/** One life of the app on the files of [directory]. At the end the application and the stores are closed (`TEST-10`). */
internal suspend fun <T> TestScope.criteriaLife(
    directory: File,
    preferences: MutableStateFlow<UserPreferences> = MutableStateFlow(UserPreferences.Default),
    reporter: ErrorReporter = RecordingErrorReporter(),
    block: suspend (Koin) -> T,
): T
```
It loads `vnListDataModule`, then a module with the fakes that `VnListKoinControlTest` already uses, `AppInfo` (a `FakeAppInfo` on `directory`), the scope `VNLIST_STORE_SCOPE` on the scheduler of the test, and a `PreferencesRepository` mocked over `preferences`.

In `VnListViewModelTest`, `VnListRepository` is mocked over `MutableStateFlow`s of cards, labels and synchronisation state, `VnListCriteriaRepository` over a `MutableStateFlow<VnListCriteria>` that its mocked `update` changes (`coEvery`, it is a `suspend` function), and `PreferencesRepository` over a `MutableStateFlow<UserPreferences>`. After a change of `query`, the test calls `Snapshot.sendApplyNotifications()`: without the Compose runtime, `snapshotFlow` emits only then.

| Test | File | Verifies | Cites |
|---|---|---|---|
| `VnListSelectionTest.everyOfTheSeventyTwoStatesGivesTheGoldenOrder` (changed) | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/model/VnListSelectionTest.kt` | The golden orders of `Status` follow the new tie rule. The fixture has `lastmod` equal to the id, so inside one status, and among the entries without one, the larger id is first in both directions. The other eight sorts keep their orders | `L7-I7` |
| `VnListSelectionTest.theStatusTiesGoToTheLastChange` | the same | Four cards with the status Playing: `lastmod` 10, 30, 20 and 20, ids 1, 2, 4 and 3. Both directions give the ids 2, 3, 4, 1 | `L7-I7` |
| `VoteChipTest.eachChipSelectsTheVotesOfItsFirstNumber` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/model/VoteChipTest.kt` | 1 gives 10 to 19, 8 gives 80 to 89, 9 gives 90 to 99, 10 gives 100 to 100; 0 and 11 throw `IllegalArgumentException`. The ten ranges cover 10 to 100 without an overlap | Q5 |
| `VnListCriteriaRepositoryTest.withoutAFileTheDefaultApplies` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListCriteriaRepositoryTest.kt` | With the preference off, the first value is compared with `Status`, `Ascending` and no filter, written in the test. No file is created by the read and nothing is reported | `L7-I6`, Q7 |
| `VnListCriteriaRepositoryTest.everyChoiceSurvivesARestart` | the same | For the eight stored sorts, both directions, the four statuses, the two wishlist groups, the twelve votes and two custom labels: one life saves it, the next one reads it. `TitleOriginal` comes back as `TitleRomanized` | `L7-I3` |
| `VnListCriteriaRepositoryTest.theFiltersFollowThePreferenceAtTheStart` | the same | With the preference off, the filters and the sort come back. With it on, the sort comes back alone, and a third life with the preference off again finds no filter: the file was cleaned | `L7-I3` |
| `VnListCriteriaRepositoryTest.theResetRunsOncePerProcess` | the same | With the preference on, a filter is chosen: a second collection of `criteria` in the same life still has it, and so has the raw file. The next life has no filter | `L7-I3` |
| `VnListCriteriaRepositoryTest.theFileHoldsTheSixKeysOnly` | the same | With every filter set, the raw store has exactly the six keys and the values of [behaviour](behaviour.md#data-and-api) | `L7-I4` |
| `VnListCriteriaRepositoryTest.anUnknownValueIsIgnored` | the same | `sort` = `colour`, `direction` empty, `status` 9, `wishlist` 1, `votes` = `8`, `11`, `x`, `custom_labels` = `9`, `12`, `x`: the result is the default sort, the vote chip 8 and the label 12 | `L7-I6` |
| `VnListCriteriaRepositoryTest.twoChangesAtOnceAreBothStored` | the same | A new sort and a new filter, in two coroutines started together: the file has both | `L7-I3` |
| `VnListCriteriaRepositoryTest.aFailedWriteKeepsTheStoredChoice` | the same | A directory is at the path of the file, with the preference off, then on: `criteria` emits the default, `update` throws an `IOException`, and a new collection of `criteria` emits the default again | `L7-I6` |
| `VnListCriteriaRepositoryTest.aChangeBeforeTheFirstReadComesAfterTheReset` | the same | With the preference on and a stored filter, `update` selects the sort `Vote` before any collection of `criteria`: the result is `Vote` without a filter. With a new filter in place of the sort, the new filter stays | `L7-I3` |
| `VnListCriteriaRepositoryTest.clearListRemovesTheFilters` | the same | A life with a sort and filters calls `VnListRepository.clearList()`: the sort stays, the filters are gone, in this life and in the next. The same call before any collection of `criteria` also cleans the file | `L7-I5` |
| `VnListKoinControlTest` (changed) | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListKoinControlTest.kt` | `VnListCriteriaRepository` resolves without creating the directory. Without `AppInfo`, it does not resolve | `PROD-7`, `QUAL-2` |
| `ImageRequestTest.aBlurredImageIsDecodedOnTenByFifteenPixels` | `core/media/src/test/kotlin/org/vndba/core/media/ImageRequestTest.kt` | With a relaxed mock of `Context`: the size is 10 x 15, the scale `FILL`, the precision `EXACT`, the memory key ends with `#blurred` | `L7-I8` |
| `ImageRequestTest.aSharpImageKeepsTheDefaults` | the same | No memory key is set, so the two versions never share one | `L7-I8` |
| `VnCardColorsTest.everyLabelKeepsItsContrast` | `domain/designsystem/src/test/kotlin/org/vndba/domain/designsystem/card/VnCardColorsTest.kt` | Each colour of a tone has a contrast of at least 3.8 in both schemes, on the chip of a card (the colour at 0.16 over `surfaceContainerHighest`) and on a selected chip of the panel (at 0.24 over `surfaceContainer`), computed with the function of `ColorSchemesTest`. The badge text has at least 4.5 on its three colours | `UI-10` |
| `VnListViewModelTest.everyStatusOfAConnectedSession` (changed) | `feature/vnlist/src/test/kotlin/org/vndba/feature/vnlist/VnListViewModelTest.kt` | The statuses of lot L5, with the number of cards in place of the number of entries. `panel` is not null exactly for `Content` | `L5-I20` |
| `VnListViewModelTest.anExpiredSessionKeepsTheList` | the same | `Expired` with 3 cards: `Content`, the rejected banner, no other banner, `canRefresh` false. With 0 card: `TokenRejected` | `L7-I9` |
| `VnListViewModelTest.anIncompleteListSaysSo` | the same | Without `lastSyncedAt`: "Downloading the rest of your list." during a synchronisation, the incomplete text otherwise. With it: null | `L7-I11`, `L5-I20` |
| `VnListViewModelTest.theCountIsTheNumberOfCards` | the same | 0, 1, 2 and 1,250 cards: `countNumber` is "0", "1", "2", "1,250", the quantity of the plural is the number, and `cards.size` is equal to it, also after a text and a filter | `L7-I2` |
| `VnListViewModelTest.theTextFiltersTheTwoTitles` | the same | "clan" keeps the title "CLANNAD", a Japanese text keeps an `alttitle`, a text that is only in `notes` keeps nothing, spaces around the text change nothing | Q6 |
| `VnListViewModelTest.eachActionChangesTheCriteria` | the same | The nine kinds of `VnListPanelAction`, each twice for the toggles: the criteria of [behaviour](behaviour.md#the-flows-of-the-viewmodel). `SelectSort` keeps `Descending` | Q9 |
| `VnListViewModelTest.theActiveFiltersAreCounted` | the same | A status, a wishlist group, three votes and two labels give 7; one filter gives the quantity 1; the sort and the text give null. A label that is not in the labels is not counted and does not filter | Q4 |
| `VnListViewModelTest.clearingTheEmptyResultKeepsTheSort` | the same | `onClearTextAndFilters` empties `query`, removes the filters and keeps the sort `Vote`, `Descending` | Q4 |
| `VnListViewModelTest.fastActionsKeepTheirOrder` | the same | `SelectSort` with `Title`, `Vote`, then `Id`, without a wait, with a mocked `update` whose first call is suspended until the third action is sent: the calls arrive in this order, and `Id` is shown | `L7-I3` |
| `VnListViewModelTest.aFailedChoiceIsReportedOnce` | the same | `update` throws an `IOException`: one report, the panel keeps its choice, and the next action is stored | `L7-I6`, `ARCH-STATE-19` |
| `VnListViewModelTest.theTitleFollowsTheLanguage` | the same | With `Original`, the cards show `alttitle`, and the sort `Title` uses the original order; a change of the preference changes both without a new action | L3 |
| `VnListViewModelTest.theBlurFollowsTheTwoLevels` | the same | A cover with the score 1.0 is blurred with the defaults and not after both levels are raised. A card without an image has a null cover and no blur | `PREF-3` |
| `VnListViewModelTest.aChangeOfTheSelectionReadsNothingAgain` | the same | After a text, a sort and a filter, `observeCards` and `observeLabels` were called once, `SyncVnListUseCase` never | `L7-I1` |
| `VnListViewModelTest.aRefreshDoesNotPrepareTheTextsAgain` (changed) | the same | `cards` is the same instance before and during a refresh | `ARCH-STATE-21` |
| `VnListPresentationTest.theInformationOfACard` | `feature/vnlist/src/test/kotlin/org/vndba/feature/vnlist/VnListPresentationTest.kt` | The table date (year only, month, day, TBA, unrecognised, null) by band (null, 1 to 5): the resource and its argument, or null, for `info` and for `compactInfo` | `UI-8`, Q16 |
| `VnListPresentationTest.theVoteAndItsColour` | the same | 10 "1" Low, 39 "3.9" Low, 40 "4" Medium, 69 "6.9" Medium, 70 "7" High, 100 "10" High | Q13 |
| `VnListPresentationTest.theChipsOfACard` | the same | The labels 12, 7, 2, 0, 5 give 2, 5, 12, with their tones; `compactLabels` leaves out 12 only, and keeps the label 6 although its tone is `Neutral`; an id without a name is skipped | Q4, Q16 |
| `VnListPresentationTest.theLabelsOfTheFastScroller` | the same | One label per sort, with and without the value; two banners add two labels equal to the first | `UI-5` |
| `FilterFieldScrollTest.theFieldFollowsTheList` | `feature/vnlist/src/test/kotlin/org/vndba/feature/vnlist/FilterFieldScrollTest.kt` | `travelPx` 200, first item out of the screen: consumed -50 gives -50, -500 gives -200, then +30 gives -170 and +500 gives 0. Both functions return `Offset.Zero` | Q18 |
| `FilterFieldScrollTest.theTopOfTheListShowsTheField` | the same | At -200, `topItemScroll` 0 gives 0, 40 gives -40 and 300 gives -200. After 0, the next scroll of -10 starts from 0 | Q18 |
| `FilterFieldScrollTest.showBringsTheFieldBack` | the same | At -200, `show()` gives 0. With `travelPx` 0, no scroll moves the field | Q18 |
| `AppModuleTest` (changed) | `app/src/test/kotlin/org/vndba/app/AppModuleTest.kt` | `VnListCriteriaRepository` resolves in the two graph tests. `fakeDao.observeCards()` and `observeLabels()` return `emptyFlow()`. The comment of `theAppModuleVerifies` says five DataStores | `QUAL-2`, `PROD-7` |
| `SyncFlowTest.aRotationDoesNotFocusTheFilterField` | `app/src/androidTest/kotlin/org/vndba/app/SyncFlowTest.kt` | After a rotation to landscape, without a touch, the filter field is not focused | `L7-I10`, `ARCH-NAV-14` |
| `SyncFlowTest.theExpandedPanelStaysBelowTheFieldInLandscape` | the same | In landscape, the header of the expanded panel starts at or below the bottom of the filter field | errata E15 |
| `SyncFlowTest.thePanelScrollsBehindTheNavigationBar` | the same | In landscape, the content of the expanded panel goes down to the edge of the screen, its last chip ends above the navigation bar once scrolled, and a collapsed panel shows no content | `UI-1`, errata E16 |
| `VnListFlowTest.theTextThenThePanelFilterTheList` (`@MinSdkTest`) | `app/src/androidTest/kotlin/org/vndba/app/VnListFlowTest.kt` | See below | `L7-I2` |
| `VnListFlowTest.theSortAndTheFiltersSurviveARestart` (`@MinSdkTest`) | the same | See below | `L7-I3` |
| `VnListFlowTest.theKeyboardStaysClosedAtLaunch` (`@MinSdkTest`) | the same | See below | `L7-I10` |
| `VnListFlowTest.anExpiredSessionShowsItsBannerAboveTheList` | the same | See below | `L7-I9` |

### The four instrumented tests
The rules are `SessionTestRule` 0, `PreferencesTestRule` 1, `ConsentTestRule` 2, `ListCriteriaTestRule` 2, `LaunchEffectsRule` 3, the Compose rule 4. The list has 30 entries: ids 1 to 30, titles "Alpha 1" to "Alpha 15" and "Beta 16" to "Beta 30"; the status Finished for the even ids, Playing for the others; the vote 85 for the ids 2, 4 and 6, no vote for the others. The session is saved as in `SyncFlowTest`. The header is found by `hasText("Advanced filters")` and `hasClickAction()`, a chip by `isSelectable()` and `hasText(label)`; a chip out of sight is reached with `performScrollTo()`. A tap and a swipe on the header are made at its centre.

1. `theTextThenThePanelFilterTheList`. "30 visual novels found" is shown. A `swipeUp()` on the list hides the field (`assertIsNotDisplayed()` on the node with `hasSetTextAction()`). A swipe down of 120 dp in the middle of the list shows it again (`assertIsDisplayed()`), while "Alpha 1" is not shown. `enterText` with "beta" gives "15 visual novels found". A swipe up on the header expands it (`hasStateDescription("Expanded")`), and Finished gives "8 visual novels found" and "1 active filter". A swipe up in the content scrolls it. From there, a swipe down in the content brings it back to its top and the panel stays expanded; a second one collapses it. A tap on the header expands it, the content is scrolled, and a swipe down on the header collapses it. After a last tap, Back collapses it and the Activity is not finishing.
2. `theSortAndTheFiltersSurviveARestart`. The panel sets "Title", "Descending", then Finished: the first card is "Beta 30", and "15 visual novels found" is shown. The test waits until the three choices are stored: `waitUntil { runBlocking { repository.criteria.first() } == expected }`. A restart is then simulated: `restartRepository()`, `compose.activity.viewModelStore.clear()` on the main thread, then `scenario.recreate()`. The same first card, number and chips are shown. Then `setResetFiltersAtStartup(true)` and a second simulated restart: "30 visual novels found", no "active filter" text, and the first card is still "Beta 30".
3. `theKeyboardStaysClosedAtLaunch`. Once "30 visual novels found" is shown, the field is not focused (`assertIsNotFocused()`), and `ViewCompat.getRootWindowInsets(decorView).isVisible(WindowInsetsCompat.Type.ime())` is false. After `scenario.recreate()`, the same.
4. `anExpiredSessionShowsItsBannerAboveTheList`. Once the list is shown, `FakeVndb.isTokenRejected` becomes true and the test calls `pull()`, moved from `SyncFlowTest` to `ComposeSteps.kt`. "Your token was rejected", "Log in again" and "30 visual novels found" are shown together. A second pull does nothing: no indicator appears. A tap on "Log in again" shows the field "VNDB token".

`SyncFlowTest` keeps its five tests and gains `aRotationDoesNotFocusTheFilterField` (errata E13): once the list is shown, the window turns to landscape, and the field is not focused. It also gains `theExpandedPanelStaysBelowTheFieldInLandscape` (errata E15): in landscape, a tap on the header expands the panel, and the header does not overlap the field. The last one is `thePanelScrollsBehindTheNavigationBar` (errata E16). The other changes:
- `ListCriteriaTestRule` is added, order 2.
- "250 visual novels" becomes "250 visual novels found", and the same for 249 and 200.
- The wait for "Last synchronised" becomes a wait on the Repository: `runBlocking { withTimeout(TIMEOUT_MILLIS) { vnListRepository.syncState.first { !it.isSyncing && it.lastSyncedAt != null } } }`, the Repository coming from `GlobalContext`.
- In `aFailureDoesNotMoveAListThatIsScrolled`, the last count is read in the header of the panel, which does not scroll.
- `pull()` starts 48 dp below the bottom of the field: `Offset(centerX, fieldBottom + 48.dp)`, `fieldBottom` being the `boundsInRoot.bottom` of the node with `hasSetTextAction()`.

### The journeys
`app/src/journeysTest/vnlist_browse.journey.xml`, "Browse the list". Before it, and outside it, log in with the real token and wait for the end of the first synchronisation; the preferences have their defaults. Its actions, in order:
1. Verify that each card has a cover, a title and a chip or a line of information, and that no keyboard is shown.
2. Verify that at least one cover is blurred while its title is sharp. The list of the account must hold an image that is not safe; otherwise the action is reported as not applicable.
3. Scroll the list down slowly. Verify that the field "Filter your VN list…" leaves by the top with the cards, that the cards fade out under the status bar and that the clock stays readable. Scroll up a little: verify that the field comes back while the list is not at its top, and that no card hides its text.
4. Drag the thumb on the right edge. Verify that a bubble shows the name of a status.
5. Tap "Advanced filters", tap "Rating", then "Descending". Verify that the number of visual novels does not change.
6. Press Back. Verify that the panel is closed and that the app is still shown.
7. Tap "Settings", then the row "Preferences", and move "Sexual content" and "Violent content" to their last value. Return to "My VN list". Verify that no cover is blurred.
8. Move both back to "Safe".

The other journeys:

| Journey | Change |
|---|---|
| `login_expired` | The first action verifies the banner "Your token was rejected" with "Log in again" above the cards, and the field and the panel on the same screen |
| `login_session` | "a number of visual novels and \"Last synchronised\" with a time" becomes "cards, and a number of visual novels found in the header \"Advanced filters\"" |
| `sync_first` | "above the number" becomes "above the cards"; "Pull down from the number of visual novels" becomes "Pull the list down"; the action on "Last synchronised" is replaced by "Verify that neither \"No connection\" nor \"This list is incomplete\" is shown. Wait up to 30 seconds for it", and the last action keeps the comparison of the numbers only |
| `sync_foreground` | The description asks for the airplane mode during the wait. The third action verifies, without a gesture, that the banner "No connection" appears with "Last synchronised" and a time: it proves that the return started a synchronisation. The fourth action is deleted |
| `sync_offline` | "Last synchronised" is read in the banner only: the first action remembers the number alone, the second pull is made from the list, and the last action verifies that the banner is gone |

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| An empty VNDB list | the state `Empty` of lot L5, with the title bar and without a panel | `VnListViewModelTest.everyStatusOfAConnectedSession` |
| One entry | "1 visual novel found", no thumb | `VnListViewModelTest.theCountIsTheNumberOfCards` |
| A list with the field half out, then a text typed before the end of the gesture | the list goes to its top, and the field is entirely shown | `FilterFieldScrollTest.theTopOfTheListShowsTheField` |
| The text field has the focus and leaves with the scroll | the keyboard stays, and the next character brings the field back | none: accepted, the list goes to its top at each change of the text |
| A login while the list is empty | the shimmer stays at the same place, and the line "Downloading your list" appears above it | none: accepted, the previews `VnListScreenLoading` and `VnListScreenFirstSync` show both |
| No match | "0 visual novels found", the empty result and its button | `VnListViewModelTest.theCountIsTheNumberOfCards` |
| An entry with the labels Playing and Finished | sorted as Playing, both chips on its card, kept by either filter | `VnListSelectionTest.derivedKeysOfTheFixture` |
| Two entries of the same status changed in the same second | the smaller id first, in both directions | `VnListSelectionTest.theStatusTiesGoToTheLastChange` |
| Votes 39, 40, 69, 70 | red, amber, amber, green | `VnListPresentationTest.theVoteAndItsColour` |
| Votes 99 and 100 with the chips 9 and 10 | 99 matches 9 only, 100 matches 10 only | `VoteChipTest.eachChipSelectsTheVotesOfItsFirstNumber` |
| "Any vote" and "No vote" together | every entry matches, and both are counted | `VnListViewModelTest.theActiveFiltersAreCounted` |
| A custom label deleted on VNDB while it is a filter | after the next synchronisation it neither filters nor counts | `VnListViewModelTest.theActiveFiltersAreCounted` |
| An image without a score | blurred with every level except the last ones, as in lot L6 | `VnListViewModelTest.theBlurFollowsTheTwoLevels` |
| An entry without an image | the background of the cover, and the badge if there is a vote | `VnListViewModelTest.theBlurFollowsTheTwoLevels` |
| An entry without a date and a length | no line of information | `VnListPresentationTest.theInformationOfACard` |
| A compact card whose labels are all custom | no chip, the least height of the card | none: accepted, the preview `VnCardCompactCustomPreview` shows it |
| A title that is longer than two lines | an ellipsis | none: accepted, the preview `VnCardLongTitlePreview` shows it |
| Logout, then a login with another account | no filter, the same sort | `VnListCriteriaRepositoryTest.clearListRemovesTheFilters` |
| The file of the sort is damaged | the default, reported once, and the next choice is saved | none: accepted, the same factory is tested by `PreferencesRepositoryTest.aCorruptedFileGivesTheDefaultsAndIsReportedOnce` |
| "Reset filters at startup" is switched on while a filter is active | the filter stays until the next start | `VnListCriteriaRepositoryTest.theResetRunsOncePerProcess` |
| The storage is full at the logout | the logout fails and can be repeated, as when the tables cannot be erased | none: accepted, `LogOutUseCaseTest` covers a failure of `clearList()` |
| Android ends the process in the background, then the user returns | a new process: the text is empty, and the filters are gone when the reset is on | `VnListFlowTest.theSortAndTheFiltersSurviveARestart` |
| The font scale 2 on 320 x 640 dp | the compact card, a stacked header, the panel under the field | the images, and the criterion 6 |
| The dynamic colours on a version of Android below API 31 | the header is `primary` of the static scheme, whatever the preference | none: accepted, the scheme of lot L1 holds the check |
| A landscape window of 360 dp high | the content of the panel is at most 60 % of the pane, and never covers the field | `SyncFlowTest.theExpandedPanelStaysBelowTheFieldInLandscape`, and the criterion 6 |

## Acceptance criteria
Criteria 1 and 2 are commands. The others are replayed on `emulator-5554`, with every `adb` command pinned to it.
1. `./gradlew spotlessCheck detekt checkModuleGraph` passes, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug`, as separate invocations ([testing](../../process/testing.md#commands)).
2. `python3 -I config/specs/lint_specs.py . docs/specs/L7` gives no finding after the lot.
3. In one PowerShell command, `$env:ANDROID_SERIAL = "emulator-5554"; ./gradlew :app:connectedDebugAndroidTest` passes the 22 instrumented tests, three runs in a row, on API 37.2. On API 26, the same command with `"-Pandroid.testInstrumentationRunnerArguments.annotation=org.vndba.core.uitesting.MinSdkTest"` at its end passes 14 tests, three runs in a row.
4. On the last pull request, the CI job `instrumented-tests` passes with 22 tests run and none skipped, and `instrumented-tests-min-sdk` with 14 tests run. Both durations are reported in the pull request.
5. The journey `vnlist_browse` passes on API 37.2 and on API 26 with the debug APK. The five adapted journeys pass on API 37.2. The reports are not committed; the pull request gives the results.
6. The previews of [steps](steps.md#steps), step 5, render without a cut control, and match the images of this folder: same order, same texts, same colours.
7. At 700 x 900 dp and at 840 x 900 dp on API 37.2, the panel stays inside the list pane and the detail pane does not change.
8. With the airplane mode on and the list synchronised, the sort, the filters and the text work, and the covers already seen are shown.
9. `git grep -n -E "vnlist_count|vnlist_first_sync_message|ListSummary" -- "*.kt" "*.xml"` finds nothing.
10. `git grep -n "coil3" -- "*.kt"` finds lines in `core/media` only.
11. M1 to M4 are in the pull request, with the unit and "emulator, indicative".

## Measurements
The method is the one of lot L3: 3,000 synthetic cards, 30 warm-up runs then 100 measured runs, median and p95 in milliseconds, on the emulators API 26 and API 37.2, "emulator, indicative". The code is a throwaway instrumented test that is not committed. A p95 above the threshold does not block the lot: it is reported to the owner in the pull request, before the merge.

| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| M1 | rows to cards, the mapping of `VnListDatabaseDataSource` | p95 of 20 ms | 7 |
| M2 | `applyCriteria` over the 18 sort states | p95 of 15 ms | 7 |
| M3 | `filterByText` with the text "ka" | p95 of 5 ms | 7 |
| M4 | the first emission of `observeCards()` | p95 of 100 ms | 7 |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| Not applicable: `docs/roadmap.md` gives no gate to L7 | - | - |
