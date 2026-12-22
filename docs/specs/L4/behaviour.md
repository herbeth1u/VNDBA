# Lot L4 - Behaviour
Purpose: state what lot L4 does, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-21

## Behaviour
### What the user sees, in order
1. First launch, nobody is logged in. The app never asks for a login ([navigation and screens](../../product/navigation-and-screens.md#not-logged-in-first-run)). My VN list shows a message with a "Log in" button; Search, Explore and Settings work as before. Settings shows one row, "VNDB account", whose second line says "Not logged in".
2. A tap on "Log in" (My VN list) or on the row (Settings) pushes the Login screen on the stack of the current destination. The top bar reads "VNDB account" and has the up arrow. Back, or the up arrow, returns to the screen that opened it.
3. On the Login screen the user taps "Create a token on VNDB". The page `https://vndb.org/u/tokens` opens in a custom tab ([security](../../architecture/security-and-privacy.md), `SEC-12`). The user creates a token there, with the permissions `listread` and `listwrite`, copies it, and comes back.
4. The user pastes the token in the field "VNDB token". The text is masked. The eye icon at the end of the field unmasks it, and masks it again. The button "Log in" is enabled when the field is not blank: the app does not judge the format of a token, VNDB does.
5. A tap on "Log in" (or on the Done key of the keyboard) checks the token with VNDB (`GET /authinfo`). While it runs the field is disabled and the button reads "Checking…".
6. On success the screen changes in place: it shows "Logged in as {username}", the user id, the two permissions as "Allowed" or "Not allowed", and one warning card for each permission that the token lacks. The field is empty and masked again, and its title is now "Replace the token". The screen does not close: Back returns to where the user came from.
7. On failure the field keeps its text, and the line under the field says what happened ([failure table](#specification)). Nothing was stored.
8. "Log out" opens a dialog. It says what is erased and what is not. "Log out" in the dialog erases the list, the details cache and the token on this device and keeps the preferences; "Cancel" closes the dialog. After a logout the screen is in its first state.
9. A token that VNDB rejects later, during a session (a 401 on a call that carries the token), puts the session in the state "Expired": the account, the list and the details cache stay on the device, My VN list shows "Your token was rejected" with a "Log in again" button, and the Login screen shows a card "Token rejected" above the form, whose title is "Log in again". A successful login with the same account or another one leaves the state "Expired".
10. A session file that cannot be decrypted on the device (the Keystore key is gone) is replaced silently by an empty one: the app is "Not logged in" and the user logs in again. The list stays on the device until that login, which clears it because its owner is no longer known; the next synchronisation fetches it again. One error report is sent, if the telemetry consent allows it.

### Who opens the screen, and how
| From | Action | Result |
|---|---|---|
| My VN list, state "Not logged in" | Button "Log in" | `navigator.navigateOnce(LoginKey)` on the stack of My VN list |
| My VN list, state "Token rejected" | Button "Log in again" | the same |
| Settings | The row "VNDB account" | `navigator.navigateOnce(LoginKey)` on the stack of Settings |
| Login | Up arrow or Back | `navigator.goBack()`: pops `LoginKey` |

`LoginKey` is a key of no top-level destination, so the four destinations and their stacks are unchanged ([navigation and adaptive](../../architecture/navigation-and-adaptive.md), `ARCH-NAV-1`). Two Login entries can exist at once, one on each of two stacks; each has its own ViewModel and both read the same session.

### The Login screen
The screen is a `Scaffold` with `AppTopBar(title = "VNDB account", onBack = onBack)`. The body is one column that scrolls vertically, at most 640 dp wide and centred (`UI-7`), with 16 dp of padding and 16 dp between blocks. The modifier chain of the column is `padding(innerPadding)`, `consumeWindowInsets(innerPadding)`, `imePadding()`, then the width cap and the scroll (`UI-1`). No field takes focus by itself.

The blocks, from top to bottom, and when each is shown:
| Block | Content | Shown when `status` is |
|---|---|---|
| Loading | `LoadingBar()` under the top bar and nothing else | `Loading` |
| Status | `NotConnected`: the title "Not logged in" and its message. `Connected`: "Logged in as {username}" and "User ID: {userId}". `Expired`: a card `errorContainer` with "Token rejected" and its message, then "Logged in as {username}" and "User ID: {userId}" | `NotConnected`, `Connected`, `Expired` |
| Permissions | The heading "Permissions", then two rows: "Read your list" and "Edit your list", each with the value "Allowed" or "Not allowed" from `canReadList` and `canEditList` | `Connected` |
| Warnings | One card `tertiaryContainer` per missing permission, in this order: "Limited access" when `canReadList` is false, then "Read-only mode" when `canEditList` is false | `Connected` |
| Form | The title of the form, the field with its supporting line (which also shows a failure), the button "Log in" and the button "Create a token on VNDB" | `NotConnected`, `Connected`, `Expired` |
| Log out | The button "Log out" (an `OutlinedButton`) | `Connected`, `Expired` |
| Dialog | The confirmation dialog | `operation` is `ConfirmingLogout` or `LoggingOut` |

The title of the form is "Log in" when `status` is `NotConnected`, "Replace the token" when it is `Connected` and "Log in again" when it is `Expired`.

The field is an `OutlinedSecureTextField` on the `TextFieldState` of the ViewModel (`ARCH-STATE-3`): `label = "VNDB token"`, `enabled` only when `operation` is `Idle`, `isError` when `failure` is not null, `textObfuscationMode = TextObfuscationMode.Hidden` when `tokenVisible` is false and `TextObfuscationMode.Visible` when it is true, `keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Done)`, `onKeyboardAction = { onLogIn() }`. While the text is masked, the semantics property `editableText` holds one bullet per character, so that the accessibility services do not read the token (`SEC-2`). The trailing icon is an `IconButton` that calls `onToggleTokenVisible` and is always enabled. It shows `AppIcon.Visibility` with the content description `login_token_show` when `tokenVisible` is false, and `AppIcon.VisibilityOff` with the content description `login_token_hide` when it is true. The supporting line is the failure text when `failure` is not null, else "Paste the token from your VNDB profile, tab “Applications”.".

The button "Log in" is a `Button`, enabled when `canLogIn` is true; its text is "Checking…" when `operation` is `Checking`. The button "Create a token on VNDB" is a `TextButton`, always enabled, and calls `onCreateToken`.

Typography and shape: the status title ("Not logged in", "Logged in as {username}") uses `titleLarge`; the title of a card, the heading "Permissions" and the title of the form use `titleMedium`; every message, "User ID: {userId}", the supporting line and the dialog message use `bodyMedium`. A permission row is a `Row` with the label at the start and the value at the end, both `bodyLarge`. A warning card and the card "Token rejected" are a `Card` whose `Column` has 16 dp of padding and 8 dp between its title and its message, with the colors of its container (`CardDefaults.cardColors(containerColor = errorContainer or tertiaryContainer)` and the matching `on` color for the content). The buttons "Log in", "Create a token on VNDB" and "Log out" fill the width of the column (`Modifier.fillMaxWidth()`).

The dialog is an `AlertDialog` with the title "Log out?" and the message of the string `login_logout_dialog_message`. Its confirm button reads "Log out", or "Logging out…" when `operation` is `LoggingOut`, and is disabled then; its dismiss button reads "Cancel" and is disabled then too. Tapping outside the dialog or the Back key calls `onLogOutDismissed` (no effect while `operation` is `LoggingOut`).

### The Settings hub
`SettingsScreen` is a `Scaffold` with `AppTopBar(title = "Settings")` (no up arrow: Settings is a top-level destination) and, in the body, one clickable `ListItem` in a column at most 640 dp wide and centred: headline "VNDB account", supporting text from the table of [States](#states). A tap calls `onOpenLogin`. The Settings destination holds no other row; the Preferences rows belong to lot L6.

### My VN list before the list exists
`VnListScreen` shows its top bar "My VN list" and, in the body, the content of the table of [States](#states). The list itself, its filters and its banner come with lots L5 and L7.

### The strings of the login feature
All texts are English (`PROD-5`). The file is `feature/login/src/main/res/values/strings.xml`; "…" is the single character U+2026 and the quotes around Applications are U+201C and U+201D.
| Key | Text |
|---|---|
| `login_title` | VNDB account |
| `login_status_not_connected_title` | Not logged in |
| `login_status_not_connected_message` | Log in with your VNDB token to see your list. You can still search and read about visual novels without an account. |
| `login_status_connected` | Logged in as %1$s |
| `login_status_user_id` | User ID: %1$s |
| `login_expired_title` | Token rejected |
| `login_expired_message` | VNDB no longer accepts the saved token. The list on this device is kept. Enter a new token to log in again. |
| `login_permissions_title` | Permissions |
| `login_permission_read` | Read your list |
| `login_permission_edit` | Edit your list |
| `login_permission_allowed` | Allowed |
| `login_permission_denied` | Not allowed |
| `login_warning_read_title` | Limited access |
| `login_warning_read_message` | This token cannot read your list. Create a new token with the permission “listread” and log in with it. |
| `login_warning_write_title` | Read-only mode |
| `login_warning_write_message` | This token cannot change your list, so editing is turned off. To edit your list, create a new token with the permission “listwrite” and log in with it. |
| `login_form_title_not_connected` | Log in |
| `login_form_title_connected` | Replace the token |
| `login_form_title_expired` | Log in again |
| `login_token_label` | VNDB token |
| `login_token_hint` | Paste the token from your VNDB profile, tab “Applications”. |
| `login_token_show` | Show the token |
| `login_token_hide` | Hide the token |
| `login_button_log_in` | Log in |
| `login_button_checking` | Checking… |
| `login_button_create_token` | Create a token on VNDB |
| `login_button_log_out` | Log out |
| `login_logout_dialog_title` | Log out? |
| `login_logout_dialog_message` | This erases the token and your list from this device. Your preferences stay. The token stays valid on VNDB until you delete it in your VNDB profile, tab “Applications”. |
| `login_logout_dialog_confirm` | Log out |
| `login_logout_dialog_working` | Logging out… |
| `login_logout_dialog_cancel` | Cancel |
| `login_failure_rejected` | VNDB did not accept this token. Check that you copied all of it. |
| `login_failure_offline` | No connection. Check your network and try again. |
| `login_failure_rate_limited` | VNDB is limiting requests. Try again in a moment. |
| `login_failure_server` | VNDB has a problem. Try again later. |
| `login_failure_unexpected` | Something went wrong. Try again. |
| `login_failure_log_out` | Could not log out. Try again. |

The strings added to the other features:
| File | Key | Text |
|---|---|---|
| `feature/settings/src/main/res/values/strings.xml` | `settings_account_title` | VNDB account |
| | `settings_account_not_connected` | Not logged in |
| | `settings_account_connected` | Logged in as %1$s |
| | `settings_account_limited` | Logged in as %1$s, limited access |
| | `settings_account_expired` | Token rejected, log in again |
| `feature/vnlist/src/main/res/values/strings.xml` | `vnlist_not_connected_title` | You are not logged in |
| | `vnlist_not_connected_message` | Log in with your VNDB token to see your list here. Searching and reading about visual novels works without an account. |
| | `vnlist_log_in` | Log in |
| | `vnlist_rejected_title` | Your token was rejected |
| | `vnlist_rejected_message` | VNDB no longer accepts the saved token. Log in again to keep your list up to date. |
| | `vnlist_log_in_again` | Log in again |

The keys `settings_empty_title` and `settings_empty_message` are deleted. `settings_title`, `vnlist_title`, `vnlist_empty_title`, `vnlist_empty_message` and `vnlist_detail_placeholder_title` are unchanged.

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| Characters that can be sent | `!` to `~` | ASCII characters | what the `Authorization` header can carry; not a format of the token | `VndbAuth.Token.isSendable` |
| `SESSION_FILE_NAME` | `session.preferences_pb` | file name | the DataStore file of the session | constant in `SessionDataStoreFactory.kt` |
| Directory | `<filesDir>/datastore` | path | where `AndroidAppInfo.dataStoreDirectory` points | `AndroidAppInfo.kt` |
| Preference keys | `token`, `user_id`, `username`, `permissions`, `expired`, `list_owner_id` | key names | the six keys of the file | `SessionPreferenceKeys` |
| Permission names | `listread`, `listwrite` | API names | the two permissions that the app reads | `SessionRepository` |
| `AndroidKeystoreAead.KEY_ALIAS` | `vndba_session_key` | alias | the Keystore key of the session file (AES-256 in GCM mode, made by `AndroidKeystore.generateNewAes256GcmKey`) | constant in `AndroidKeystoreAead.kt` |
| Associated data | the bytes of `SESSION_FILE_NAME` | bytes | binds the encrypted content to this file | `createSessionDataStore` |
| `TOKEN_PAGE_URL` | `https://vndb.org/u/tokens` | URL | the page that creates a token | constant in `LoginRoute.kt`, until [telemetry lot T5](../../telemetry/lot-5.md#open-points) moves it to the remote configuration |
| Stop timeout of `stateIn` | 5000 | ms | `SharingStarted.WhileSubscribed(5_000)` of the three ViewModels (`AppViewModel` uses the same value) | each ViewModel file |
| Content width cap | 640 | dp | Login and Settings content (`UI-7`) | each Screen file |
| Block padding and spacing | 16 and 16 | dp | padding of the Login column and gap between its blocks | `LoginScreen.kt` |

No preference and no remote configuration key is added by this lot.

## States
| State | Behaviour |
|---|---|
| Loading | Until the first value of `SessionRepository.session` (a DataStore read, 104 ms with a value and 36 ms without a file on API 36, 22 to 53 ms on API 26, emulator, indicative, from [preferences](../../product/preferences.md), measured without encryption; M1 of [tests](tests.md#measurements) measures it with the decryption): Login shows `LoadingBar()` under its top bar; Settings shows the row "VNDB account" with no second line; My VN list shows `LoadingBar()` under its top bar. While `operation` is `Checking`, the field is disabled and the button reads "Checking…". |
| Empty | Login: not applicable, the screen has no list; the state of a user who is not logged in is the first-run state below. My VN list: for a connected user, the placeholder of lot L1 ("Your list is empty") until lot L7. |
| Error | A failed login shows the failure text under the field ([failure table](#specification)); a failed logout shows "Could not log out. Try again." in the same place. The state "Expired" is shown by the card "Token rejected" on Login and by the state "Token rejected" on My VN list. Nothing is a snackbar. |
| Offline | A login attempt without a connection fails with "No connection. Check your network and try again." and stores nothing. Everything else works without a connection: the screens read the stored session, and a logout is local. |
| Read-only | A connected token without `listwrite` is accepted. Login shows the card "Read-only mode" and the row "Edit your list: Not allowed". The flag `Permissions.listWrite` is what lot L10 reads to disable every edit control ([security](../../architecture/security-and-privacy.md), `SEC-5`). |
| First run | Nobody is logged in: nothing is forced. My VN list shows "You are not logged in" with the button "Log in"; Settings shows "Not logged in". No dialog, no redirect. |

### Account row of Settings
| Session | `AccountRowStatus` | `username` | Second line of the row |
|---|---|---|---|
| Before the first value | `Loading` | empty | none |
| `NotConnected` | `NotConnected` | empty | Not logged in |
| `Connected`, `listRead` and `listWrite` true | `Connected` | the username | Logged in as {username} |
| `Connected`, `listRead` or `listWrite` false | `LimitedAccess` | the username | Logged in as {username}, limited access |
| `Expired` | `Expired` | the username | Token rejected, log in again |

### My VN list
| Session | `VnListUiState` | Body |
|---|---|---|
| Before the first value | `Loading` | `LoadingBar()` under the top bar |
| `NotConnected` | `NotConnected` | `EmptyState(title = "You are not logged in", message = the vnlist_not_connected_message text, icon = AppIcon.MyVnList, action = StateAction("Log in", onOpenLogin))` |
| `Expired` | `TokenRejected` | `ErrorState(title = "Your token was rejected", message = the vnlist_rejected_message text, action = StateAction("Log in again", onOpenLogin))` |
| `Connected` | `Empty` | the `EmptyState` of lot L1, unchanged |

### The status of the Login screen
| Session | `LoginStatus` | `username`, `userId` | `canReadList`, `canEditList` |
|---|---|---|---|
| Before the first value | `Loading` | empty | false, false |
| `NotConnected` | `NotConnected` | empty | false, false |
| `Connected(account)` | `Connected` | those of `account` | `account.permissions.listRead`, `account.permissions.listWrite` |
| `Expired(account)` | `Expired` | those of `account` | the same |

## Data and API
The lot makes one kind of request: `GET /authinfo` with the header `Authorization: Token <token>`, through `SessionRepository.fetchAuthInfo` of lot L2 ([API overview](../../api/overview.md), [client rules](../../api/client-rules.md)). One attempt makes one request, with no retry. The response gives `id`, `username` and `permissions`; an invalid token gives 401, which the client turns into `NetworkException.Unauthorized`. The token is never in a URL, a log, a message or a report (`SEC-2`, `API-CLI-12`). Permissions are read from this response and from nowhere else (`SEC-5`): the app does not guess them from other calls. Private labels need `listread` ([sync](../../api/sync.md)); what the synchronisation does without it is lot L5.

What each event keeps and erases:
| Event | Local list | Details cache | Token, account, permissions | `list_owner_id` | Preferences |
|---|---|---|---|---|---|
| Login, stored owner equals the new id | kept | kept | replaced, `expired` false | the new id | untouched |
| Login, stored owner differs or is absent | cleared, then the cache cleared | cleared | replaced, `expired` false | the new id | untouched |
| Logout | cleared | cleared | removed | removed | untouched |
| 401 in `withToken` (token unchanged since it was handed out) | kept | kept | kept, `expired` true | kept | untouched |
| File that is corrupted or cannot be decrypted | kept | kept | removed (the file is replaced) | removed | untouched |

Migration: there is no data of an earlier version (5.0.0 is a rewrite). The file `session.preferences_pb` does not exist before the first login; a missing file reads as "Not logged in".

The file is excluded from backups and from device transfer by the extraction rules of `:app`, which exclude everything (`SEC-4`, `allowBackup="false"`); the Keystore key would not follow a backup in any case.

## Specification
### Text of the token
1. `canLogIn` is `token.isNotBlank() && operation == Idle`. The length and the alphabet are not checked (Q7).
2. `LogInUseCase` trims the text with `String.trim()`, so a space or a line break copied before or after the token is harmless.
3. A space or a line break in the middle stays in the text. `isNotBlank` does not see it, and an HTTP header cannot carry it: `SessionRemoteDataSource.fetchAuthInfo` then throws `NetworkException.Unauthorized` without a request, so the user reads "VNDB did not accept this token. Check that you copied all of it." and nothing is reported. The same holds for a control character and for a character that is not ASCII.

### Login
```
LoginViewModel.onLogIn():
    if token.value.isBlank(): return                                     // the button is disabled; the Done key calls this too
    if not operation.compareAndSet(Idle, Checking): return               // one operation at a time
    failure.update { null }
    launch(exceptionHandler + dispatchers.io) {
        try {
            logIn(token.value)
            token.update { "" }
            tokenVisible.update { false }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure.update { failureOf(e) }                              // table below
            if (e !is ExpectedFailure) errorReporter.capture(e)
        } finally {
            operation.update { Idle }
        }
    }

LogInUseCase(rawToken):
    token = rawToken.trim()
    require(token.isNotEmpty())                                          // the message does not hold the text
    authInfo = sessionRepository.fetchAuthInfo(token)                    // throws: nothing was written
    withContext(NonCancellable) {
        if (sessionRepository.listOwnerId() != authInfo.id) {            // null differs
            vnListRepository.clearList()
            vnDetailsRepository.clearDetailsCache()
        }
        sessionRepository.saveSession(token, authInfo)
    }
    return Account(authInfo.id, authInfo.username, Permissions(listread in authInfo.permissions, listwrite in authInfo.permissions))
```
The permissions of the returned `Account` are those that `SessionRepository` stores (guarantee 3 of block 4). The token that is sent and stored is the trimmed text; the field text is not changed while the request runs.

### Failures of the login and of the logout
| Exception thrown | `LoginFailure` | Reported |
|---|---|---|
| `NetworkException.Unauthorized` (also a token that a header cannot carry) | `Rejected` | no |
| `NetworkException.Offline` | `Offline` | no |
| `NetworkException.RateLimited` | `RateLimited` | no |
| `NetworkException.Server` | `Server` | no |
| `NetworkException.Malformed`, `NetworkException.Unknown` | `Unexpected` | `errorReporter.capture(e)`; the client already reported it, and `AppErrorReporter` ignores an instance that it has already captured (`ARCH-STATE-20`) |
| `GeneralSecurityException`, `IOException`, `IllegalArgumentException` and any other `Exception` | `Unexpected` | `errorReporter.capture(e)` |
| Any exception of `LogOutUseCase` | `LogOutFailed` | `errorReporter.capture(e)` unless it is an `ExpectedFailure` |
| `CancellationException` | none, rethrown | no |

### Logout
```
LoginViewModel.onLogOutRequested():
    if uiState.value.status !in {Connected, Expired}: return
    operation.compareAndSet(Idle, ConfirmingLogout)

LoginViewModel.onLogOutDismissed():
    operation.compareAndSet(ConfirmingLogout, Idle)

LoginViewModel.onLogOutConfirmed():
    if not operation.compareAndSet(ConfirmingLogout, LoggingOut): return
    failure.update { null }
    launch(exceptionHandler + dispatchers.io) {
        try { logOut() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { failure.update { LogOutFailed }; if (e !is ExpectedFailure) errorReporter.capture(e) }
        finally { operation.update { Idle } }
    }

LogOutUseCase():
    withContext(NonCancellable) {
        vnListRepository.clearList()
        vnDetailsRepository.clearDetailsCache()
        sessionRepository.clearSession()                                 // the token goes last
    }
```
Order: the data goes before the token. If the process dies between two steps, the session is still stored, the screen still offers "Log out", and the user repeats it; the token is never erased while another account's data could be left behind (the owner id goes with the token).

Other ViewModel functions:
```
when the text of token changes: failure.update { null }                  // collected in the ViewModel with snapshotFlow
onToggleTokenVisible(): tokenVisible.update { !it }
```
The field edits `token` itself, and it is disabled while an operation runs. `onLogIn` reads the text once, before it starts the operation. After a successful login the ViewModel clears the text and the undo history of the field, on the main thread: without the second, Ctrl+Z brings the token back.

### Reading the session: `withToken`
```
SessionRepository.withToken(block):                                      // withContext(dispatchers.io)
    stored = store.stored.first() ?: throw SessionException.NotConnected()   // also after a file that cannot be decrypted
    if stored.expired: throw SessionException.Expired()
    try { return block(stored.token) }
    catch (e: NetworkException.Unauthorized) {
        store.markExpired(ifToken = stored.token)                        // only if the stored token is still this one
        throw e                                                          // the same instance
    }
```
No later lot reads the token any other way. L4 itself calls `withToken` in no screen: lots L5 (synchronisation) and L10 (editing) do, and they catch no `SessionException`: it is an `ExpectedFailure` that they turn into UI state ([state and ViewModels](../../architecture/state-and-viewmodels.md), `ARCH-STATE-20`).

### The session flow
```
SessionRepository.session = store.stored
    .map { stored -> stored?.toSession() ?: NotConnected }
    .distinctUntilChanged()
    .flowOn(dispatchers.io)

StoredSession.toSession():
    account = Account(userId, username, Permissions("listread" in permissions, "listwrite" in permissions))
    return if (expired) Expired(account) else Connected(account)
```
The flow drops the token while it maps, so no screen receives it. The file is encrypted as a whole, so the first read of a stored session uses the Keystore; DataStore then keeps the decrypted preferences in memory, and later reads do not decrypt the file again. When no file exists, the Keystore is first used at the first login.

### The token and the memory
The token exists in clear in the memory of the process only, in four places: the text (and the undo history) of `LoginViewModel.token` until a login succeeds, the argument of one call of `fetchAuthInfo`, the preferences that DataStore keeps in memory (and the `internal` `StoredSession` that is read from them), and the argument of `block` in `withToken`. It is never in a `SavedStateHandle`, a `UiState`, an exception message, a log line, a report or a file (`SEC-2`). The app does not block password managers on the field: if the user accepts, theirs may fill or keep the token ([ADR 0026](../../decisions/0026-text-field-state-in-the-view-model.md)). The keyboard type `KeyboardType.Password` keeps the keyboard from learning the text.

### Startup
Nothing of L4 runs at startup. `AppViewModel` does not read the session and no reaction is added to it (ADR 0020). A screen reads the session when it is shown, and creating the Koin graph does no disk access. The stored token is trusted until VNDB rejects it ([field sets](../../api/field-sets.md)): L4 calls `/authinfo` at login only, and a 401 during a session calls nothing, it marks the session as expired. Whether lot L5 calls `/authinfo` again is the first open point of the [README](README.md#open-points).
