# ADR 0031: Two image levels, the preferences read behind the splash, and the theme given to the system

Purpose: record which preferences the app has and their defaults, how an image is blurred, how the preferences are stored and saved, and how the theme applies from the first frame.
Status: Accepted. Amends [0006](0006-state-management.md). Amended by [0032](0032-telemetry-in-one-lot.md)
Date: 2026-12-25

## Context
- The product documents left open the defaults of most preferences, the scores that make an image NSFW, and the choices for the theme. Lot L6 had to fix them ([specification](../specs/L6/README.md)).
- The kana API gives two scores to an image, `sexual` and `violence`, from 0 to 2. One switch "Always show NSFW content" mixed the two.
- `PREF-1` and `PROD-7` forbid blocking startup on the preferences. `PREF-2` asked for a snapshot read once, but a change of theme must apply at once.
- [ADR 0020](0020-startup-reactions-in-the-app-view-model.md) gives `AppViewModel` its startup reactions, and says that lot L6 adds the theme to the root state.
- The system draws the splash before the app starts, with the theme of the system unless the app has given it another one.
- `ARCH-STATE-8` rejected `SharedFlow`, `Channel` and `LiveData` for one-shot messages and said nothing of their other uses. The question came up for the order of the writes.

## Decision
Status: Decided by the project owner on 2026-12-24 and 2026-12-25 (Q1 to Q10 of the specification), for this first list.
- **Images** (Q1, `PREF-4`). Two preferences replace "Always show NSFW content": sexual content (Safe, Suggestive, Explicit) and violent content (Safe, Violent, Brutal), both Safe by default. A score of at most 0.4 is the first level, of at most 1.3 the second, everything else the third. An image is blurred when one of its two levels is above the chosen one. Each preference is a discrete slider that shows the labels and never the values.
- **Spoilers** (Q2, `PREF-5`). "Spoil me if finished" shows a visual novel that has the label Finished with the level "Spoil me!", whatever the default level. It is off by default.
- **Filters** (Q3). "Reset filters at startup" is off by default. Lot L6 stores it, lot L7 applies it.
- **Titles** (Q4). The language of titles is Romanized by default.
- **Theme** (Q5). System (default), Light and Dark, and a switch "Dynamic colours", on by default and shown from API 31. The splash follows the choice from API 31. On Android 8 to 11 it keeps the theme of the system.
- **Screen** (Q6). Every preference is visible on one screen, opened from a row of Settings, in the sections Appearance, Titles, Spoilers, Images and My VN list. Each change is saved at once, without a Save button.
- **Tests** (Q7). Three instrumented Compose tests and one journey go beyond the JVM. No Robolectric.
- **Streams** (Q8, `ARCH-STATE-8`). `Channel` and `LiveData` are never used in production code. `SharedFlow` is allowed only where `StateFlow` cannot work, and only once the owner has validated this use. A lock protects the order of the writes. An architecture test enforces the rule.
- **System bars** (Q9, `UI-1`). Both are fully transparent, with every navigation mode.
- **Defaults** (Q10, `PREF-6`). `UserPreferences.Default` is their only source of truth. The mapping of the file, the first state of the app and the previews read it.

