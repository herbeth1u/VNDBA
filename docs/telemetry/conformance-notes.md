# Telemetry conformance notes

Purpose: list every difference between the translated telemetry specifications and the current project rules: vocabulary and fact updates that were applied, and conflicts that were not resolved.
Status: draft for 5.0.0, last reviewed 2026-12-14

The translation keeps the structure, numbering and IDs of the French originals. Two kinds of entries follow.
- **Updates (CN-V)**: stale vocabulary or facts that were changed in the translation. Each one was applied and is listed here.
- **Conflicts (CN-C)**: places where a specification says something that differs from a current project rule or decision. Nothing was fixed silently: the translated text keeps what the specification says, a "Conformance" line marks the place, and the resolution below is a **proposal**, to be decided by the project owner before the lot that it blocks.

"Plan" IDs (A6, G7, ...) are the decision IDs of the project plan from which the project documents were written; the repository rules that state the same decisions are given next to them.

Totals: 12 updates (CN-V01 to CN-V12) and 15 conflicts (CN-C01 to CN-C15).

## Updates applied (vocabulary and facts)

| ID | Where | Original | Translation | Note |
| --- | --- | --- | --- | --- |
| CN-V01 | All files | Byline "Dec 10, 2026 · @handle" under the title | Removed; replaced by the `Purpose:` and `Status:` lines required by the documentation rules, and one line saying that the file is a translation | No personal handle in the repository |
| CN-V02 | Foundation, lots 3 and 6, acceptance recipe | PostHog core 7.4.3, "pinned; 7.4.4 exists, not tested" | PostHog core **7.4.4**. Changed where 7.4.3 is a requirement or a pin: foundation "In brief", Vocabulary, module table, dependency tree sentence, configuration comment "names to read in the API", Global parameters, Q3, Open points; lot 3 "In brief", Position, Exposes, Steps 1 and 3; lot 6 Specification 1 and Tests (`VersionPin`); acceptance recipe (`captureException` signature) | **Kept at 7.4.3 where it states a measurement or an observed API fact**: foundation Context 2 (scanner), configuration comment on `autoCapture`, "Validated assumptions" (scanner, `getFeatureFlagPayload()`), lot 5 Position and "The flag" (`getFeatureFlagPayload()` does not exist), lot 6 Specification 1 (scanner reference). All measurements of the prototypes (crash recovery 18/18, DRAIN 119 ms and 3025 ms, 30 s without `flush`, dependency tree, APK sizes) were taken on 7.4.3 and must be replayed on 7.4.4 in lots 3 to 6; the specification itself says "any version change replays lots 3 to 5". The project documents state that 7.4.4 compiled with the same `PostHogConfig` API as 7.4.3 and has the same transitive list (gson 2.10.1, okio 3.11.0) |
| CN-V03 | All files | "GitLab", "merge request", "GitLab CI" | No occurrence found in the eight specifications; they already say GitHub, pull request and GitHub Actions | The link `gitlab.com/fdroid/fdroidserver` (source of the F-Droid scanner) is kept: it is F-Droid's own host, not ours |
| CN-V04 | Lot 2 (dialog, setting), foundation Vocabulary, lot 6, acceptance recipe | French UI labels: "Accepter", "Refuser", "Envoyer les rapports de crash", "En savoir plus", "Fermer", "Provoquer un plantage"; lot 6 "texts EN/FR" | "Accept", "Decline", "Send crash reports", "Learn more", "Close", "Trigger a crash"; "texts in English" | The UI is English only. The labels are literal translations and **provisional**: the real English text and the string keys are in the "References" tab of lot 2, which was not provided |
| CN-V05 | Position of lots 1 to 6 | Branches `telemetrie/lot-1-masquage`, `lot-2-consentement`, `lot-3-adaptateur-posthog`, `lot-4-retrait`, `lot-5-remote-config`, `lot-6-livraison` | `telemetry/lot-1-scrubbing`, `lot-2-consent`, `lot-3-posthog-adapter`, `lot-4-withdrawal`, `lot-5-remote-config`, `lot-6-delivery` | English only. The branch naming of lots is itself not decided by the workflow document (it recommends `<type>/<lot>-<topic>`); see CN-C11 |
| CN-V06 | Lot 6, acceptance recipe, lot 5 step 7 | File `docs/telemetrie.md` | `docs/telemetry.md` | English only. It shares its stem with the directory `docs/telemetry/` where these documents live; the location of the operating procedure is an open point (CN-C11) |
| CN-V07 | All files | French document names "Socle", "Recette", "Index", the tab "References" (French spelling) and the last section "Ecarts corriges" (French spelling) | "Foundation", "Acceptance recipe", the [README](README.md) of this directory, "References" (tab), "Corrections made" | The "Index" of the original (status of each lot) is replaced by the README; the original Index was not provided |
| CN-V08 | Foundation, Repository rules | "Push mode and how the PR is opened: to be specified by the user before the first lot" | States the project rule: pull requests against `v5`, no push to `v5`, the owner merges by rebase | Answered by AGENTS.md and the workflow document |
| CN-V09 | Foundation, Repository rules | "these specification docs remaining in French outside the repository and translated into docs/ when they enter the repository" | "these specification documents being translated into docs/ now that they enter the repository" | The translation is this directory |
| CN-V10 | All files | Placeholders `<jeton>` and `<racine>`; French comments inside code blocks | `<token>` and `<root>`; comments translated | Code, identifiers and regular expressions are unchanged; only comments and placeholders changed |
| CN-V11 | Foundation, lots 1, 3 to 6 | "proposition" | "proposal" | Equivalent to the project status word `Recommended`: written, not validated |
| CN-V12 | All files | The last section (French "Ecarts corriges") ends the file | Same section ("Corrections made"), followed by a `###` "Open points" subsection; "Conformance" blockquotes added at the places where a CN-C entry applies; lot docs link to each other and to the foundation | The `##` section count of every file equals the source. Open points are subsections so that this count is kept |

