# Lot LP - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-30

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The rules of [behaviour](behaviour.md#reading-the-tags) give the same tags, links and styles as the code of VNDB | no difference between the two on the real and the random texts | Measured: 21,449 texts, 0 difference |
| H2 | No real description leaves a visible tag | 0 of the texts of the contract test | Measured: 0 of 385 texts |
| H3 | A spoiler button can live inside one `Text`, with a rounded background behind its passage | the images, light, dark and at a font scale of 2 | Measured: see the images of [behaviour](behaviour.md#the-formatted-text) |
| H4 | An unverified filter lets the user open `vndb.org` in the app from Android 12 | the system page offers `vndb.org`, and the link opens the app after it | Measured on API 37.2 |
| H5 | One filter gives the same addresses on API 26 and API 37.2 | the same list on both | False with `pathAdvancedPattern`, measured true with nine `pathPattern` |
| H6 | The page stays idle once its description is drawn | an instrumented test reaches the idle state | False with the first prototype, measured true with the design of step 3 |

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

**The links from outside**, API 37.2 and API 26:
- `pathAdvancedPattern="/v[1-9][0-9]*"` is ignored on API 26: the app was offered for `/v17/chars`, `/c17` and every other page of `vndb.org`. With the nine `pathPattern`, both versions offer the app for `/v17`, `/v9`, `/v17/chars`, `/v17.3` and `/v17?view=1`, and not for `/v`, `/v0`, `/v017`, `/c17`, `/u17`, `/` and `/vote`.
- Closed app with the Welcome screen: the link waits, and its page opens after the answer. Open app: the page is stacked, the same link again adds nothing, Back returns to the former page, then to My VN list.
- The icon after a link: the app comes back as it was, and an open custom tab stays open. The recent apps after Back: the link does not open again. After the end of the process, the state is restored.
- The last Back returns to the app that held the link.
- The system page of API 37.2 shows "0 verified links" and "Add link", then the choice `vndb.org`. After it, `https://vndb.org/v17` opens the app and `https://vndb.org/c17` opens the browser.

**The instrumented tests**, prototype with the design of step 3, debug build:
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
- `pathAdvancedPattern`: ignored on API 26 (H5).
- `launchMode="singleTask"` on `MainActivity` in the place of `LinkActivity`: a tap on the icon closes the custom tab that is open above the app.
- The filter on `MainActivity`: a browser can start a second copy of it in its own task.
- `UriDeepLinkMatcher` of Navigation 3: it works on `android.net.Uri`, so the rule would not be tested on the JVM (not verified). One expression and `VnId.parse` are enough.
- The contract test in a `:data` module with the VNDB client: `:data` cannot use the parser (`ARCH-DEP-5`).
- Koin or the ViewModel for the start of each spoiler: it is a pure UI state (`ARCH-STATE-2`).

## Sources
- The grammar of VNDB, file `lib/VNDB/BBCode.pm`, read 2026-12-30: https://code.blicky.net/yorhel/vndb/raw/branch/master/lib/VNDB/BBCode.pm
- The API of VNDB: https://api.vndb.org/kana
- Links between apps and their verification: https://developer.android.com/training/app-links
- The attributes of the filter: https://developer.android.com/guide/topics/manifest/data-element
- Links in a text of Compose: https://developer.android.com/develop/ui/compose/text/user-interactions
