# Security and privacy

Purpose: define how the token and other secrets are handled, what traffic and backups are allowed, and the telemetry summary.
Status: draft for 5.0.0, last reviewed 2026-12-14

## Rules
| ID | Rule | Status |
|---|---|---|
| SEC-1 | The VNDB token is encrypted with AES-GCM using a key held by the Android Keystore (platform API, written by hand) and stored in DataStore. | Decided |
| SEC-2 | The token is never written to a log, a file in the repository, a document, a chat message or a pull request. The Ktor `Logging` plugin is installed in debug builds only, never at the level `BODY` or `ALL`, and the header `Authorization` is sanitized (`API-CLI-12`). | Decided |
| SEC-3 | Cleartext traffic is forbidden. | Decided |
| SEC-4 | The manifest sets `android:allowBackup="false"` with extraction rules. | Recommended |
| SEC-5 | The app requests the permissions `listread` and `listwrite`, reads the actual permissions from `/authinfo`, and switches to read-only mode when `listwrite` is missing. | Decided (permissions); Recommended (read-only mode) |
| SEC-6 | Logout erases the token and the list database and keeps the preferences. | Recommended |
| SEC-7 | Tests do not write to VNDB, except the integration tests of the list-editing lot (L10). Those tests use the test account, restore the original state, delete only what they created, and never empty the account. | Decided |
| SEC-8 | The test account token is supplied by the `VNDB_TOKEN` environment variable only: never a file, never printed. Test fixtures contain only public VN data. | Decided |
| SEC-9 | The keystore, its passwords and its alias are never committed. They are GitHub secrets used by the release workflow. Pull requests never receive secrets. | Decided |
| SEC-10 | Telemetry is opt-in, off by default, with data kept to a minimum. | Decided |
| SEC-11 | Saving an image uses the system document picker (`CreateDocument`) and sharing uses a `FileProvider` with a `ACTION_SEND` intent. No storage permission is requested. | Measured |
| SEC-12 | External links open in a custom tab (`androidx.browser`). | Measured |

## Token storage
- The token is the only credential of the user. It is encrypted before it is stored. The Keystore API of the platform is used directly, without a security library, because the code is small.
- A leaked token with `listwrite` would allow modifying the list. The app asks only for what it needs, and the test token has the same scope as the app asks for (`listread` and `listwrite`) because list editing is tested.
- Read-only mode (token without `listwrite`): all edit controls are disabled. Reading continues.

## Network
- Traffic is HTTPS only (`SEC-3`). The VNDB client sends an explicit `User-Agent`. The HTTP client rules (rate limit, timeouts, retries) are in [API client rules](../api/client-rules.md). The decision is in [ADR 0016](../decisions/0016-one-okhttpclient-per-library.md).
- Ktor, Coil and PostHog each have their own `OkHttpClient`. The VNDB token is added by the VNDB client only: the image and telemetry clients never carry it.

## Backups
`android:allowBackup="false"` with data extraction rules: the database and the encrypted token must not be copied to a cloud backup. Status: Recommended (the Keystore key would not follow a backup anyway).

## Telemetry summary
- Provider: PostHog Cloud (EU region, free plan), core artifact `com.posthog:posthog` 7.4.4 behind a project wrapper. `posthog-android` is never used.
- Opt-in only, off by default. With no consent nothing is sent, and the cached remote values or else the local defaults apply. Consent is asked once on the welcome screen, stored in DataStore, and can be changed in Settings, Preferences ([ADR 0015](../decisions/0015-consent-flow-and-welcome-screen.md)).
- Remote configuration is read through PostHog feature flags, one flag per property. Every property has a local default and nothing blocks startup.
- Crash reports come from the telemetry lots. Obfuscation is mandatory; the `mapping.txt` of each release is kept so that traces can be read.
- The anonymous identifier is a random UUID stored in DataStore (`:data:telemetry`) and kept when the consent is refused; the rest of the PostHog state is in memory. Its event queue is under `noBackupFilesDir`, which a backup never includes.
- Sentry, GlitchTip and ACRA are dropped.
- The full specifications and acceptance invariants are in the [telemetry docs](../telemetry/README.md); the decision is [ADR 0014](../decisions/0014-telemetry.md).

## What is a secret and what is not
| Item | Secret? |
|---|---|
| VNDB token of a user or of the test account | Yes |
| Keystore, keystore password, key password, alias | Yes |
| PostHog personal API key (`phx_...`) | Yes |
| PostHog project token (`phc_...`) | No. It is public by design and is committed as a constant in the source so that F-Droid builds include it and stay reproducible. It is still not copied into documentation. |
| Signing certificate SHA-256 fingerprint | No. It goes in the F-Droid metadata and in the job summary. |

## Open points
- Data extraction rules for backup and device transfer: write at lot L0 with the hardened manifest.
- Behaviour on a 401 during a session (token revoked): lot L4.
- Exact welcome screen and consent wording: [telemetry lot 2](../telemetry/lot-2.md) and lot L6 (the Preferences row).
- Whether a GitHub protected `environment` is available for the release secrets: not verified.