## Conflicts with the current plan

Each entry: where, what the specification says, what the plan says, the proposed resolution, whether it blocks a lot. The roadmap names the telemetry lots T1 to T6 for lots 1 to 6.

### CN-C01 `:core:logging*` must stay generic
- **Spec**: Foundation (module table, Q13), lot 3 (Exposes), lot 5 (Exposes, Specification): `RemoteConfig`, `RemoteConfigValues`, `RemoteConfigParser`, the flag `vndba-config` (`RC_FLAG_KEY`), `RC_SCHEMA_VERSION`, the payload keys (`error_sample_rate`, `max_message_chars`, `min_supported_app_version`) and the test flags `vndba-test-*` live in `:core:logging-posthog`. `PhHttp` encodes a VNDB behaviour (the VNDB API answers `text`) in a `:core` brick. The consent contracts, `PhScrub`, `PhThrottle` and `TelemetrySettings` are generic.
- **Plan**: H, C3, B8-a; rules `ARCH-DEP-3`, `ARCH-MOD-3`, ADR 0002: remote-config keys, event names and the flag `vndba-config` are VNDBA-specific and belong in a `:data` module; `:core:logging*` stays generic.
- **Proposed resolution**: keep `PostHogErrorReporter`, `Tracking`, `PhContext`, `PhPrefs`, `PhBeforeSend`, `TelemetrySettings` and a generic "read a flag payload" capability in `:core:logging-posthog`. Move `RemoteConfig`, `RemoteConfigValues`, `RemoteConfigParser`, the flag key, the schema version and the payload keys to the telemetry `:data` module (for example `:data:config`, which `preferences.md` already names). Keep `PhHttp` generic: its VNDB remark is a documentation point, not code. Because only `:core:logging-posthog` may import `com.posthog` (lot 3 criterion), the flag-reading API it offers must not leak PostHog types.
- **Blocks**: lot 5 (T5), and the module split of lot 3 (T3).

### CN-C02 Defaults and startup never blocked
- **Spec**: lot 2 (Persistence): `ConsentStore.current()` is a synchronous read, "called once per process", and with DataStore "a single first blocking read, its duration to be measured in lot 6". Lot 3: `startIfAllowed()` is called from `Application.onCreate`, "as early as possible, before the other initialisations", and depends on that consent. Q17: the remote config is re-read at every cold start. Local defaults exist for every remote key (I8).
- **Plan**: G7, P12; rules `PREF-1`, `PREF-2`, `PROD-7`: no preference nor remote-config value can block startup; a snapshot of the preferences is read once, asynchronously, behind the splash screen. The plan also asks that the text of lot 2 be reread against this rule before the lot is run.
- **Proposed resolution**: read the consent from the preference snapshot (asynchronously, behind the splash screen) instead of a blocking read in `Application.onCreate`; `startIfAllowed()` then runs once the snapshot is available. This changes the contract `ConsentStore.current()` and the timing of the crash handler installation (the specification already accepts that a crash in the first hundreds of ms may be missed), so it needs a decision.
- **Blocks**: lot 2 (T2); also lot 3 (start timing).

