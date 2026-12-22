# ADR 0025: The session is one DataStore file encrypted by Tink, the token is read through `withToken`, and logout erases the list, the details cache and the token

Purpose: record how the VNDB token and the account are stored, read, expired and erased, and the modules and the test rule that lot L4 adds.
Status: Accepted
Date: 2026-12-22

## Context
- The token is the only credential of the user, and it is a secret (`SEC-2`). `SEC-1` said that it is encrypted with a cipher written by hand on the platform API and stored in DataStore.
- `SEC-6` (logout) and the read-only part of `SEC-5` were not decided yet. The behaviour on a `401` during a session was an open point of [security and privacy](../architecture/security-and-privacy.md) and of [ADR 0011](0011-offline-first-one-way-sync.md). Whether logout also clears the details cache was an open point of [ADR 0024](0024-local-sorting-and-filtering-and-the-details-cache.md).
- Lots L5 (synchronisation) and L10 (editing) send the token. Without one entry point, each of them would decide what a `401` means.
- The local list belongs to one account. A login with another account must never show or mix the list of the previous one.
- `PROD-7` forbids blocking the startup, and [ADR 0020](0020-startup-reactions-in-the-app-view-model.md) hosts the startup reactions in `AppViewModel`.
- `ARCH-MOD-10` prefers pure JVM modules, and the Android Keystore exists on Android only.
- The Repositories are final classes with an `internal` constructor, so a test of another module cannot write a fake of them.
- The specification is in [lot L4](../specs/L4/README.md).

## Decision
Status: Decided by the project owner on 2026-12-21 and 2026-12-22 (questions Q1 to Q7 of lot L4). The other decisions of this section are the architect decisions of the specification, which the owner validated by merging it.

**The screens (Q1, Q2, Q5).**
- L4 ships a minimal Settings hub with one row, "VNDB account", which opens the Login screen. The Preferences rows belong to lot L6, so L4 needs L1, L2 and L3 only.
- A token without `listread` or without `listwrite` is accepted. The Login screen shows one warning card per missing permission, `listread` first. Only these two permissions are stored, as `/authinfo` gives them (`SEC-5`).
- The Login screen has a button that opens `https://vndb.org/u/tokens` in a custom tab (`SEC-12`).
- `LoginKey` is a destination without list-detail metadata, pushed once by `AppNavigator.navigateOnce` on the stack of the destination that opened it. After a login the screen stays and shows the account.
- The Login screen is one column of at most 640 dp. Each kind of failure has its own `LoginFailure` and its own text, and the token never appears in a message.

**The storage (Q6).**
- The session is one DataStore file, `files/datastore/session.preferences_pb`, with six keys: `token`, `user_id`, `username`, `permissions`, `expired` and `list_owner_id`. The keys are written in one step.
- The whole file is encrypted by `androidx.datastore:datastore-tink` with AES-256 in GCM mode (`SEC-1`). `:data:session` receives a Tink `Aead` and stays a pure JVM module. The only production implementation is `AndroidKeystoreAead` in `:app`, whose key (alias `vndba_session_key`) is in the Android Keystore itself. No Tink keyset exists and nothing is written in `SharedPreferences`.
- The directory of the file is `AppInfo.dataStoreDirectory`, given by `:app`. `:data:session` never sees a `Context`.
- A file that is corrupt or that cannot be decrypted is replaced by an empty one and reported once. The user is then logged out.

**The token text (Q7).**
- The app does not check the format of a VNDB token (its length, its groups, its alphabet); VNDB is the only judge. The app applies two rules to the text, in this order:
  1. The text is trimmed. A text that is empty after that is refused before any call: the button "Log in" is disabled, and `LogInUseCase` throws `IllegalArgumentException`.
  2. The trimmed text is sent only when `VndbAuth.Token.isSendable` accepts it: it is not empty and every character is between `!` (U+0021) and `~` (U+007E), so visible ASCII without a space. This is `value.isNotEmpty() && value.all { it in '!'..'~' }`.
- A text that the second rule refuses (a space, a line break or a control character in the middle, a character that is not ASCII) gives `NetworkException.Unauthorized`, as a `401` does, without a request and without a report. It is a rule of the transport, because an HTTP header cannot carry such a text safely; it is not a format of the token.

**Reading the token, and the `401` (Q3).**
- `SessionRepository.withToken(block)` is the only function that hands out the stored token. The `session` flow never exposes it.
- A `401` thrown by the block makes the session expired. The account stays shown, the list and the details cache are kept, and the user logs in again.
- Only the `401` of the token that was handed out counts: a late `401` of a replaced token changes nothing.

**Logout and account switch (Q4).**
- Logout is local, is not cancellable, and runs in this order: the list, the details cache, then the token and the rest of the session (`SEC-6`). A failure stops the later steps, and the user is still logged in. The preferences are kept.
- `list_owner_id` records whose list is on the device. A login with another account first clears the list and the details cache. A missing owner counts as another account.
- The owner id is erased with the token at logout.

**The startup.** No reaction is added: `AppViewModel` is unchanged. Creating the Koin graph does no disk access and no Keystore access (`PROD-7`). The stored token is trusted until a request gets a `401`.

**The modules.** Three modules are created: `:domain:session` (pure JVM, `LogInUseCase` and `LogOutUseCase`), `:domain:web` (Android without Compose, `openCustomTab`) and `:feature:login`.

