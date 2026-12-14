# Telemetry lot 6: F-Droid delivery, backup, R8 and device recipe

Purpose: specify what makes the telemetry deliverable on F-Droid: scanner check, backup exclusion, R8 rules, public token, privacy policy, operating procedure, `canary` variant and the recipe on a real device.
Status: draft for 5.0.0, last reviewed 2026-12-14

Translation of the French "Lot 6" specification. See the [foundation](00-foundation.md) for the shared decisions, vocabulary and invariants. On the roadmap this lot is T6.

## In brief

Goal: make the telemetry deliverable on F-Droid: automatic check by the F-Droid scanner, exclusion of the PostHog preferences from the backup, R8, public token versioned in the code, privacy policy, operating procedure, `canary` build variant, and recipe on a real device. This lot changes no behaviour of capture, consent or remote config.

## Position

- **Branch**: `telemetry/lot-6-delivery`.
- **Depends on**: lots 1 to 5 merged.
- **Unblocks**: the publication. It is the last lot.
- **Risk**: high, but outside the code: the decision of the F-Droid reviewers on the core alone is not known, and several settings are made in the PostHog interface by the user. The user's prerequisites are listed in the References: the agent never creates an account, a project or a flag.

> Conformance: the roadmap labels T6 "trace deobfuscation", which this lot does not specify (CN-C05, CN-C08). The real-device recipe, the R8 rule `-dontobfuscate`, the scanner modes and the `canary` variant conflict with, or are absent from, the current plan (CN-C08, CN-C09, CN-C10, CN-C12).

## Consumes