### CN-C03 Remote-config keys: the `genres` key is missing
- **Spec**: Foundation (decision 6: "remote config v1 = telemetry + minimum version, nothing else"; Q21: payload v1 has `schema_version`, `telemetry` and `min_supported_app_version`, no `features` object); lot 5: any other key is ignored.
- **Plan**: H (new remote-config key `genres`, a list of tag names with a local default), L9 rules; `preferences.md` lists `genres` and "other keys defined by the telemetry specs".
- **Proposed resolution**: add `genres` as an optional key of payload v1 (lot 5 already allows adding optional keys within v1 without changing existing meanings), with the local default list of `preferences.md`, parsed in the `:data` module of CN-C01 and tolerated like every other key (I8). Note a consequence of the specification: the flag is read only after consent (I1), so a user who has not consented always uses the local default genres.
- **Blocks**: lot 5 (T5) as far as the schema is concerned; lot L9 for the use of the key.

### CN-C04 HTTP stack: OkHttp 5.5.1, upload endpoint, test server
- **Spec**: Foundation: expected dependency tree of 8 artifacts including `okhttp` 4.12.1; lot 3: tests with `okhttp3:mockwebserver` 4.12.1 and a check that the tree has exactly the 8 artifacts; the upload is `POST /i/v1/analytics/events`. The specification never says how the PostHog client relates to the application's `OkHttpClient`.
- **Plan**: D1, ADR 0008; rules `DEPS-7`, `QUAL-8`: one `OkHttpClient` shared by Ktor, Coil and PostHog; Gradle resolves OkHttp to 5.5.1; tests use `mockwebserver3` 5.5.1. Gate G4 (roadmap): "PostHog `POST /batch` works under OkHttp 5.5.1" (lot T1), fallback pin OkHttp 4.12.1.
- **Proposed resolution**: (a) the dependency-tree check of lot 3 expects OkHttp 5.5.1 (and okio resolved with it) instead of 4.12.1, so "8 artifacts" becomes "the same 8 artifacts, with versions resolved by the project"; (b) tests use `mockwebserver3` 5.5.1; (c) gate G4 is checked against the real upload endpoint of the specification, and the gate text ("POST /batch") is corrected once the endpoint is confirmed on 7.4.4; (d) decide whether PostHog receives the shared client (the specification does not say whether the core allows it).
- **Blocks**: lot 3 (T3), where PostHog first runs.

### CN-C05 Lot numbering, placement and dependencies versus the roadmap
- **Spec**: lots 1 and 2 depend on nothing; lot 3 on lots 1 and 2; lot 4 on lot 3; lot 5 on lot 3 (and 4); lot 6 on lots 1 to 5. Lot 1 has no PostHog code. Lot 6 is "F-Droid delivery, backup, R8 and device recipe".
- **Plan**: roadmap and §6.5: T1 needs L0 and L1 and carries gate G4 (the PostHog upload) and the rule "nothing VNDBA-specific in `:core:*`"; T2 needs T1 and L1; T3 to T5 need L1 and L2; T6 is "trace deobfuscation" and sits just before L16.
- **Proposed resolution**: keep the specification lot numbers as the content of T1 to T6, and correct the roadmap columns "Needs" and "Gates": G4 moves to T3, T2 does not need T1, T4 and T5 need T3, T6 needs T1 to T5, and the title of T6 is aligned with lot 6 (and with CN-C08). The roadmap itself says that the exact content and numbering of T3 to T5 are defined here.
- **Blocks**: T1 (gate G4 cannot be checked there), T2, T4, T5, T6 (roadmap alignment before each is started).

