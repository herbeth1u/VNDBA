# Lot L8 - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of lot L8.
Status: draft, last reviewed 2026-12-29

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | Planned | The existing rules run on `:feature:vndetails` and on the new classes without a change: `ArchitectureTest` (step 2, step 3, step 4 and step 5) |
| Guards | Planned | `checkModuleGraph` accepts the new edges (step 4 and step 5), `checkComposeStability --strict` the new composables (step 3, step 4 and step 5), the scanner and the reproducible release accept the provider (step 4) |
| JVM unit tests | Planned | The configuration, the numbers, the refresh of the details and its use case (step 2), the rings of the glass, the votes, the names, the colours (step 3), the header and the zoom (step 4), the ViewModel, its texts and the description (step 5) |
| DAO tests on the JVM | Planned | `VnListDaoTest.observeEntryFollowsOneEntry` and `VnDetailsRepositoryCacheTest`, on the test database of the module (step 2) |
| Koin tests | Planned | `AppModuleTest` resolves the two image use cases and `VnDetailsViewModel` with its key (step 5) |
| Contract tests | Not planned | No endpoint, field set or DTO changes, and `VnDetailsContractTest` of lot L2 already reads the same request on the real API. The names of the platforms and of the languages are not covered: risk accepted, an unknown code shows its text |
| Robolectric tests | Not planned | Owner decision (Q10). The instrumented Compose tests run the same screen on a real Android runtime, in a blocking CI job. The look of the glass is compared with the images by the owner: no test compares images |
| Instrumented Compose tests | Planned | `GlassTest` (step 3), and the six tests of `VnDetailsFlowTest` (step 6). `GlassTest` is added to the six of Q10, because the glass of Q14 came after it |
| Journeys | Planned | `vndetails_browse` and `vndetails_save_share` (step 6). They cover what the fake server and the tests cannot: real images, the browser, the system screens of saving and sharing |

### Test list
The conventions are those of [testing](../../process/testing.md): JUnit 4, `runTest(UnconfinedTestDispatcher())`, `MainDispatcherRule` for a ViewModel (`TEST-3`), a collection in `backgroundScope`, `declareMock` for the Repositories of other modules (`TEST-12`), the class under test from Koin (`TEST-13`). No test asserts on elapsed time (`TEST-11`).

In `VnDetailsViewModelTest`, the ViewModel comes from `vnDetailsFeatureModule` with `parametersOf(VnDetailsKey(VnId(17)))`. `VnDetailsRepository`, `VnListRepository`, `SessionRepository`, `PreferencesRepository`, `RemoteConfigRepository`, `DownloadImageUseCase` and `ShareImageUseCase` are mocks over `MutableStateFlow`s; `RefreshVnDetailsUseCase` is the real one over them, and `ErrorReporter` is `RecordingErrorReporter`. A request that must stay open waits on a `CompletableDeferred`. In every table below, "the same" is the file of the row above.

