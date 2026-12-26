# Telemetry lot 6 (T6): F-Droid delivery and trace deobfuscation

Purpose: specify what makes the telemetry deliverable on F-Droid and readable in production: scanner guards, obfuscation and trace reading, privacy text, operating procedure and the emulator recipe.
Status: Superseded by [LT](../specs/LT/README.md) on 2026-12-26. Kept because the specifications of earlier lots link to it.

## Identification
- Needs: T1 to T5 merged. It runs just before L16. Base: `v5`.
- Consumes: the reporter of [lot 3](lot-3.md#exposes), the stop of [lot 4](lot-4.md#specification), the flags of [lot 5](lot-5.md#specification), the welcome text of [lot 2](lot-2.md#specification), `TEL-I6`, `TEL-I11`, `TEL-11` of the [foundation](00-foundation.md).
- Exposes: the CI guards, the privacy text and the operating procedure of the telemetry.
- Risk: high, but outside the code. The decision of the F-Droid reviewers on the core alone is not known, and several settings are made by the owner in the PostHog interface. An agent never creates an account, a project or a flag.

## Scope
In: the scanner and dependency guards in CI, the R8 and mapping rules, the reading of traces, the privacy text, the operating procedure, the draft of the F-Droid metadata, the recipe on an emulator.
Out: any change to the behaviour of capture, consent or remote configuration.

## Modules touched
`:app` (R8 rules, CI configuration), the GitHub Actions workflows, and documents. No other module.

## Rules applied
`TEL-2`, `TEL-10`, `TEL-11`, `TEL-14`, `TEL-I6`, `TEL-I11`; `QUAL-9` and `FDR-5` (scanner in APK mode, verdict from its exit code, JSON and log); `SEC-4` (`allowBackup="false"`); `BUILD-9`, `REL-7` (R8 defaults, `mapping.txt` kept); `ROAD-6` (no physical phone).

## Exposes
Files and procedures, not Kotlin signatures:
- `docs/telemetry/operations.md`: the operating procedure of the PostHog projects and the flags.
- The update of the privacy policy page of lot LL (hosts, identifiers, content of a report, consent, IP address), and the guard that checks its source.
- A CI task: the scanner on the APK, failing at the first problem.
- A guard that fails when `-dontobfuscate` appears in any R8 or ProGuard file.

## Specification

### 1. F-Droid scanner (`TEL-I6`)
- The scanner runs in CI in APK mode on the release APK, and `checkScannerOutput` reads its exit code, JSON and log (`QUAL-9`, `FDR-5`; in APK mode the JSON is empty). The prototype reference is 0 problems for the core and 1 source problem plus 3 APK references for `posthog-android`.
- Test `NoPostHogAndroid`: the release dependency tree does not contain `com.posthog:posthog-android`.
- Test `VersionPin`: fails when the version of `com.posthog:posthog` in the catalog is not 7.4.4.
- To ask F-Droid (owner action): is the core alone accepted, and with which anti-features? The hypothesis that a strict opt-in does not impose the anti-feature "Tracking" is not confirmed. Prepare a draft of the metadata, not submitted.

### 2. Obfuscation and trace reading (`TEL-11`)
- R8 default obfuscation stays on. `proguard-rules.pro` keeps `-keepattributes SourceFile,LineNumberTable` and `-renamesourcefileattribute SourceFile` ([build and toolchain](../architecture/build-and-toolchain.md)). No `-dontwarn` unless an R8 warning is observed; note it in the pull request.
- Guard `NoDontObfuscate`: fails when `-dontobfuscate` appears in a ProGuard or R8 file of the project. It has a faulty sample that makes it fail (`QUAL-7`).
- The `mapping.txt` of every release is kept as a release artifact (`REL-7`). The release identifier sent with every event (`releaseIdentifier`, `package@versionName+versionCode`) tells which mapping to use.
- Reading a trace: copy the frames from the PostHog issue into a file and run the R8 `retrace` tool with the `mapping.txt` of the same release. The procedure is written in `operations.md`.
- The frames of a crash are obfuscated in PostHog, and so is the fingerprint: it is stable inside one release only.
- Open: whether PostHog can deobfuscate on its side. Its upload tooling for Android mappings is not in the validated stack and would need a proposal (`DEPS-5`); this lot does not add it.
- Open: the F-Droid build must produce the same `mapping.txt` as the GitHub Actions build. Equality of `mapping.txt` across builds is not tested ([build and toolchain](../architecture/build-and-toolchain.md)); it is checked with the reproducibility gate G3 on the real app.

### 3. Backup (`TEL-I11`)
- `allowBackup="false"` with extraction rules is the project rule (`SEC-4`). PostHog writes only under `noBackupFilesDir`, which a backup never includes (test `QueueLocation` of lot 3).
- This lot checks the merged manifest: no PostHog path is added to any extraction rule, and nothing of PostHog is in the shared preferences.

### 4. Privacy
The page of the [privacy policy](../process/lots.md#ll---privacy-policy), written by lot LL and published on GitHub Pages, lists: both hosts (`eu.i.posthog.com`, `eu-assets.i.posthog.com`), the content of a report, the identifiers (a random anonymous identifier kept on the device until the consent is refused, and a random per-launch device identifier), that the consent is asked on the welcome screen and changeable in Preferences, how the choice is withdrawn, and the treatment of the IP address according to the confirmed server setting. The text of the welcome screen (lot 2) stays consistent with this file. This lot confirms the IP sentence and the retention, which LL left open, and updates the page. Test `PrivacyHosts`: the two hosts deduced from `POSTHOG_HOST` appear in the source of the page.

### 5. Production project and operation (`docs/telemetry/operations.md`)
- VNDBA reports to the production project only (EU region, created by the owner), from a release build only: a debug build sends nothing. The test project is a second project, used only by the independent shell app.
- "Discard client IP data" is enabled. "Exception autocapture" is enabled permanently: disabling it cuts the crash capture for every user as soon as `/config` reloads (5 minute cache, not measured).
- The four flags of [lot 5](lot-5.md#the-flags) are created in each project by the owner, with the type "remote configuration", at 100 %.
- Editing a flag is deploying: try a new value format in the test project with the shell app, then change the production project. The effect is at the next cold start, about one minute after on the server side. Never a secret in a flag.
- Release check: install the release APK of the tag on the emulator, grant the consent, cause a crash with `adb shell am crash org.vndba.app` (to verify that this goes through the uncaught-exception handler), relaunch, and verify that the event arrives in the production project with the right `releaseIdentifier`. There is no dedicated variant and no crash item in the app (`TEL-14`).
- Quota: the behaviour at the limit of the free plan is read on the billing page and recorded in this file.

### 6. Tools for testing outside the release path
Status: Decided (`TEL-14`).
- Local release builds of VNDBA, for the tests that need R8 (never published).
- An independent minimal app with a PostHog shell, in its own Android application module, never shipped, for an enclosed integration test outside VNDBA. The owner can provide a test project token.
- Neither needs a build variant.

## Steps
1. Read the repository: CI workflows, R8 rules, manifest, extraction rules.
2. Scanner task in CI (APK mode, `checkScannerOutput`), `NoPostHogAndroid`, `VersionPin`, `NoDontObfuscate` and its faulty sample.
3. Check of the manifest and the extraction rules.
4. The update of the page of lot LL and the test `PrivacyHosts`.
5. `docs/telemetry/operations.md`: the procedure of section 5, the trace reading of section 2, and the list of what the owner does by hand.
6. Draft of the F-Droid metadata, not submitted.
7. The emulator recipe below; results in the pull request.
8. Carry the confirmed values into the [foundation](00-foundation.md).

## Tests
| Test | Verifies | Invariant |
|---|---|---|
| `NoPostHogAndroid` | no `posthog-android` in the release tree | `TEL-I6` |
| `VersionPin` | `com.posthog:posthog` is 7.4.4 | `TEL-I6` |
| `NoDontObfuscate` | no `-dontobfuscate` in any R8 or ProGuard file | `TEL-11` |
| `PrivacyHosts` | both hosts appear in the source of the privacy policy page | - |
| CI scanner | no problem on the release APK | `TEL-I6` |

Emulator recipe, to tick in the pull request. Points 1 to 3 and 6 run in the shell app against the test project, so that they send nothing to production; the others run on a local release build of VNDBA (a debug build installs no crash handler, `TEL-I9`). Figures are "emulator, indicative" (`ROAD-6`):
1. Real crash with network, caused by `adb shell am crash`: the fatal `$exception` is received less than 5 s after the relaunch.
2. Crash with the network off, then on and relaunch: received once.
3. `adb shell am force-stop` and `kill`: no event (expected behaviour).
4. Cycle accept, decline, accept: duration of the decline; no request after return; `ReEnable` consistent with lot 4.
5. Cold start time with and without a stored `GRANTED` (5 runs each, median and p95).
6. With the shell app and the test project: disable "Exception autocapture", wait 5 minutes, relaunch, cause a crash: no event; re-enable; measure the propagation delay of `/config`.
7. A release build is installed and the trace of a crash is read with `retrace` and the matching `mapping.txt`.

| Edge case | Expected behaviour |
|---|---|
| F-Droid build | the public token is included; nothing is written or sent before the consent |
| "Exception autocapture" disabled by mistake in production | crashes are not reported: the release check detects it |
| Free quota reached | behaviour recorded in `operations.md` |

## Acceptance criteria
- Scanner: no problem on the release APK. The guards above pass, with the build and the guards of the repository.
- The privacy policy page and `operations.md` are present and consistent with the welcome screen of lot 2.
- The emulator recipe is filled in the pull request, with the figures of points 4 to 6.
- The settings "to confirm by measurement" of the [acceptance recipe](acceptance.md) are confirmed or carried over with a reason.
- No personal API key, VNDB token, password or keystore in the history of the repository (text search on `phx_`). `phc_` is allowed: the project token is public.

## Open points
- Acceptance of the core alone by the F-Droid reviewers, and the anti-features: unknown.
- Whether PostHog can deobfuscate Android traces with an uploaded mapping, and at what dependency cost.
- Equality of `mapping.txt` between the GitHub Actions build and the F-Droid build.
- The behaviour at the free-quota limit.
- The propagation delay of `/config` and of the "Exception autocapture" switch.
- Whether `adb shell am crash` reaches the SDK crash handler on the emulator.
- Local release builds send to the production project: how to tell their events apart from the tagged release.
- The wording of the IP sentence in the policy page, which depends on the confirmed "Discard client IP data" setting.