| Source lot | Contract | Section |
| --- | --- | --- |
| Lot 2 | `ErrorReporter.available`, dialog and setting (texts in English) | [Lot 2, "Exposes"](lot-2.md#exposes) and References |
| Lot 3 | `PostHogErrorReporter`, `Tracking.crashHandlerInstalled()`, queue folder, preferences `ph-<token>` | [Lot 3, "Exposes"](lot-3.md#exposes) |
| Lot 4 | retained `ReEnable` behaviour, duration of the withdrawal | [Lot 4, "Specification"](lot-4.md#specification) |
| Lot 5 | key `vndba-config`, schema v1 | [Lot 5, "Exposes"](lot-5.md#exposes) |
| Foundation | I6, I11, Q1, Q2, Q16, Q18, Q22, global parameters | [Foundation](00-foundation.md) |

## Exposes

This lot exposes files and procedures, not Kotlin signatures:

- File `docs/telemetry.md` of the repository: operating procedure (flag edition, canary, settings of the production project).
- File `PRIVACY.md` of the repository: public inventory (hosts, identifiers, content, consent).
- CI task `fdroid-scanner`: fails as soon as a problem is reported.
- Build type `canary`: variant outside F-Droid, pointing to the **test project**, with the settings item "Trigger a crash".
- Backup rules excluding the PostHog preferences (I11).

> Conformance: the file name `docs/telemetry.md` is the English form of the original `docs/telemetrie.md` and shares its stem with the directory `docs/telemetry/` (CN-V06).

## Specification

### 1. F-Droid scanner (I6, Q2)

- CI task that runs the scanner on the **source code**, on the **release APK** and on the **R8 APK**; failure at the first problem. Prototype reference: core 7.4.3 = 0 / 0 / 0; `posthog-android` 4.3.3 = 1 source problem + 3 APK references. The exact command is validated in the repository: the prototypes simulated the scanner with its SUSS rules.
- Test `NoPostHogAndroid`: the release dependency tree does not contain `com.posthog:posthog-android`.
- Test `VersionPin`: fails if the version of `com.posthog:posthog` is not 7.4.4; a version change replays lots 3 to 5.
- To ask F-Droid (user action): is the core alone accepted, and with which anti-features? Unconfirmed hypothesis: sending reports with strict consent does not impose "Tracking". Prepare a draft of metadata, without submitting it.

### 2. Production token (Q22, decided: public and versioned)

- The PostHog project token (`phc_…`) is public by design: it is a constant versioned in the code (`BuildConfig.POSTHOG_TOKEN` or source), without a Gradle property or CI variable.
- Local, CI and F-Droid builds use the same versioned token: the build stays reproducible. Only the personal API key (`phx_…`), the VNDB token and the keystore are secrets, never committed.
- F-Droid builds: the public token is included, telemetry stays subject to consent. An empty token (tests, forks) gives `available = false`: no dialog nor setting, no telemetry.

### 3. Backup (I11, Q18)

- Read the current policy (`allowBackup`, `dataExtractionRules`, `fullBackupContent`). If the backup is already disabled: nothing to change, the test below passes anyway.
- Otherwise, exclude `sharedpref/ph-<token>.xml` in both rule files (API 31+ and before). The path tolerates no wildcard; since the token is public and versioned, the file name is written in the rules, and the test `BackupExcludesPh` verifies that it matches the token of the code.
- Test `BackupExcludesPh`: for each `ph-*.xml` file created after `enable()` (Robolectric), a matching exclusion rule exists.

### 4. R8 rules (Q16, proposal)

`-dontobfuscate` and `-keepattributes SourceFile,LineNumberTable`, for readable traces without a mapping file. No `-dontwarn` unless an R8 warning is observed; note it in the PR. Measure the R8 APK and the release APK and report the difference due to PostHog (no threshold).

### 5. Privacy

`PRIVACY.md` takes over the inventory of the References: **both hosts** (`eu.i.posthog.com`, `eu-assets.i.posthog.com`), the content of a report, the local identifiers, consent, how to withdraw it, the treatment of the IP according to the confirmed server setting. The text of the dialog (lot 2) stays consistent with this file; test `PrivacyHosts`: the two hosts deduced from `POSTHOG_HOST` appear in `PRIVACY.md`.

### 6. Production project and operation (`docs/telemetry.md`)

- PostHog project **distinct** from the test project, EU region, created by the user.
- "Discard client IP data" enabled. "Exception autocapture" **enabled** permanently: disabling it cuts crash capture for all users as soon as `/config` reloads (5 min cache, not measured).
- Editing `vndba-config` = deploying: check the JSON in the test project, then modify the production; effect at the next cold start (≤ about 1 min server side). Never a secret in the payload.
- **Canary crash at each release**: install the `canary` variant (test project), accept consent, trigger a crash, verify reception.

### 7. `canary` variant (Q23, proposal)

Build type derived from `release`: identifier suffix `.canary`, token of the test project, item "Trigger a crash" visible only in this variant. It is never published on F-Droid.

## Steps

1. Read the repository: CI, backup policy, R8 rules, build types, settings screen. Read `docs/` and `PRIVACY.md` if they exist.
2. Constant `BuildConfig.POSTHOG_TOKEN` (public versioned token); build type `canary` (versioned test token, `.canary`, item "Trigger a crash").
3. Backup rules (generated from a template if needed); test `BackupExcludesPh`.
4. R8 rules; release and R8 builds; size measurement.
5. CI task `fdroid-scanner`; tests `NoPostHogAndroid` and `VersionPin`.
6. `PRIVACY.md` from the inventory of the References; test `PrivacyHosts`.
7. `docs/telemetry.md`: operating procedure (section 6) and list of the user's prerequisites.
8. Draft of F-Droid metadata, not submitted.
9. Recipe on a real device with the `canary` variant (list below); results in the PR.
10. Lot status in the [README](README.md); carry into the [foundation](00-foundation.md) the settings confirmed by measurement.

## Tests

| Test | Verifies | Invariant |
| --- | --- | --- |
| `NoPostHogAndroid` | no `posthog-android` in the release tree | I6 |
| `VersionPin` | `com.posthog:posthog` is 7.4.4 | I6 |
| `BackupExcludesPh` | each `ph-*.xml` is excluded from the backup | I11 |
| `PrivacyHosts` | both hosts appear in `PRIVACY.md` | - |
| CI `fdroid-scanner` | 0 problems source / release / R8 | I6 |
| `release` build with an empty token (tests, forks) | `available = false`, no dialog, no setting | I1 |
| `canary` build | test token, crash item visible; `release` build: item absent | - |

Recipe on a real device (`canary` variant, test project), to tick in the PR:

1. Real crash with network: fatal `$exception` received less than 5 s after relaunch.
2. Crash in airplane mode, then network and relaunch: received once.
3. `force-stop` or SIGKILL: no event (expected behaviour).
4. Cycle accept, decline, accept: duration of the decline on a mobile network; 0 requests after return; `ReEnable` consistent with lot 4.
5. Duration of `enable()` and cold start time before/after (5 measurements each): decides synchronous or background (lot 3).
6. Test project: disable "Exception autocapture", wait 5 min, relaunch, trigger a crash: no event; re-enable; measure the propagation delay of `/config`.
7. Restore from a backup: no `ph-*.xml` restored.

| Edge case | Expected behaviour |
| --- | --- |
| F-Droid build (public token included) | no `ph-*` write nor PostHog request before consent; after agreement, behaviour of the `release` build |
| Backup already disabled | no rule to add, test passing |
| "Exception autocapture" disabled by mistake in production | crashes not reported: the release canary detects it |
| Free quota reached | behaviour read on the billing page, recorded in `docs/telemetry.md` |

## Acceptance measurement and criteria

**Measurement**: replay the scanner (reference 0 / 0 / 0) and measure on the real app: size of the release and R8 APKs with and without the module (informative, no threshold), cold start, duration of `enable()` and of the withdrawal. Prototype references: minimal APK 1,405,083 B (release) and 300,015 B (R8); `enable()` ≈ 0.6 s under Robolectric. A difference is reported, not adjusted.

Criteria:

- Scanner: 0 problems on source code, release APK and R8 APK.
- The tests above green; build and lint of the repository green.
- `PRIVACY.md` and `docs/telemetry.md` present, consistent with the dialog of lot 2.
- Real-device recipe list filled in the PR, with the figures of points 4 to 6.
- The settings "to confirm by measurement" of the foundation are either confirmed or carried over with a reason.
- No personal API key, VNDB token, password or keystore in the history of the repository (text search on `phx_`); `phc_` is allowed: the project token is public.

## Corrections made

No correction made so far. One line per correction: what, why, evidence, lots impacted.

### Open points

Ambiguities and gaps of the original, copied without resolution:

- Whether F-Droid reviewers accept the core alone, and with which anti-features: unknown; a draft of metadata is prepared, not submitted.
- The exact scanner command is "validated in the repository": the prototypes only simulated it.
- The behaviour at the free-quota limit is to be read on the billing page and recorded.
- The propagation delay of `/config` (5 min cache) and of the "Exception autocapture" switch is not measured.
- The `canary` variant (Q23) is a proposal; the original gives no alternative way to cause a real crash except "another means" in the acceptance recipe.
- The inventory of `PRIVACY.md` and the list of the user's prerequisites are in the "References" tab, which was not provided with the translated export.
- The server setting "Discard client IP data" is to be enabled by the user in the production project; its confirmed state decides the wording of the IP sentence of the dialog (lot 2).