| Test | File | Verifies | Cites |
|---|---|---|---|
| `ConfigValuesTest.theBoundsOfEachFlag` (changed) | `data/config/src/test/kotlin/org/vndba/data/config/model/ConfigValuesTest.kt` | `detailsFreshSeconds`: 3,599, 0 and -1 are refused, 3,600 and 2,147,483,647 are kept. `Random.values()` gets the member | `SPEC-16` |
| `ConfigRemoteDataSourceTest.eachFlagIsReadWithItsKeyAndItsType` (changed) | `data/config/src/test/kotlin/org/vndba/data/config/remote/ConfigRemoteDataSourceTest.kt` | The 23 keys, `vndb_details_fresh_seconds` included | `SPEC-16` |
| `RemoteConfigRepositoryTest.theDefaults` and `aRefreshStoresEachFlagAlone` (changed) | `data/config/src/test/kotlin/org/vndba/data/config/RemoteConfigRepositoryTest.kt` | 86,400 without a file, and the stored value after a refresh | `SPEC-16` |
| `VnListDaoTest.observeEntryFollowsOneEntry` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListDaoTest.kt` | Null for an id that is absent, then its vote, its notes and its label ids once it is written, then a new row after a change of its labels, then null after its deletion | `ARCH-DATA-1` |
| `VnListRepositoryTest.observeEntryEmitsOnlyRealChanges` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListRepositoryTest.kt` | A write to another entry gives no new value for this one | `L8-I6` |
| `VnDetailsRepositoryCacheTest.theAgeDecidesTheRequest` | `data/vndetails/src/test/kotlin/org/vndba/data/vndetails/VnDetailsRepositoryCacheTest.kt` | For each of the three sections, with a maximal age of 86,400: age 0 and 86,399, no request; age 86,400, age -1 and no copy, a request. With 3,600, the age 3,600 makes a request. With 0, the age 0 makes one | `L8-I1` |
| `VnDetailsRepositoryCacheTest.theFlowFollowsTheStoredSection` | the same | For each section: null, then the value after a refresh, then the new value after a second one, then null after `clearDetailsCache()`. A write to another VN and an access give no new value | `ARCH-DATA-1` |
| `VnDetailsRepositoryCacheTest.anUnknownVnThrowsAndKeepsAnExistingRow` | the same | `refreshDetails` throws `VnNotFoundException`, stores nothing for an unknown id, and the flow still gives the existing copy. It replaces `anUnknownVnStoresNothingAndKeepsAnExistingRow` | `L3-I17` |
| `VnDetailsRepositoryCacheTest.anOldCopyIsTouchedOffline` | the same | A copy that is too old and a request that fails: the access time is the one of the clock | `API-CLI-11` |
| `VnDetailsRepositoryCacheTest`, the other tests (changed) | the same | The same cases on `observe*` and `refresh*`. A corrupt row: the flow gives null and reports nothing, then one refresh reports it once, deletes it and makes a request | `L3-I13` to `L3-I18` |
| `RefreshVnDetailsUseCaseTest.theAgeComesFromTheConfiguration` | `domain/vndetails/src/test/kotlin/org/vndba/domain/vndetails/RefreshVnDetailsUseCaseTest.kt` | From `vnDetailsDomainModule`, over mocks of the two Repositories: 86,400 by default, 3,600 when the configuration says so, 0 with `force`. A failure of the Repository is rethrown | `L8-I1`, `SPEC-16` |
| `LengthBandTest` (moved) | `support/vndbmodel/src/test/kotlin/org/vndba/support/vndbmodel/LengthBandTest.kt` | The same bounds, which give a `LengthBand`; 0 and -5 minutes count as unknown and leave the band to the category; the categories 1 to 5 give the five bands, and 0, 6 and 7 give null | L3 |
| `LabelIdTest` | `support/vndbmodel/src/test/kotlin/org/vndba/support/vndbmodel/LabelIdTest.kt` | 1 to 6 are built in, 10 and 123 are custom, -1, 0, 7, 8 and 9 are neither, and each keeps its id; a custom label with the id 9 is rejected | `API-PIT-26`, `API-PIT-27` |
| `CodesTest` | `support/vndbmodel/src/test/kotlin/org/vndba/support/vndbmodel/CodesTest.kt` | The 48 platforms and the 57 languages are found by their code; an unknown code is kept | `ARCH-DATA-18` |
| `VnDetailsCodesTest.everyCodeIsFoundAndAnUnknownOneIsKept` | `data/vndetails/src/test/kotlin/org/vndba/data/vndetails/VnDetailsCodesTest.kt` | The values of the thirteen types of [contracts](contracts.md#11-the-details-and-their-refresh-datavndetails-and-domainvndetails-new-module), the expected table being written in the test. The code 9 and the code `zzz` are `Unrecognised` and keep their value. The sex `[null, "b"]` keeps its null at the first position | `ARCH-DATA-18` |
| `NumbersTest.aNumberIsWrittenInEnglish` | `core/common/src/test/kotlin/org/vndba/core/common/NumbersTest.kt` | 0 "0", 999 "999", 1000 "1,000", 11748 "11,748", with the default locale of the JVM set to French during the test, then restored | `PROD-5` |
| `VotesTest.theVoteAndItsTone` | `domain/vnformatting/src/test/kotlin/org/vndba/domain/vnformatting/VotesTest.kt` | 10 "1" Low 0.1; 39 "3.9" Low; 40 "4" Medium; 69 "6.9" Medium; 70 "7" High; 87 "8.7" High; 100 "10" High 1. It replaces the vote cases of `VnListPresentationTest.theVoteAndItsColour`, which is deleted | Q6 |
| `VnTextsTest.theSixLabelsHaveATextAndATone` | `domain/vnformatting/src/test/kotlin/org/vndba/domain/vnformatting/VnTextsTest.kt` | The six built-in labels, with the texts read in `strings.xml` | `API-PIT-26`, `UI-14` |
| `VnTextsTest.theFiveBandsHaveAName` | the same | The five names, with spaces that do not break | `UI-14` |
| `VnTextsTest.aReleaseDateShowsItsYear` | the same | The three precisions give the year; "TBA"; null for an unrecognised date | `UI-14` |
| `CatalogTest.everyPlatformHasItsName`, `CatalogTest.everyLanguageHasItsNameAndItsFlag` | `domain/vnformatting/src/test/kotlin/org/vndba/domain/vnformatting/CatalogTest.kt` | The 48 platforms with the seven families and the 57 languages of [behaviour](behaviour.md#the-names-of-the-platforms-and-of-the-languages), the expected tables being written in the test and the names being read in `strings.xml` | Q3, `UI-14` |
| `CatalogTest.anUnknownCodeShowsItsText` | the same | The platform `abc` gives "abc" and `Other`; the language `xx` gives "xx" without a flag; English has the flag of GB | Q3 |
| `VnCardColorsTest.everyLabelKeepsItsContrast` (changed) | `domain/designsystem/src/test/kotlin/org/vndba/domain/designsystem/card/VnCardColorsTest.kt` | In both schemes: the three tones have at least 3.8 on their colour at 0.16 over `surfaceContainerHigh` and over `surface`; the seven platform colours at least 4.5 on their colour at 0.16 over `surface`. The assertion on `onVote` is deleted | `UI-10` |
| `GlassRingTest.theRingsBendTheEdgeOnly` | `core/ui/src/test/kotlin/org/vndba/core/ui/glass/GlassRingTest.kt` | For the sizes 400 x 56, 80 x 32 and 40 x 40 with the band and the power of each style: the first inset is 0, the insets grow and stay below the band, both scales never grow from one ring to the next, stay between 1 and 5, and the last ring has the scale 1 | `L8-I11` |
| `GlassTest.theGlassFollowsTheScroll` (`@MinSdkTest`) | `app/src/androidTest/kotlin/org/vndba/app/GlassTest.kt` | See below | `L8-I11` |
| `ZoomStateTest.theImageStaysInItsBounds` | `core/ui/src/test/kotlin/org/vndba/core/ui/zoom/ZoomStateTest.kt` | Container 1000 x 2000, aspect 2 / 3 and 16 / 9: after 1,000 random calls of `transform` (seed 8), the scale is in 1..5 and each axis of the offset inside its bound; an axis smaller than the container stays at 0 | `L8-I10` |
| `ZoomStateTest.thePointUnderTheFingersStays` | the same | From 1 to 2 around a point: the content under it does not move, inside the bounds | Q8 |
| `ZoomStateTest.theDoubleTapHasThreeSteps` | the same | 1 gives 2.5, 2.5 gives 5, 5 gives 1; 1.7 gives 2.5, 2.495 gives 5, 4.995 gives 1 | Q8 |
| `ZoomStateTest.aNewContainerBringsTheImageBack` | the same | At the scale 5 and on a bound, the container becomes 2000 x 1000: the offset is inside the new bounds | `L8-I10` |
| `CollapsingHeaderStateTest.theHeaderFoldsBeforeTheContent` | `core/ui/src/test/kotlin/org/vndba/core/ui/header/CollapsingHeaderStateTest.kt` | Range 200: `onPreScroll` -150 consumes -150, then -100 consumes -50; `onPreScroll` +50 consumes 0; `onPostScroll` +250 consumes 200; the horizontal part is never consumed | Q9 |
| `CollapsingHeaderStateTest.theRangeHoldsThePosition` | the same | Folded 200, the range becomes 120: 120. The range 0: `foldedFraction` is 0 and nothing is consumed | Q9 |
| `ParseDescriptionUseCaseTest.theTagsAreRemoved` | `domain/descriptionparser/src/test/kotlin/org/vndba/domain/descriptionparser/ParseDescriptionUseCaseTest.kt` | `[b]`, `[i]`, `[u]`, `[s]`, `[quote]`, `[url=/v17]text[/url]`, in upper and lower case, keep their content. "[Edited from X]" and "[quote=X]" stay | Q3 |
| `ParseDescriptionUseCaseTest.aSpoilerIsHidden` | the same | A closed, a nested and an unclosed `[spoiler]`: the hidden text is absent and `Spoiler` is there once. Two passages give it twice, between their texts. A `[/spoiler]` alone is removed | `L8-I5` |
| `ParseDescriptionUseCaseTest.rawKeepsItsTags` | the same | `[raw][b]x[/b][/raw]` and `[code][b]x[/b][/code]` give "[b]x[/b]", and nothing inside a spoiler | Q3 |
| `ParseDescriptionUseCaseTest.theBlankLinesAreReduced` | the same | Four line breaks give two, `\r\n` counts as one, the ends are trimmed, only tags give no part | Q3 |
| `VnDetailsPresentationTest.theTitles` | `feature/vndetails/src/test/kotlin/org/vndba/feature/vndetails/VnDetailsPresentationTest.kt` | Both languages of titles; the title is never in the other titles; a repetition is shown once; null when nothing is left; the developers follow the language | Q3 |
| `VnDetailsPresentationTest.theReleaseDate` | the same | The six cases of `Released` and null | [behaviour](behaviour.md#the-texts-of-the-summary) |
| `VnDetailsPresentationTest.theDevelopmentStatus` | the same | Each status, an unknown one and null, with a full date, a year, `Tba`, an unrecognised date and null: the value and the label of the first tile | [behaviour](behaviour.md#the-tile-of-the-release) |
| `VnDetailsPresentationTest.theLength` | the same | 45, 59, 60, 61, 120 and 4,694 minutes give "45m", "59m", "1h", "1h 1m", "2h", "78h 14m"; 0 minutes with the category 3 gives "Medium" and "Length"; the categories null, 0 and 6 without minutes give "Unknown" | [behaviour](behaviour.md#the-texts-of-the-summary) |
| `VnDetailsPresentationTest.theDescription` | the same | No part gives null, one text gives itself, and a `Spoiler` gives the resource `vndetails_spoiler`, alone or between two texts | `L8-I5` |
| `VnDetailsPresentationTest.theVotes` | the same | 87.3 gives "8.73" High; 39.96 gives "4.00" Medium, not Low; 69.94 gives "6.99" Medium; 69.96 gives "7.00" High; null gives "–" without a level; 1 and 11,748 votes give the quantities 1 and 11,748 | Q6 |
| `VnDetailsPresentationTest.thePopularity` | the same | 0 and null "0%", 1 and 149 "<1%" without a tone, 150 "1%" Medium, 1,424 "9%" Medium, 1,425 "10%" High, 11,748 "78%" High, 15,000 and 20,000 "100%" | Q2 |
| `VnDetailsPresentationTest.theLinks` | the same | `label`, then `name`, then the host; two equal texts give " 2" on the second; `http` is kept, `ftp` and `javascript` are left out | H12 |
| `VnDetailsPresentationTest.theImages` | the same | The cover, then the screenshots, without those that have no address; the names `v17-1.jpg` to `v17-3.jpg`; the default ratios for a null size and for a height 0; `isHidden` follows both levels | Q4 |
| `VnDetailsViewModelTest.theOpeningAndThePullRefresh` | `feature/vndetails/src/test/kotlin/org/vndba/feature/vndetails/VnDetailsViewModelTest.kt` | The opening calls `refreshDetails` once, with the age of the configuration; `onRefresh()` calls it with 0 | `L8-I1` |
| `VnDetailsViewModelTest.aClearedCacheKeepsThePage` | the same | `Content`, then null from `observeDetails`: the status and the summary do not change, also after the state was not collected for 6 seconds of virtual time | [behaviour](behaviour.md#the-load) |
| `VnDetailsViewModelTest.everyStatus` | the same | `Loading` before the answer, `Content`, `NotFound` for a `VnNotFoundException` with and without a copy, `Failed` with the title and the message of each failure, and `Loading` while a failure is known but the database has not answered. Outside `Content`, `images` is empty and `summary` null | `UI-9` |
| `VnDetailsViewModelTest.aFailureKeepsTheCopy` | the same | An old copy, then each failure: `Content`, the same summary, `vndetails_outdated_message` | `L8-I3` |
| `VnDetailsViewModelTest.aSecondRefreshIsIgnored` | the same | Three `onRefresh()` during an open request: one call of the Repository. After its end, a new one makes a second call | `L8-I2` |
| `VnDetailsViewModelTest.theTwoIndicators` | the same | An automatic refresh of an old copy: `isUpdating` alone. "Retry" without a copy: `Loading`, then `Content` with neither. A manual one: `isRefreshing` alone, still true after an immediate answer and false after 500 ms of virtual time | `UI-6` |
| `VnDetailsViewModelTest.onlyAnUnexpectedFailureIsReported` | the same | An `IllegalStateException` reaches the reporter once and gives `vndetails_unexpected_title`. A cancellation gives neither a failure nor a report | `ARCH-STATE-20` |
| `VnDetailsViewModelTest.everyKindOfPanel` | the same | Not connected; connected and expired, each without `lastSyncedAt`, with it and without an entry, with an entry. A list that is not downloaded gives `NotDownloaded` | `L8-I8` |
| `VnDetailsViewModelTest.theEntryOfThePanel` | the same | The labels 0, 2, 5, 7 and 12 with the vote 87: the summary "Finished", no number of vote selected, the status "Finished" and "Wishlist" selected, the custom label 12 selected and 10 not selected. The vote 80 selects 8. Only the label 12: "In your list". Notes with spaces only: null | Q7 |
| `VnDetailsViewModelTest.aChangeOfTheEntryMakesNoRequest` | the same | A new entry, new labels, a new title language and new image levels change the state, and the Repository keeps one call | `L8-I6` |
| `VnDetailsViewModelTest.theDescriptionIsParsed` | the same | A description with a tag and a spoiler, through the real parser: the text, then the resource `vndetails_spoiler` | `L8-I5` |
| `VnDetailsViewModelTest.theImageIsSavedAndShared` | the same | The four messages; `ImageSaved` holds the address of the document; `sharedImage` holds the address until `onImageShared()`; `onMessageShown()` clears the message | Q8 |
| `OriginalImageTest.aFailureIsAnExpectedFailure` | `core/media/src/test/kotlin/org/vndba/core/media/OriginalImageTest.kt` | `exporting` turns an `IOException`, a `SecurityException` and an `IllegalArgumentException` into `ImageExportException`, and lets a `CancellationException` and an `IllegalStateException` pass | `ARCH-STATE-20` |
| `AppNavigatorTest.theDetailsAreStackedAndBackReturnsToThePreviousOne` | `app/src/test/kotlin/org/vndba/app/navigation/AppNavigatorTest.kt` | A, A, B, B, A with `navigateOnce`: list, A, B, A. Each Back removes the last one, down to the list | `L8-I7`, `ARCH-NAV-5` |
| `AppModuleTest` (changed) | `app/src/test/kotlin/org/vndba/app/AppModuleTest.kt` | `DownloadImageUseCase` and `ShareImageUseCase` resolve without touching the disk, and `VnDetailsViewModel` resolves with `parametersOf(VnDetailsKey(VnId(17)))`. `fakeDao.observeEntry` and `fakeDetailsDao.observeBlob` return `emptyFlow()`. In `theAppModuleVerifies`, `VnDetailsKey::class` and `Context::class` join `extraTypes` | `QUAL-2`, `PROD-7` |
| `VnDetailsFlowTest.aCardOpensThePageAndBackReturns` (`@MinSdkTest`) | `app/src/androidTest/kotlin/org/vndba/app/VnDetailsFlowTest.kt` | See below | `L8-I1` |
| `VnDetailsFlowTest.theHeaderFoldsAndThePullRefreshes` (`@MinSdkTest`) | the same | See below | Q9, `UI-6` |
| `VnDetailsFlowTest.theGalleryZoomsAndGoesBack` (`@MinSdkTest`) | the same | See below | `L8-I9`, `L8-I10` |
| `VnDetailsFlowTest.aHiddenImageIsShownOnRequestOnly` | the same | See below | `L8-I4` |
| `VnDetailsFlowTest.offlineShowsTheCopyOrSaysSo` | the same | See below | `L8-I3`, `API-CLI-11` |
| `VnDetailsFlowTest.thePanelFollowsTheSession` | the same | See below | `L8-I8` |

### The six instrumented tests
The rules and their orders are those of `VnListFlowTest`. The list has three entries: 17 "Alpha", with the status Finished, the vote 87 and the note "A note"; 18 "Beta" and 19 "Gamma", with the status Playing and no vote. `FakeVndb.details` holds 17 and 18, with the titles of the list, two screenshots and no hidden image unless said otherwise; 19 has none. The images never load (`images.invalid`), which changes nothing: the gestures and the size of an image come from the page, not from the file. The carousel is the node with the description "Cover", and an image of the gallery the node with this description that has `isDialog()` among its ancestors.

1. `aCardOpensThePageAndBackReturns`. A tap on "Alpha" shows "Released", "2004-04-28", "78h 14m", "8.73" and "78%", and `detailsRequests` is 1. Back shows the list again. A second tap on "Alpha" shows the page, and `detailsRequests` is still 1. After Back, a tap on "Gamma" shows "Visual novel not found".
2. `theHeaderFoldsAndThePullRefreshes`. The description of 17 has 60 lines, expanded with "Show more". A swipe up on it folds the header: the top of the tab "Summary" is higher than before, and the tab stays displayed. After `performScrollTo()` on the title and a swipe down from it to 24 dp under its first place, the tab is back at its first position within 1 px, and `detailsRequests` is still 1. A pull from the title makes `detailsRequests` go from 1 to 2.
3. `theGalleryZoomsAndGoesBack`. A tap on the carousel shows "1 / 3" and "Save the image". A swipe to the left gives "2 / 3". A double tap gives the state "Zoom 250 %", and a swipe to the left keeps "2 / 3". Right after a fling, `mainClock.autoAdvance` being false since before the gesture, the position of the image changes over the next 100 ms of the clock: this is the inertia. Two more double taps give "Zoom 500 %", then no zoom. A tap hides "Save the image", a second one shows it. Back closes the gallery, "2 / 3" is on the carousel, and the Activity is not finishing. Last, `requestedPermissions` of the package holds none of `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` and `READ_MEDIA_VISUAL_USER_SELECTED`.
4. `aHiddenImageIsShownOnRequestOnly`. The image 0 of 17 is hidden. The gallery shows "This image is hidden by your content preferences.", and "Save the image" and "Share the image" are disabled. A double tap gives no zoom. "Show image" removes the text and enables both buttons. The next image has no such text. Back, a swipe of the carousel back to the cover, then a new tap on it: the text is there again.
5. `offlineShowsTheCopyOrSaysSo`. "Alpha" is opened, then Back. `FakeVndb.isOffline` then becomes true. "Beta" shows "This visual novel is not saved on this device. Connect to the internet to load it." and "Retry". Back, then "Alpha" shows its page, and a pull adds "This page may be out of date." over the same title. Once `isOffline` is false, "Retry" removes the banner.
6. `thePanelFollowsTheSession`. On "Alpha", the header of the panel shows "Finished" and "8.7". A tap expands it: "Finished" is selected and not enabled, "Exact vote: 8.7" and "A note" exist. Back collapses it and keeps the page. The session is then removed with `LogOutUseCase`, from `GlobalContext`: the panel shows "Not logged in", and "Log in to VNDB" opens the screen with the field "VNDB token".

### The test of the glass
`GlassTest.theGlassFollowsTheScroll` uses `createAndroidComposeRule<MainActivity>()` with the rules of `VnListFlowTest`, then replaces the content of the Activity with `activity.setContent`: a `LazyColumn` with `glassSource`, whose items fill it and are red, then green, and over it a box of 200 x 56 dp in `glass`, with a white tint at 0.5 and `observeContent` on the scroll. The pixel at the centre of the box, read with `captureToImage()`, has more red than green. After a scroll to the second item, it has more green than red. The test proves that the glass follows its content. It does not prove that `observeContent` is needed: both versions of Android followed the scroll without it. API 37.2 runs the shader, and API 26 the layers.

### The journeys
Both run on the debug APK. Before them, and outside them, log in with the real token and wait for the end of the first synchronisation; the preferences have their defaults, and the list holds a VN with screenshots and external links.

`app/src/journeysTest/vndetails_browse.journey.xml`, "Browse the details":
1. Tap the card of a visual novel. Verify that a cover, a title, four tiles and a description are shown, and that the clock and the round back button stay readable on the cover.
2. Swipe the cover to the left. Verify that another image is shown and that the counter changes.
3. Scroll the page up slowly. Verify that the cover becomes a strip under the clock, that the capsule of the tabs stays visible and readable, and that the text of the page passes blurred behind it, never over it.
4. Verify that at least one platform and one language with a flag are shown. Tap the first external link. Verify that a browser shows a page, then press Back.
5. Tap "Tags". Verify that "Not available yet" is shown.
6. Tap "Edit your lists". Verify that the status and the vote of the header are selected in the panel, and that a tap on another status changes nothing.
7. Press Back twice. Verify that the list is shown at the same place.

`app/src/journeysTest/vndetails_save_share.journey.xml`, "Save and share an image":
1. Go to the details of a visual novel, tap its cover, and tap "Show image" when it is there. Verify that the image is sharp and entire on a black background.
2. Double tap the image, then fling it. Verify that it goes on after the finger is lifted, and that no empty band is shown at the edges it can leave.
3. Double tap twice. Verify that the whole image is shown again.
4. Tap the image. Verify that the buttons and the status bar disappear. Tap again: verify that they come back.
5. Tap "Save the image" and confirm in the system screen. Verify that "Image saved" is shown, with its action `vndetails_open_saved_image`.
6. Tap "Share the image". Verify that the share sheet is shown, with a preview of the image on Android 10 and later. Press Back: verify that the gallery is still shown.
7. Press Back. Verify that the page is shown.

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| A VN without an image | a plain block, no counter, no gallery | `VnDetailsPresentationTest.theImages`, and the preview `VnDetailsScreenBare` |
| One image | "1 / 1", no swipe | none: accepted, a pager of one page has no other page |
| A VN without a date, a length, a vote, a description and a link | "Unknown", "Unknown", "–", "0%", no empty section | `VnDetailsPresentationTest.theVotes`, and the preview `VnDetailsScreenBare` |
| 149, 150, 1,424 and 1,425 votes | "<1%", "1%", "9%", "10%" | `VnDetailsPresentationTest.thePopularity` |
| A rating of 39.96, which is shown "4.00" | yellow: the colour follows the number that is shown | `VnDetailsPresentationTest.theVotes` |
| A description made of a spoiler only | the resource `vndetails_spoiler` alone | `ParseDescriptionUseCaseTest.aSpoilerIsHidden` |
| A spoiler that is never closed | everything after it is hidden | `ParseDescriptionUseCaseTest.aSpoilerIsHidden` |
| A new platform or language on VNDB | its code is shown | `CatalogTest.anUnknownCodeShowsItsText` |
| The clock of the device goes back | the copy is asked again | `VnDetailsRepositoryCacheTest.theAgeDecidesTheRequest` |
| A copy of exactly the maximal age | it is asked again | `VnDetailsRepositoryCacheTest.theAgeDecidesTheRequest` |
| A corrupt copy | it is reported once, deleted and asked again | `VnDetailsRepositoryCacheTest.aCorruptRowIsAMissDeletedAndReportedOnce` |
| VNDB deleted the VN while a copy exists | "Visual novel not found" | `VnDetailsViewModelTest.everyStatus` |
| A pull during the automatic refresh | ignored, the bar stays | `VnDetailsViewModelTest.aSecondRefreshIsIgnored` |
| The page is left during the request | the request is cancelled, nothing is reported | `VnDetailsViewModelTest.onlyAnUnexpectedFailureIsReported` |
| The same card tapped twice fast | one page | `AppNavigatorTest.theDetailsAreStackedAndBackReturnsToThePreviousOne` |
| A synchronisation removes the VN while its page is open | the panel says "Not in your list" | `VnListDaoTest.observeEntryFollowsOneEntry` |
| A refresh gives fewer images while the gallery shows the last one | the gallery and the carousel go to the last image that exists; without an image, the gallery closes | none: accepted, a pager holds its page inside its count, and the gallery is composed only while `images` is not empty |
| A logout with the page open | the page stays although its copy is erased, the panel invites to log in | `VnDetailsViewModelTest.aClearedCacheKeepsThePage` and `VnDetailsFlowTest.thePanelFollowsTheSession` |
| The storage is full, or the document cannot be written | "The image could not be saved", and the empty document is deleted | `OriginalImageTest.aFailureIsAnExpectedFailure`, the deletion being accepted without a test |
| The user leaves the system screen without a choice | nothing | none: accepted, a null result has one branch |
| Android ends the process behind the system screen | the gallery is open on the same image, and the image is saved | none: accepted, every value it needs is in `rememberSaveable` |
| A device without an app for documents | "The image could not be saved" | none: accepted, every Android device certified for API 26 has one |
| Two images shared in a row | two files, which stay until Android or the user empties the cache of the app | none: accepted, the app deletes nothing |
| A rotation with the gallery open and zoomed | the same image, at the scale 1 | none: accepted, checked on the prototype (P4 of [references](references.md#prototypes-and-measurements)) |
| A landscape phone, 360 dp high | the header is collapsed from the start and does not move | `CollapsingHeaderStateTest.theRangeHoldsThePosition` |
| A detail pane of 248 dp | the tiles keep two columns at the font scale 1, the ten votes wrap | the images `narrow` and `narrow-panel` |
| A cover that is all white or all black | the tabs, the back button and the counter are still seen, with the contrasts of H13 | none: accepted until lot L16, computed in [references](references.md#hypotheses) |
| A list of My VN list shorter than the screen, or empty | the glass shows the background `surface` | none: accepted, the source draws its own background |
| The font scale 2 | one column of tiles, no cut control | the images with `font-scale-2` |

## Acceptance criteria
Criteria 1, 2, 7, 8 and 12 are commands, and the criterion 13 belongs to the owner. The others are replayed on `emulator-5554`, with every `adb` command pinned to it.
1. `./gradlew spotlessCheck detekt checkModuleGraph` passes, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug`, as separate invocations ([testing](../../process/testing.md#commands)).
2. `python3 -I config/specs/lint_specs.py . docs/specs/L8` gives no finding after the lot.
3. In one PowerShell command, `$env:ANDROID_SERIAL = "emulator-5554"; ./gradlew :app:connectedDebugAndroidTest` passes the 32 instrumented tests, three runs in a row, on API 37.2. On API 26, the same command with `"-Pandroid.testInstrumentationRunnerArguments.annotation=org.vndba.core.uitesting.MinSdkTest"` at its end passes 18 tests, three runs in a row. The number of tests is read in the report: a run whose installation failed can end with "BUILD SUCCESSFUL" and 0 test.
4. On the last pull request, the CI job `instrumented-tests` passes with 32 tests run and none skipped, and `instrumented-tests-min-sdk` with 18 tests run. Both durations are reported in the pull request.
5. The two new journeys and `vnlist_browse` pass on API 37.2, and the two new ones on API 26 too. The reports are not committed; the pull request gives the results.
6. The previews of [steps](steps.md#steps), steps 3 and 5, render without a cut control, and match the images of this folder: same order, same texts, same colours.
7. `git grep -n -E "DebugShell|debugEntries|VnCardVoteUi|voteLow|onVote|red360|badgeDiameter|vnlist_label_|CUSTOM_LABEL_FIRST_ID|ds_label_" -- "*.kt" "*.xml"` finds nothing.
8. `git grep -n "coil3" -- "*.kt"` finds lines in `core/media` only.
9. At 700 x 900 dp and at 840 x 900 dp on API 37.2: the list stays beside the page, a tap on another card stacks its page, one Back returns to the previous page and the next one closes it, the panel stays inside the detail pane, and the gallery covers the whole window.
10. With the airplane mode on, a page already opened shows its text and the images already seen.
11. M1 is in the pull request, with the unit and "emulator, indicative".
12. `git grep -l -E "RuntimeShader|RenderEffect" -- "*.kt"` finds `ShaderGlass.kt` of `core/ui` only, and `git grep -n "\.glass(" -- "feature/*.kt"` finds nothing: a feature uses `glassSurface` or a shared component.
13. The owner has scrolled My VN list before the merge of the pull request 3, and the page before the merge of the pull request 5, on a physical device, and has accepted the fluidity.

## Measurements
The method is the one of lot L3: 30 warm-up runs then 100 measured runs, median and p95 in milliseconds, on a release build (`TEST-8`), on the emulators API 37.2 and API 26, "emulator, indicative". The code is a throwaway in the main sources of `:app`, which is not committed. A p95 above the threshold does not block the lot: it is reported to the owner in the pull request, before the merge.

| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| M1, the measurement M5 of lot L3 | `writeCharacters`, then the first value of `observeCharacters`, of a VN with 80 characters through `VnDetailsDatabaseDataSource`, as defined in [L3](../L3/tests.md#measurements) | p95 of 100 ms for each | 7 |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| Not applicable: `docs/roadmap.md` gives no gate to L8 | - | - |
