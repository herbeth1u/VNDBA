# Lot L6 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-25

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | One `launch` per change on the IO dispatcher saves two quick changes in the order of the taps | 1,000 rounds of two writes end with the second value | False (P1): 436 rounds ended with the first, then 231 in a second run. Measured. The owner chose a lock (Q8) |
| H2 | A `Mutex` keeps the order | The same 1,000 rounds | It depends on where the lock is asked (P1): 63 wrong when it is asked on the IO dispatcher, 0 when it is asked on the main one. Measured |
| H3 | A file that cannot be read makes the flow of DataStore fail for ever | A second collection, after the repair, fails too | False (P2): it reads the file. Measured: hence the `catch`, and the next collection tries again |
| H4 | A damaged file never crashes the app | A file of garbage and an empty file give an empty record | Confirmed (P2). Measured |
| H5 | A write that has started ends when its coroutine is cancelled | The value is read afterwards | False (P2), true with `NonCancellable`. Measured |
| H6 | The slider of Material 3 can show a stored value and not the finger | The thumb goes back when the write fails | Confirmed (P3), with a `SliderState` that a `SideEffect` sets. Measured |
| H7 | A test and a screen reader can move the slider and read its label | `SetProgress`, then the state description | Confirmed (P3), once the semantics are merged. Measured |
| H8 | The labels fit a narrow screen with a large font | No word is cut at 366 dp and a font scale of 2.0 | False (P3), true with one line and `autoSize`. Measured |
| H9 | An enum of a pure JVM `:data` module is stable for the strict check | `checkComposeStability --strict` passes | Confirmed (P3). Measured |
| H10 | The splash can follow the choice with one call | The background of the splash follows the choice in 4 cases | Confirmed on API 36 (P4). Measured; Decided (Q5) |
| H11 | Sending the same mode at each start recreates the Activity | A second `onCreate` in the log | False (P4): only a change does. Measured: it is sent at each start |
| H12 | VNDB defines the levels of an image by fixed bounds on the averages | The source code of the site shows them | Read in the source (2026-12-24): above 0.4, above 1.3. An image without enough votes has the highest level |
| H13 | The existing instrumented tests pass on the latest stable Android version | The 11 tests pass on API 37.2 | Confirmed (P5). Measured |
| H14 | The keyboard makes the tests that log in fail on a small screen | They pass once no keyboard is enabled | Confirmed (P6): 6 failures in 10 runs with the keyboard, 0 in 10 runs without. Measured |
| H15 | A flag of the window, set just before the text is typed, keeps the keyboard closed | The tests pass, and the log shows no keyboard | False (P6): the keyboard opens and the tests fail. Measured |
| H16 | The semantics action `SetText` sets the text and leaves the keyboard closed | 30 runs pass, and the log shows no keyboard | Confirmed (P6). Measured |
| H17 | The gap above the keyboard is the height of the navigation bar of the app, counted twice | It is 80 dp with the bottom bar, and `recalculateWindowInsets()` removes it | Confirmed (P7). Measured |
| H18 | Without `adjustResize`, the keyboard inset is not reliable | On API 26, the form does not shrink; with the rail on API 37.2, the window moves | Confirmed (P7). Measured |
| H19 | One `recalculateWindowInsets()` in `AppShell` removes the gap for every screen, and moves nothing else | The gap is 0 without a change of Login, and the screens keep the same positions | Confirmed (P8). Measured |
| H20 | The other overload of `NavigationSuiteScaffold`, which consumes the height of the bar, removes the gap | The gap is 0, and the bar does not change | False (P8): 8 dp of the form go under the keyboard, and the bar changes. Measured |
| H21 | With an `UnconfinedTestDispatcher` as effect context, Compose measures the layout on a background thread, and a test sometimes fails | The log of a failure shows a measure on a background thread, and `v5` fails too | Confirmed (P9). Measured |
| H22 | A `StandardTestDispatcher` whose queue runs on the main thread during the launch removes the failure, and the app still starts | The failing test passes 100 runs in a row, and the other tests still pass | Confirmed (P9). Measured |

## Prototypes and measurements
All of them: a throwaway clone of the commit 56242382 outside the repository, 2026-12-24, deleted at the end of the work. Emulator: Pixel 10 Pro, API 36, indicative.

### P1 The order of two writes (H1, H2)
- Method: JVM on a PC, a real DataStore file, 1,000 rounds of two writes started from one thread that stands for the main one. Run on 2026-12-25, in a second throwaway clone. The first line was also measured on 2026-12-24: 436 of 1,000.

| Design | Rounds that end with the wrong value |
|---|---|
| `launch(io)`, without a lock | 231 of 1,000 |
| `launch(io)`, the `Mutex` asked inside | 63 of 1,000 |
| `launch` on the main dispatcher, the `Mutex`, then `withContext(NonCancellable + io)` | 0 of 1,000 |

- Median time of one write: 11.2 ms.

### P2 The failures of the store (H3 to H5)
- Method: JVM on a PC, one run of each case.
- A directory at the path of the file: `IOException` on a read and on a write. After its deletion, the same store reads and writes.
- A file of 15 bytes of garbage, and a file of 0 byte: an empty record, no exception. The number of calls to the corruption handler was not read; `PreferencesRepositoryTest.aCorruptedFileGivesTheDefaultsAndIsReportedOnce` checks it.
- A write cancelled in the middle: the value is absent. With `withContext(NonCancellable)`: it is stored.

### P3 The screen (H6 to H9)
- Method: the whole screen in the clone, read by eye at font scales 1.0 and 2.0, and two instrumented tests.
- `Slider(value, onValueChange, ...)` is deprecated in Material 3 1.5.0. The replacement that the IDE offers, `rememberSliderState`, keeps its own value and does not follow the store.
- A drag from the first stop to the last calls `onValueChange` for the middle one, and can repeat a value while a write is pending, which is harmless.
- Without `mergeDescendants`, the name of the slider is on another node than its action.
- At a font scale of 2.0 and 366 dp, "System" and "Suggestive" were cut in the middle of the word. Removing the icon of the segment was not enough. One line with `autoSize` from 8 sp fits.
- The two instrumented tests passed: luminance of the background 0.004 in dark and 0.946 in light, with the icons of the status bar following; the slider moved by `SetProgress`.
- The strict stability check passed. It first failed with "missing stability report", because of the build cache: it needs `clean` and `--no-build-cache`.
- Not tested: API 26, a real screen reader, a tablet.

### P4 The splash (H10, H11)
- Method: `UiModeManager.setApplicationNightMode`, then a forced stop, a start, and the colour of the background of the splash.

| Choice | System | Background of the splash |
|---|---|---|
| Dark | light | `#121316` |
| Light | dark | `#FBF8FD` |
| System | dark | `#121316` |
| System | light | `#FBF8FD` |

- Time of the call: from 0.4 to 5.7 ms over 7 calls.
- A change recreates the Activity once, 0.3 s later. The same mode recreates nothing. The mode survives the death of the process.
- Not tested: API 31 to 35 and API 37.

