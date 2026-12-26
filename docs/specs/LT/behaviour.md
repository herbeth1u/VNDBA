# Lot LT - Behaviour
Purpose: state what the lot does, with every value, order and bound the implementation needs.
Status: draft, last reviewed 2026-12-26

## Behaviour

### The first launch
1. The splash stays until the session and the preferences, which hold the consent, are read from their files.
2. The consent is `Unknown`: the Welcome screen is shown in place of the four destinations. It has no bottom bar, no rail and no back stack.
3. "Accept" stores `Granted`, "Decline" stores `Denied`. The app shows the four destinations when the stored value changes, with My VN list selected.
4. Back leaves the app and stores nothing: the Welcome screen is shown at the next start.
5. At a later start, a stored choice shows the four destinations directly.

### The Welcome screen
The rendering to reach. The images come from a Compose prototype with the theme of the app and the fixed colours (`dynamicColor = false`). When an image and the text differ, the text wins.

| Light | Dark | Font scale 2, 320x640 dp |
|---|---|---|
| ![Welcome screen, light](images/welcome-light.png) | ![Welcome screen, dark](images/welcome-dark.png) | ![Welcome screen, large font](images/welcome-large-font.png) |

A `Scaffold` whose `bottomBar` holds the two buttons, whose `snackbarHost` shows the message, and whose content is one column that scrolls, centred, 640 dp wide at most, with 24 dp of padding on the four sides and 16 dp between two blocks. The Scaffold applies the insets of the system bars and of the display cutout. The blocks, in order:

| Block | Content | Style |
|---|---|---|
| Icon | `iconBackground` then `iconForeground`, each at `requiredSize(108.dp)`, in a centred `Box` of 72 dp clipped to `CircleShape`. No content description | - |
| Title | `welcome_title`, centred, `heading()` semantics | `headlineMedium` |
| Subtitle | `welcome_subtitle`, centred | `bodyLarge`, colour `onSurfaceVariant` |
| Features | `welcome_feature_offline`, `welcome_feature_search`, `welcome_feature_edit`, one `Text` each, 4 dp apart | `bodyLarge` |
| Question | `welcome_consent_title`, `heading()` semantics | `titleLarge` |
| Explanation | `welcome_consent_message` | `bodyMedium` |
| Sent | `welcome_consent_sent` | `bodyMedium` |
| Never sent | `welcome_consent_never_sent` | `bodyMedium` |
| Recipient | `welcome_consent_recipient` | `bodyMedium` |
| Change | `welcome_consent_change` | `bodyMedium` |
| Link | `TextButton` with `welcome_privacy_policy` and `contentPadding = PaddingValues(vertical = 8.dp)`, so that its text starts where the blocks above start | - |

The bottom bar is a `Surface` that holds a `Row`, centred, 640 dp wide at most, with the padding of `WindowInsets.safeDrawing` on the bottom and on the two sides, then 24 dp horizontally and 16 dp vertically, and 16 dp between the buttons. Both buttons are a `FilledTonalButton` with `Modifier.weight(1f)`: "Decline" at the start, "Accept" at the end. Both are enabled when `canChoose` is true. Their label is one line in the style `labelLarge` that shrinks to fit, as the labels of L6: `maxLines = 1` and `TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp)`. Without it, "Decline" and "Accept" break in the middle of the word at the font scale 2.

`feature/welcome/src/main/res/values/strings.xml`:

| Key | Text |
|---|---|
| `welcome_title` | Welcome to VNDBA |
| `welcome_subtitle` | An unofficial app for VNDB.org |
| `welcome_feature_offline` | • Your list, available offline |
| `welcome_feature_search` | • Search and discover visual novels |
| `welcome_feature_edit` | • Edit your list once you are logged in |
| `welcome_consent_title` | Help fix crashes? |
| `welcome_consent_message` | VNDBA can send crash and error reports. Nothing is sent unless you accept, and the app works the same if you decline. |
| `welcome_consent_sent` | Sent: app and Android versions, device model, language, a random identifier and the technical trace. The error message is filtered but can still contain a search term or a part of an answer from VNDB. |
| `welcome_consent_never_sent` | Never sent: your VNDB token, your account, your list, or how you use the app. |
| `welcome_consent_recipient` | Reports go to a crash reporting tool, on servers in the EU. Your IP address is not stored. |
| `welcome_consent_change` | You can change this at any time in Settings, Preferences. |
| `welcome_privacy_policy` | Privacy policy |
| `welcome_decline` | Decline |
| `welcome_accept` | Accept |
| `welcome_save_failed` | Your choice could not be saved |

The link opens `uiState.privacyPolicyUrl` with `Context.openCustomTab` in `WelcomeRoute`. The Welcome screen stays behind it.

`WelcomeScreen.kt` has four previews, each on a phone: `WelcomeScreenPreview` with `@PreviewLightDark` (two), `WelcomeScreenLargeFont` with `fontScale = 2f`, and `WelcomeScreenSaving` with `canChoose = false`. The previews use `android.R.drawable.ic_menu_gallery` for both icons.

### The Preferences screen
A sixth section, after "My VN list". The images show the end of the screen, with the switch on.

| Light | Dark |
|---|---|
| ![Section Privacy, light](images/preferences-privacy-light.png) | ![Section Privacy, dark](images/preferences-privacy-dark.png) |

Its rows, in order:

| Row | Control | Texts |
|---|---|---|
| Section title | `PreferenceSection` | `preferences_section_privacy`: "Privacy" |
| Switch | `SwitchPreference`, checked when the stored consent is `Granted` | `preferences_crash_reports`: "Send crash reports". `preferences_crash_reports_description`: "Sends the app and Android versions, the device model, the language, a random identifier and the technical trace to a crash reporting tool when an error happens" |
| Link | `LinkPreference`: a `ListItem` with `onClick`, whose whole row is the target, with the role `Button` | `preferences_privacy_policy`: "Privacy policy". `preferences_privacy_policy_description`: "Opens a web page" |

The switch stores `Granted` or `Denied` at once, through the same queue of writes as the other rows. A failed write leaves the switch where it was and shows "The change could not be saved". No dialog, no progress indicator: the stop of PostHog runs behind the screen.

### The privacy policy
The page is a static HTML file, without script, cookie, font or image. `.github/workflows/pages.yml` publishes the folder `site` when a push to `v5` changes `site/**` or the workflow, and on request (`workflow_dispatch`). The address `https://herbeth1u.github.io/VNDBA/`, without `privacy/`, answers 404: accepted.

### Reports
| Situation | What happens |
|---|---|
| Crash, consent `Granted`, PostHog started | One fatal event is written to disk, the previous crash handler runs, and the event is sent at once or at the next start |
| Crash before PostHog has started | Not captured. Accepted: the start is never blocked (`PROD-7`) |
| `ErrorReporter.capture`, release build, `Granted` | One non-fatal event, masked, within the limit of the process |
| The same in a debug build | A line in the local log, no event |
| Any error with another consent | Nothing |

### The text of the page
`site/privacy/index.html`, in full:
```html
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="color-scheme" content="light dark">
  <title>VNDBA privacy policy</title>
  <style>
    body { font-family: system-ui, sans-serif; line-height: 1.5; max-width: 42rem; margin: 0 auto; padding: 1rem; }
  </style>
</head>
<body>
  <h1>VNDBA privacy policy</h1>
  <p>Version 1, 26 December 2026. It applies to VNDBA 5.0.0 and later.</p>
  <p>VNDBA is a free and open source Android app for VNDB.org. It is not affiliated with VNDB. It has no advertising and no usage statistics.</p>

  <h2>What stays on your device</h2>
  <ul>
    <li>Your VNDB token, encrypted. It is never part of a backup.</li>
    <li>A copy of your VNDB list and of the pages that you open.</li>
    <li>Your preferences and your choice about crash reports.</li>
    <li>A random identifier, used only for the reports described below.</li>
  </ul>
  <p>Logging out erases the token and the copy of your list. Uninstalling the app erases everything.</p>

  <h2>What the app sends to VNDB</h2>
  <p>To show your list, to search and to edit your list, the app talks to VNDB.org. It sends your token with the requests that need it. VNDB has its own <a href="https://vndb.org/d17">privacy policy</a>.</p>

  <h2>Crash and error reports</h2>
  <p>The app asks for your consent the first time it starts. Without it, nothing in this section happens, and the app works the same.</p>
  <p>With your consent, the app sends a report to PostHog when it crashes or meets an unexpected error. A report contains:</p>
  <ul>
    <li>the version of the app and of Android, the device model and the language of the device;</li>
    <li>the technical trace of the error, and its message. The message is filtered to remove addresses, tokens and identifiers, but it can still contain a search term or a part of an answer from VNDB;</li>
    <li>the date and time, the random identifier of this installation, and a random session identifier.</li>
  </ul>
  <p>At each start the app also asks PostHog for its settings. This request contains the random identifier and the time zone of the device.</p>
  <p>The app never sends your VNDB token, your VNDB account, your list, or how you use the app.</p>

  <h2>Who receives the reports</h2>
  <p>PostHog stores them on servers in the European Union. The app contacts two addresses: <code>eu.i.posthog.com</code> and <code>eu-assets.i.posthog.com</code>. PostHog sees your IP address when it receives a request, as any server does, and does not store it with the reports. The reports are kept for one year. They are used only to fix the app, and are not sold or shared.</p>

  <h2>Changing your mind</h2>
  <p>Open Settings, then Preferences, and turn off "Send crash reports". The app sends the reports that are waiting, for three seconds at most, erases the others and stops contacting PostHog. The random identifier stays on your device and is not used any more.</p>

  <h2>Your rights</h2>
  <p>The legal basis is your consent. You can ask for access to your data or for its deletion, and you can complain to the data protection authority of your country. A report does not say who you are, so we may not be able to find yours.</p>

  <h2>Contact and changes</h2>
  <p>Write to <a href="mailto:vndba.app@gmail.com">vndba.app@gmail.com</a>. This page is the current version. Its earlier versions are in the <a href="https://github.com/herbeth1u/VNDBA/commits/v5/site/privacy/index.html">history of the source code</a>.</p>
</body>
</html>
```
The date is the one of the pull request that publishes the page. The version starts at 1 and goes up by one at each change of meaning.

## Parameters
| Name | Default | Unit | Meaning | Where configured |
|---|---|---|---|---|
| `telemetry.error_sample_rate` | 1.0 | share | Non-fatal errors that are kept | remote key |
| `telemetry.max_message_chars` | 300 | characters | Longest masked message | remote key |
| `telemetry.max_errors_per_process` | 20 | events | Non-fatal events per process | remote key |
| `min_supported_app_version` | none | - | Oldest version that is supported. No consumer | remote key |
| `privacy_policy_url` | `https://herbeth1u.github.io/VNDBA/privacy/` | - | The page that the two links open | remote key |
| `vndb_token_page_url` | `https://vndb.org/u/tokens` | - | The page that creates a VNDB token | remote key |
| `genres` | the 43 names of [preferences](../../product/preferences.md#remote-configuration) | - | The tags that are genres. No consumer before L9 | remote key |
| `vndb_list_fresh_seconds` | 300 | s | Age from which an automatic synchronisation is due | remote key |
| `vndb_list_full_read_seconds` | 86,400 | s | Age from which a full read is due | remote key |
| the thirteen `vndb_*` keys of the client | the values of `VndbClientDefaults` | - | [The flags](#the-flags) | remote key |
| `drainTimeout` | 3 | s | Longest wait for the queue at a refusal | constant, `PostHogOptions` |
| `POLL_INTERVAL` | 25 | ms | Between two looks at the queue, and between two deletions | constant, `PostHogAnalytics.kt` |
| `MAX_DELETE_ATTEMPTS` | 40 | attempts | Deletions of the queue folder | constant, `PostHogAnalytics.kt` |
| `SETTINGS_TIMEOUT` | 1 | s | Longest read of the settings by `PhBeforeSend` | constant, `PhBeforeSend.kt` |
| `FLAGS_TIMEOUT` | 20 | s | Longest wait for the answer of the flags | constant, `PostHogFeatureFlagReader.kt` |
| `host` | `https://eu.i.posthog.com` | - | Where PostHog receives | constant, `PostHogOptions` |
| `POSTHOG_TOKEN` | the production token | - | The PostHog project | `app/build.gradle.kts` |

The parameters that stay constants (`SPEC-16`):
- `drainTimeout`: the privacy page promises "three seconds at most", and the value is needed when the consent is gone.
- `POLL_INTERVAL`, `MAX_DELETE_ATTEMPTS`, `SETTINGS_TIMEOUT`, `FLAGS_TIMEOUT`: technical guards around a library, with no visible effect. A wrong remote value could keep a report after a refusal.
- `host` and `POSTHOG_TOKEN`: they are needed to read the remote configuration.

## States
| State | Behaviour |
|---|---|
| Loading | Welcome: the splash covers it. Preferences: the loading bar of L6, until the preferences and the remote configuration are read from their files |
| Empty | Not applicable: no list |
| Error | A choice that cannot be saved shows the snackbar, and the two buttons are enabled again. A preferences file that cannot be read gives `Unknown`: the Welcome screen is shown again |
| Offline | The choice works. PostHog keeps the reports on disk. The stored remote values or the defaults apply. The custom tab shows the error page of the browser |
| Read-only | Not applicable: nothing here is written to VNDB |
| First run | The Welcome screen, whether or not a session exists |

## Data and API
Nothing changes in the requests to VNDB. The files are in `AppInfo.dataStoreDirectory`, are not encrypted, and hold no secret. The last two are new:

| File | Keys |
|---|---|
| `preferences.preferences_pb` (L6) | one more key, `crash_reports` (text): `unknown`, `granted` or `denied`. Absent is `Unknown` |
| `telemetry.preferences_pb` | `anonymous_id` (text): a random UUID in its canonical form of 36 characters |
| `config.preferences_pb` | one key per flag, whose name is the key of the flag |

The queue of PostHog is in `<noBackupDirectory>/ph-queue`, one file `*.event` per event, in a sub-folder that the library names.

### The requests to PostHog
Only after a consent.

| Request | When | Host |
|---|---|---|
| `GET /array/<token>/config` | At each start of PostHog | `eu-assets.i.posthog.com` |
| `POST /i/v1/analytics/events`, not compressed, `Authorization: Bearer <token>` | When events are in the queue | `eu.i.posthog.com` |
| `POST /flags/?v=2` | Once per process, after the start | `eu.i.posthog.com` |

### Failures of the files
| Case | Behaviour |
|---|---|
| One of the three files is corrupted | It is replaced by an empty file and the corruption is given to `ErrorReporter`, as in L6. For the preferences, the choice is lost with the file: this report is not sent, and the Welcome screen is shown again |
| A read throws an `IOException` | `Unknown`, a random identifier for this call only, or the defaults. **It is not reported**: the report would read the same file and fail again, without end |
| A write throws an `IOException` | The consent: the snackbar. The remote configuration: the exception handler of `AppViewModel` reports it. The identifier: the random one is used for this call |

## Specification

### The choice of the screen in AppViewModel
```kotlin
private val screen: Flow<AppScreen> =
    preferencesRepository.preferences
        .map { it.crashReports }
        .distinctUntilChanged()
        .onEachReporting(errorReporter) { consent ->
            if (consent != Consent.Unknown) {
                viewModelScope.launch(exceptionHandler + dispatchers.io) { updateTracking(consent == Consent.Granted) }
            }
        }.map { if (it == Consent.Unknown) AppScreen.Welcome else AppScreen.Main }
```
1. The effect only starts the work, so the splash waits for the file and never for PostHog (`ARCH-STATE-17`). `distinctUntilChanged` is needed: without it, a change of any other preference dispatches the consent again.
2. `Unknown` calls nothing.
3. Two launches can run in any order. This is safe: `reload()` ignores the value that it was launched for, reads the stored consent itself, and one call runs at a time. The call launched for the last write runs after this write, and so does every call that runs after it, so the last call always applies the last choice.
4. The reaction runs again when the UI collects again after more than 5 seconds in the background. Every call below is idempotent.
5. `AppRoute` shows `WelcomeRoute(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground, modifier)` for `AppScreen.Welcome`.

### UpdateTrackingWithConsentUseCase
```
invoke(enabled):
    errorReporter.reload()
    if enabled: remoteConfigRepository.refresh()
```

### The choice in WelcomeViewModel
1. `uiState` combines the `privacyPolicyUrl` of `remoteConfigRepository.config`, the private flow `saving` and the private flow `message`. Its first value is `WelcomeUiState(RemoteConfig.Default.privacyPolicyUrl, canChoose = true, message = null)`. `canChoose` is `!saving`.
2. `onAccept` and `onDecline` call `choose(Granted)` and `choose(Denied)`:
```
choose(consent):
    if not saving.compareAndSet(false, true): return
    launch on viewModelScope with exceptionHandler + dispatchers.io:
        try: withContext(NonCancellable) { preferencesRepository.setCrashReports(consent) }
        catch CancellationException: rethrow
        catch Exception e: message = SaveFailed; errorReporter.capture(e)
        finally: saving = false
```
3. The first of two quick taps wins, because the second finds `saving` at true.

### The stored identifier
```
anonymousId():
    stored = first value of the file, or null on an IOException
    if stored is a text that UUID.fromString accepts: return stored
    new = UUID.randomUUID().toString()
    in one edit: keep the valid value that is there now, or else write new; return the value that the file holds
    on an IOException: return new
```
The edit reads the value again, so two calls at the same time give the same identifier. A refusal does not erase it.

### Start and stop of PostHog
`PostHogAnalytics` holds a `Mutex`, one `PhThrottle` for the whole process, and `running: Boolean`, false when PostHog is stopped.
```
reload():
    withContext(dispatchers.io):
        mutex.withLock:
            if settings.isConsentGranted(): start() else stop()

start():
    if running: return
    id = UUID.fromString(settings.anonymousId())
    PostHog.setup(config(id))
    PostHog.flush()
    running = true

stop():
    wasRunning = running
    try:
        if wasRunning:
            until drainTimeout is over:
                PostHog.flush()
                wait POLL_INTERVAL
                if the queue is empty: leave the loop
    finally, in withContext(NonCancellable):
        if wasRunning:
            running = false
            PostHog.optOut()
            PostHog.close()
        deleteQueue()
```
1. The queue is empty when `ph-queue` does not exist or holds no file whose name ends with `.event`, sub-folders included. `flush()` is called again before each look, because PostHog ignores a flush while another one runs: an event written after that one would wait for the timer of the library, 30 s. The first look comes after one `POLL_INTERVAL`, because PostHog writes an event on its own thread. An error captured just before the refusal, and still not written at that look, is not sent: accepted (owner, 2026-12-26). No file of it is left.
2. `flush()` right after `setup` sends the crash that the previous process left on disk.
3. A request that was already waiting can still leave 24 to 78 ms after the opt-out. It is accepted, and nothing is done against it: it is not a violation of the choice of the user (owner, Q17).
4. A cancellation during the wait still runs the `finally` block, then goes on to the caller. Nothing suspends between `setup` and `running = true`, so a start is never left half done.
5. `deleteQueue` deletes the folder recursively, and tries again every `POLL_INTERVAL` while the folder exists, `MAX_DELETE_ATTEMPTS` times at most. If an `.event` file is still there, it throws `IllegalStateException("The telemetry queue was not deleted")`. The handler of `AppViewModel` reports it, and nothing is sent since the consent is refused. The next start with a refusal deletes the folder.
6. A refusal at the start of the app runs `stop()` with nothing running: only `deleteQueue` runs.
7. After a new consent in the same process, `start()` starts PostHog again.
8. The shared instance (`com.posthog.PostHog`, its companion) is used, never `PostHog.with`: each other instance keeps its threads.

### The configuration of PostHog
`PostHogConfig(options.token, options.host)` with exactly these members set:

| Member | Value |
|---|---|
| `httpClient` | `httpClient.value` |
| `storagePrefix` | the absolute path of `<noBackupDirectory>/ph-queue` |
| `context` | `PhContext(appInfo)` |
| `getAnonymousId` | `{ id }` |
| `releaseIdentifier` | `appInfo.releaseIdentifier` |
| `errorTrackingConfig.autoCapture` | `!appInfo.isDebug` |
| `errorTrackingConfig.inAppIncludes` | gets `"org.vndba"`, given as `appInfo.packageName.substringBeforeLast('.')` |
| `persistOptOut` | false: with true, a new consent in the same process captures nothing ([P2](references.md#p2-the-stop)) |
| `setDefaultPersonProperties` | false |
| `preloadFeatureFlags` | false |
| `sendFeatureFlagEvent` | false |
| `surveys` | false |
| `disableGeoIp` | true |
| `personProfiles` | `PersonProfiles.IDENTIFIED_ONLY` |
| `addBeforeSend` | `PhBeforeSend(settings.value, throttle)` |

Everything else keeps the default of the library. `cachePreferences` is not set, so the library keeps its own state in memory. `identify`, `screen`, `capture`, `group` and `alias` are never called.

`PhContext` gives `$app_version` (`versionName`), `$os_version` and `$device_model` in `getStaticContext`, `$locale` (`Locale.getDefault().toLanguageTag()`, read at each event) in `getDynamicContext`, and an empty map in `getSdkInfo`.

### Capture
```
capture(throwable):
    withContext(dispatchers.io):
        if not running or not settings.isConsentGranted(): return
        PostHog.captureException(throwable)
```
Every `Exception` is swallowed, except a `CancellationException`. `running` is `@Volatile`: `capture` does not take the lock, so an error is never held by a stop.

### PhBeforeSend
The library calls it on the thread that captures: a thread of the IO dispatcher for `capture`, the crashing thread for a crash. `run(event)`:
1. If the name of the event is not `$exception`, return null.
2. In one `runBlocking` with `withTimeout(SETTINGS_TIMEOUT)`, read `isConsentGranted()`, `maxMessageChars()`, `errorSampleRate()` and `maxErrorsPerProcess()`. This is the only `runBlocking` of the lot: the callback cannot suspend.
3. If the consent is not granted, return null.
4. `fatal` is `properties["$exception_level"] == "fatal"`.
5. If `throttle.allow(fatal, errorSampleRate, maxErrorsPerProcess)` is false, return null.
6. Replace `properties["$exception_list"]` by `mask(it, maxMessageChars)`, and return the event. If `mask` throws an `Exception`, use `PhScrub.redactedList(it)` instead: an error that is eligible is always sent (owner, Q18), and a message that is not masked never is.
7. An exception or a timeout in the steps 2 to 5 returns null: the consent or the limits are not known, so the error is not known to be eligible.

### PhThrottle.allow
1. `fatal` gives true and counts nothing.
2. If `random >= sampleRate`, with `sampleRate` brought into 0.0 to 1.0, the answer is false and nothing is counted. A `NaN` rate counts as 0.0.
3. If the number of accepted errors is `maxPerProcess` or more, the answer is false.
4. Otherwise the number goes up by one and the answer is true.

There is no limit per identical error. A stop and a new start do not reset the number.

### PhScrub.message
null gives null. The rules run in this order, each on the result of the one before. A negative `maxChars` counts as 0.

| N | Expression | Result |
|---|---|---|
| 1 | the text `JSON input:` | everything after its first occurrence becomes ` <redacted>` |
| 2 | `(element with name )'[^']*'` | `$1'<redacted>'` |
| 3 | `[\[{]\s*["{\[]`, first match | everything from its start becomes `<json>` |
| 4 | `\beyJ[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]*` | `<redacted>` |
| 5a | `(?i)\b(proxy-)?authorization\s*[:=]\s*[^\r\n]*` | `Authorization: <redacted>` |
| 5b | `(?i)\b(bearer\|token)\s+[A-Za-z0-9._~+/=-]{8,}` | `$1 <redacted>` |
| 5c | `(?i)\b(access_token\|api[_-]?key\|token\|password\|secret)=[^&\s]+` | `$1=<redacted>` |
| 6 | `https?://[^\s'")>\]]+` | `maskUrl` of the match |
| 7 | `[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}` | `<email>` |
| 8 | `[A-Za-z0-9_-]{20,}` | `<redacted>` |
| 9 | - | the first `maxChars` characters, without a high surrogate at the end |

In this table `\|` stands for the alternation, a plain vertical bar. The result is stable: `message(message(x, n), n)` equals `message(x, n)`. The corpus of [tests](tests.md#the-corpus-of-the-masking) decides: when an expression does not pass it, the expression is corrected and an erratum says so.

Leaks that are accepted (`TEL-5`): a search term in a path or in a sentence, when it has no digit and fewer than 20 characters; a local file path; the names in a frame; a value that a decoding message quotes, for example `Failed to parse literal 'x'`; a text that is not JSON in the first characters of an HTTP body; a sensitive value glued to a letter or a digit before it, when an expression starts with `\b`. A word of 20 letters or more is masked too: the type of the exception stays readable in its own field. It hides the reason of a `Malformed`, for example `JsonDecodingException`, but not the detail that follows it.

### maskUrl and maskPath
1. Split `scheme://[credentials@]host[:port][/path][?query][#fragment]`.
2. Remove the credentials and the fragment. Keep the scheme, the host and the port.
3. In the path, a segment with a digit becomes `<id>`, a segment without a digit of 20 characters or more becomes `<redacted>`, and another stays.
4. A query becomes `?<query>`. Two queries stay as they are: an empty one (`?` at the end), and `?<query`, which the expression 6 finds in a message that is already masked, because it stops at `>`. Without these two cases a second pass changes the message ([P4](references.md#p4-the-masking)).
5. `maskPath` returns the path of the step 3 only, or `/` when it is empty. A text without a scheme is taken as a path.

`exceptionList` returns a copy of the list in which the `value` of each `Map` is masked when it is a text; `redactedList` puts `<redacted>` there. Another entry, and an input that is not a `List`, are returned as they are.

### The answer of the flags
`PostHogFeatureFlagReader.reload()` calls `PostHog.reloadFeatureFlags` and waits for its callback, `FLAGS_TIMEOUT` at most. It returns true when the callback came with `errorsLoading` at false. The wait is needed because a stop can end the thread that would have called back.

`flag(key, type)` calls `PostHog.getFeatureFlagResult(key, sendFeatureFlagEvent = false)`, then:
1. No result gives null.
2. A result without a payload gives `enabled` when `type` is `Boolean`, and null for any other type. So a simple on/off flag is read with `flag<Boolean>`.
3. A payload is changed into a `JsonElement` by `jsonElementOf` of `:core:common`: null, a boolean, a text, a number, a list and a map, each into its own kind. A `Double` without decimals becomes a whole number when a `Long` can hold it, because PostHog gives `5.0` for `5`.
4. The element is decoded with `Json { ignoreUnknownKeys = true }` and `serializer(type)`. Any `Exception` gives null: kotlinx.serialization throws an `IndexOutOfBoundsException` for a list read as a number, and not only its own type.
5. A payload is read whatever `enabled` is.

What converts, read with kotlinx.serialization 1.13.0 ([P6](references.md#p6-the-conversion-of-the-flags)): a text that holds a number is accepted as a number; 99.9 is not an `Int`; a number is not a `String`; a list with one wrong entry is null as a whole.

### The refresh of the remote configuration
`RemoteConfigRepository` holds a `Mutex` and `refreshed = false`.
```
refresh():
    mutex.withLock:
        if refreshed: return
        values = remote.fetch() ?: return
        if values.isEmpty: return
        local.replace(values)
        refreshed = true
```
1. An answer without any usable value among the 22 writes nothing. PostHog gives such an answer, marked as a success, when the quota of the flags is reached. Without this step the quota would erase every stored value.
2. After a failure, the next run of the reaction, which is a return to the app after more than 5 seconds, asks again. There is no other retry and no periodic read.
3. A new value applies at once to the readers of `config`, and at the next process to the VNDB client.
4. A flag that is absent or not usable loses its stored value, so its default applies (owner, Q15).

### The stored configuration
```
config:
    store.data
        .catch: an IOException emits empty preferences and is not reported; another exception is thrown again
        .map { it.toConfigValues().checked().toRemoteConfig() }
        .distinctUntilChanged()
```
| Case | What `config` emits |
|---|---|
| No file | `RemoteConfig.Default` |
| The file cannot be read | `RemoteConfig.Default`. The flow then ends, and the next collection reads the file again |
| The file is corrupted | It is replaced by an empty one, the corruption is given to `ErrorReporter`, then `RemoteConfig.Default` |
| One value is missing or out of its bounds | The default of this value. The others stay |
| Fewer waits than retries | The default of both |

1. This is `PreferencesDataStoreDataSource` of `:data:preferences`, after the block 6 of [contracts](contracts.md#6-the-consent-in-datapreferences). The failure is not reported for the same reason: a report reads the sample rate and the message length in this file.
2. The key of a value in the file is the key of its flag. A `Double`, an `Int` and a `String` are stored as they are. A list is stored as a text with one entry per line, separated by a line feed. An empty text is an empty list. An entry of `vndb_backoff_seconds` that is not a number makes the whole list null.

### The flags
"Read as" is the type that `ConfigRemoteDataSource` gives to `flag<T>`. A flag that is absent, that does not convert to this type, or that is out of its bounds is null in `ConfigValues`, and its default applies. "Seconds" is a number that is out of bounds above 2,147,483.

| Key | Read as | Default | Bounds |
|---|---|---|---|
| `telemetry.error_sample_rate` | `Double` | 1.0 | brought into 0.0 to 1.0 |
| `telemetry.max_message_chars` | `Int` | 300 | brought into 50 to 1000 |
| `telemetry.max_errors_per_process` | `Int` | 20 | at least 0 |
| `min_supported_app_version` | `String` | none | trimmed; without what follows its first `-` or `+`, it matches `\d{1,9}(\.\d{1,9}){0,2}`. Kept as `major.minor.patch`, with 0 for a missing part |
| `privacy_policy_url` | `String` | [Parameters](#parameters) | [A link](#a-link-from-a-flag) |
| `vndb_token_page_url` | `String` | [Parameters](#parameters) | [A link](#a-link-from-a-flag) whose host is `vndb.org` or ends with `.vndb.org` |
| `genres` | `List<String>` | the 43 names | the entries that are blank or hold a line feed are dropped. An empty result is out of bounds |
| `vndb_list_fresh_seconds` | `Int` | 300 | at least 60 |
| `vndb_list_full_read_seconds` | `Int` | 86,400 | at least 3,600 |
| `vndb_bucket_capacity` | `Int` | 10 | at least 1 |
| `vndb_bucket_refill_ms` | `Int` | 1,600 | at least 1 |
| `vndb_max_retries` | `Int` | 3 | at least 0 |
| `vndb_backoff_seconds` | `List<Double>` | `[2, 4, 8]` | each is "seconds", at least 0.001. The list can be empty |
| `vndb_max_retry_after_seconds` | `Int` | 30 | at least 0 |
| `vndb_max_pages` | `Int` | 500 | at least 1 |
| `vndb_max_results_per_page` | `Int` | 100 | at least 1 |
| `vndb_max_filter_predicates` | `Int` | 1,000 | at least 1 |
| `vndb_max_ids_in_or` | `Int` | 100 | at least 1 |
| `vndb_connect_timeout_seconds` | `Double` | 10 | "seconds", at least 0.001 |
| `vndb_socket_timeout_seconds` | `Double` | 10 | "seconds", at least 0.001 |
| `vndb_call_timeout_seconds` | `Double` | 15 | "seconds", 0 (no limit) or at least 0.001 |
| `vndb_max_error_body_chars` | `Int` | 200 | at least 0 |

1. The defaults are in `RemoteConfig.Default` only. `:data:config` does not see the VNDB client, so a test of `:data:session` checks that its thirteen defaults equal those of `VndbClientSettings()`.
2. The bounds are checked by `ConfigValues.checked()`, on an answer and again on what the file holds, so a value that a later version refuses gives its default.
3. `ConfigValues.toRemoteConfig()` puts the default in place of each null, then checks one more rule: when the backoff list has fewer values than `maxRetries`, **both** take their default. Each flag can change alone, and `VndbClientSettings` refuses such a pair with an exception. The values that reach the VNDB client are therefore always accepted.
4. There is no other upper bound (owner). A capacity above 13 can exceed the limit of VNDB, and a very small age of the list costs requests: it is the choice of the owner in PostHog.
5. A flag never holds a secret: anyone can read it with the token of the APK.

### A link from a flag
A text of 2,048 characters at most, that `java.net.URI` parses, with the scheme `https` (any case), a host, and no user information. Anything else is invalid.

### The first use of the VNDB client
The settings are read here and not when Koin creates `VndbApi`, because reading the file suspends and a start is never blocked (`PROD-7`). `VndbApi` keeps its `VndbConnection` in a `@Volatile` field, filled once under a `Mutex` by `connector.connect()`. If `connect()` throws, the field stays empty and the next call tries again. `createVndbApi` gives a connector that calls `settingsProvider.settings()`, then builds the Ktor client, the bucket and the `HttpCaller` as today. `decode` does not connect.

### The ages in SyncVnListUseCase
Inside `withToken`, after the account is read: `val config = remoteConfigRepository.config.first()`, then `sync(..., trigger, VnListSyncAges(config.listFreshSeconds.toLong(), config.listFullReadSeconds.toLong())) { ... }`. A run that is joined keeps the ages of the call that started it.

### The token page in Login and My VN list
Each ViewModel reads `remoteConfigRepository.config` as one more input of its `combine`, and puts `tokenPageUrl` in its state. The first state, before the file is read, has `RemoteConfig.Default.tokenPageUrl`. In `LoginViewModel`, `tokenVisible`, `operation` and `failure` are first combined into a private class `LoginForm`, because `combine` takes five flows at most. The Routes call `context.openCustomTab(uiState.tokenPageUrl)`.

### The token of a build
`resolvePostHogToken(production, override, isCi)`:

| `override` | `isCi` | Result |
|---|---|---|
| null | any | `production` |
| set | true | `GradleException`: "vndba.posthogToken must not be set in CI" |
| does not match `phc_[A-Za-z0-9]{20,}` | false | `GradleException`: "vndba.posthogToken is not a PostHog project token". The value is not in the message |
| matches | false | `override` |

F-Droid passes no property. The property is never written in a committed file.

### The coroutines
`SPEC-17`. "Handler" is `errorReportingExceptionHandler`.

| Coroutine | Scope | Dispatcher | Failure |
|---|---|---|---|
| The reaction to the consent | the `combine` of `AppViewModel.uiState` | IO | `onEachReporting` |
| `updateTracking` | `viewModelScope` of `AppViewModel`, with the handler | IO | the handler. A cancellation still ends the stop |
| `WelcomeViewModel.choose` | `viewModelScope`, with the handler | IO, `NonCancellable` for the write | the snackbar and `capture` |
| `PreferenceChange.CrashReports` | the queue of writes of L6 | main for the lock, then IO | the snackbar of L6 |
| The two new stores | `telemetry-store`, `config-store`: `SupervisorJob() + dispatchers.io + handler` | IO | the handler |
| `PhBeforeSend` | `runBlocking` on the calling thread | the calling thread | a failure of the settings drops the event |
