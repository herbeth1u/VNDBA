# Lot L4 - References
Purpose: keep the evidence behind the lot (hypotheses, prototypes, measurements, rejected options, sources), read only on demand.
Status: draft, last reviewed 2026-12-21

## Hypotheses
| ID | Hypothesis (a sentence that can be false) | Confirmed if | Result |
|---|---|---|---|
| H1 | The preferences artifact of DataStore `1.3.0` runs in a pure JVM Gradle module, so `:data:session` stays a JVM library (`ARCH-MOD-10`) and its tests run without Android | A throwaway JVM project with `androidx.datastore:datastore-preferences:1.3.0` writes a value, closes, reopens the file and reads the value back | Measured (JVM, 2026-12-21): the dependency resolves to `datastore-preferences-jvm:1.3.0`, with `okio` 3.17.0 and `atomicfu` 0.28.0 as transitive dependencies; the write, the restart and the read passed. Decided (the module is pure JVM) |
| H2 | A corrupt DataStore file is replaced by an empty one through `ReplaceFileCorruptionHandler`, the handler is called once, and a later write works | A test writes 15 bytes of noise in the file, reads, then writes a value and reads it back | Measured (JVM, 2026-12-21): the read gave empty preferences, the handler was called once, and the later write and read passed. Decided (`L4-I10`) |
| H3 | An `edit` of the DataStore can compare a stored text with an expected one inside its transaction and write only when they are equal | A test calls an `edit` that writes a flag only when the stored text equals the expected text: the flag is written in the equal case and the file is unchanged in the other | Measured (JVM, 2026-12-21): both cases passed. Decided (`markExpired(ifToken)`, `L4-I6`) |
| H4 | AES-GCM sealed bytes stored as Base64 text never show the token in the file, and their size is the nonce (12 bytes), the token and the tag (16 bytes) | A test seals a 38-character token with a software AES-GCM key, stores the Base64 text and reads the bytes of the file | Measured (JVM, 2026-12-21): the sealed array was 66 bytes (12 + 38 + 16), its Base64 text 88 characters, the file did not contain the token, and the file of the prototype's small record was 71 bytes. Replaced by H9: the owner chose `datastore-tink` (Q6), so no value is encrypted by hand |
| H5 | `mockk` `1.14.13` mocks what TEST-12 needs on JDK 21: a final class with an `internal` constructor, a `Flow` property, suspend functions, and a generic suspend function that takes a lambda | Three tests of a throwaway JVM project stub and verify each of the four, including `coVerifyOrder` | Measured (JVM, 2026-12-21): 3 tests, 0 failure; a call that was not stubbed throws `MockKException`. JDK 21 prints the warning that a Java agent was loaded dynamically; it is harmless and no JVM argument is added (Known risks of the [README](README.md#known-risks)). Decided (TEST-12) |
| H6 | An entry without list-detail metadata (`LoginKey`) is shown by `NavDisplay` as a single pane over the whole window, with no change to the `sceneStrategies` of `AppShell` | `ListDetailSceneStrategy.calculateScene` returns `null` when the last entry has no pane metadata, and `NavDisplay` falls back to `SinglePaneSceneStrategy` when no strategy returns a scene | Read in the sources (`adaptive-navigation3` 1.3.0, `ListDetailSceneStrategy.kt` line 141, `val lastPaneMetadata = getPaneMetadata(entries.last()) ?: return null`; `navigation3-ui` 1.2.2, `SceneState.kt` line 221 and `SinglePaneScene.kt` line 80, the function `calculateSceneWithSinglePaneFallback`), 2026-12-21, not run. The acceptance criterion 11 checks it on the emulator in landscape. Decided |
| H7 | The token page, the token format, the permissions and `/authinfo` are those that the steps and the screens assume | The official documentation of the API says so | Read in the documentation (2026-12-21): a token is created in "My Profile", tab "Applications" (the page `https://vndb.org/u/tokens` leads to it); it is lowercase z-base-32 text with optional dashes (the example of the documentation has 38 characters); the permissions are `listread` and `listwrite`; `GET /authinfo` returns `id`, `username` and `permissions` and answers 401 for an invalid token; the header is `Authorization: Token <token>`. The live check is the contract test `SessionContractTest` (`L4-I25`); the test account holds both permissions (`API-PIT-33`). The app does not check the format (Q7). Decided |
| H8 | The versions of the three new libraries are the latest stable ones (`DEPS-1`) | The Maven metadata lists each version and no stable version above it | Measured (2026-12-21): `androidx.datastore:datastore-preferences` 1.3.0 and `androidx.browser:browser` 1.10.0 (Google Maven metadata), `io.mockk:mockk` 1.14.13 (Maven Central metadata, last update 2026-12-01). Decided. `datastore-tink` has the version of `datastore-preferences` |
| H9 | `datastore-tink` 1.3.0 encrypts a preferences file as a whole, runs in a pure JVM module and in an Android release build with R8, and works with a key that is in the Android Keystore, without a Tink keyset | The prototype P4 writes, reopens, loses the key and writes again, in JVM tests with a software `Aead` and on the emulator with `AndroidKeystore` | Measured (JVM and emulator API 26 and API 36, 2026-12-22): see P4. Decided (Q6, `SEC-1`, `L4-I1`, `L4-I2`, `L4-I3`, `L4-I7`) |

## Prototypes and measurements
The figures of P1 to P3 were taken on a JVM on the development PC (Windows, Gradle 9.9.4, Kotlin 2.5.0, JDK 21), on 2026-12-21; those of P4 on the same PC and on the emulator, on 2026-12-22. The code was throwaway: it lived in Gradle projects under `%TEMP%`, outside the repository, and was deleted at the end of the work. Nothing of it is committed. No call was made to the VNDB API, and no token was used.

### P1 DataStore on a pure JVM project (H1 to H4)
- Method: one JUnit 4 project with `androidx.datastore:datastore-preferences:1.3.0` and a software AES-GCM cipher of `javax.crypto` (12-byte nonce, 16-byte tag). Four tests: write, close, reopen and read; a corrupt file of 15 bytes with a `ReplaceFileCorruptionHandler` that counts its calls, then a write; a conditional `edit` that compares a stored text with an expected one; a sealed token stored as Base64 text, the file read as bytes and searched for the token.
- Figures: 4 tests, 0 failure. Sealed array 66 bytes, Base64 text 88 characters, for a token of 38 characters. The corrupt file: one call of the handler. The file of the small record: 71 bytes. No elapsed time was measured, because the lot asserts none (`TEST-11`).

### P2 mockk on JDK 21 (H5)
- Method: one JUnit 4 project with `io.mockk:mockk:1.14.13`, a final class with an `internal` constructor, a property of type `Flow`, suspend functions, and a generic suspend function that takes a suspend lambda.
- Figures: 3 tests, 0 failure. The warning of the dynamic Java agent appears once per test run.

### P3 Reading the sources of Navigation 3 (H6)
- Method: the sources jar of `navigation3-ui-android` 1.2.2 was downloaded from Google Maven, and the sources jar of `adaptive-navigation3-android` 1.3.0 was read from the Gradle cache of the project; both were expanded in `%TEMP%` and deleted. The versions are those of `gradle/libs.versions.toml` (`navigation3 = "1.2.2"`, and the adaptive artifacts through the BOM).
- Result: see H6.

### P4 DataStore encrypted by Tink (H9)
- Method: one Gradle project with a JVM module (the `createSessionDataStore` of [contracts](contracts.md#3-the-datastore-source-of-datasession), 5 JUnit 4 tests with a software `Aead` that counts its calls) and an Android application that depends on it (the `AndroidKeystoreAead` of [contracts](contracts.md#6-the-keystore-cipher-and-the-wiring-in-app)), built in release with R8 and no keep rule, and run on the emulators API 36 and API 26. The token was made up.
- JVM: 5 tests, 0 failure. Creating the store touches neither the disk nor the `Aead`. A missing file is read without a call to the `Aead`. Five reads in one process decrypt once; a write after them decrypted a second time. A failing `encrypt` reaches the caller of `edit` as a `GeneralSecurityException`, and the file is unchanged. A file of 15 bytes of noise and a file of another key each call the corruption handler once, with a `CorruptionException`, and a later write works.
- Emulator, API 26 and API 36, release build: the value is read back after the store is closed and built again; the file does not contain the key name; after the Keystore key is deleted, the read gives nothing, the handler is called once, and the next write and read work. The branch of `encrypt` that replaces an invalid key was not run: a deleted key is a missing key, not an invalid one.
- Dependencies of the application: `datastore-tink-android`, `tink-android` 1.20.0 and `gson` 2.13.2; the JVM artifact `tink` is not in it, and the task that looks for duplicate classes passes.
- The lambda of `ReplaceFileCorruptionHandler` is not a `suspend` function: a `suspend` callback does not compile there, which is why the report is launched in the scope of the store.

### P5 F-Droid scanner on an APK with Tink (`QUAL-9`)
- Method: the application of this repository, with `datastore-preferences`, `datastore-tink`, the `AndroidKeystoreAead` of [contracts](contracts.md#6-the-keystore-cipher-and-the-wiring-in-app) and a DataStore that is written and read from `MainActivity`, in a throwaway worktree. `fdroid scanner --exit-code --json --verbose <apk>` (fdroidserver 2.4.6, WSL) on the unsigned release APK and on the debug APK.
- Result (2026-12-22): exit code 0 and no finding on both.
- What was scanned: the debug APK holds 2360 classes of `com.google.crypto.tink`, 781 of `androidx.datastore` and 224 of `com.google.gson` under their own names. In the release APK, R8 inlines or renames all of them (the code of `AndroidKeystore` is in `mapping.txt`), so the debug APK is the proof that counts: the scanner compares class names.
- Control: the scanner had loaded 471 code signatures. They match `com.google.android.gms` and `com.google.firebase`, and none matches Tink, `gson` or DataStore.
- Not covered: `androidx.browser` was not in the APK, and the scanner does not read `.so` files. The job `release-build` scans the real APK in each pull request.

### P6 `declareMock` with mockk on the classes of the project (TEST-12)
- Method: a JUnit 4 test in `:app`, in the same throwaway worktree, with Koin 4.2.2, mockk 1.14.13 and JDK 21. `KoinTestRule` loads a module that includes the real `vnListDataModule` and `vnDetailsDataModule` and declares a small use case; `MockProviderRule` gives `mockkClass(it)`; `@Before` calls `declareMock` for `VnListRepository` and `VnDetailsRepository`.
- Figures: 3 tests, 0 failure. The use case resolved by Koin gets the two mocks, and `coVerifyOrder` sees the calls in order; a second test starts with new mocks; a mocked use case replaces the `factoryOf` of its module.
- Not covered: a ViewModel declared with `viewModelOf`. Its first use is step 7.

### P7 Proposal for the instrumented Compose tests (step 10)
Read on 2026-12-23 in Maven metadata, POMs, documentation and the code of the pull request 186. Nothing was built or run.
- Need: the journeys are run by an agent and never in CI, and the JVM tests replace the Keystore, the navigation and the screens. Nothing in CI proves that they work together on Android.
- Libraries, all on Google Maven, test scope only, so nothing is added to the release APK:

| Library | Latest stable | Licence (POM) | Why |
|---|---|---|---|
| `androidx.compose.ui:ui-test-junit4` | 1.13.1, from the BOM 2026.12.00 | Apache-2.0 | `createAndroidComposeRule`, finders, actions. A hand-written equivalent is not small (`DEPS-4`) |
| `androidx.test:runner` | 1.7.0 | Apache-2.0 | `AndroidJUnitRunner`, named in the build file |
| `androidx.test.ext:junit` | 1.3.0 | Apache-2.0 | `AndroidJUnit4`. `ui-test-junit4` alone asks for 1.1.5 |

- `ui-test-junit4` brings `espresso-core` 3.7.0 (Apache-2.0), which brings `hamcrest`, `javax.inject`, `jsr305` and `error_prone_annotations`. The licences of these four were not read.
- `ui-test-manifest` is not needed: it declares an empty Activity for `createComposeRule`, and the tests start `MainActivity`.
- The fake: `VndbConfig` is in `:support:vndbclient`, which `:app` cannot depend on (`ARCH-DEP-10`). `checkModuleGraph` does not read test classpaths, so it would not catch that edge: the rule is respected by the design. An `OkHttpClient` is a type of OkHttp, so `:app` can replace it by its Koin name. An interceptor also avoids a cleartext local server, which `usesCleartextTraffic="false"` and `MODERN_TLS` refuse.
- The reopened store: the scope of the DataStore is private to `sessionDataModule`, so a test in one process cannot close the store and open another. The test decrypts the file with a new `AndroidKeystoreAead` instead.
- The emulator in CI: Gradle managed devices need API 27 or higher, and `minSdk` is 26. The image `system-images;android-26;default;x86_64` exists. `android-emulator-runner` v2.38.0 (2026-07-05) is Apache-2.0; its tag points to the commit `a421e43855164a8197daf9d8d40fe71c6996bb0d`.
- Known behaviour of the emulators (lot L4, pull request 6): the AOSP API 26 image has no browser, so no test opens the token page; a Gradle build during an emulator run gave an ANR on the machine of the owner (16 GB of memory), so assemble first with `:app:assembleDebugAndroidTest`, then run; in landscape the debug button "Open sample detail" covers the right end of "Log in", so the tests stay in portrait.

### Reference figure kept from another document
The cold read of a DataStore file in this project took 104 ms with a value and 36 ms without a file on API 36, and 22 to 53 ms on API 26 (emulator, indicative; [preferences](../../product/preferences.md)). M1 of [tests](tests.md#measurements) takes 250 ms as its alert level from these figures. The replay of M1 and M2 on the emulator is the step 9.

## Rejected options
- A `DataStore<Preferences>` as a Koin type, resolved by the Repository: rejected, because only `SessionDataStoreDataSource` may touch the file, and a Koin type of the store would let any module of the graph open it (`ARCH-MOD-12`). The DataStore is built inside the `single` definition of `SessionDataStoreDataSource`, with the directory of `AppInfo` and a scope that has the exception handler (`L4-I22`).
- An interface in front of each Repository so that tests could use fakes: rejected, because the Repositories are final classes with an `internal` constructor by the rules of the project, and the overview says that use cases depend on the concrete Repositories. TEST-12 allows mocks for them and keeps every other double a fake.
- Mocks created by a direct call to `mockk()`: rejected by the owner in the review of the pull request 181, in favour of `declareMock`, which uses the Koin modules of the project (P6).
- A cipher written by hand (`javax.crypto` and the Keystore API) around the token only: rejected by the owner (Q6), because `datastore-tink` does it with less code to maintain. The cost is accepted: a file that cannot be decrypted loses the list owner with the token.
- The Tink keyset of the official sample (`AndroidKeysetManager`, a keyset in `SharedPreferences` encrypted by a Keystore key): rejected, because it adds a second file and a second key for no gain here. `AndroidKeystore` gives an `Aead` whose key is in the Keystore (`SEC-1`).
- A check of the token format in the app (`TokenFormat`: 1 to 64 characters of `a-z`, `0-9` and `-`): rejected by the owner (Q7). VNDB judges the token, and a change of its format would lock the users out of the app.
- Letting the HTTP client refuse a text that a header cannot carry: rejected, because `HttpHeaders.checkHeaderValue` of Ktor throws an `IllegalHeaderValueException` whose message holds the value (measured in a JVM test, 2026-12-22), and an unknown failure of the client is reported (`SEC-2`). `VndbAuth.Token.isSendable` refuses it first (`L4-I27`).
- A function `getToken()` in place of `withToken`: rejected by the owner in the review of the pull request 180. Each caller would have to catch the `401` and expire the session itself, and to compare the token that it used with the stored one (`L4-I5`, `L4-I6`).
- Logging out with the token first, then the data: rejected, because a process that dies in between leaves the data of an account without the session that owns it, and the next login with another account would not know to purge it. The token goes last and the owner id goes with it ([behaviour](behaviour.md#logout)).
- Closing the Login screen after a successful login: rejected, because the user must see the account, the permissions and the warning cards (Q2); the up arrow is the way back.
- Reading the stored token at startup to check it with `/authinfo`: rejected, because the startup is never blocked by the network (`PROD-7`) and the stored token is trusted until a request gets a 401 ([field sets](../../api/field-sets.md)).
- Adding `SinglePaneSceneStrategy` to the `sceneStrategies` of `AppShell`: rejected, because `NavDisplay` already falls back to it (H6).
- Robolectric for the tests of step 10: rejected (Q8, `TEST-6`), because it does not run the real Keystore, and the JVM tests already cover the ViewModels and the storage.
- Espresso used directly: rejected, because the app has no View to test; the Compose test API uses it internally.
- Tests against the real VNDB API in CI: rejected, because they need a secret and a network (`TEST-9`).
- `androidx.test:orchestrator`, one process per test: rejected, because it adds a library and time for six tests; the rule that clears the session is enough.
- A shell script that installs and starts the emulator in place of the action: rejected, because it would have to handle the boot, the retries and the shutdown.
- A job in `checks.yml`: rejected, because a failure caused by the emulator is rerun alone in its own workflow.
- A job that does not block at first, made required after 20 runs without a failure caused by the emulator: rejected by the owner (2026-12-23, errata E12).

## Sources
- VNDB API documentation (kana v2: tokens, `/authinfo`, permissions): https://api.vndb.org/kana
- DataStore release notes: https://developer.android.com/jetpack/androidx/releases/datastore
- DataStore preferences metadata on Google Maven: https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-preferences/maven-metadata.xml
- DataStore Tink metadata on Google Maven: https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-tink/maven-metadata.xml
- Tink for Android 1.20.0, POM (licence): https://repo1.maven.org/maven2/com/google/crypto/tink/tink-android/1.20.0/tink-android-1.20.0.pom
- F-Droid server tools (the scanner): https://gitlab.com/fdroid/fdroidserver
- Browser release notes: https://developer.android.com/jetpack/androidx/releases/browser
- Browser metadata on Google Maven: https://dl.google.com/dl/android/maven2/androidx/browser/browser/maven-metadata.xml
- mockk release 1.14.13: https://github.com/mockk/mockk/releases/tag/1.14.13
- mockk metadata on Maven Central: https://repo1.maven.org/maven2/io/mockk/mockk/maven-metadata.xml
- Navigation 3 release notes: https://developer.android.com/jetpack/androidx/releases/navigation3
- Navigation 3 UI sources, version 1.2.2: https://dl.google.com/dl/android/maven2/androidx/navigation3/navigation3-ui-android/1.2.2/navigation3-ui-android-1.2.2-sources.jar
- Material 3 adaptive release notes: https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive
- AndroidX Test release notes: https://developer.android.com/jetpack/androidx/releases/test
- Compose UI release notes: https://developer.android.com/jetpack/androidx/releases/compose-ui
- Gradle managed devices: https://developer.android.com/studio/test/gradle-managed-devices
- Emulator action, with the udev rule for `/dev/kvm`: https://github.com/ReactiveCircus/android-emulator-runner
