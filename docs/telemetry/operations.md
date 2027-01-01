# Operations of the telemetry

Purpose: say how the owner and the agents operate PostHog: the two projects, the flags, the build on the test project, the reading of a trace, the delays and the privacy page.
Status: draft for 5.0.0, last reviewed 2026-12-26

The rules are in the [foundation](00-foundation.md), the behaviour of the app in the [specification of LT](../specs/LT/behaviour.md).

## Projects
Both projects are in the EU region of PostHog Cloud (`https://eu.posthog.com`), in two separate accounts. A personal key works for one account only.

| Project | Id | Receives |
|---|---|---|
| Production | 393051 | the reports of the published versions, and the read of the flags by a debug build whose user accepted |
| Test | 393068 | the reports of a local release build made for it ([below](#build-on-the-test-project)) |

The settings of both:
- "Discard client IP data" is on. The Welcome screen and the privacy page promise it.
- "Exception autocapture" is on. **Switching it off stops the crash reports of every user**: the library removes its crash handler when it reads the setting. The non-fatal errors are still sent.

The token of a project (`phc_...`) is public and is not copied into a document. A personal key (`phx_...`) is a secret (`SEC-2`): it is limited to one project and to the scopes that the work needs, it is read from an environment variable, and it is deleted when the work is done.

## Flags
The app reads 24 flags. The bounds are explained in [the flags](../specs/LT/behaviour.md#the-flags), and the defaults are defined in `RemoteConfig.Default` of `:data:config` only.

| Key | Type of the payload | Bounds | Default |
|---|---|---|---|
| `telemetry_error_sample_rate` | number | brought into 0.0 to 1.0 | `1.0` |
| `telemetry_max_message_chars` | integer | brought into 50 to 1000 | `300` |
| `telemetry_max_errors_per_process` | integer | at least 0 | `20` |
| `min_supported_app_version` | text, `major.minor.patch` | one to three numbers | no payload |
| `privacy_policy_url` | text | an `https` address | `"https://herbeth1u.github.io/VNDBA/privacy/"` |
| `vndb_token_page_url` | text | an `https` address of `vndb.org` or of a subdomain | `"https://vndb.org/u/tokens"` |
| `genres` | list of texts | at least one entry | the 43 names of [preferences](../product/preferences.md#remote-configuration) |
| `vndb_list_fresh_seconds` | integer | at least 60 | `300` |
| `vndb_list_full_read_seconds` | integer | at least 3600 | `86400` |
| `vndb_details_fresh_seconds` | integer | at least 3600 | `86400` |
| `vndb_releases_fresh_seconds` | integer | at least 3600 | `259200` |
| `vndb_bucket_capacity` | integer | at least 1 | `10` |
| `vndb_bucket_refill_ms` | integer | at least 1 | `1600` |
| `vndb_max_retries` | integer | at least 0 | `3` |
| `vndb_backoff_seconds` | list of numbers | each at least 0.001; at least as many as the retries | `[2,4,8]` |
| `vndb_max_retry_after_seconds` | integer | at least 0 | `30` |
| `vndb_max_pages` | integer | at least 1 | `500` |
| `vndb_max_results_per_page` | integer | at least 1 | `100` |
| `vndb_max_filter_predicates` | integer | at least 1 | `1000` |
| `vndb_max_ids_in_or` | integer | at least 1 | `100` |
| `vndb_connect_timeout_seconds` | number | at least 0.001 | `10` |
| `vndb_socket_timeout_seconds` | number | at least 0.001 | `10` |
| `vndb_call_timeout_seconds` | number | 0 (no limit) or at least 0.001 | `15` |
| `vndb_max_error_body_chars` | integer | at least 0 | `200` |

- Each flag has the type "remote configuration", is enabled for 100 % of the users, and its payload is the value, in JSON: a text has its quotes. PostHog refuses a dot in a key.
- Through the API, a flag is created by `POST /api/projects/<id>/feature_flags/` with `key`, `active: true`, `is_remote_configuration: true` and `filters: { groups: [{ properties: [], rollout_percentage: 100 }], payloads: { "true": "<the value, as a JSON text>" } }`.
- To go back to a default, delete the flag or give it the default.
- Deleting the 24 flags changes nothing on a device: such an answer counts as a failure, and the stored values stay.
- A new value is tried in the test project first.
- A flag is never a secret: anyone can read it with the token of the APK.

## Build on the test project
1. Put the token of the test project in the environment variable `POSTHOG_TEST_PROJECT_TOKEN`.
2. Build, in PowerShell: `./gradlew :app:assembleRelease "-Pvndba.posthogToken=$env:POSTHOG_TEST_PROJECT_TOKEN" "-Pvndba.debugSignedRelease=true"`. The CI refuses both properties. The second signs the APK with the debug key.
3. Install it on the emulator with `adb -s emulator-5554 install app/build/outputs/apk/release/app-release.apk`, after uninstalling any other build of the app.

This APK is never published (`BUILD-10`). The cases to replay are in [the recipe](../specs/LT/tests.md#the-recipe). Two traps:
- `am crash` does nothing while the dialog of the previous crash is open. Run `am force-stop` after each crash, and check the line `am_crash` in `adb logcat -b events`.
- `am crash` gives a trace of the system only, with a short message. The reading of a trace and the length of a message need an error thrown by the app, for example from a temporary line that is not committed.

## Read a trace
The names of a published version are shortened by R8, and PostHog does not restore them.
1. Read the release identifier in the event: `org.vndba.app@<versionName>+<versionCode>`.
2. Download the `mapping.txt` of this version, `mapping-<versionCode>.txt`, from its GitHub release.
3. Copy the frames into `trace.txt`, one per line, in the form `    at <module>.<function>(<file>:<line>)`, under a first line `<type>: <message>`. In the property `$exception_list` of the event, PostHog names these parts `module`, `mangled_name`, `source` and `line`.
4. Run `retrace mapping.txt trace.txt`, from the Android command-line tools. Without them, the same program is in the `r8.jar` of Android Studio: `java -cp "<Android Studio>/plugins/android/lib/r8.jar" com.android.tools.r8.retrace.Retrace mapping.txt trace.txt`.

## Delays
Measured on 2026-12-26 with the test project and a local release build (emulator, indicative):

| What | Seen |
|---|---|
| A new value of a flag | in use after 6 minutes and two starts: the first start reads the flags, the second uses them for sure. A shorter wait was not tried |
| "Exception autocapture" switched off | the public `/config` already said it at the first look, so its delay was not measured. PostHog lets the caches keep this answer for 5 minutes (`max-age=300`). After 10 minutes and two starts, a crash was not received |
| "Exception autocapture" switched on again | the same: already visible at the first look, and the next crash was received |
| A crash | sent at the next start of the app with the network. It can be read in PostHog a few minutes later: a query made two and a half minutes after this start did not show it yet, and one made 50 seconds later did |

An empty result just after a crash therefore proves nothing: ask again after five minutes.

## Privacy page
- The page is `site/privacy/index.html`. Its publication is in [release](../process/release.md#the-privacy-policy-page).
- It changes **before** the data that is sent: the page is published first, then the version of the app, or the setting, that needs it.
- Each change of meaning gives it a new version and a new date.
- Its address stays, because the installed versions open it. `privacy_policy_url` can give another address, but only to the users who accepted.
