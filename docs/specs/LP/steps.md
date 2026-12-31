# Lot LP - Steps
Purpose: list the work in the order it is done, precisely enough to be coded without a design choice.
Status: draft, last reviewed 2026-12-31

## Steps
1. ADR 0039 and the documents. Pull request 1.
   Files: `docs/decisions/0039-formatted-descriptions-and-vndb-links.md` and `docs/product/vndb-links.md` (created), and the files of the table [What step 1 writes](#what-step-1-writes) (changed).
   Symbols: none.
   Done when: every line of the table is in its document, the links of the changed files work, and the pull request is merged.
2. The parser. Pull request 2.
   Files: `domain/descriptionparser/src/main/kotlin/org/vndba/domain/descriptionparser/DescriptionPart.kt` (changed), `ParseDescriptionUseCase.kt` in the same folder (changed), `PieceReader.kt` and `Parts.kt` in the same folder (created), `domain/descriptionparser/build.gradle.kts` (changed: `testImplementation(libs.kotlinx.serialization.json)`), `domain/descriptionparser/src/test/kotlin/org/vndba/domain/descriptionparser/ParseDescriptionUseCaseTest.kt` (changed), `ParseDescriptionFuzzTest.kt`, `DescriptionChecks.kt` and `DescriptionContractTest.kt` in the same folder (created), `feature/vndetails/src/main/kotlin/org/vndba/feature/vndetails/VnDetailsPresentation.kt` (changed), `feature/vndetails/src/test/kotlin/org/vndba/feature/vndetails/VnDetailsPresentationTest.kt` and `VnDetailsViewModelTest.kt` in the same folder (changed).
   Symbols: `DescriptionStyle`, `DescriptionPart`, `ParseDescriptionUseCase`, `Piece`, `PieceReader`, `partsOf`, defined in [contracts, block 1](contracts.md#1-the-parser-domaindescriptionparser).
   In the feature, only what the compiler asks for: `descriptionText` tests `is DescriptionPart.Spoiler`, and the two tests build their parts and their expected texts for the new types. The page still shows "(spoiler)" and no style until step 3.
   Done when: `./gradlew :domain:descriptionparser:test :feature:vndetails:testDebugUnitTest` and `./gradlew :domain:descriptionparser:contractTest` pass.
3. The formatted description. Pull request 3.
   Files: `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/text/FormattedTextUi.kt`, `FormattedText.kt` and `FormattedTextPreview.kt` in the same folder (created), `domain/designsystem/src/main/res/values/strings.xml` (changed), `domain/designsystem/src/main/kotlin/org/vndba/domain/designsystem/message/UiText.kt` (changed: `Joined` is deleted), `feature/vndetails/src/main/kotlin/org/vndba/feature/vndetails/VnDetailsPresentation.kt`, `VnDetailsUiState.kt`, `VnDetailsViewModel.kt`, `VnDetailsSummary.kt` and `VnDetailsScreen.kt` in the same folder (changed), `feature/vndetails/src/main/res/values/strings.xml` (changed: `vndetails_spoiler` is deleted), `feature/vndetails/src/test/kotlin/org/vndba/feature/vndetails/VnDetailsPresentationTest.kt` and `VnDetailsViewModelTest.kt` in the same folder (changed).
   Symbols: `FormattedTextUi`, `TextPassageUi`, `TextRunUi`, `TextStyleUi`, `FormattedText`, `descriptionUi`, `areSpoilersShown`, defined in [contracts, block 2](contracts.md#2-the-formatted-text-domaindesignsystem) and [block 3](contracts.md#3-the-description-of-the-page-featurevndetails).
   `FormattedText` must not recompose without end. Its string and the ranges of its shown passages are in one `remember(text, shown, colorScheme)`, where `shown` is the list of the shown indexes, and the string calls the last `onOpenLink` through `rememberUpdatedState`. The last `TextLayoutResult` is a `State` that only `drawWithCache` reads, never the composition. The reason is in [references](references.md#prototypes-and-measurements).
   The preview of `VnDetailsScreen` gives a `FormattedTextUi` of one passage, with the text it has today.
   Done when: the unit tests of the two modules and `./gradlew checkComposeStability --strict` pass, and the page looks like the images of [behaviour](behaviour.md#the-description-in-summary). Every link still opens in a custom tab.
4. The links of the app, from inside and from outside. Pull request 4.
   Files: `app/src/main/kotlin/org/vndba/app/navigation/DeepLinks.kt`, `app/src/main/kotlin/org/vndba/app/LinkTask.kt`, `app/src/main/res/values/links.xml` and `app/src/main/res/values-v31/links.xml` (created), `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/org/vndba/app/navigation/AppNavigator.kt`, `NavigationState.kt` in the same folder and `app/src/main/kotlin/org/vndba/app/AppShell.kt` (changed), `feature/vndetails/src/main/kotlin/org/vndba/feature/vndetails/VnDetailsEntries.kt` and `VnDetailsRoute.kt` in the same folder (changed), `app/src/test/kotlin/org/vndba/app/navigation/DeepLinksTest.kt` (created), `app/src/test/kotlin/org/vndba/app/navigation/AppNavigatorTest.kt` (changed).
   Symbols: `deepLinkKey`, `openLink`, `isFromLink`, `atLink`, `rememberNavigationState`, `leaveLink`, `openStart`, `onOpenPage`, defined in [contracts, block 4](contracts.md#4-the-deep-links-app) and [block 3](contracts.md#3-the-description-of-the-page-featurevndetails).
   `AppShell` passes `onOpenPage = navigator::openLink` to `vnDetailsEntries`, and the `onBack` of [Back and Up](behaviour.md#back-and-up-on-the-page-of-a-link).
   Done when: `./gradlew :app:testDebugUnitTest` passes, and on an emulator with API 37.2 `adb -s <emulator> shell am start -a android.intent.action.VIEW -d https://vndb.org/v17 org.vndba.app` opens the page of v17, whose Back leaves the app and whose top bar goes up to My VN list.
5. The row of Preferences. Pull request 4.
   Files: `core/ui/src/main/kotlin/org/vndba/core/ui/applinks/AppLinks.kt` (created), `feature/preferences/src/main/kotlin/org/vndba/feature/preferences/PreferencesScreen.kt` and `PreferencesRoute.kt` in the same folder (changed), `feature/preferences/src/main/res/values/strings.xml` (changed).
   Symbols: `areAppLinkSettingsAvailable`, `openAppLinkSettings`, `PreferencesScreen`, defined in [contracts, block 5](contracts.md#5-the-system-page-of-the-links-coreui) and [block 6](contracts.md#6-the-row-of-preferences-featurepreferences).
   The section is a private composable `LinksSection(onOpenAppLinkSettings: () -> Unit)`. The previews pass `appLinkSettingsAvailable = true`, except `PreferencesScreenWithoutDynamicColors`, which passes false: both come with API 31.
   Done when: on an emulator with API 37.2, a tap on the row opens the system page about the links of the app.
6. The instrumented tests, the journey and the closing. Pull request 5.
   Files: `app/src/androidTest/kotlin/org/vndba/app/DeepLinkFlowTest.kt` (created), `VnDetailsFlowTest.kt` and `PreferencesFlowTest.kt` in the same folder (changed), `app/src/journeysTest/deep_links.journey.xml` (created), `docs/process/testing.md` (changed: in the item of "Emulator tests" that starts with "Instrumented tests run in CI in two blocking jobs", the durations with 41 and 20 tests are added after those of lot L8), `docs/specs/LP/errata.md` (changed if a correction was made).
   Symbols: none.
   Done when: the criteria 1 to 8 of [tests](tests.md#acceptance-criteria) hold.

### What step 1 writes
ADR 0039 has the title "A description is formatted as on VNDB, and a link to a page of VNDB opens in the app", the status "Accepted. Amends 0036" and the format of [ADR 0038](../../decisions/0038-typed-vndb-values-and-one-formatting-module.md). Its decisions are Q1 to Q13 of the [README](README.md#questions-answered), marked "Decided by the project owner" with the date of each one, then the choices of the architect: one function for the links from inside and from outside, an alias of `MainActivity` that a resource enables from API 31, the page of a link on top of the stack of My VN list. Its alternatives are the [rejected options](references.md#rejected-options).

| Document | Change |
|---|---|
| `docs/decisions/README.md` | the line of ADR 0039, and "Amended by 0039" on the line of ADR 0036 |
| `docs/decisions/0036-details-page-gallery-and-shared-components.md` | the open point on the format of the description: "How is the description formatted?" is answered by ADR 0039; the question on the five other tabs stays |
| `docs/process/lots.md`, section of LP | "Scope": the parser, its display in Summary, the links to visual novels from inside and from outside, the row of Preferences. "Modules touched": the modules of the [README](README.md#modules-touched). "Needs": L8. "Acceptance criteria" and "Tests required": the link to [tests](tests.md), in the place of "unclosed tags degrade to text" and of the corpus on public fixtures |
| `docs/product/vndb-links.md` (created) | the section [The addresses of VNDB](behaviour.md#the-addresses-of-vndb), with a purpose, a status, and the rule that a lot which opens an address updates its line |
| `docs/README.md` and the reading map of `AGENTS.md` | the line of `docs/product/vndb-links.md`: "Which addresses of VNDB open in the app, and in which lot" |
| `docs/process/lots.md`, section of L9 | "Scope": the links to the tabs, `/v<id>/chars`, `/v<id>/tags`, `/v<id>/releases` and `/v<id>/staff`, open the page on their tab, from inside and from outside, and each one is registered with its tab. "To specify before starting": the questions of lot L9 in `docs/product/vndb-links.md` |
| `docs/process/lots.md`, section of L11 | one more line in "To specify before starting": does the address of a search on VNDB, `/v?q=<text>&f=<filters>`, open Search |
| `docs/roadmap.md` | in the table and in the graph, LP needs L8 and comes before L9; LP leaves "Lots that can run in parallel". A new section "Candidates without a lot", in the format of a table: the quotes of a visual novel (`POST /quote`), the pages of producers, tags and traits, and the link to the list of the user, each one with its addresses. The owner decides which ones become a lot |
| `docs/api/pitfalls.md`, `API-PIT-10` | "The description parser never throws, applies an unclosed tag to the end of the text as VNDB does, keeps literal brackets and handles relative links. Specified in lot LP" |
| `docs/api/fixtures-and-tests.md`, `API-TEST-3` | one sentence more: the contract test of `:domain:descriptionparser` reads public texts with the HTTP client of the JDK and without a token, because `:domain` cannot use the client of the app |
| `docs/product/scope.md` | the line "VN details" also names the formatted description and the links to visual novels, from another app from Android 12, "specified by lot LP" |
| `docs/product/navigation-and-screens.md` | the line of the Summary tab: a formatted description, lots L8 and LP. The line of Preferences: a section "Links" before "Privacy", from API 31, lots L6, LT and LP |
| `docs/product/preferences.md`, notes | the row of the section "Links" opens a system page and stores nothing; it is not a preference |
| `docs/architecture/navigation-and-adaptive.md` | a new rule ARCH-NAV-15: "A link to a page of VNDB that the app has opens it in the app, from a description and from outside. `deepLinkKey` of `:app` is the only function that knows these addresses. The intent filter claims only the addresses that the app can open, so nothing before API 31. A lot that opens an address adds its case and its path in the filter, with their tests, and updates `docs/product/vndb-links.md`. On the page of a link from outside, Back returns to the app that held the link, and the button of the top bar goes up to My VN list." Status: Decided (owner, 2026-12-31). `ARCH-NAV-3` and `ARCH-NAV-6` name this exception |
| `docs/architecture/modules.md`, `ARCH-MOD-7` and the tree | the component that draws a formatted text is in `:domain:designsystem`; `:core:ui` also has the functions that open the system page about the links of an app |
| `docs/architecture/security-and-privacy.md`, `SEC-12` | "External links open in a custom tab (`androidx.browser`), except the pages of VNDB that the app has (ARCH-NAV-15). `MainActivity` is exported: the address that it receives only goes through `deepLinkKey`, and is never opened, logged or shown." |
| `docs/specs/L8/README.md`, "Out" | "the formatted description: lot LP" in the place of lot L9 |
| `docs/process/testing.md`, "Emulator tests" | one more item: "A link opens the page of a given visual novel at once, without an account and without a path through the app: `adb -s <emulator> shell am start -a android.intent.action.VIEW -d https://vndb.org/v17 org.vndba.app`, from Android 12 (API 31), once the Welcome screen is answered. The name of the package makes it work without the setting of the user. Use it on a developer machine or in a CI job, to look at a visual novel with data that the test account does not have. An instrumented test does the same with an intent (`DeepLinkFlowTest`)." |
| `AGENTS.md`, "Hard rules" | the line of the navigation also names the links to the pages of the app and ARCH-NAV-15 |

## Pull requests
| PR | Steps | Content | Reviewable alone because |
|---|---|---|---|
| 1 | 1 | ADR 0039 and the documents | it holds no code, and the next ones are reviewed against it |
| 2 | 2 | the parser and its tests | the module is pure, and the screen does not change but for the literal tags that it no longer removes |
| 3 | 3 | the formatted description on the page | it is compared with the images, and every link opens as before |
| 4 | 4 and 5 | the links to visual novels, and the row that allows them | it is the navigation only: the look of the page does not change |
| 5 | 6 | the instrumented tests, the journey, the durations | it holds no production code |
