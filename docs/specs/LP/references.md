# Lot LP - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-31

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The rules of [behaviour](behaviour.md#reading-the-tags) give the same tags, links and styles as the code of VNDB | no difference between the two on the real and the random texts | Measured: 21,449 texts, 0 difference |
| H2 | No real description leaves a visible tag | 0 of the texts of the contract test | Measured: 0 of 385 texts |
| H3 | A spoiler button can live inside one `Text`, with a rounded background behind its passage | the images, light, dark and at a font scale of 2 | Measured: see the images of [behaviour](behaviour.md#the-formatted-text) |
| H4 | An unverified filter lets the user open `vndb.org` in the app from Android 12 | the system page offers `vndb.org`, and the link opens the app after it | Measured on API 37.2 |
| H5 | One filter claims exactly the pages of visual novels, on API 26 and API 37.2 | the same list on both | False: `pathAdvancedPattern` is exact on API 37.2 and ignored on API 26. So the alias is enabled from API 31 only, measured on both |
| H6 | The page stays idle once its description is drawn | an instrumented test reaches the idle state | False with the first prototype, measured true with the design of step 3 |
| H7 | With the default launch mode, Back on the page of a link returns to the app that held it, whether the app was running or not | the other app is in front after one Back | False with `finish()` alone, measured true with `leaveLink` on API 37.2 |

## Prototypes and measurements
All the prototypes are throwaway: a Git worktree and scripts in the temporary folder of the machine, never committed. The runs on a device are on emulators (indicative), with a release build for the checks by hand and a debug build for the instrumented tests.

**The corpus** (public API, read 2026-12-30, not kept in the repository). 2,137 entries, of which 1,449 have a text: 922 visual novels, 334 characters, 101 staff, 92 releases.
- Length: median 489 characters, longest 2,667.
- Spoilers: 4 visual novels and 57 characters. Underline, strikethrough, quote, code and raw: none.
- Links: 480 `http`, 478 `https`, 214 relative. Bare addresses in 7 texts, bare ids in 7. 17 links go to a visual novel.
- Tags never closed: 3 texts, all `[url=...]` (v13802, v17863, v20003).

**The parser.**
- VNDB's own code in Perl against a port of the rules: 21,449 inputs (the corpus and 20,000 random texts), 0 difference. The Kotlin prototype against the port, on JVM 21: 0 difference, 0 broken invariant.
- The examples and the random texts of [tests](tests.md#the-examples-of-the-parser) were run on the prototype as they are written there: all pass.
- The four requests of the contract test, run once: 400 entries, 385 with a text, 0 visible tag.
- Long texts, JVM 21, one run each: 60,000 `[b]` in 37 ms, 100,000 `[` in 28 ms, 400,000 spoilers in 113 ms. The worst case is `[url=` repeated without a closing bracket, whose cost is quadratic: 2,500 characters in 37 ms, 100,000 characters in 31.7 s. Accepted: the longest real text has 2,667 characters, and the expression of VNDB has the same shape.

**The recomposition without end.** The first prototype read its `TextLayoutResult` in the composition, and built its string at each composition. The listener of a link is then a new object, so the string is not equal to the last one, the text is laid out again, its result changes the state, and the composition starts again. The page looked right, on two emulators and in the images. The instrumented tests of the two description cases failed on API 37.2 with "Idling resource timed out: pending recompositions". With the string in a `remember` and the layout read only by `drawWithCache`, they pass.

**The links from outside**, debug build of the final design (alias, `MainActivity`, `LinkTask.kt`), emulators, 2026-12-31:
- The filter on API 37.2 takes `/v17`, `/v17/`, `/v9999999`, `/v17#chars`, `/v17?view=1` and the host `www.vndb.org`. It refuses `/v17/chars`, `/v17.3`, `/v12345678`, `/v`, `/v0`, `/v017`, `/v/all`, `/v/rand`, `/c17` and `/`. On API 26, none of 12 addresses is offered. Without the resource, API 26 ignores `pathAdvancedPattern` and claims every page of `vndb.org`.
- Closed app with the Welcome screen: the link waits, and its page opens after the answer. A rotation keeps the page. Back returns to the app that held the link.
- Running app, link with the flags of Chrome (`FLAG_ACTIVITY_NEW_TASK` and `FLAG_ACTIVITY_CLEAR_TOP`): the page replaces the running Activity, a second link replaces the first, one Back returns to the other app.
- Running app, link with `FLAG_ACTIVITY_NEW_TASK` alone: two instances in one task. With `finish()` alone, Back shows the former screen of the app. With `moveTaskToBack` before, it returns to the app that held the link, and the icon then shows the former screen.
- Up: My VN list, in one instance, with one pane and with two at 900 dp (the two panes with the filter on `MainActivity` itself, before the alias). Back then returns to the other app.
- The icon while the page of a link is open: My VN list opens over the page, and Back returns to the page.
- A real link in Chrome: measured with the filter on `MainActivity` itself, before the alias. The page opens, and Back returns to Chrome.
- The system page of API 37.2 shows "0 verified links" and "Add link", then the choice `vndb.org`.
- `http://www.vndb.org/v17` and `https://www.vndb.org/v17` answer 301 to `https://vndb.org/v17`. `POST /quote` answers 200 with the quotes of v17.
- Not verified: the card of the recent apps after Back, the end of the process on the page of a link, a link opened without `FLAG_ACTIVITY_NEW_TASK`, Chrome with the alias, an update of Android 11 to 12 with the app installed, a release build.

**The instrumented tests**, prototype with the design of step 3 and the first entry point (`LinkActivity`, rejected since), debug build. The six tests of `DeepLinkFlowTest` in [tests](tests.md#the-instrumented-tests) were not prototyped:
- API 37.2 at 320x640 dp: the four of `DeepLinkFlowTest` and the eight of `VnDetailsFlowTest`, two of them new, pass.
- API 26 at 320x640 dp, set with `wm size` on an image with the Google launcher: 8 of the 12 fail. The launcher crashes in native code ("GL errors!") when it becomes visible, its error dialog takes the focus, and `pressBack` then fails with "Injecting to another application requires INJECT_EVENTS permission". `aLinkIsOpenedOnce`, `theAppClaimsThePagesOfVisualNovelsOnly` and `aSpoilerIsShownThenHidden` pass. `aLinkOfTheDescriptionOpensItsPageAndBackReturns` fails at its last Back only.
- API 26 at 1080x2400 dp, the selection of `@MinSdkTest`, with three tests of `DeepLinkFlowTest`: the launcher does not crash, and 20 of 21 pass, the three included. The failure is the existing `VnListFlowTest.theTextThenThePanelFilterTheList`: "The content of the panel did not scroll", at a size that CI does not use.
- Not verified: the image of the API 26 job of CI, which has another launcher and a native size of 320x640. The test of the row of Preferences was not prototyped.

## Rejected options
- An unclosed tag becomes a text: rejected by the owner (Q2), VNDB applies it to the end.
- A spoiler that opens on a tap on a blurred or a masked text, or without a button to hide it again: rejected by the owner (Q3), nothing says that it is a spoiler, or that a second tap hides it.
- A passage with a red tint behind it: not kept by the owner (Q3), the neutral background reads better.
- All links in a custom tab: rejected by the owner (Q5).
- A corpus of texts of VNDB in the repository: rejected by the owner (Q8). It gets old, and these texts belong to their authors.
- `android:autoVerify`: impossible, it needs a file on `vndb.org`.
- `LinkActivity`, an Activity without a screen that passes the link to `MainActivity` in an extra: rejected by the owner (Q10). It asks for an extra, `onNewIntent` and a link in the state of `AppViewModel`, for what the default launch mode does with the saved stack.
- `launchMode="singleTask"` on `MainActivity`: a tap on the icon closes the custom tab that is open above the app.
- `launchMode="singleTop"` on `MainActivity`: a link over the running app stacks its page on the former screens, so Back shows them and not the app that held the link (Q13).
- The filter in `MainActivity` without an alias: it cannot be switched off before API 31.
- Nine `pathPattern` (`/v1.*` to `/v9.*`), which work on API 26: they claim `/v17/chars` and `/v17.3`, which the app cannot open. Rejected by the owner (Q11).
- A page below a visual novel that opens the visual novel: rejected by the owner (Q11).
- `UriDeepLinkMatcher` of Navigation 3: it works on `android.net.Uri`, so the rule would not be tested on the JVM (not verified). One expression and `VnId.parse` are enough.
- The contract test in a `:data` module with the VNDB client: `:data` cannot use the parser (`ARCH-DEP-5`).
- Koin or the ViewModel for the start of each spoiler: it is a pure UI state (`ARCH-STATE-2`).

## Sources
- The grammar of VNDB, file `lib/VNDB/BBCode.pm`, read 2026-12-30: https://code.blicky.net/yorhel/vndb/raw/branch/master/lib/VNDB/BBCode.pm
- The API of VNDB: https://api.vndb.org/kana
- The addresses of VNDB: the routes in the source code of the site, read 2026-12-31: https://code.blicky.net/yorhel/vndb
- Back and Up after a link: https://developer.android.com/guide/navigation/principles
- Links between apps and their verification: https://developer.android.com/training/app-links
- The attributes of the filter: https://developer.android.com/guide/topics/manifest/data-element
- Links in a text of Compose: https://developer.android.com/develop/ui/compose/text/user-interactions