### CN-C06 Module placement and dependency direction
- **Spec**: `ConsentStore` is implemented "in the module that already owns the preferences"; the screens (`ConsentDialog`, `CrashReportSetting`, `ConsentViewModel`) are in `:app` ("consent screens"); `RemoteConfig` is a `:core:logging-posthog` class. The wrapper is bound in DI in `:app`.
- **Plan**: C2, C5; rules `ARCH-DEP-*`, `ARCH-MOD-4`, `ARCH-MOD-8`: `:feature -> :data` is allowed, `:data` never depends on `:domain`, every `:data` module has a Repository and a DataSource, features never depend on each other, `:core` depends only on `:core`.
- **Proposed resolution** (to confirm): contracts and generic bricks in `:core:logging`; the PostHog adapter in `:core:logging-posthog`; the consent persistence and the remote configuration in the telemetry `:data` module (Repository + DataSource, consent in DataStore as in `preferences.md`); the consent screens in the feature that owns Preferences (`:feature:preferences`), using design-system components from `:domain`; the first-launch dialog hosted by `:app`, which wires navigation callbacks. `:data` then depends on `:core:logging-posthog` for the flag capability (allowed: `:data -> :core`).
- **Blocks**: lots 2 and 5 (T2, T5) before their specification is written.

### CN-C07 Navigation and consent screen placement
- **Spec**: Q14 and lot 2: a dialog at first launch "after the welcome screen" and a row in "the settings screen"; the `canary` build adds an item "Trigger a crash" in the settings.
- **Plan**: G3, `navigation-and-screens.md`: four destinations (My VN list, Search, Explore, Settings); Settings has two entries, Preferences and Login; the consent setting sits in Settings, Preferences (`preferences.md`). No "welcome screen" exists in the screen inventory.
- **Proposed resolution**: the consent row goes in Settings, Preferences (already stated in the product docs); the first-launch dialog is shown over the first screen once the startup snapshot of CN-C02 is read, and the meaning of "after the welcome" is decided in lot L6/T2; the canary item goes in Preferences in the `canary` variant only.
- **Blocks**: lot 2 (T2) for the display condition.

### CN-C08 R8: `-dontobfuscate` and trace deobfuscation
- **Spec**: Q16 and lot 6 (section 4): R8 with `-dontobfuscate` and `-keepattributes SourceFile,LineNumberTable`, "for readable traces without a mapping file" (a proposal).
- **Plan**: A6, §4 item 6; rule `BUILD-9`: R8 obfuscation stays on by default with `-keepattributes SourceFile,LineNumberTable` and `-renamesourcefileattribute SourceFile`; `-dontobfuscate` was abandoned; `mapping.txt` is kept for every release. The roadmap calls T6 "trace deobfuscation through the `mapping.txt` of each release" and notes that PostHog support for it is not verified.
- **Proposed resolution**: drop `-dontobfuscate` from lot 6; keep the `-keepattributes` line; specify in T6 how traces are read with the release `mapping.txt` (and whether PostHog can use it). The measurements of the specification (R8 APK size) were taken with the project settings of the prototype and must be repeated with obfuscation on.
- **Blocks**: lot 6 (T6).

### CN-C09 Recipe on a real device
- **Spec**: lot 6 and acceptance recipe: crash, SIGKILL and `force-stop` on a real device, withdrawal timing on a mobile network, cold start before/after (5 measurements), restore from a backup; lot 3: `enable()` duration on a real device decides synchronous or background.
- **Plan**: rules `ROAD-6`: no physical phone is available; measurements are taken on an emulator and reported as "emulator, indicative".
- **Proposed resolution**: run the recipe on an emulator, report each figure as "emulator, indicative", and keep a list of the points that cannot be settled without a phone (mobile network timing, real SIGKILL behaviour); or the project owner supplies a device for lot 6.
- **Blocks**: lot 6 (T6) acceptance; lot 3 decision "synchronous or background".

### CN-C10 Scanner mode in CI
- **Spec**: lot 6: a CI task that runs the scanner on the source code, the release APK and the R8 APK, failing "at the first problem".
- **Plan**: I1; rules `FDR-5`, `QUAL-9`: the scanner runs in APK mode in CI and its JSON output is parsed; source mode does not read the version catalog and its exit code is unreliable.
- **Proposed resolution**: the task runs in APK mode on the release APK (R8 follows the project defaults, see CN-C08) and fails when the parsed JSON `errors` is not empty; the source-mode run is dropped or kept informational.
- **Blocks**: lot 6 (T6).

