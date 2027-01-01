# Lot L9 - Steps
Purpose: list the work in the order it is done, precisely enough to be coded without a design choice.
Status: draft, last reviewed 2027-01-01

## Steps
In this file, `DETAILS` is `data/vndetails/src/main/kotlin/org/vndba/data/vndetails`, `PAGE` is `feature/vndetails/src/main/kotlin/org/vndba/feature/vndetails` and `DS` is `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem`. The test files of each step are those of the [test list](tests.md#test-list) whose level names the step.

1. The decision record and the documents. Pull request 1.
   Files: the documents of [the table below](#what-step-1-writes) (changed), `docs/decisions/0041-tabs-entity-pages-and-the-sheet-of-a-pane.md` (created).
   Symbols: none.
   Done when: `python3 -I config/specs/lint_specs.py . <document>` gives, for each document changed, no finding that the same command does not give on `v5` before the lot.
2. The data: identifiers, filters, models, requests, cache, ages. Pull request 2.
   Files: `support/vndbmodel/src/main/kotlin/org/vndba/support/vndbmodel/CharacterId.kt` and `ReleaseId.kt` (created), `support/vndbclient/src/main/kotlin/org/vndba/support/vndbclient/VndbFilter.kt` (changed), `DETAILS/model/VnDetailsModels.kt`, `DETAILS/model/VnDetailsCodes.kt`, `DETAILS/remote/VnDetailsDtos.kt`, `DETAILS/remote/VnDetailsFieldSets.kt`, `DETAILS/remote/VnDetailsMappers.kt`, `DETAILS/remote/VnDetailsRemoteDataSource.kt`, `DETAILS/database/DetailsRecords.kt`, `DETAILS/database/DetailsRecordMappers.kt`, `DETAILS/database/VnDetailsEntities.kt`, `DETAILS/database/VnDetailsDao.kt`, `DETAILS/database/VnDetailsDatabaseDataSource.kt`, `DETAILS/VnDetailsRepository.kt` (changed), `AppDatabase.kt` of `:app` and its schema `1.json` (changed), the five files of `:data:config` that hold `vndb_details_fresh_seconds` (changed), `domain/vndetails/src/main/kotlin/org/vndba/domain/vndetails/VnDetailsPart.kt`, `RefreshCharacterPageUseCase.kt` and `RefreshReleasePageUseCase.kt` (created), `RefreshVnDetailsUseCase.kt` and the Koin module of `:domain:vndetails` (changed), `PAGE/VnDetailsViewModel.kt` (changed: it passes `VnDetailsPart.Details`), `docs/api/dto-nullability.md` (changed: the new DTO members, which `DtoNullabilityDocumentTest` compares with the code).
   Symbols: the blocks [1](contracts.md#1-the-identifiers-supportvndbmodel) to [7](contracts.md#7-the-age-of-the-releases-dataconfig). Each existing class keeps the file where it is now; a path above that the code does not have is the one of that class.
   Done when: `./gradlew checkModuleGraph :support:vndbmodel:test :support:vndbclient:test :data:vndetails:test :data:config:test :domain:vndetails:test :feature:vndetails:testDebugUnitTest :app:testDebugUnitTest` passes, and the contract tests of `:data:vndetails` pass on the real API.
3. The shared parts: preferences, entries, card, texts, components, colours. Pull request 3.
   Files: `PreferenceKeys.kt`, `PreferenceMapping.kt`, `UserPreferences.kt`, `PreferencesRepository.kt` and `build.gradle.kts` of `:data:preferences` (changed), `VnListRepository.kt`, `VnListDao.kt` and the file of `VnListEntryRow` of `:data:vnlist` (changed), `VnCards.kt` and `TextParts.kt` of `:domain:vnformatting` (created), its `ReleaseDates.kt`, `strings.xml` and `build.gradle.kts` (changed), `VnListPresentation.kt`, `VnListContent.kt` and `strings.xml` of `:feature:vnlist` (changed), `core/ui/src/main/kotlin/org/vndba/core/ui/sheet/PaneSheet.kt` (created), `DS/components/SectionHeader.kt`, `DS/components/NoticeLine.kt`, `DS/chip/OutlinedTextChip.kt`, `DS/chip/MarkChip.kt`, `DS/card/CompactCards.kt` (created), `DS/icons/AppIcon.kt`, `DS/theme/ColorPrimitives.kt`, `DS/theme/ExtendedColors.kt`, `strings.xml` of `:domain:designsystem` (changed), `domain/designsystem/src/main/res/drawable/ds_ic_tune.xml` (created), `PreferencesUiState.kt`, `PreferencesViewModel.kt`, `PreferencesScreen.kt`, `PreferencesRoute.kt`, `strings.xml` and `build.gradle.kts` of `:feature:preferences` (changed).
   Symbols: the blocks [8](contracts.md#8-the-preferences-datapreferences) to [11](contracts.md#11-the-shared-components-domaindesignsystem-and-coreui) and [14](contracts.md#14-the-preferences-screen-featurepreferences). Previews, in light and dark: `PaneSheetPreview`, `SectionHeaderPreview`, `NoticeLinePreview`, `OutlinedTextChipPreview`, `MarkChipPreview`, `PreferencesReleaseLanguages`, and the existing ones of the screen with its new sections.
   Done when: `./gradlew checkModuleGraph :data:preferences:test :data:vnlist:test :domain:vnformatting:testDebugUnitTest :domain:designsystem:testDebugUnitTest :feature:vnlist:testDebugUnitTest :feature:preferences:testDebugUnitTest`, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict`, pass, and My VN list renders as before.
4. The page: its requests by part, the level, the sheet, Tags and Relations. Pull request 4.
   Files: `PAGE/SpoilerChoice.kt`, `PAGE/VnDetailsTabsUiState.kt`, `PAGE/VnDetailsTabActions.kt`, `PAGE/TagsPresentation.kt`, `PAGE/RelationsPresentation.kt`, `PAGE/PageOptions.kt` (the content of the sheet), `PAGE/TabList.kt` (the `LazyColumn` of a tab, its fast scroller and its shimmers), `PAGE/TagsTab.kt`, `PAGE/RelationsTab.kt` (created), `PAGE/VnDetailsKey.kt`, `PAGE/VnDetailsUiState.kt`, `PAGE/VnDetailsViewModel.kt`, `PAGE/VnDetailsRoute.kt`, `PAGE/VnDetailsScreen.kt`, `PAGE/VnDetailsEntries.kt`, `strings.xml` of the module (changed), `AppShell.kt` of `:app` (changed: `onOpenPage`).
   Symbols: the block [12](contracts.md#12-the-pages-featurevndetails) without the two pages and without the tab Covers, with [the requests](behaviour.md#the-requests-of-the-page), [the level](behaviour.md#the-level-applied-to-an-element) and [the tags](behaviour.md#the-tags). In `FoldingPage`, `scrolls` becomes an `ImmutableList<TabScroll>`, where `@Stable class TabScroll(val state: ScrollableState, val position: () -> Any)` is declared in `TabList.kt`: `position` is what the glass observes, the value of a `ScrollState`, or the index and the offset of the first visible item of a list. Previews: `TagsTabContent`, `TagsTabAllHidden`, `TagsTabEmpty`, `RelationsTabContent`, `RelationsTabEmpty`, `TabLoading`, `PageOptionsSpoilers`, `PageOptionsLargeFont`.
   Done when: `./gradlew :feature:vndetails:testDebugUnitTest :app:testDebugUnitTest`, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict`, pass, and the 41 existing instrumented tests pass on API 37.2.
   - Confirm at implementation: Back closes the sheet, and not the page, after a rotation on a page opened by a link. Rule: the sheet closes first. Fallback: `PaneSheet` is composed after the first frame, behind a `LaunchedEffect(Unit)` that sets a remembered flag.
5. Releases and Covers, Characters and Staff. Pull request 5.
   Files: `PAGE/ReleasesPresentation.kt`, `PAGE/CharactersPresentation.kt`, `PAGE/StaffPresentation.kt`, `PAGE/ReleasesTab.kt`, `PAGE/CoversTab.kt`, `PAGE/CharactersTab.kt`, `PAGE/StaffTab.kt` (created), `PAGE/VnDetailsUiState.kt`, `PAGE/VnDetailsTabsUiState.kt`, `PAGE/VnDetailsViewModel.kt`, `PAGE/VnDetailsScreen.kt`, `PAGE/PageOptions.kt`, `strings.xml` of the module (changed: the strings `vndetails_not_available_*` are deleted).
   Symbols: the rest of the states of the block [12](contracts.md#12-the-pages-featurevndetails), with [the role of a character](behaviour.md#the-role-of-a-character), [the voices](behaviour.md#the-voices), [the covers](behaviour.md#the-covers) and [the order of the releases](behaviour.md#the-order-of-the-releases). The cards of this step call `onOpenCharacter` and `onOpenRelease`, which do nothing until step 6. Previews: `ReleasesTabContent`, `ReleasesTabNoMatch`, `ReleasesTabEmpty`, `CoversTabContent`, `CoversTabEmpty`, `CharactersTabContent`, `CharactersTabEmpty`, `StaffTabContent`, `StaffTabVoicesAwaited`, `StaffTabEmpty`, `PageOptionsReleases`.
   Done when: the commands of step 4 pass, and the criterion 7 of [tests](tests.md#acceptance-criteria) holds.
6. The page of a character and the page of a release. Pull request 6.
   Files: `PAGE/CharacterKey.kt`, `PAGE/ReleaseKey.kt`, `PAGE/CharacterUiState.kt`, `PAGE/ReleaseUiState.kt`, `PAGE/CharacterViewModel.kt`, `PAGE/ReleaseViewModel.kt`, `PAGE/CharacterPresentation.kt`, `PAGE/ReleasePresentation.kt`, `PAGE/CharacterRoute.kt`, `PAGE/ReleaseRoute.kt`, `PAGE/CharacterScreen.kt`, `PAGE/ReleaseScreen.kt`, `PAGE/EntityPage.kt` (the list, the facts, the banner and the shimmer that the two pages share) (created), `PAGE/VnDetailsEntries.kt`, `PAGE/VnDetailsFeatureModule.kt`, `PAGE/VnDetailsRoute.kt`, `strings.xml` of the module (changed).
   Symbols: the two pages of the block [12](contracts.md#12-the-pages-featurevndetails), with [the pages of a character and of a release](behaviour.md#the-pages-of-a-character-and-of-a-release). Previews: `CharacterScreenContent`, `CharacterScreenLoading`, `CharacterScreenOfflineWithCopy`, `CharacterScreenNotFound`, `CharacterScreenLargeFont`, and the same five for `ReleaseScreen`.
   Done when: the commands of step 4 pass, and the criteria 6, 8 and 9 of [tests](tests.md#acceptance-criteria) hold.
7. The addresses. Pull request 7.
   Files: `app/src/main/kotlin/org/vndba/app/navigation/DeepLinks.kt`, `app/src/main/AndroidManifest.xml`, `docs/product/vndb-links.md` (changed: the section "Lot L9" says "Done" with [the table](behaviour.md#the-addresses), and the fragments of the section "Lot LP" are no longer ignored).
   Symbols: the block [13](contracts.md#13-the-links-app), with [the address of a link](behaviour.md#the-address-of-a-link).
   Done when: `./gradlew :app:testDebugUnitTest` passes, and `adb -s emulator-5554 shell am start -a android.intent.action.VIEW -d https://vndb.org/v17/chars org.vndba.app` opens the tab Characters.
8. The instrumented tests and the journeys. Pull request 7.
   Files: `app/src/androidTest/kotlin/org/vndba/app/VnDetailsTabsFlowTest.kt` (created), `FakeVndb.kt`, `DeepLinkFlowTest.kt` and `PreferencesFlowTest.kt` of the same folder (changed), `app/src/journeysTest/vndetails_tabs.journey.xml` (created), `app/src/journeysTest/vndetails_browse.journey.xml` and `app/src/journeysTest/deep_links.journey.xml` (changed).
   Symbols: the device tests of the [test list](tests.md#test-list).
   Done when: the criteria 3, 4 and 5 of [tests](tests.md#acceptance-criteria) hold.
9. The measurement and the closing of the lot. Pull request 7.
   Files: `docs/specs/L9/errata.md` (changed if a correction was made), `docs/architecture/data-layer.md` (changed: the result of M1 follows the replay of M5), `docs/process/testing.md` (changed: the durations with 48 and 22 tests are added after those of lot LP).
   Symbols: none.
   Done when: the criteria 1 to 10 of [tests](tests.md#acceptance-criteria) hold.

### What step 1 writes
| Document | Change |
|---|---|
| ADR 0041, "The tabs load by part, a character and a release have their page, and a pane has its sheet" | Status Accepted, date of the pull request. It amends 0036 and 0039. Decision: Q1 to Q20 of [README](README.md#questions-answered), the two pages in `:feature:vndetails`, the table `entity_page_blob`, `PaneSheet` in `:core:ui`, the shared card in `:domain:vnformatting` and its edge to `:data:preferences`. Rejected options and evidence: links to [references](references.md) |
| `docs/decisions/README.md` | the row of 0041; "Amended by 0041" on 0036 and 0039 |
| ADR 0036, ADR 0039 | their open questions on lot L9 are deleted, with "Answered by ADR 0041" |
| `docs/product/navigation-and-screens.md` | The sentence on the taps becomes the one of `ARCH-NAV-5`. The rows of the five tabs get their content, and three rows are added: the tab Covers, the page of a character, the page of a release, all in L9. The section "VN details: Tags tab" becomes [Tags](behaviour.md#tags) in short: five sections, one place per tag, the level applied first. In "Search results", the sentence on "No labels" and "Not in your list" becomes "Nothing is shown for a visual novel without a label or outside the list.". The two rows of L9 leave the open points |
| `docs/product/scope.md` | Search: "(\"No labels\", \"Not in your list\")" is deleted. "Producer pages" becomes "Producer and staff pages", and its text starts with "A producer or a person" |
| `docs/roadmap.md` | L18 becomes "Producer and staff pages" |
| `docs/process/lots.md` | L9: "Modules touched" becomes the list of [README](README.md#modules-touched). L11: the scope loses the two states |
| `docs/product/preferences.md` | the three preferences of [the parameters](behaviour.md#parameters) with their labels, the remote key `vndb_releases_fresh_seconds` with its bound and its default |
| `docs/telemetry/operations.md` | the row of `vndb_releases_fresh_seconds`; 23 flags become 24 |
| `docs/product/ui-principles.md` | The five accuracy tokens and the new primitives in the colour tokens. Tune in the icon set (owner, 2026-12-31). A sentence: "A choice that belongs to one pane opens in `PaneSheet`, which stays in this pane." |
| `docs/api/pitfalls.md` | `API-PIT-9`: the ten types of VNDB are in `RelationType.Known`, and an unknown one is shown under "Other relations" |
| `docs/api/field-sets.md` | the fields of [contracts](contracts.md#5-the-requests-datavndetails), the two sets of the cards, the requests of the two pages; the sentences that leave a choice to lot L9 are deleted |
| `docs/api/overview.md`, `docs/api/filters-and-sorting.md` | the page of a person is in lot L18; the media and the roles of the staff are in the code |
| `docs/api/client-rules.md` | Releases: 72 hours, the default of `vndb_releases_fresh_seconds`. Two rows: the page of a character, 24 hours; the page of a release, 72 hours |
| `docs/architecture/data-layer.md` | the same lifetimes; `:data:vndetails` also holds 100 pages of characters and releases; the open point on the lifetime is deleted |
| `docs/architecture/modules.md` | `PaneSheet` in the line of `:core:ui`; the shared card in the one of `:domain:vnformatting` |

## Pull requests
| PR | Steps | Content | Reviewable alone because |
|---|---|---|---|
| 1 | 1 | ADR 0041 and the documents | it holds no code, and the next ones are reviewed against it |
| 2 | 2 | the data layer of the lot | no screen changes, and every part has its tests |
| 3 | 3 | the preferences and the shared parts | the visible change is the screen Preferences alone |
| 4 | 4 | the requests by part, the sheet, Tags and Relations | two tabs are complete, on data that lot L8 already loads |
| 5 | 5 | the four other tabs | each tab has its presentation file, its composable and its previews |
| 6 | 6 | the two pages | new files, reached by a tap only |
| 7 | 7 to 9 | the addresses, the tests on a device, the closing | the only production change is the table of the addresses |