**The tests.** A test of a class that depends on a Repository or a use case of another module mocks that dependency with `declareMock` of `koin-test` in a `@Before` function, and gets the class under test from Koin; mockk creates the mocks (`TEST-12`). Every other double stays a fake, except the static functions of `AndroidKeystore`, which are mocked with `mockkStatic`.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| A cipher written by hand (`javax.crypto` and the Keystore API) around the token only | Rejected by the owner (Q6): `datastore-tink` does it with less code to maintain. The accepted cost is that a file that cannot be decrypted loses the list owner with the token |
| The Tink keyset of the official sample (`AndroidKeysetManager`, a keyset in `SharedPreferences`) | A second file and a second key for no gain here |
| A check of the token format in the app | Rejected by the owner (Q7): a change of the format by VNDB would lock the users out |
| Letting the HTTP client refuse a text that a header cannot carry | The exception of Ktor holds the refused value in its message, and an unknown failure of the client is reported (`SEC-2`) |
| A function `getToken()` in place of `withToken` | Rejected by the owner in the review of the pull request 180: each caller would have to catch the `401`, compare the tokens and expire the session itself |
| Erasing the token first at logout | A process that dies in between would leave the data of an account without the session that owns it |
| Waiting for the Settings hub of lot L6 | Rejected by the owner (Q1): one row is enough for the login |
| Closing the Login screen after a successful login | The user must see the account, the permissions and the warnings (Q2) |
| Checking the stored token with `/authinfo` at startup | The startup never depends on the network (`PROD-7`) |
| A `DataStore<Preferences>` as a Koin type | Any module of the graph could open the file (`ARCH-MOD-12`) |
| Mocks created by a direct call to `mockk()` and given to the constructor | Rejected by the owner in the review of the pull request 181: the unit tests use Koin, through `declareMock` in a `@Before` function |
| An interface in front of each Repository, so that tests use fakes | The Repositories are final classes by the rules of the project, and the use cases depend on them directly |

## Consequences
- Lots L5 and L10 call `withToken` and make no decision about a `401`.
- A Keystore key that is lost logs the user out. The list owner is lost with the file, so the next login clears the list and the details cache, and the next synchronisation fetches the list again.
- The token stays valid on VNDB after a logout, until the user deletes it there: the app makes no request at logout.
- The app gains `datastore-preferences`, `datastore-tink` (which brings `tink-android` and `gson`) and `androidx.browser`, and declares `core-ktx`; the tests gain mockk.
- The rules of `AndroidKeystoreAead` around the key have JVM tests, on a mocked `AndroidKeystore`. The real Keystore is covered by the acceptance criteria on the emulator only.
- Rules changed with this record: `SEC-1`, `SEC-5` and `SEC-6` are amended, `API-OVR-5` and `API-EDIT-2` become Decided, and `TEST-12` is created.
- The open point of ADR 0011 about the `401`, and the open point of ADR 0024 about the details cache at logout, are answered here.
- Documents changed with this record: [security and privacy](../architecture/security-and-privacy.md), [data layer](../architecture/data-layer.md), [modules](../architecture/modules.md), [dependencies](../architecture/dependencies.md), [testing](../process/testing.md), [lots](../process/lots.md), [roadmap](../roadmap.md), [navigation and screens](../product/navigation-and-screens.md), [UI principles](../product/ui-principles.md), [scope](../product/scope.md), [API overview](../api/overview.md), [sync](../api/sync.md), [list editing](../api/list-editing.md), [field sets](../api/field-sets.md).

## Evidence summary
The prototypes were throwaway code on 2026-12-21 and 2026-12-22, with a made-up token and no call to VNDB. Details: [references of lot L4](../specs/L4/references.md#prototypes-and-measurements).
- Measured (JVM): `datastore-preferences` 1.3.0 runs in a pure JVM module. A corrupt file is replaced after one call of the handler, and a later write works. An `edit` can compare the stored token inside its transaction.
- Measured (JVM): with `datastore-tink` 1.3.0 a missing file is read without a call to the `Aead`, five reads in one process decrypt once, and a failing encryption leaves the file unchanged.
- Measured (emulator, indicative, API 26 and API 36, release build with R8 and no keep rule): the value is read back after the store is closed and built again, and the file does not contain the key name. After the Keystore key is deleted, the read gives nothing, the handler is called once, and the next write and read work.
- Measured (JVM): mockk 1.14.13 mocks a final class with an `internal` constructor on JDK 21. JDK 21 prints a harmless warning about a dynamic Java agent.
- Measured (fdroidserver 2.4.6, APK mode): the scanner finds nothing in a debug APK that holds the classes of `datastore-tink`, `tink-android` and `gson` under their own names, nor in the release APK (`QUAL-9`).
- Measured (JVM): `declareMock` with mockk replaces, in the real Koin modules, two Repositories that are final with an `internal` constructor, and a use case. Each test starts with new mocks.
- Not tested: the branch that replaces an invalid Keystore key (a deleted key is a missing key, not an invalid one), and any physical phone.
- Not measured yet: the time of the first session read with the decryption, and of the first Keystore encryption. Step 9 of the lot measures both.

## Open points
- What does the synchronisation do for a token without `listread`, and does the first synchronisation call `/authinfo` again to refresh the stored permissions? Lot L5.
- What does the banner above the list show when the session is expired or has no `listread`? Lot L7.
- How do the editing controls use the stored `listwrite` permission? Lot L10.