Status: Decided, by the merge of the specification, for the choices of the architect.
- The constructor of `UserPreferences` has no default value, so a forgotten preference does not compile.
- The file has one key per preference and an explicit text for each value, never the name of the Kotlin entry. It is not encrypted, because it holds no secret.
- A file that cannot be read gives the defaults and a report, without a message to the user.
- An image without a score has the highest level, as VNDB does for an image without votes.
- The bounds 0.4 and 1.3 are constants and not remote keys, because they are the definition of VNDB.
- Each change is one `launch`. A `Mutex` is asked on the main dispatcher, then the write runs on the IO dispatcher with `NonCancellable`: the changes are saved in the order of the taps, and a started write always ends.
- A control shows the stored value, never the position of the finger.
- The preferences are an input of the gate of [ADR 0020](0020-startup-reactions-in-the-app-view-model.md): the splash waits for their first read, and the flow goes on (`PREF-2`).
- The theme is given to the system with `UiModeManager.setApplicationNightMode`, in a reaction of `AppViewModel` (`ARCH-STATE-17`).
- `:data:config` is not created in lot L6: no preference needs it, and telemetry lot T5 specifies it.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| One switch "Always show NSFW content" with one bound | Rejected by the owner: it mixes sexual and violent content |
| The numeric value next to the slider | Rejected by the owner |
| An image without votes shown as safe | VNDB itself gives it the highest level |
| The bounds as remote keys | They are the definition of the site, and a remote change would show images that the user chose to blur |
| A Save button, or a screen per section | Rejected by the owner |
| The thumb of the slider follows the finger, and the value is saved at the end of the drag | The control would show a value that is not stored when the write fails |
| The defaults in the constructor of `UserPreferences` | Rejected by the owner: a preference forgotten in the mapping compiles and is never read |
| The defaults next to the keys of the DataStore | Rejected by the owner: the first state of the app needs them before the file is read |
| The name of the Kotlin entry as the stored text | A rename would lose the choice of the user |
| One serialised object for all the preferences | One unreadable value would lose the eight |
| A `Channel` read by one coroutine for the writes | Rejected by the owner: a lock is simpler. It also kept the order |
| Reading the preferences in a blocking way before the first frame | Rejected by `PROD-7` |
| `AppCompatDelegate.setDefaultNightMode` for the theme below API 31 | It needs the library AppCompat and does not change the splash |
| The translucent background of `enableEdgeToEdge` behind the three navigation buttons | Rejected by the owner: the UI uses the whole screen |
| Robolectric | Rejected by the owner: the instrumented tests run in CI |

## Consequences
- This record amends [ADR 0006](0006-state-management.md): `ARCH-STATE-8` now covers every use of `Channel`, `LiveData` and `SharedFlow`, not only messages. It changes `PREF-2`, `UI-1` and `API-FLD-6`, and creates `PREF-4`, `PREF-5` and `PREF-6`.
- A default is changed in three places: `UserPreferences.Default`, the table of [preferences](../product/preferences.md) and `PreferencesRepositoryTest`, which repeats the values in order to check them.
- With the defaults, an image that nobody rated on VNDB is blurred. The user can raise the two levels.
- A key, its type and a stored value never change after lot L6.
- The start of the app waits for two files, the session and the preferences, read at the same time. Lot L6 measures it.
- After a read failure the flow keeps the defaults until the next collection, which reads the file again.
- From API 31, a change of theme can recreate the Activity once. The same mode sent at each start recreates nothing, so the reaction is idempotent.
- The titles language, the spoilers, the image levels and the reset of the filters have no visible effect before the lots L7, L8 and L9.

## Evidence summary
Measured on 2026-12-24 and 2026-12-25 in throwaway clones, which are not in the repository. The details are in the [references of lot L6](../specs/L6/references.md#prototypes-and-measurements).
- Order of two writes (JVM on a PC, a real DataStore file, 1,000 rounds): the wrong value at the end of 231 rounds without a lock (436 in an earlier run), of 63 with the lock asked on the IO dispatcher, of 0 with the lock asked on the main one. The median time of one write is 11.2 ms.
- Failures of the store (JVM on a PC, one run of each case): a file that cannot be read gives an `IOException`, and the same store works again after the repair. A damaged or empty file gives an empty record. A write cancelled in the middle is lost, and is stored with `NonCancellable`.
- Splash (Pixel 10 Pro, API 36, emulator, indicative): its background follows the choice in the four cases tested. The call takes from 0.4 to 5.7 ms over 7 calls. A change recreates the Activity once, 0.3 s later.
- The bounds 0.4 and 1.3, and the level of an image without votes, were read in the source code of the VNDB site on 2026-12-24.
- The behaviour of `enableEdgeToEdge` was read in the sources of `androidx.activity` 1.13.0 and was not run.
- Not tested: the splash on API 31 to 35 and on API 37, the screen on API 26, with a real screen reader and on a tablet.

## Open points
- The splash on API 37.2, the screen on API 26 and the time added to the start: lot L6, in its last pull requests.
- The screen with a screen reader: lot L16.
