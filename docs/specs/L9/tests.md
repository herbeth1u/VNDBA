# Lot L9 - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of lot L9.
Status: draft, last reviewed 2027-01-01

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | Planned | The existing rules run on the new classes without a change: `ArchitectureTest` (step 2, step 3, step 4, step 5 and step 6). Test 4 proves that the three tables of blobs are in `AppDatabase` (step 2) |
| Guards | Planned | `checkModuleGraph` accepts the new modules and edges (step 2, step 3 and step 6), `checkComposeStability --strict` the new composables (step 3, step 4, step 5 and step 6), `AppDatabaseSchemaTest` the new `1.json` (step 2) |
| JVM unit tests | Planned | The identifiers, the filters, the requests, the cache, the ages (step 2), the preferences, the texts, the card, the colours (step 3), the ViewModels and the presentation of each tab and page (step 4, step 5 and step 6), the addresses (step 7) |
| DAO tests on the JVM | Planned | The cache test and the DAO test of each of the three modules (step 2), `VnListDaoTest.observeEntriesReadsASet` (step 3) |
| Koin tests | Planned | `AppModuleTest` resolves the use cases, the Repositories and the three ViewModels with their keys (step 2, step 4 and step 6). Each new module has the control of its includes, a copy of `VnDetailsKoinControlTest` (step 2) |
| Contract tests | Planned | The contract test of each of the three modules reads its new fields and its new requests on the real API (step 2) |
| Robolectric tests | Not planned | Owner decision (Q20). The instrumented Compose tests run the same screens on a real Android runtime, in a blocking CI job |
| Instrumented Compose tests | Planned | The six tests of `VnDetailsTabsFlowTest`, one new test and one changed test of `DeepLinkFlowTest`, one changed test of `PreferencesFlowTest` (step 8) |
| Journeys | Planned | `vndetails_tabs`, new, and `vndetails_browse` and `deep_links`, changed (step 8). They cover what the fake server cannot: the real data and the real images of VNDB |

### Test list
The conventions are those of [testing](../../process/testing.md) and of lot L8. The ViewModels come from the Koin module of their feature with `parametersOf(key)` (`TEST-13`), the Repositories are mocks over `MutableStateFlow`s, and the use cases are the real ones. In every table below, "the same" is the file of the row above.

The data and the domain:

| Test | File | Verifies | Cites |
|---|---|---|---|
| `EntityIdTest.theTextsOfTheIdentifiers` | `support/vndbmodel/src/test/kotlin/org/vndba/support/vndbmodel/EntityIdTest.kt` | For both types: "c17" and "r17" are read and written; "C17", "c0", "c017", "v17", "c", "" and "c2147483648" give null; the serializer refuses them | `ARCH-DATA-18` |
| `VndbFilterJsonTest.theFiltersOfAnEntity` | `support/vndbclient/src/test/kotlin/org/vndba/support/vndbclient/VndbFilterJsonTest.kt` | The exact JSON of the four filters, and their number of predicates | `API-CLI-8` |
| `VndbFilterRulesTest.theEndpointsOfTheFiltersOfAnEntity` | `support/vndbclient/src/test/kotlin/org/vndba/support/vndbclient/VndbFilterRulesTest.kt` | Each filter is refused by another endpoint than its own | `API-CLI-8` |
| The tests of `:data:vndetails` on the characters and the releases (moved) | `data/character/src/test/kotlin/org/vndba/data/character/` and `data/release/src/test/kotlin/org/vndba/data/release/` | What they verify today, with the same cases and the same fixtures. The pull request gives the number of tests before and after the move | `ARCH-MOD-4` |
| `VnDetailsCodesTest.everyCodeIsFoundAndAnUnknownOneIsKept` (changed), and the same test of `ReleaseCodesTest` | `data/vndetails/src/test/kotlin/org/vndba/data/vndetails/VnDetailsCodesTest.kt`, `data/release/src/test/kotlin/org/vndba/data/release/ReleaseCodesTest.kt` | The ten relation types, the six image types, and an unknown code that is kept | `ARCH-DATA-18` |
| `VnDetailsFieldSetsTest.eachSetEqualsTheDocumentedString` (changed), and the same test of `CharacterFieldSetsTest` and `ReleaseFieldSetsTest` | the folder of the tests of each module | The new fields, and that no set selects `vns` or `tags` of a related entity | `API-CLI-7` |
| `ReleaseMappingTest.theImagesOfARelease`, `CharacterMappingTest.aSexualTrait` and `VnDetailsMappingTest.theLengthOfARelation` | the same | The new members, each one absent in turn | `ARCH-DATA-18` |
| `VnDetailsRecordMappersTest.theLinkedVisualNovelsComeBackUnchanged` | `data/vndetails/src/test/kotlin/org/vndba/data/vndetails/database/VnDetailsRecordMappersTest.kt` | A complete and an empty `CharacterVns` and list of `LinkedVn` come back equal | `ARCH-DATA-18` |
| `CharacterRemoteDataSourceTest.theRequestOfACharacter`, `ReleaseRemoteDataSourceTest.theRequestOfARelease` and `VnDetailsRemoteDataSourceTest.theRequestsOfTheLinkedVisualNovels` | the folder of the tests of each module | The endpoint, the filter, the fields, the sort and the number of results; an empty answer gives null | `API-CLI-8` |
| `CharacterCacheTest.theOldestRowsLeave` | `data/character/src/test/kotlin/org/vndba/data/character/CharacterCacheTest.kt`, with the same class in the two other modules, for their kinds | 99, 100 and 101 rows of a kind; the least recently read row leaves, and the other kinds keep theirs | `L9-I11` |
| `CharacterCacheTest.theAgeDecidesTheRequest` | the same | maxAge - 1 s: no request; maxAge: a request; a clock that goes back: a request | `API-CLI-10` |
| `CharacterCacheTest.anAccessDecodesNothing` | the same | `touch` gives no new value and reads no body again | `ARCH-DATA-5` |
| `CharacterCacheTest.anUnknownIdentifier` | the same, and `ReleaseCacheTest` | The exception of the module, and no row | `API-CLI-8` |
| `CharacterCacheTest.aCorruptRowIsAMissReportedOnce` | the same, in the three modules | The row is deleted, the report is made once | `ARCH-DATA-5` |
| `CharacterCacheTest.clearingTheCacheErasesEveryRow` | the same, in the three modules | The table is empty | `SEC-9` |
| `VnDetailsRepositoryCacheTest.theVoicesOfTheCharacterOnly` | `data/vndetails/src/test/kotlin/org/vndba/data/vndetails/VnDetailsRepositoryCacheTest.kt` | `voices` holds the entries of this character | `API-CLI-7` |
| `CharacterDaoTest.everyQuery`, and the same test of `ReleaseDaoTest` and `VnDetailsDaoTest` | the folder of the tests of each module | Each function of the block 4, and the order of `trim` on a tie | `ARCH-DATA-5` |
| `CharacterDaoTest.theRowJustWrittenIsNeverEvicted`, and the same test of `ReleaseDaoTest` and `VnDetailsDaoTest` | the same | At the ceiling, a row whose access time is older than all the others, then equal access times: the row just written stays | `ARCH-DATA-19` |
| `CharacterContractTest.aCharacter`, `ReleaseContractTest.aRelease` and `VnDetailsContractTest.theLinkedVisualNovels` | the same | On the real API, c190 with its traits, r711 with an image, the visual novels of both, and the relations of v4 are decoded | `ARCH-DATA-18` |
| `LogInUseCaseTest` and `LogOutUseCaseTest` (changed) | `domain/session/src/test/kotlin/org/vndba/domain/session/` | The three caches are cleared where one was, and a failure of one does not keep the two others | `SEC-9` |
| `ConfigValuesTest.theBoundsOfEachFlag`, `ConfigRemoteDataSourceTest.eachFlagIsReadWithItsKeyAndItsType`, `RemoteConfigRepositoryTest.theDefaults` and `aRefreshStoresEachFlagAlone` (changed) | the three files of [L8](../L8/tests.md#test-list) | `releasesFreshSeconds`: 3,599, 0 and -1 are refused, 3,600 is kept, 259,200 without a file | `SPEC-16` |
| `RefreshVnDetailsUseCaseTest.eachPartHasItsAge` | `domain/vndetails/src/test/kotlin/org/vndba/domain/vndetails/RefreshVnDetailsUseCaseTest.kt` | The function called and the age, for the three parts, with and without `force` | `SPEC-16` |
| `RefreshCharacterPageUseCaseTest.thePageHasItsAge`, and the same test of `RefreshReleasePageUseCaseTest` | `domain/character/src/test/kotlin/org/vndba/domain/character/RefreshCharacterPageUseCaseTest.kt`, `domain/release/src/test/kotlin/org/vndba/domain/release/RefreshReleasePageUseCaseTest.kt` | The functions called and the age, with and without `force` | `SPEC-16` |
| `RefreshCharacterPageUseCaseTest.theTwoRequestsRunTogether`, and the same test of `RefreshReleasePageUseCaseTest` | the same | Both start before one has ended; a failure of one leaves the other one to its end, then is thrown; with two failures, the one of the entity | `L9-I7` |
| `ObserveCharacterPageUseCaseTest.theCopyOfTheVisualNovelComesFirst`, and the same test of `ObserveReleasePageUseCaseTest` | the same folders | No copy, the copy of `from`, then its own copy; without `from`; with and without the visual novels | `ARCH-DEP-6` |
| `PreferencesRepositoryTest.withoutAFileEveryPreferenceHasItsDefault`, `everyValueSurvivesARestart` and `aSetterWritesOnlyItsKey` (changed) | `data/preferences/src/test/kotlin/org/vndba/data/preferences/PreferencesRepositoryTest.kt` | The two defaults; a set, an empty set and an unknown code are read back | `PREF-6` |
| `VnListDaoTest.observeEntriesReadsASet` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListDaoTest.kt` | The entries of two ids out of three, one of the three not being in the list | `ARCH-DATA-15` |
| `VnListRepositoryTest.observeEntriesEmitsOnlyRealChanges` | `data/vnlist/src/test/kotlin/org/vndba/data/vnlist/VnListRepositoryTest.kt` | An empty set gives an empty map; a write to another entry gives no new value | `ARCH-DATA-1` |
| `VnCardsTest.theCard` | `domain/vnformatting/src/test/kotlin/org/vndba/domain/vnformatting/VnCardsTest.kt` | The cases of `cardUi`, moved from `VnListPresentationTest`, and the note at the end of both information lines | `ARCH-STATE-11` |
| `PageOptionsTest.theLineOfWhatIsHidden` | `domain/vnformatting/src/test/kotlin/org/vndba/domain/vnformatting/PageOptionsTest.kt` | Each row of the table of [the levels](behaviour.md#the-levels-of-the-page), with 0, 1 and 2 of each, for the tags and for the traits; null without a spoiler and a sexual element | `UI-14` |
| `PageOptionsTest.theLevelsOfAPage` | the same | The options from the preferences, with a finished entry and without; `with` copies the two image levels and nothing else; `isShown` for 0, 1, 2, null and 3 | `PREF-5` |
| `ReleaseDatesTest.theDateTexts` | `domain/vnformatting/src/test/kotlin/org/vndba/domain/vnformatting/ReleaseDatesTest.kt` | "28 April 2004", "April 2004", "2004", "TBA", null; "13 May", "May", and null for the months 0 and 13 | `UI-14` |
| `ScrollPositionTest.thePositionInAGrid` and `thePositionInAStaggeredGrid` | `core/ui/src/test/kotlin/org/vndba/core/ui/scroller/ScrollPositionTest.kt` | The position for 1, 2 and 4 columns, with a header of the whole width; it never goes backwards while the grid goes forward by rows; both ends; an empty grid | `UI-5` |
| `ColorSchemesTest.theAccuracyColoursAreReadable` | `domain/designsystem/src/test/kotlin/org/vndba/domain/designsystem/theme/ColorSchemesTest.kt` | A contrast of at least 4.5 of the five tokens on `surface`, in both themes | `UI-12` |

The page of a visual novel, in `feature/vndetails/src/test/kotlin/org/vndba/feature/vndetails/`:

| Test | File | Verifies | Cites |
|---|---|---|---|
| `VnDetailsViewModelTest.thePartsLoadTogether` | `VnDetailsViewModelTest.kt` | With the details held open, the characters start when their tab is shown; a second request for the details does not; a failure of one part leaves the other one | `L9-I1`, `API-CLI-5` |
| `VnDetailsViewModelTest.aTabAsksForItsPartOnly` | the same | Summary, Tags and Relations ask for nothing; Characters then Staff ask once; Releases then Covers ask once; a tab shown again after a failure asks again | `L9-I2`, `L9-I3` |
| `VnDetailsViewModelTest.thePullAsksForThePartOfTheTab` | the same | On each of the seven tabs, the parts asked with `force`, and the indicator until both have ended. During a request of another part: the pull is done. During a request of the same part: the indicator waits for it, and no second one starts | `UI-6` |
| `VnDetailsViewModelTest.aFailureOfATabKeepsItsContent` | the same | With a copy: content and banner. Without: `Failed` on its tabs only, and Summary unchanged. "Retry" asks for this part only | `L9-I7` |
| `VnDetailsViewModelTest.theUpdatingTabs` | the same | The set for each part that runs, empty during a pull | `UI-9` |
| `VnDetailsViewModelTest.theChoicesStayInThePage` | the same | The three levels and each release option change the state and call no setter of the preferences. A new ViewModel with the same `SavedStateHandle` gives them back, and one with a new handle starts from the preferences | `L9-I6` |
| `VnDetailsViewModelTest.theLevelsBlurEveryImage` | the same | For each image level of the page: the header and its gallery, the cards of Relations, the portraits and the covers; the preferences do not change | `L9-I12`, `PREF-4` |
| `VnDetailsViewModelTest.aChosenLevelStaysWhenTheVnIsFinished` | the same | With "Spoil me if finished", the entry becoming Finished changes the level only without a choice | `PREF-5` |
| `TagsPresentationTest.theLevelComesFirst` | `TagsPresentationTest.kt` | The three levels with the spoilers 0, 1, 2, null and 3; a false tag of level 0 is shown at the three levels and has its mark at "Spoil me!" only, and one of level 2 is hidden below "Spoil me!"; the line, and none with a false tag of level 0 alone; a hidden spoiler is not in Popular | `L9-I4` |
| `TagsPresentationTest.theSexualTagsNeedExplicit` | the same | At the three sexual levels: the section Sexual; a sexual tag in the ten best, which leaves Popular at 9 below "Explicit" without another tag in its place; a sexual genre; a sexual spoiler, counted once | `L9-I4` |
| `TagsPresentationTest.aTagAppearsOnce` | the same | The five sections, their order, the 10 of Popular with 9, 10 and 11 candidates, an unknown and a null category; no sexual tag of Popular in the section Sexual | `L9-I5` |
| `TagsPresentationTest.theAccuracy` | the same | 3, 2.4, 2.39, 1.8, 1.79, 1.2, 1.19, 0.6, 0.59, 0, -1 and null | `UI-12` |
| `RelationsPresentationTest.theGroups` | `RelationsPresentationTest.kt` | The order of the types, the unknown one last, the order inside a group, "Unofficial", a card with and without an entry | `ARCH-STATE-11` |
| `CharactersPresentationTest.theLevelHidesACharacter` | `CharactersPresentationTest.kt` | The [role of a character](behaviour.md#the-role-of-a-character) with zero, one and two entries, and the count of the line | `L9-I4` |
| `CharactersPresentationTest.theOrderAndTheFacts` | the same | The groups, the names without regard to case, in both languages of titles; the sex at the three levels with `[m]`, `[f, m]` and `[null, b]` | `ARCH-STATE-11` |
| `CharactersPresentationTest.thePortrait` | the same | Absent, without a size, below and above the image levels | `L9-I12`, `PREF-4` |
| `ReleasesPresentationTest.theLine` | `ReleasesPresentationTest.kt` | 0, 1 and 2 releases without a filter, the two texts, the detail with one and two groups and with one, two and three values in a group, "0 of 71 releases" | `L9-I8` |
| `ReleasesPresentationTest.theFilters` | the same | Or inside a group, and between the groups, "All", the counts, a selected value without a release, the two orders | `ARCH-STATE-11` |
| `ReleasesPresentationTest.theItem` | the same | The marks and their order, the publishers, then the developers, then neither; the ages null, 0 and 18; the years of the fast scroller | `UI-5` |
| `ReleasesPresentationTest.theCovers` | the same | The types, the `vn`, the duplicates by id and by address, the languages, the blur | `L9-I12` |
| `StaffPresentationTest.theEditionsAndTheRoles` | `StaffPresentationTest.kt` | The order, the distinct people, the title and the detail of an edition without a name and without a language | `ARCH-STATE-11` |
| `StaffPresentationTest.aHiddenCharacterHidesTheVoice` | the same | The five branches of [the voices](behaviour.md#the-voices) and their order | `L9-I4` |
| `CharacterViewModelTest.everyStatus` | `feature/character/src/test/kotlin/org/vndba/feature/character/CharacterViewModelTest.kt` | The shimmer, the copy of the visual novel, the stored page, the failure with and without a copy, not found | `L9-I7` |
| `CharacterViewModelTest.theFirstLevel`, and the same test of `ReleaseViewModelTest` | the same | From the key, then from the preferences, then a choice | `L9-I6` |
| `CharacterViewModelTest.theLevelHidesTraitsVisualNovelsAndVoices` | the same | The three are held back together, and the traits and the visual novels are counted once each | `L9-I4` |
| `CharacterPresentationTest.theTraits` | `feature/character/src/test/kotlin/org/vndba/feature/character/CharacterPresentationTest.kt` | The groups and their order; a trait with `sexual` true, false and null at the three sexual levels; a false trait; the aliases and the real sex at "Spoil me!" only | `L9-I4` |
| `ReleaseViewModelTest.everyStatus` | `feature/release/src/test/kotlin/org/vndba/feature/release/ReleaseViewModelTest.kt` | The same five cases | `L9-I7` |
| `ReleasePresentationTest.theFacts` | `feature/release/src/test/kotlin/org/vndba/feature/release/ReleasePresentationTest.kt` | Each fact present and absent, the quantities 0, 1 and 2, the four texts of the erotic content, the images and their types | `ARCH-STATE-11` |
| `PreferencesViewModelTest.theDefaultsOfTheReleases` | `feature/preferences/src/test/kotlin/org/vndba/feature/preferences/PreferencesViewModelTest.kt` | The summaries, the order of the options, each change stored, "Clear" | `PREF-6` |
| `DeepLinksTest.everyAddressHasItsKey` (replaces `onlyThePagesOfVisualNovelsHaveAKey`) | `app/src/test/kotlin/org/vndba/app/navigation/DeepLinksTest.kt` | Each row of [the addresses](behaviour.md#the-addresses), with and without `/`, a query and a fragment; null for `/s17`, `/v17/quotes`, `/c17/hist`, `/c17.3`, `/v17//`, `/v17/chars/x`, `/c0` | `ARCH-NAV-15` |

On a device, in `app/src/androidTest/kotlin/org/vndba/app/`:

| Test | File | Verifies | Cites |
|---|---|---|---|
| `VnDetailsTabsFlowTest.theSheetClosesInThreeWays` (`@MinSdkTest`) | `VnDetailsTabsFlowTest.kt` | "Page options", opened by the round button, and "Release options", opened by the line, close with a tap outside, a swipe and Back, and the page is still shown; a second Back leaves it | `L9-I10` |
| `VnDetailsTabsFlowTest.theLevelAppliesToEveryTab` | the same | "Spoil me!" and "Explicit", chosen with the sliders on Tags, show the section Sexual, the hidden character on Characters and its voice on Staff. After `activityScenario.recreate()` on Staff, the tab and the levels are the same. After Back and a new opening, they are those of the preferences | `L9-I6` |
| `VnDetailsTabsFlowTest.theDefaultFiltersGiveTheEmptyState` | the same | A default language that no release has: "0 of 10 releases", the empty state, its button opens the sheet, "All" shows the ten | `L9-I8` |
| `VnDetailsTabsFlowTest.aCharacterOpensItsPageAndBackReturns` (`@MinSdkTest`) | the same | The page, its portrait in the gallery, its visual novels, a tap on one of them, then Back twice, on the tab Characters | `ARCH-NAV-5` |
| `VnDetailsTabsFlowTest.aReleaseOpensItsPage` | the same | The page, its facts, its image in the gallery, Back closes the gallery first | `ARCH-NAV-5` |
| `VnDetailsTabsFlowTest.aCoverOpensInTheGallery` | the same | The cover that was tapped, and its counter | `L9-I3` |
| `DeepLinkFlowTest.everyAddressOpensItsPage` | `DeepLinkFlowTest.kt` | The seven tabs, a character and a release, each from an intent | `ARCH-NAV-15` |
| `DeepLinkFlowTest.theAppClaimsItsPagesOnly` (`@MinSdkTest`, renamed from `theAppClaimsThePagesOfVisualNovelsOnly`) | the same | Every address of the table is claimed, `/s17`, `/v17/quotes` and `/c17/hist` are not | `L9-I9` |
| `PreferencesFlowTest.everyChoiceSurvivesARecreatedActivity` (changed) | `PreferencesFlowTest.kt` | The two new preferences too | `PREF-6` |

`FakeVndb` learns `POST /character`, `POST /release` and the two filters of `POST /vn`, and `FakeVndb.Details` gets `tags`, `relations`, `characters`, `releases`, `staff` and `voices`, empty by default, each one a small class of the file with the members that the tests read. `characterRequests` and `releaseRequests` count as `detailsRequests` does.

`moveSlider` and `slider` of `PreferencesFlowTest` move to `ComposeSteps.kt`, because two classes use them. `PreferencesFlowTest.theSlidersWorkThroughAccessibility` does not change: it proves that the slider that moved still works on the screen Preferences.

The journey `vndetails_tabs` opens `https://vndb.org/v4` with an intent, without an account, then: goes through the seven tabs and finds content on each one; opens the sheet on Tags, moves the slider "Spoilers" to "Spoil me!" and finds "Spoilers shown"; puts the app in the background, ends its process with `adb -s emulator-5554 shell am kill org.vndba.app`, opens it again from the recent apps and finds the same tab with "Spoilers shown"; filters the releases on "English"; opens a character, then one of its visual novels, and comes back; opens a release and its image; opens a cover. `vndetails_browse`: its action 5 expects the tags in place of "Not available yet". `deep_links`: its action 8 expects `/v17/chars` and `/c17` in the app, and `/s17` in the browser.

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| A tab without an element | its empty state | the previews of the step of the tab |
| Every tag hidden by the levels | the line and "Everything here is hidden by the options of this page." | `TagsPresentationTest.theSexualTagsNeedExplicit` |
| A sexual tag among the ten best, below "Explicit" | Popular shows nine tags | `TagsPresentationTest.theSexualTagsNeedExplicit` |
| A sexual tag that is also a spoiler above the level | counted once, with the spoilers | `TagsPresentationTest.theSexualTagsNeedExplicit` |
| A trait without `sexual` in the answer | shown as a trait that is not sexual | `CharacterPresentationTest.theTraits` |
| A spoiler level that VNDB adds later | shown at "Spoil me!" only | `TagsPresentationTest.theLevelComesFirst` |
| A false tag that is not a spoiler | shown at every level; its mark at "Spoil me!" only; not counted by the line | `TagsPresentationTest.theLevelComesFirst` |
| 9, 10 and 11 tags for Popular | 9, 10 and 10 tags | `TagsPresentationTest.aTagAppearsOnce` |
| The genres of the remote configuration are empty | no section Genres | `TagsPresentationTest.aTagAppearsOnce` |
| A character with two roles in the same visual novel | the first role that the level allows | `CharactersPresentationTest.theLevelHidesACharacter` |
| A character opened by a link, itself a spoiler of its visual novel | its page is shown, and this visual novel is held back | `CharacterViewModelTest.theLevelHidesTraitsVisualNovelsAndVoices` |
| One release | the line "1 release", and "Change" opens its options | `ReleasesPresentationTest.theLine` |
| The process ends with a page open | the tab, the levels and the release options come back | `VnDetailsViewModelTest.theChoicesStayInThePage` and the journey `vndetails_tabs` |
| A default platform that the visual novel does not have | the chip "PlayStation 4 (0)", selected | `ReleasesPresentationTest.theFilters` |
| More than 100 releases or characters | every page is asked, one after the other | the tests of `VnDetailsRepositoryTest`, moved and unchanged |
| A release date in an unknown form | no date, "?" in the bubble | `ReleasesPresentationTest.theItem` |
| The same cover on two releases | one cover, of the oldest release | `ReleasesPresentationTest.theCovers` |
| A cover without a size | the ratio of 2:3 | `ReleasesPresentationTest.theCovers` |
| No connection, with a character of a stored visual novel | the character without its visual novels, and the banner | `CharacterViewModelTest.everyStatus` |
| One of the two requests of a page fails | the other answer is stored and shown, under the banner | `RefreshCharacterPageUseCaseTest.theTwoRequestsRunTogether` |
| A tab changed during a request | the request goes on, and the one of the new tab starts | `VnDetailsViewModelTest.thePartsLoadTogether` |
| A pull while another part loads | done at once | `VnDetailsViewModelTest.thePullAsksForThePartOfTheTab` |
| A pull during a pull | ignored | `VnDetailsViewModelTest.aSecondRefreshIsIgnored` |
| The same character tapped twice fast | one page | `AppNavigatorTest.theDetailsAreStackedAndBackReturnsToThePreviousOne` |
| A link to the tab that is already shown | nothing is stacked | `AppNavigatorTest.theDetailsAreStackedAndBackReturnsToThePreviousOne` |
| A rotation with the sheet open | the sheet stays open | none: accepted, checked on the prototype ([references](references.md#prototypes-and-measurements)) |
| A logout with a page open | the page stays, the cards lose their vote and their labels | `VnDetailsViewModelTest.aClearedCacheKeepsThePage` |
| A detail pane of 248 dp | one column of compact cards, and one of covers | the images `characters-compact` and the previews of step 5 |
| The font scale 2 on a tablet | fewer columns, never a compact card beside another one | the previews of step 5 |
| The font scale 2 on 320 x 640 dp | no cut control, the sheet scrolls, the label of a fact is above its value | the images with `font-scale-2` |

## Acceptance criteria
Criteria 1, 2 and 7 are commands. The others are replayed on `emulator-5554`, with every `adb` command pinned to it.
1. `./gradlew spotlessCheck detekt checkModuleGraph` passes, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug`, as separate invocations ([testing](../../process/testing.md#commands)).
2. `python3 -I config/specs/lint_specs.py . docs/specs/L9` gives no finding after the lot.
3. In one PowerShell command, `$env:ANDROID_SERIAL = "emulator-5554"; ./gradlew :app:connectedDebugAndroidTest` passes the 48 instrumented tests, three runs in a row, on API 37.2. On API 26, the same command with `"-Pandroid.testInstrumentationRunnerArguments.annotation=org.vndba.core.uitesting.MinSdkTest"` at its end passes 22 tests, three runs in a row. The number of tests is read in the report.
4. On the last pull request, the CI job `instrumented-tests` passes with 48 tests run and none skipped, and `instrumented-tests-min-sdk` with 22 tests run. Both durations are reported in the pull request.
5. The journeys `vndetails_tabs`, `vndetails_browse` and `deep_links` pass on API 37.2, and `vndetails_tabs` on API 26 too. The pull request gives the results.
6. The previews of [steps](steps.md#steps) render without a cut control, and match the images of this folder: same order, same texts, same colours.
7. `git grep -n "vndetails_not_available" -- "*.kt" "*.xml"` finds nothing.
8. At 1280 x 800 dp on API 37.2, Relations, Characters, Releases and Staff have two columns and Covers has five, as on the images with `-large`, and the thumb of the fast scroller reaches the last cover and comes back to the first one. At 840 x 900 dp: the sheet and its scrim stay in the detail pane, a character opens over the page in the same pane, and one Back returns to the page on the same tab.
9. With the airplane mode on, the tabs of a page already opened show their content, and a character of this page opens.
10. M1 is in the pull request, with the unit and "emulator, indicative".

## Measurements
The method is the one of lot L3: 30 warm-up runs then 100 measured runs, median and p95 in milliseconds, on a release build (`TEST-8`), on the emulators API 37.2 and API 26, "emulator, indicative". The code is a throwaway that is not committed. A p95 above the threshold does not block the lot: it is reported to the owner in the pull request, before the merge.

| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| M1, the releases with their images | `writeReleases`, then the first value of `observeReleases`, of v2002 with its 171 releases, through `ReleaseDatabaseDataSource` | p95 of 100 ms for each | 9 |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| Not applicable: `docs/roadmap.md` gives no gate to L9 | - | - |
