# Lot L6 - Tests and acceptance
Purpose: list the tests, the edge cases, the acceptance criteria, the measurements and the gates of lot L6.
Status: draft, last reviewed 2026-12-25

## Tests
### Test levels
| Level | Decision | Tests and step, or reason |
|---|---|---|
| Architecture tests | Planned | The existing rules run on the two new modules without a change: `ArchitectureTest` (step 2 for `:data:preferences`, step 3 for `:feature:preferences`). One rule is added, test 22, with its samples (step 2) |
| Guards | Planned | `checkModuleGraph` accepts the new edges (step 2 and step 3), `checkComposeStability` the new composables (step 3 and step 4) |
| JVM unit tests | Planned | The store on real files, the two rules (step 2), the ViewModel (step 3), the theme and `AppViewModel` (step 4) |
| DAO tests on the JVM | Not planned | The lot has no table. The storage is DataStore, tested on real files by the JVM unit tests |
| Koin tests | Planned | `AppModuleTest` resolves the new classes (step 3 and step 4), and `PreferencesKoinControlTest` is the negative control of `:data:preferences` (step 2) |
| Contract tests | Not planned | The lot calls no endpoint. The bounds 0.4 and 1.3 come from the source code of the VNDB site and no answer of the API gives them, so a contract test could not check them. The unit tests fix the bounds |
| Robolectric tests | Not planned | The instrumented Compose tests of this lot run the same screen on a real Android runtime, in a blocking CI job, and cover what Robolectric simulates |
| Instrumented Compose tests | Planned | The three tests of `PreferencesFlowTest` (step 5): all on API 37.2, two of them on API 26 too. Step 7 adds no test: it changes how three existing ones set the token, and the Compose rule of the three flow classes. The place of the Login form above the keyboard is checked by hand (criterion 14), because a test that opens the keyboard is unstable ([P6](references.md#p6-the-tests-that-log-in-h14-to-h16)) |
| Journeys | Planned | `preferences_theme` (step 5) |

### Test list
The conventions are those of [testing](../../process/testing.md): JUnit 4, `runTest(UnconfinedTestDispatcher())`, `MainDispatcherRule` for a ViewModel (`TEST-3`), a collection in `backgroundScope`, `declareMock` for the Repositories of other modules (`TEST-12`), the class under test from Koin (`TEST-13`). No test asserts on elapsed time (`TEST-11`).

`data/preferences/src/test/kotlin/org/vndba/data/preferences/TestSupport.kt` holds one helper, written as `sessionLife` of `:data:session`:
```kotlin
/** One life of the app on the file of [directory]. At the end the application and the store are closed (`TEST-10`). */
internal suspend fun <T> TestScope.preferencesLife(
    directory: File,
    reporter: ErrorReporter = RecordingErrorReporter(),
    block: suspend (Koin) -> T,
): T
```
It loads `preferencesDataModule`, then a module with `AppInfo` (a `FakeAppInfo` on `directory`), `AppDispatchers`, `ErrorReporter` and the scope `PREFERENCES_STORE_SCOPE`, all on the scheduler of the test. Each test creates its directory with `Files.createTempDirectory("vndba-preferences")` and deletes it at the end.

| Test | File | Verifies | Cites |
|---|---|---|---|
| `PreferencesRepositoryTest.withoutAFileEveryPreferenceHasItsDefault` | `data/preferences/src/test/kotlin/org/vndba/data/preferences/PreferencesRepositoryTest.kt` | The first value is compared with a `UserPreferences` whose eight arguments are written in the test, the one place that repeats the defaults, in order to check them: `System`, true, `Romanized`, `Hide`, false, `Safe`, `Safe`, false. Nothing is reported, and no file is created by the read | `L6-I1`, `PREF-1` |
| `PreferencesRepositoryTest.everyValueSurvivesARestart` | the same | For every entry of the five enums and both values of the three Booleans: one life saves it, the next one reads it | `L6-I2` |
| `PreferencesRepositoryTest.aSetterWritesOnlyItsKey` | the same | After each of the eight setters, on a new file, the raw store holds exactly one key, with the name and the value of [contracts](contracts.md#3-the-storage-of-datapreferences) | `L6-I2` |
| `PreferencesRepositoryTest.anUnknownValueReadsAsTheDefaultOfItsPreference` | the same | A raw store with `theme` = `sepia`, `spoiler_level` = `HIDE`, `sexual_level` = an empty text and `titles_language` = `original` gives the defaults, except `Original`. Nothing is reported | `L6-I3` |
| `PreferencesRepositoryTest.aCorruptedFileGivesTheDefaultsAndIsReportedOnce` | the same | The file holds the two bytes `0x0A 0x7F`, a field of 127 bytes that is cut: the defaults are emitted, one `CorruptionException` is reported, and a value saved afterwards is read in the next life | `L6-I4` |
| `PreferencesRepositoryTest.anUnreadableFileGivesTheDefaultsAndIsReported` | the same | A directory is at the path of the file: the defaults are emitted, the flow completes, one `IOException` is reported, and a setter throws an `IOException`. Once the directory is deleted, the same Repository saves and reads a value | `L6-I4` |
| `ContentRulesTest.theBoundsOfTheTwoScores` | `data/preferences/src/test/kotlin/org/vndba/data/preferences/model/ContentRulesTest.kt` | For both functions: -1.0, 0.0 and 0.4 give the first level; 0.41 and 1.3 the second; 1.31, 2.0, null and `Double.NaN` the third | `L6-I5` |
| `ContentRulesTest.anImageIsBlurredAboveEitherLevel` | the same | The 9 pairs of chosen levels against the 9 pairs of levels of an image, as scores 0.0, 1.0 and 2.0: blurred when one is above. With the defaults, an image without scores is blurred; with `Explicit` and `Brutal`, nothing is | `L6-I5` |
| `ContentRulesTest.theSpoilerLevelOfAVisualNovel` | the same | The 3 levels, with "Spoil me if finished" on and off, finished or not: 12 cases. The values of the three levels are 0, 1 and 2 | `L6-I6` |
| `PreferencesKoinControlTest.theModuleResolvesWithoutTouchingTheDisk` | `data/preferences/src/test/kotlin/org/vndba/data/preferences/PreferencesKoinControlTest.kt` | With the fakes of the edges, `PreferencesRepository` resolves and the directory is not created | `PROD-7`, `QUAL-2` |
| `PreferencesKoinControlTest.withoutAppInfoTheModuleDoesNotResolve` | the same | Without `AppInfo`, the same call throws: the test above can fail | `QUAL-2` |
| `ArchitectureTest.noChannelLiveDataOrSharedFlow` | `app/src/test/kotlin/org/vndba/app/architecture/ArchitectureTest.kt` | Test 22: `ArchitectureRules.forbiddenStreams` finds nothing in the production sources. The project has no exception today | `ARCH-STATE-8` |
| `ArchitectureRulesViolationsTest.aChannelALiveDataOrASharedFlowFails` | `app/src/test/kotlin/org/vndba/app/architecture/ArchitectureRulesViolationsTest.kt` | One sample file with one line for each of the five words of the rule gives five violations that cite the rule | `QUAL-7` |
| `ArchitectureRulesViolationsTest.anAllowedSharedFlowOrAWordInACommentPasses` | the same | A `SharedFlow` in a file of the allowed set, a comment that names `Channel`, and the names `NotificationChannel` and `ByteChannel` pass | `QUAL-7` |
| `PreferencesViewModelTest.theScreenIsLoadingUntilTheStoreAnswers` | `feature/preferences/src/test/kotlin/org/vndba/feature/preferences/PreferencesViewModelTest.kt` | `choices` is null, then holds the eight values of a `UserPreferences` in which each value differs from its default | `ARCH-STATE-5` |
| `PreferencesViewModelTest.eachChangeCallsItsSetter` | the same | The eight kinds of `PreferenceChange` call the matching setter once with the value, and no other | `ARCH-STATE-5` |
| `PreferencesViewModelTest.theChangesAreSavedInTheOrderOfTheTaps` | the same | The first setter is suspended. `Dark`, then `Light`, are asked: only `setThemeMode(Dark)` was called. Once it is released, `setThemeMode(Light)` is called | `L6-I7` |
| `PreferencesViewModelTest.aStartedWriteEndsAfterTheScreenIsClosed` | the same | The setter is suspended, the `ViewModelStore` that holds the ViewModel is cleared, the setter is released: it reaches its last line, nothing is reported | `L6-I8` |
| `PreferencesViewModelTest.aFailedWriteShowsAMessageAndKeepsTheValue` | the same | A setter that throws `IOException`: `message` is `SaveFailed`, `choices` is unchanged, the failure is reported once, and `onMessageShown` clears the message. The next change is saved. An `ExpectedFailure` shows the message and is not reported | `L6-I9` |
| `AppThemeTest.theThemeOfTheAppFollowsTheChoice` | `app/src/test/kotlin/org/vndba/app/AppThemeTest.kt` | `isDarkTheme` for the 3 modes and the 2 states of the system. `toAppTheme` copies the two values | `L6-I11` |
| `AppViewModelTest.theStateIsLoadingBeforeTheFirstCollection` (changed) | `app/src/test/kotlin/org/vndba/app/AppViewModelTest.kt` | The initial state has `Loading` and `AppTheme(System, true)` | `ARCH-STATE-17` |
| `AppViewModelTest.theGateWaitsForThePreferences` | the same | With a session and no preferences yet, the state is `Loading`. With the first preferences, `Dark` and no dynamic colours, the next state is `Main` with this theme: no state has `Main` and another theme | `L6-I10`, `PREF-2` |
| `AppViewModelTest.theSystemReceivesTheStoredTheme` | the same | The modes received are `Dark` for the first value, `Light` after a change of the theme, nothing more after a change of the spoiler level. A new collection after more than 5 seconds gives `Light` again. A `SystemNightMode` that throws is reported and the state is still `Main` | `L6-I11` |
| `AppModuleTest.everythingThatTheAppModuleDeclaresResolves` (changed) | `app/src/test/kotlin/org/vndba/app/AppModuleTest.kt` | Also `PreferencesViewModel`. The fake `SystemNightMode` is in `testOverrides`, because the real one needs a `Context` | `QUAL-2` |
| `AppModuleTest.theSessionGraphResolvesWithoutTouchingTheDisk` (changed) | the same | Also `PreferencesRepository`, `PreferencesViewModel` and `AppViewModel` | `PROD-7` |
| `PreferencesFlowTest.everyChoiceSurvivesARecreatedActivity` | `app/src/androidTest/kotlin/org/vndba/app/PreferencesFlowTest.kt` | From Settings, the row "Preferences" opens the screen. Each control gets its last value (from API 31, "Dynamic colours" is switched off; below, its row does not exist). `scenario.recreate()`: every control still shows it, and `PreferencesRepository.preferences.first()` holds it | `L6-I2`, `ARCH-STATE-10` |
| `PreferencesFlowTest.theDarkThemeApplies` | the same | "Dark", then "Light": `isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` are false, then true; from API 29, `window.isNavigationBarContrastEnforced` is false both times; from API 31, `resources.configuration.isNightModeActive` is true, then false, which proves that the system received the mode; and the luminance of the pixel (2, an eighth of the height) of the root, beside the top bar, is under 0.2, then above 0.8 | `L6-I11`, `UI-1` |
| `PreferencesFlowTest.theSlidersWorkThroughAccessibility` | the same | For each of the three sliders, found by its content description: the action `SetProgress` with 1, then 2, then 0 gives the state descriptions of these stops | `L6-I9` |

The instrumented tests use the real graph and the real file, with these additions:
- `internal class PreferencesTestRule : ExternalResource()` in `app/src/androidTest/kotlin/org/vndba/app/PreferencesTestRule.kt`. In `before` and in `after`, it calls the eight setters with the values of `UserPreferences.Default`, then `setMode(ThemeMode.System)` on the `SystemNightMode` of Koin. The second call matters from API 31: a mode left by a test would recreate the Activity in the middle of the next one. Its member is `val repository: PreferencesRepository`.
- `everyChoiceSurvivesARecreatedActivity` and `theDarkThemeApplies` have the annotation `@MinSdkTest`, written above `@Test` and imported from `org.vndba.core.uitesting`: below API 31 the row "Dynamic colours" is absent, and the app is dark while the system stays light. `theSlidersWorkThroughAccessibility` does not have it: it reads nothing that depends on the version.
- The order of the rules is `SessionTestRule` 0, `PreferencesTestRule` 1, `LaunchEffectsRule` 2, the Compose rule 3. The last two are those of `LoginFlowTest` ([contracts](contracts.md#13-the-effects-of-compose-during-the-launch-coreuitesting)).
- A row or a segment is tapped with `scrollAndClick`, because the button of the debug build covers the bottom of a small screen. A segment is found by `isSelectable() and hasText(label)`, a switch by `isToggleable() and hasText(title)`, a slider by `hasContentDescription(title)` and `hasStateDescription(label)`.
- Each assertion waits with `waitFor`: a change goes through the file, and from API 31 a change of theme recreates the Activity. After such a change, the night mode of the system is the first thing that the test waits for.

Not covered by an instrumented test: the splash, and the start of a new process. The criteria 5 and 6 and the journey cover them. The colours that the system takes from the wallpaper are not compared either: the test checks the switch, not the palette.

## Edge cases
| Case | Expected behaviour | Test |
|---|---|---|
| No file, first start | the defaults, no message, no report | `PreferencesRepositoryTest.withoutAFileEveryPreferenceHasItsDefault` |
| The file is empty (0 byte) | the defaults: DataStore reads it as an empty record | none: accepted, measured in [P2](references.md#p2-the-failures-of-the-store-h3-to-h5) |
| A value written by a newer version | the default of this preference; the stored text stays until the user changes the preference | `PreferencesRepositoryTest.anUnknownValueReadsAsTheDefaultOfItsPreference` |
| The file cannot be read at the start | the app starts with the defaults; the next collection reads the file again | `PreferencesRepositoryTest.anUnreadableFileGivesTheDefaultsAndIsReported` |
| The disk is full | message, the control does not move | `PreferencesViewModelTest.aFailedWriteShowsAMessageAndKeepsTheValue` |
| Two failures in a row | one message: the second replaces the first, which is equal | `PreferencesViewModelTest.aFailedWriteShowsAMessageAndKeepsTheValue` |
| Two quick taps on two segments | the second wins | `PreferencesViewModelTest.theChangesAreSavedInTheOrderOfTheTaps` |
| A tap on the segment already selected | the same value is saved again, nothing visible changes | none: accepted, it is harmless |
| Back right after a tap | the change is saved | `PreferencesViewModelTest.aStartedWriteEndsAfterTheScreenIsClosed` |
| A drag of a slider over two stops | both are saved in order, the last one stays | `PreferencesViewModelTest.theChangesAreSavedInTheOrderOfTheTaps` |
| A score of exactly 0.4 or 1.3 | the lower level | `ContentRulesTest.theBoundsOfTheTwoScores` |
| An image without votes, a null score | the highest level: blurred, unless this level is chosen | `ContentRulesTest.theBoundsOfTheTwoScores` |
| A finished visual novel, "Spoil me if finished" off | the default level | `ContentRulesTest.theSpoilerLevelOfAVisualNovel` |
| The system changes to dark while the app is on "System" | the app follows, as before the lot | none: accepted, `isSystemInDarkTheme` is a Compose function |
| The system changes to dark while the app is on "Light" | nothing changes | `AppThemeTest.theThemeOfTheAppFollowsTheChoice` |
| API 26 to 30 with "Dark" on a light system | the splash is light, then the app is dark | criterion 7 |
| API 26 to 30 | the row "Dynamic colours" is absent, and the stored value stays true | `PreferencesFlowTest.everyChoiceSurvivesARecreatedActivity` on API 26 |
| Logout | the preferences stay (`SEC-6`) | none: accepted, no code of the logout knows the file |
| A test that logs in, on a small screen, with the keyboard of the emulator enabled | the keyboard stays closed, and the tap reaches "Log in" | criterion 12 |
| The keyboard opens on the Login screen, with the bottom bar or with the rail | the form ends at the top of the keyboard, without a gap, and the top bar does not move | criterion 14 |
| The keyboard opens on the Login screen with the font scale 2, which makes the bottom bar 136 dp high | the same: no height is written in the code | criterion 14 |
| The same on API 26 to 29 | the same: the form scrolls, so "Log in" can be reached with the keyboard open | criterion 14 on API 26 |

## Acceptance criteria
Criteria 1 and 2 are commands. The others are replayed on `emulator-5554`, with every `adb` command pinned to it.
1. `./gradlew spotlessCheck detekt checkModuleGraph` passes, then `./gradlew clean`, then `./gradlew --no-build-cache checkComposeStability --strict test assembleDebug`, as separate invocations ([testing](../../process/testing.md#commands)).
2. `python3 -I config/specs/lint_specs.py . docs/specs/L6` gives no finding after the lot.
3. In one PowerShell command, `$env:ANDROID_SERIAL = "emulator-5554"; ./gradlew :app:connectedDebugAndroidTest` passes the 14 instrumented tests, three runs in a row, on API 37.2. On API 26, the same command with `"-Pandroid.testInstrumentationRunnerArguments.annotation=org.vndba.core.uitesting.MinSdkTest"` at its end passes 7 tests, three runs in a row: the 5 marked by lot LE and the two of this lot. The AVD of API 37.2 is created with the SDK command-line tools 20.0 or later ([testing](../../process/testing.md#emulator-tests)).
4. On the last pull request, the CI job `instrumented-tests` (API 37.2) passes with 14 tests run and none skipped, and the CI job `instrumented-tests-min-sdk` (API 26) passes with 7 tests run, the two of this lot among them. Both durations are reported in the pull request.
5. On API 37.2, the splash has the background of the chosen theme in the four cases of this table. After the choice, the app is stopped with `am force-stop`, then started while `adb -s emulator-5554 shell screenrecord --time-limit 5 /sdcard/splash.mp4` runs, and the first frame that shows the icon is read:

    | Choice | System | Background of the splash |
    |---|---|---|
    | Dark | light | dark |
    | Light | dark | light |
    | System | dark | dark |
    | System | light | light |

6. The journey `preferences_theme.journey.xml` passes on API 37.2 with the debug APK, with the system in light mode. Its actions, in order: open Settings; check that the row "Preferences" is under "VNDB account" and open it; check the sections Appearance, Titles, Spoilers, Images and My VN list by scrolling; check that the theme is "System" and the screen light; tap "Dark" and check that the screen is dark; move "Sexual content" to "Suggestive"; close the app from the recent apps and open it again; check that the app is dark; open Settings, then Preferences, and check "Dark" and "Suggestive"; tap "System", move "Sexual content" to "Safe", and check that the screen is light. The report is not committed; the pull request gives the result.
7. On API 26, "Dark" gives a dark app with light icons in the status bar, also after a restart, and the row "Dynamic colours" is absent.
8. The four previews of `PreferencesScreen.kt` render, and no label is cut in `PreferencesScreenLargeFont`.
9. `git grep -n "To specify in L6" -- docs/product` finds nothing.
10. `git grep -n "VndbaTheme {" -- "app/src/main/*.kt"` finds nothing, and `git grep -n "VndbaTheme(" -- "app/src/main/*.kt"` finds one line, in `AppRoute.kt`.
11. M1 is in the pull request, with the unit and "emulator, indicative".
12. The three tests that type a token pass 20 runs in a row on API 37.2, and 10 on API 26, at the screen size of the CI, with a keyboard enabled: `adb -s emulator-5554 shell settings get secure default_input_method` prints a keyboard, not `null`. The commands, in PowerShell, with 10 in place of 20 on API 26:

    ```powershell
    $env:ANDROID_SERIAL = "emulator-5554"
    ./gradlew :app:installDebug :app:installDebugAndroidTest
    adb -s emulator-5554 shell wm size 320x640
    adb -s emulator-5554 shell wm density 160
    $tests = "org.vndba.app.SyncFlowTest#theListIsDownloadedAfterALogin,org.vndba.app.LoginFlowTest#aLoginThenALogoutAreShownOnEveryScreen,org.vndba.app.LoginFlowTest#theTypedTokenSurvivesARecreatedActivity"
    1..20 | ForEach-Object { adb -s emulator-5554 shell am instrument -w -e class $tests org.vndba.app.test/androidx.test.runner.AndroidJUnitRunner }
    adb -s emulator-5554 shell wm size reset
    adb -s emulator-5554 shell wm density reset
    ```

    Each run prints `OK (3 tests)`. A run that fails, or that ends without this line, fails the criterion: it is not run again to get a better result. The pull request gives the two numbers of runs and of failures.
13. `git grep -n "performTextInput" -- app/src/androidTest` finds nothing.
14. The Login form ends at the keyboard, in five cases: API 37.2 and API 26, each at 320x640 (bottom bar) and at 700x640 (rail), then API 37.2 at 320x640 with `adb -s emulator-5554 shell settings put system font_scale 2.0`, where Login is opened from Settings. Each has the density 160 and a keyboard enabled as in the criterion 12. In each case, with the debug APK and no session: set the size, close with Back a dialog of the system that says that the launcher has stopped, start the app, tap "Log in", then tap the field "VNDB token" and wait 5 s. Then:

    ```powershell
    adb -s emulator-5554 shell uiautomator dump /sdcard/login.xml
    adb -s emulator-5554 shell cat /sdcard/login.xml
    adb -s emulator-5554 shell "dumpsys window windows | grep -A40 'InputMethod}' | grep 'touchable region'"
    ```

    - The dump has one node with `scrollable="true"`. The bottom of its `bounds` is equal to the top of the keyboard, the second number of the last rectangle of `SkRegion`.
    - The `bounds` of the title "VNDB account" are the same as before the tap on the field.
    - After two swipes up in the form (`adb -s emulator-5554 shell input swipe 160 240 160 100 600`), the button "Log in" is entirely above the keyboard. This one is checked at 320x640 with the font scale 1 only.

    The size, the density and the font scale are reset at the end. The pull request gives the two numbers of the first item for each case.
15. `git grep -n "\.recalculateWindowInsets()" -- "*.kt"` finds one line, in `AppShell.kt`, and `git diff --stat origin/v5 -- feature` prints nothing.
16. `git grep -c "UI-11" -- .claude` gives 2 for `review-against-rules/SKILL.md` and 1 for `new-screen/SKILL.md`, `git grep -n "UI-10" -- .claude` finds nothing, and `git diff --name-only origin/v5 -- .claude` gives these two files, `lot-workflow/SKILL.md`, `resolve-review-threads/SKILL.md` and the README of the skills only.
17. `git grep -n "UnconfinedTestDispatcher()" -- app/src/androidTest` finds nothing, and `SyncFlowTest.aFailureIsShownUntilARetrySucceeds` passes 100 runs in a row on API 37.2, started with `am instrument` as in the criterion 12, at the normal size of the screen.
18. `git grep -n "is rejected" -- .claude docs/process/workflow.md` finds nothing.

## Measurements
| Measurement | Method | Threshold | Replayed in step |
|---|---|---|---|
| M1: time from the creation of `AppViewModel` to the state `Main`, cold process, connected session, one preference stored | A temporary `Log.d` with `SystemClock.elapsedRealtime()`, not committed; `am force-stop`, then start; one warm-up run, then 5 runs, median and maximum in ms (`TEST-8`), on API 37.2 | Alert level: a median above 250 ms, the one of M1 of lot L5; the replay reports it to the owner and fails nothing | 6 |

## Gates
| Gate | Check | Fallback |
|---|---|---|
| `QUAL-2` Koin | `AppModuleTest` and the negative control | A failure is fixed in the module that lacks an `includes`, never in the test |
| `QUAL-6` Compose stability | `./gradlew --no-build-cache checkComposeStability --strict` after `clean` | A parameter that is not stable gets a stable type; the baseline is not edited |
| `QUAL-10` instrumented tests in CI | The jobs `instrumented-tests` and `instrumented-tests-min-sdk`, which also run `checkInstrumentedTestResults` | A failure of the emulator itself is read in the log and rerun with `gh run rerun`; no test is skipped |
| `SPEC-14` specification check | The job `specs` of CI | A finding is fixed in the specification through an erratum |