### CN-C11 One lot, one branch, one pull request; branch names; location of operating docs
- **Spec**: Foundation: "one lot = one branch = one reviewable PR"; branch names `telemetrie/lot-N-...`.
- **Plan**: rule `ROAD-1`: a lot is one or more discussions and one or more pull requests; the workflow document recommends `<type>/<lot>-<topic>` and states that lot branch naming is not decided.
- **Proposed resolution**: apply the project rule (one or more pull requests per lot) and the project's decision on branch names once it is taken; the translated names in CN-V05 are provisional. Place the operating procedure (`docs/telemetry.md` in CN-V06) where the owner decides.
- **Blocks**: nothing.

### CN-C12 `canary` build variant: not in the plan
- **Spec**: Q23 (proposal) and lot 6: a build type derived from `release` with the identifier suffix `.canary`, the test-project token and a "Trigger a crash" item; never published on F-Droid.
- **Plan**: no decision. The release pipeline (A8, `BUILD-10`) builds one `release` variant by GitHub Actions on a tag; the plan lists no second build type.
- **Proposed resolution**: decide in lot 6 whether the canary exists, and if so how the pipeline builds it (a `workflow_dispatch` artifact only, never a release asset), and record a decision record.
- **Blocks**: lot 6 (T6) recipe points 1 and the release canary of the operating procedure.

### CN-C13 Test stack: Robolectric and `MockWebServer`
- **Spec**: Foundation (Tests): Robolectric + `MockWebServer` for the adapter; lots 2 to 5 rely on Robolectric (including the Compose tests of lot 2).
- **Plan**: rules `QUAL-8`, `TEST-2`, `TEST-6`: `mockwebserver3` 5.5.1; Robolectric 4.18.1 only when justified in the pull request; fakes preferred to mocks; layouts and insets are checked on the emulator, not with Robolectric.
- **Proposed resolution**: justify Robolectric in the pull request of lot 3 (the Android framework APIs used by the adapter: `SharedPreferences`, `Looper`, `Application`), use `mockwebserver3`, and run the Compose tests of lot 2 with the project's policy for UI tests.
- **Blocks**: nothing; the justification is part of the pull requests.

### CN-C14 State and ViewModel rules for the consent screens
- **Spec**: lot 2: `ConsentViewModel` with `ConsentUiState(showPrompt, checked, busy)` and actions `accept()`, `decline()`, `dismissPrompt()`, `toggle(granted)`; `ConsentState` exposing a `StateFlow`.
- **Plan**: rules `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-9`, `ARCH-STATE-10`, `ARCH-STATE-12`: one private `MutableStateFlow` per datum, one `uiState` built with `combine` and `stateIn`, `Route`/`Screen` split, no ViewModel in a composable, stable parameters only.
- **Proposed resolution**: write the screens as `ConsentRoute` + `ConsentScreen` with the ViewModel shaped by those rules; `busy`, `showPrompt` and the checked state become separate flows combined into `uiState`; the one-shot "prompt shown once per process" flag stays in the ViewModel.
- **Blocks**: nothing; applied when lot 2 is specified.

### CN-C15 Root package of `:core:logging`
- **Spec**: lots 1 and 2: package `<root>.core.logging.scrub` and `<root>.core.logging.consent`; `PostHogErrorReporter` and the modules live under `:core`.
- **Plan**: `ARCH-DEP-3` and the Konsist rule of the dependency rules: no type name or package segment in the sources of `:core` contains `Vn`, `Vndb` or `Vndba`. The application id is `org.vndba.app`; if `<root>` is the application package, every package of `:core` contains the segment `vndba`.
- **Proposed resolution**: decide the root package of `:core` modules once, in lot L0 (the problem is general, not specific to telemetry), for example a root without the project name for `:core`.
- **Blocks**: nothing specific to telemetry; the decision belongs to lot L0.

## Checked, nothing found
The specifications were searched for the following; none appears, so no entry exists:
- Wishlist or list "priority" and any local-only data.
- `myvnlist` and old module names (`:core:model`, `:core:database`).
- `TextFieldState` and `rememberTextFieldState`.
- A JDK version other than 21, Foojay, `org.gradle.java.home`.
- Local release builds as a delivery path (the only mention is "local, CI and F-Droid builds use the same token", which is about the token, not about release signing).
- `GitLab` as our platform, "merge request", GitLab CI (CN-V03).
- Backup: lot 6 section 3 is conditional on the current policy and is consistent with the project rule `SEC-4` (`android:allowBackup="false"` with extraction rules): if the backup is disabled there is nothing to add and the test passes.