### P5 The instrumented tests on API 37.2 (H13)
- Method: `./gradlew :app:connectedDebugAndroidTest` in a throwaway clone of the branch of this specification, whose code is the one of 56242382, on 2026-12-25. Emulator: Pixel 10 Pro XL, API 37.2, image `google_apis_playstore`, without a window, one run, indicative.
- The 11 tests pass, none skipped: 115 s of tests.
- The image `system-images;android-37.2;default;x86_64` exists in the repository of Google, and the action `android-emulator-runner` 2.38.0 accepts any text as its API level.
- The image `default` on the GitHub runner was measured by lot LE: the 11 tests pass, and `captureToImage` reads a drawn screen on API 37.2 ([references of LE](../LE/references.md#p3-the-command-line-tools-h4-h5)). Not tested: `captureToImage` on API 26.

### P6 The tests that log in (H14 to H16)
- Method: `LoginFlowTest` and `SyncFlowTest` of the branch of the pull request 4, changed on the PC only, on 2026-12-25. Emulator: Pixel 10 Pro XL, API 37.2, image `google_apis_playstore`, its keyboard enabled, screen set to 320 x 640 pixels at 160 dpi, indicative. A run starts the tests with `am instrument`: `theListIsDownloadedAfterALogin` and `aLoginThenALogoutAreShownOnEveryScreen`, and also `theTypedTokenSurvivesARecreatedActivity` in the last three rows.

| Variant | Runs | Result |
|---|---|---|
| The tests as they are | 10 | 6 failures of a test: "Logged in as alice" never appears |
| The tests as they are, every keyboard disabled with `adb shell ime disable` | 10 | 0 failure |
| The button "Log in" called through its semantics action `OnClick`, the keyboard opens | 20 | 0 failure of a test, and 1 run without a result: the app crashed |
| The flag `FLAG_ALT_FOCUSABLE_IM` set on the window just before `performTextInput` | 4 | 3 runs failed; stopped there |
| `enterText`, on API 37.2 | 30 | 0 failure. The log shows no keyboard |
| `enterText`, on API 26, phone image with its keyboard enabled | 10 | 0 failure |

- The cause: `performTextInput` focuses the field, and the keyboard opens while the test goes on. The form of Login has `imePadding`, so it shrinks between the scroll to "Log in" and the tap, and the tap misses the button. A screenshot of a failure shows the keyboard open, the token typed and the form not sent.
- With `enterText`, the 14 instrumented tests passed 2 runs of 3 at the same screen size, on API 37.2. In the third run, the two tests of `LoginFlowTest` passed, then `PreferencesFlowTest` did not end, so `SyncFlowTest` did not run: this is [E4](errata.md#errata), repaired in the pull request 4.
- The crash of the third row is `IllegalArgumentException: performMeasureAndLayout called during measure layout`, in `AndroidComposeView.dispatchDraw`. It was seen once, with the keyboard open. P9 gives the cause of this exception, found later in another test.
- The failures were never seen at the normal size of the emulator, nor in the CI. Not tested: why the CI, which has the same screen size, does not show them.

### P7 The Login form above the keyboard (H17 and H18)
- Method: four debug APKs built from the branch of the pull request 4 on 2026-12-25, the production files changed on the PC only. Emulators: Pixel 10 Pro XL, API 37.2, and a phone image, API 26, both with their keyboard enabled, density 160 (1 pixel is 1 dp), indicative. The method is the one of the criterion 14, one run per case. Each cell gives the bottom of the form, the top of the keyboard, and the gap, in dp.

| Variant | API 37.2, 320x640, bottom bar | API 37.2, 700x640, rail | API 26, 320x640, bottom bar | API 26, 700x640, rail |
|---|---|---|---|---|
| The app as it is | 277, 357: gap 80 | 252, 278: gap 26, the window moved up by 26 | the form does not shrink, the keyboard (343) covers it | the form does not shrink, the keyboard (301) covers it |
| `recalculateWindowInsets()` in `LoginScreen` alone | 333, 333: gap 0 | 252, 278: gap 26, the window moved up by 26 | as above | as above |
| `adjustResize` alone | 253, 333: gap 80 | 278, 278: gap 0 | 263, 343: gap 80 | 301, 301: gap 0 |
| Both | 333, 333: gap 0 | 278, 278: gap 0 | 343, 343: gap 0 | 301, 301: gap 0 |

- The top of the keyboard of API 37.2 at 320x640 is 333 or 357: the height of the keyboard changed between runs, and the reason was not searched. The gap was 80 with both.
- The cause of the gap of 80: `NavigationSuiteScaffold` puts its bottom bar, 80 dp, under the screen, and consumes the inset of the system bar only. `imePadding` counts from the bottom of the window, so it adds the 80 dp that the bar already takes. It is the bar of the app, not the one of the system.
- The cause of the two other defects: `MainActivity` declares no `windowSoftInputMode`. The system then chooses to move the window, and before API 30 it gives no keyboard inset. On API 26 at 320x640, the text of the button "Log in" is at 378, under the keyboard, and the form does not scroll to it: the user must close the keyboard, or use its Done key. With the repair, two swipes bring it to 237.
- The field of the Search screen has the same position with the keyboard closed and open, before and after the repair, on both versions at 320x640.
- This prototype changed `LoginScreen`. The chosen repair changes `AppShell` in its place (P8).

### P8 The repair in the shell (H19 and H20)
- Method: as P7, the same day, with `adjustResize` in the three APKs and `LoginScreen` as it is. One run per case.

| Variant of `AppShell` | API 37.2, 320x640 | API 37.2, 700x640 | API 26, 320x640 | API 26, 700x640 |
|---|---|---|---|---|
| As it is | 253, 333: gap 80 | 278, 278: gap 0 | 263, 343: gap 80 | 301, 301: gap 0 |
| `recalculateWindowInsets()` around the `NavDisplay`, the chosen repair | 333, 333: gap 0 | 278, 278: gap 0 | 343, 343: gap 0 | 301, 301: gap 0 |
| The overload with `navigationItems` | 341, 333: 8 dp under the keyboard | not measured | not measured | not measured |

- With the chosen repair and the keyboard closed, the positions of all the nodes of seven screens (My VN list, Search, Explore, Settings, Preferences, Login and the sample detail) are the ones of the app as it is, in the four cases: 0 difference in 28 comparisons of `uiautomator dump`.
- With the font scale 2 on API 37.2 at 320x640, the bottom bar is 136 dp high in place of 80, and the form still ends at the keyboard: 333, 333. A height written in the code would be wrong there.
- The overload with `navigationItems` consumes 80 dp, but draws a bar of 72 dp. It gives 64 to 76 differences in the dump of each of the seven screens, on API 37.2 at 320x640.
- The instrumented tests with the whole step 7 (the shell, the manifest and `enterText`), at 320x640 with the keyboard enabled: 3 runs of 14 tests on API 37.2 and 3 runs of 7 tests on API 26, 0 failure.
- `spotlessCheck` and `:app:detekt` passed. Not measured: the animation of the keyboard, a physical phone, and a change of the size of the window while the keyboard is open.

### P9 The Compose rule on two threads (H21 and H22)
- Method: on 2026-12-25, API 37.2, emulator, indicative, normal size of the screen. `SyncFlowTest.aFailureIsShownUntilARetrySucceeds` alone, started with `am instrument` in a loop.

| Variant | Runs | Result |
|---|---|---|
| The effect context `UnconfinedTestDispatcher`, the production code of step 7 | 30 | 1 failure: "The current thread must have a looper!" |
| The same, the production code of `v5` | 30 | 1 failure: "Detected multithreaded access to SnapshotStateObserver" |
| `LaunchEffectsRule`, the production code of step 7 | 100 | 0 failure |

- The failure that started the search is the third of three full runs: "performMeasureAndLayout called during measure layout", the exception of P6. It does not need the keyboard.
- The cause: `uiState` is emitted on the IO dispatcher. In production, Compose resumes on the main thread. An `UnconfinedTestDispatcher` resumes it on the thread that emits, so a background thread recomposes and measures the screen while the main one draws it. The log of the full run shows this stack.
- With `LaunchEffectsRule`, on API 37.2: the 14 instrumented tests passed 3 runs in a row, and the criterion 12 passed 20 runs of 20. On API 26, the 7 tests passed 3 runs in a row, and the criterion 12 passed 10 runs of 10.
- Not proven: with 1 failure in 30 runs, 100 runs without a failure happen by chance in 3.4% of the cases. The cause that disappears is the stronger argument.

## Rejected options
- The CI on API 26 only, as since lot L4: rejected by the owner (Q11), few users have it, and it leaves the calls of API 29 and above without a test.
- The defaults in the constructor of `UserPreferences`: rejected by the owner (Q10), a preference forgotten in the mapping compiles and is never read.
- The defaults next to the keys of the DataStore: rejected by the owner (Q10), the first state of the app needs them before the file is read.
- The translucent background of `enableEdgeToEdge` behind the three navigation buttons: rejected by the owner (Q9). The icons of the buttons already follow the theme from API 26, the `minSdk`.
- A `Channel` read by one coroutine for the writes: rejected by the owner (Q8), a lock is simpler. It also gave 0 wrong rounds of 1,000.
- One switch "Always show NSFW content" with one bound: rejected by the owner (Q1), it mixes sexual and violent content.
- The numeric value next to the slider: rejected by the owner (Q1).
- An image without votes shown as safe: rejected, VNDB itself gives it the highest level.
- The bounds as remote keys: rejected, they are the definition of the site, and a remote change would show images that the user chose to blur.
- A Save button, or a screen per section: rejected by the owner (Q6).
- The thumb of the slider follows the finger, and the value is saved at the end of the drag: rejected, the control would show a value that is not stored when the write fails.
- `AppCompatDelegate.setDefaultNightMode` for the theme below API 31: rejected, it needs the library AppCompat and does not change the splash.
- Reading the preferences in a blocking way before the first frame: rejected by `PROD-7` and by the startup rule.
- The name of the Kotlin entry as the stored text: rejected, a rename would lose the choice of the user.
- One serialised object for all the preferences: rejected, one unreadable value would lose the eight.
- Robolectric: rejected by the owner (Q7), the instrumented tests run in CI.
- The button "Log in" called through its semantics action: rejected, the keyboard still opens, one run of 20 crashed (P6), and a button that cannot be tapped would pass.
- The keyboard disabled with `adb shell ime disable`, by the CI or by a rule: rejected, it changes a setting of the device, which can be the phone of the owner, and a local run without it still fails.
- A flag on the window: rejected, it does not work (P6).
- A wait for the end of the animation of the keyboard: rejected, it was not measured, and the tests do not need the keyboard.
- A test run again after a failure: rejected, it hides a defect.
- A `StandardTestDispatcher` as effect context without a rule: rejected, its queue does not run during the launch, and the splash of the app waits for an effect that this queue holds (E14 of lot [L4](../L4/errata.md)).
- `adjustResize` alone, or the correction of the insets alone: rejected, each leaves a gap or a covered form (P7).
- `recalculateWindowInsets()` in each screen with a text field, with a rule that asks for it: it was the fallback of the owner (Q15), not needed because the repair in the shell works.
- The overload of `NavigationSuiteScaffold` with `navigationItems`: rejected, it leaves 8 dp of the form under the keyboard and changes the bar (P8).
- The height of the bar written in `AppShell` with `consumeWindowInsets`: rejected, the bar grows with the font scale (P8).
- An instrumented test of the form above the keyboard: rejected, it needs a keyboard on the device, and a test that opens it is unstable (P6).

## Sources
- Levels of an image in the VNDB site: `https://code.blicky.net/yorhel/vndb/raw/branch/master/lib/VNWeb/Images/Lib.pm`, read on 2026-12-24.
- Default averages of an image: `https://code.blicky.net/yorhel/vndb/raw/branch/master/sql/schema.sql`, read on 2026-12-24.
- The fields `sexual` and `violence`, and the spoiler levels: `https://api.vndb.org/kana`, read on 2026-12-24.
- Dark theme and `setApplicationNightMode`: `https://developer.android.com/develop/ui/views/theming/darktheme`, read on 2026-12-24.
- `enableEdgeToEdge` and `SystemBarStyle`: `EdgeToEdge.kt` in the sources of `androidx.activity` 1.13.0, read on 2026-12-25. The two notes of [behaviour](behaviour.md#the-system-bars) come from this file and were not run.
- `recalculateWindowInsets` and `imePadding`: `WindowInsetsPadding.kt` in the sources of `androidx.compose.foundation:foundation-layout` 1.13.1, read on 2026-12-25.
- The two overloads of `NavigationSuiteScaffold`: `NavigationSuiteScaffold.kt` in the sources of `androidx.compose.material3:material3-adaptive-navigation-suite` 1.5.0, read on 2026-12-25.
- Project documents: [preferences](../../product/preferences.md), [ADR 0020](../../decisions/0020-startup-reactions-in-the-app-view-model.md), [ADR 0025](../../decisions/0025-session-token-storage-and-logout.md).
