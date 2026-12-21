# Lot L4 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-21

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The preferences artifact of DataStore `1.3.0` runs in a pure JVM Gradle module, so `:data:session` stays a JVM library (`ARCH-MOD-10`) and its tests run without Android | A throwaway JVM project with `androidx.datastore:datastore-preferences:1.3.0` writes a value, closes, reopens the file and reads the value back | Measured (JVM, 2026-12-21): the dependency resolves to `datastore-preferences-jvm:1.3.0`, with `okio` 3.17.0 and `atomicfu` 0.28.0 as transitive dependencies; the write, the restart and the read passed. Decided (the module is pure JVM) |
| H2 | A corrupt DataStore file is replaced by an empty one through `ReplaceFileCorruptionHandler`, the handler is called once, and a later write works | A test writes 15 bytes of noise in the file, reads, then writes a value and reads it back | Measured (JVM, 2026-12-21): the read gave empty preferences, the handler was called once, and the later write and read passed. Decided (`L4-I10`) |
| H3 | An `edit` of the DataStore can compare a stored text with an expected one inside its transaction and write only when they are equal | A test calls an `edit` that writes a flag only when the stored text equals the expected text: the flag is written in the equal case and the file is unchanged in the other | Measured (JVM, 2026-12-21): both cases passed. Decided (`markExpired(ifSealed)` and `dropToken(ifSealed)`, `L4-I6`) |
| H4 | AES-GCM sealed bytes stored as Base64 text never show the token in the file, and their size is the nonce (12 bytes), the token and the tag (16 bytes) | A test seals a 38-character token with a software AES-GCM key, stores the Base64 text and reads the bytes of the file | Measured (JVM, 2026-12-21): the sealed array was 66 bytes (12 + 38 + 16), its Base64 text 88 characters, the file did not contain the token, and the file of the prototype's small record was 71 bytes. Decided (`SEC-1`, `L4-I2`, `L4-I24`) |
| H5 | `mockk` `1.14.13` mocks what TEST-12 needs on JDK 21: a final class with an `internal` constructor, a `Flow` property, suspend functions, and a generic suspend function that takes a lambda | Three tests of a throwaway JVM project stub and verify each of the four, including `coVerifyOrder` | Measured (JVM, 2026-12-21): 3 tests, 0 failure; a call that was not stubbed throws `MockKException`. JDK 21 prints the warning that a Java agent was loaded dynamically; it is harmless and no JVM argument is added (Known risks of the [README](README.md#known-risks)). Decided (TEST-12) |
| H6 | An entry without list-detail metadata (`LoginKey`) is shown by `NavDisplay` as a single pane over the whole window, with no change to the `sceneStrategies` of `AppShell` | `ListDetailSceneStrategy.calculateScene` returns `null` when the last entry has no pane metadata, and `NavDisplay` falls back to `SinglePaneSceneStrategy` when no strategy returns a scene | Read in the sources (`adaptive-navigation3` 1.3.0, `ListDetailSceneStrategy.kt` line 141, `val lastPaneMetadata = getPaneMetadata(entries.last()) ?: return null`; `navigation3-ui` 1.2.2, `SceneState.kt` line 221 and `SinglePaneScene.kt` line 80, the function `calculateSceneWithSinglePaneFallback`), 2026-12-21, not run. The acceptance criterion 11 checks it on the emulator in landscape. Decided |
| H7 | The token page, the token format, the permissions and `/authinfo` are those that the steps and the screens assume | The official documentation of the API says so | Read in the documentation (2026-12-21): a token is created in "My Profile", tab "Applications" (the page `https://vndb.org/u/tokens` leads to it); it is lowercase z-base-32 text with optional dashes (the example of the documentation has 38 characters); the permissions are `listread` and `listwrite`; `GET /authinfo` returns `id`, `username` and `permissions` and answers 401 for an invalid token; the header is `Authorization: Token <token>`. The live check is the contract test `SessionContractTest` (`L4-I25`); the test account holds both permissions (`API-PIT-33`). Decided |
| H8 | The versions of the three new libraries are the latest stable ones (`DEPS-1`) | The Maven metadata lists each version and no stable version above it | Measured (2026-12-21): `androidx.datastore:datastore-preferences` 1.3.0 and `androidx.browser:browser` 1.10.0 (Google Maven metadata), `io.mockk:mockk` 1.14.13 (Maven Central metadata, last update 2026-12-01). Decided |

## Prototypes and measurements
Every figure below was taken on a JVM on the development PC (Windows, Gradle 9.9.4, Kotlin 2.5.0, JDK 21), on 2026-12-21, and not on an emulator. The code was throwaway: it lived in two Gradle projects under `%TEMP%`, outside the repository, and was deleted at the end of the work. Nothing of it is committed. No call was made to the VNDB API, and no token was used.

### P1 DataStore on a pure JVM project (H1 to H4)
- Method: one JUnit 4 project with `androidx.datastore:datastore-preferences:1.3.0` and a software AES-GCM cipher of `javax.crypto` (12-byte nonce, 16-byte tag). Four tests: write, close, reopen and read; a corrupt file of 15 bytes with a `ReplaceFileCorruptionHandler` that counts its calls, then a write; a conditional `edit` that compares a stored text with an expected one; a sealed token stored as Base64 text, the file read as bytes and searched for the token.
- Figures: 4 tests, 0 failure. Sealed array 66 bytes, Base64 text 88 characters, for a token of 38 characters. The corrupt file: one call of the handler. The file of the small record: 71 bytes. No elapsed time was measured, because the lot asserts none (`TEST-11`).

### P2 mockk on JDK 21 (H5)
- Method: one JUnit 4 project with `io.mockk:mockk:1.14.13`, a final class with an `internal` constructor, a property of type `Flow`, suspend functions, and a generic suspend function that takes a suspend lambda.
- Figures: 3 tests, 0 failure. The warning of the dynamic Java agent appears once per test run.

### P3 Reading the sources of Navigation 3 (H6)
- Method: the sources jar of `navigation3-ui-android` 1.2.2 was downloaded from Google Maven, and the sources jar of `adaptive-navigation3-android` 1.3.0 was read from the Gradle cache of the project; both were expanded in `%TEMP%` and deleted. The versions are those of `gradle/libs.versions.toml` (`navigation3 = "1.2.2"`, and the adaptive artifacts through the BOM).
- Result: see H6.

### Reference figure kept from another document
The cold read of a DataStore file in this project took 104 ms with a value and 36 ms without a file on API 36, and 22 to 53 ms on API 26 (emulator, indicative; [preferences](../../product/preferences.md)). M1 of [tests](tests.md#measurements) takes 250 ms as its alert level from these figures. The replay of M1 and M2 on the emulator is the step 9.

## Rejected options
- A `DataStore<Preferences>` as a Koin type, resolved by the Repository: rejected, because only `SessionDataStoreDataSource` may touch the file, and a Koin type of the store would let any module of the graph open it (`ARCH-MOD-12`). The DataStore is built inside the `single` definition of `SessionDataStoreDataSource`, with the directory of `AppInfo` and a scope that has the exception handler (`L4-I22`).
- An interface in front of each Repository so that tests could use fakes: rejected, because the Repositories are final classes with an `internal` constructor by the rules of the project, and the overview says that use cases depend on the concrete Repositories. TEST-12 allows mockk for them and keeps every other double a fake.
- Decrypting the token in the `session` flow: rejected, because each emission would call the Keystore, and the screens only need the account and the permissions. `withToken` is the only function that decrypts (`L4-I1`).
- Logging out with the token first, then the data: rejected, because a process that dies in between leaves the data of an account without the session that owns it, and the next login with another account would not know to purge it. The token goes last and the owner id goes with it ([behaviour](behaviour.md#logout)).
- Closing the Login screen after a successful login: rejected, because the user must see the account, the permissions and the warning cards (Q2); the up arrow is the way back.
- An eye icon to show and hide the token: rejected, because the icon set of the design system is closed (`AppIcon`) and a new icon is a change of that set; a text button "Show" and "Hide" needs none.
- Reading the stored token at startup to check it with `/authinfo`: rejected, because the startup is never blocked by the network (`PROD-7`) and the stored token is trusted until a request gets a 401 ([field sets](../../api/field-sets.md)).
- Adding `SinglePaneSceneStrategy` to the `sceneStrategies` of `AppShell`: rejected, because `NavDisplay` already falls back to it (H6).

## Sources
- VNDB API documentation (kana v2: tokens, `/authinfo`, permissions): https://api.vndb.org/kana
- DataStore release notes: https://developer.android.com/jetpack/androidx/releases/datastore
- DataStore preferences metadata on Google Maven: https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-preferences/maven-metadata.xml
- Browser release notes: https://developer.android.com/jetpack/androidx/releases/browser
- Browser metadata on Google Maven: https://dl.google.com/dl/android/maven2/androidx/browser/browser/maven-metadata.xml
- mockk release 1.14.13: https://github.com/mockk/mockk/releases/tag/1.14.13
- mockk metadata on Maven Central: https://repo1.maven.org/maven2/io/mockk/mockk/maven-metadata.xml
- Navigation 3 release notes: https://developer.android.com/jetpack/androidx/releases/navigation3
- Navigation 3 UI sources, version 1.2.2: https://dl.google.com/dl/android/maven2/androidx/navigation3/navigation3-ui-android/1.2.2/navigation3-ui-android-1.2.2-sources.jar
- Material 3 adaptive release notes: https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive
