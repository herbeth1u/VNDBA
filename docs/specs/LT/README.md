# Lot LT - Telemetry
Purpose: ask for the consent on a first screen, send the crash and error reports of those who accept, read the remote configuration, and publish the privacy policy, so that the later lots only add keys.
Status: draft, last reviewed 2026-12-26

## Identification
- Needs: LA, L1, L2, L5 and L6, merged. Base: `v5`. It comes before L7. It replaces the lots LL, T1 to T6 and the acceptance recipe.
- Consumes: the reactions of LA, the design system of L1, the HTTP factory and the VNDB client of L2, the token page of L4 and L5, the Preferences screen of L6. The table is in [contracts](contracts.md#consumes).
- Exposes: `Consent` in `UserPreferences`, `RemoteConfigRepository` and its 22 keys, `TelemetrySettings`, `FeatureFlagReader`, `ErrorReporter.reload`, `VndbClientSettingsProvider`, `PhScrub`, `ConsentTestRule`. The signatures are in [contracts](contracts.md#exposes).
- Risk: high. A mistake sends data that the user refused. The invariants LT-I1 to LT-I6 cover it, and each has a test.

## Scope
In, in order:
1. ADR 0032 and the amended documents (step 1).
2. The masking, the volume guard, the generic contracts (step 2).
3. The privacy policy page (step 3).
4. The PostHog backend: start, capture, crash, stop (step 4).
5. The consent in the preferences, the two new stores, the remote configuration, and the code that reads it: the VNDB client, the ages of the synchronisation, the page of the token (step 5).
6. The Welcome screen, the section "Privacy" of Preferences, the reaction of `AppViewModel`, four instrumented tests, the journeys (step 6).
7. The recipe on the real service, the operations document, the closing (step 7).

Out:
- Usage statistics, `identify`, screen captures: never (`TEL-3`, `TEL-I4`).
- The effect of `genres`: L9. The effect of `min_supported_app_version`: L16.
- The F-Droid review, the listing and the check of the published release: L16.

## Modules touched
| Module | Change | Edges (all checked against `ARCH-DEP-1`) |
|---|---|---|
| `:core:common`, `:core:info`, `:core:logging`, `:core:network`, `:core:testing` | the generic bricks | none |
| `:core:logging-posthog` (new, pure JVM) | everything | `:core:logging`, `:core:common`, `:core:info`, `:core:network` |
| `:support:vndbclient`, `:support:vndbtesting` | the settings read at the first use | none |
| `:data:preferences` | the consent | none |
| `:data:telemetry` (new, pure JVM) | everything | `:core:common`, `:core:info`, `:core:logging` |
| `:data:config` (new, pure JVM) | everything | the same |
| `:data:session` | hands the remote settings to the VNDB client | `:data:config` |
| `:data:vnlist` | the ages are given by the caller | none |
| `:domain:telemetry` (new, pure JVM) | everything | `:data:preferences`, `:data:config`, `:data:telemetry`, `:core:logging` |
| `:domain:vnlist` | reads the two ages | `:data:config` |
| `:domain:web` | `TOKEN_PAGE_URL` is deleted | none |
| `:feature:welcome` (new, Android) | everything | `:domain:designsystem`, `:domain:web`, `:data:preferences`, `:data:config`, `:core:common`, `:core:logging` |
| `:feature:preferences` | the section "Privacy" | `:data:config`, `:domain:web` |
| `:feature:login`, `:feature:vnlist` | the address of the token page | `:data:config` |
| `:app` | the screen, the reaction, the token, the tests | `:feature:welcome`, `:domain:telemetry`, `:data:config`, `:core:logging-posthog` |
| `build-logic` | the token of a build | none |

One library is added, already validated (`DEPS-8`): `com.posthog:posthog` 7.4.4. Any other module or library: stop.

## Rules applied
- Telemetry: `TEL-1` to `TEL-17`. Step 1 amends `TEL-1`, `TEL-7`, `TEL-12`, `TEL-13`, `TEL-14`, `TEL-15`, `TEL-17`, `TEL-I2`, `TEL-I7`, `TEL-I8`, and `API-CLI-13` of the [client rules](../../api/client-rules.md). Owner: [foundation](../../telemetry/00-foundation.md).
- Product: `PROD-5`, `PROD-6`, `PROD-7`, `PREF-1`, `PREF-2`. Owners: [overview](../../product/overview.md), [preferences](../../product/preferences.md).
- Modules and dependencies: `ARCH-DEP-1`, `ARCH-DEP-3`, `ARCH-DEP-10`, `ARCH-MOD-4`, `ARCH-MOD-9`, `ARCH-MOD-12`, `DEPS-7`, `DEPS-8`, `BUILD-6`, `BUILD-7`, `BUILD-10`. Owners: [dependency rules](../../architecture/dependency-rules.md), [modules](../../architecture/modules.md), [dependencies](../../architecture/dependencies.md), [build](../../architecture/build-and-toolchain.md).
- State and UI: `ARCH-STATE-5`, `ARCH-STATE-6`, `ARCH-STATE-9`, `ARCH-STATE-10`, `ARCH-STATE-12`, `ARCH-STATE-17` (amended by step 1), `ARCH-STATE-18`, `ARCH-STATE-19`, `ARCH-STATE-21`, `ARCH-STATE-22`, `ARCH-NAV-1`, `ARCH-NAV-10`, `UI-1`. Owners: [state and ViewModels](../../architecture/state-and-viewmodels.md), [navigation](../../architecture/navigation-and-adaptive.md), [UI principles](../../product/ui-principles.md).
- Security: `SEC-2`, `SEC-4`, `SEC-9`, `SEC-10`, `SEC-12`. Owner: [security and privacy](../../architecture/security-and-privacy.md).
- Tests and quality: `TEST-3`, `TEST-8`, `TEST-9`, `TEST-11`, `TEST-12`, `TEST-13`, `QUAL-2`, `QUAL-6`, `QUAL-7`, `QUAL-9`, `QUAL-10`, `SPEC-16`, `SPEC-17`. Owners: [testing](../../process/testing.md), [quality gates](../../architecture/quality-gates.md), [writing specs](../../process/writing-specs.md).

## Questions answered
| ID | Question | Answer (final) | Decided by |
|---|---|---|---|
| Q1 | Is the privacy policy (LL) a lot of its own? | No, it is part of LT | owner, 2026-12-26 |
| Q2 | Where is the page, and which contact does it give? | `https://herbeth1u.github.io/VNDBA/privacy/`, and the address `vndba.app@gmail.com` | owner, 2026-12-26 |
| Q3 | How does the app open the page? | In a custom tab, as the page of the token | owner, 2026-12-26 |
| Q4 | What does the Welcome screen say? | The text of [behaviour](behaviour.md#the-welcome-screen). "Your IP address is not stored" needs the setting "Discard client IP data" | owner, 2026-12-26 |
| Q5 | What does Preferences show? | A section "Privacy" with the switch "Send crash reports", its description of one sentence, and the row "Privacy policy". No dialog | owner, 2026-12-26 |
| Q6 | What does the message of an unexpected HTTP status hold? | Replaced by Q18 | owner, 2026-12-26 |
| Q7 | Which limits on the non-fatal reports? | 20 per process, with a remote key. No limit per identical error | owner, 2026-12-26 |
| Q8 | Which addresses can the remote key of the token page give? | `https`, on `vndb.org` or one of its subdomains. Another one is ignored | owner, 2026-12-26 |
| Q9 | Which bounds for the remote numbers of VNDB? | A minimum and no maximum: 60 s for the fresh age, 3,600 s for the full read | owner, 2026-12-26 |
| Q10 | How is the real service tested? | With a local release build on the test project, through a Gradle property. No shell application. CI and F-Droid always use the production token | owner, 2026-12-26 |
| Q11 | Which tests go beyond the JVM? | Instrumented Compose tests on both emulators of the CI, and one journey. No Robolectric | owner, 2026-12-26 |
| Q12 | Do the specifications show the screens? | Yes. Each screen that a lot creates or changes has images, rendered from a Compose prototype that is not committed. It becomes the rule `SPEC-18` | owner, 2026-12-26 |
| Q13 | Does the app name PostHog to the user? | No: the texts of the app say "a crash reporting tool". The privacy policy page keeps the name and the two addresses | owner, 2026-12-26 |
| Q14 | Where is the consent stored? | In `:data:preferences`, as `UserPreferences.crashReports`. No module `:data:consent`. The anonymous identifier stays in `:data:telemetry`. This amends `TEL-15` and ADR 0031 | owner, 2026-12-26 |
| Q15 | How does the code read a flag? | `reader.flag<T>(key)`, which returns the converted value or null. A flag that is absent, not convertible or out of its bounds gives its default | owner, 2026-12-26 |
| Q16 | How do the remote settings reach the VNDB client? | They are plain values of `RemoteConfig`, read through `config` like the others. `:data:session` hands them to the client, and `:data:config` depends on no `:support` module | owner, 2026-12-26 |
| Q17 | Is a request that was already waiting blocked after a refusal? | No. No logic is added for a request that ends within a second of the change. The rest of the stop is kept: wait, opt out, close, delete | owner, 2026-12-26 |
| Q18 | Where are the messages masked? | In `PhScrub` only, in the same way for every type of exception. The network errors keep their complete message, `Malformed` included, and an error that is eligible is always sent. This amends L2 (invariant L2-I12) | owner, 2026-12-26 |
| Q19 | Who creates the flags in PostHog? | The agent, in the test project and in the production project, with a personal key of the owner | owner, 2026-12-26 |

### Architect decisions
The owner validates these by merging the pull request that holds this specification. Each is written as final in the other files.
| Decision | Value | Where |
|---|---|---|
| Number of lots | one, in seven pull requests | [steps](steps.md#pull-requests) |
| Order of the two buttons | "Decline", then "Accept", with the same style and the same width | [behaviour](behaviour.md#the-welcome-screen) |
| Gate of the start | the splash waits for the stored consent, never for PostHog. This amends `ARCH-STATE-17` | [behaviour](behaviour.md#the-choice-of-the-screen-in-appviewmodel) |
| Two choices close to each other | one `reload()` at a time, which reads the stored consent | [behaviour](behaviour.md#start-and-stop-of-posthog) |
| Lazy parameters of `PostHogAnalytics` | they break a cycle of Koin | [contracts](contracts.md#5-the-posthog-backend-corelogging-posthog-new-module) |
| Read failure of the three stores | not reported: the report reads them | [behaviour](behaviour.md#failures-of-the-files) |
| A failure of the masking | the event is sent, with `<redacted>` in place of its messages | [behaviour](behaviour.md#phbeforesend) |
| An answer without any flag | treated as a failure, so the quota cannot erase the values | [behaviour](behaviour.md#the-refresh-of-the-remote-configuration) |
| Settings of the VNDB client | read once per process, at the first request | [behaviour](behaviour.md#the-first-use-of-the-vndb-client) |
| Waits and number of retries | they fall back together | [behaviour](behaviour.md#the-flags) |
| Key `genres` | without a namespace | [behaviour](behaviour.md#the-flags) |
| Documents of the first design | kept as superseded, because merged specifications link to them | [steps](steps.md#steps) |

## Reading order
| Order | File | Read when |
|---|---|---|
| 1 | [README.md](README.md) | always |
| 2 | [contracts.md](contracts.md) | always |
| 3 | [behaviour.md](behaviour.md) | always |
| 4 | [steps.md](steps.md) | always |
| 5 | [tests.md](tests.md) | always |
| 6 | [references.md](references.md) | only when a step or a criterion cites it |
| 7 | [errata.md](errata.md) | before correcting a document, and at the end of the lot |

## Known risks
- A search term or a part of an answer from VNDB can be in the message of an error. It is accepted (`TEL-5`, Q18), and both the Welcome screen and the policy say it.
- `PostHogContext` and `httpClient` are internal to the library, without a guarantee. The version is pinned, and the tests of step 4 are replayed at each upgrade.
- A crash before PostHog has started is lost.
- `:data:vnlist`, `:data:vndetails`, `:data:vncards` and `:data:stats` use `VndbApi` and get its settings only because `:data:session` is loaded. `AppModuleTest` fails if it is not.
- A wrong remote value of the VNDB client can slow the app or exceed the limit of VNDB. The owner tries a value in the test project first.
- The privacy page is a promise. It is changed before the data that is sent.
- The retention of one year is the one of the events on the free plan. The page says "one year"; if PostHog says otherwise in the project, the page is corrected in step 7.
- F-Droid can ask for an anti-feature. L16 handles it.

## Stop conditions
Stop and ask the owner if:
- step 3 is merged and GitHub Pages is not enabled with the source "GitHub Actions" (settings of the repository, the owner only);
- step 5 starts and the owner has not created the production project (EU region) with "Discard client IP data" and "Exception autocapture" on, or has not given its `phc_` token;
- step 7 starts and the owner has not created the test project, or has not put a personal key of each account in the environment variables `POSTHOG_TEST_PERSONAL_API_KEY` (scopes `feature_flag:write` and `query:read`) and `POSTHOG_PRODUCTION_PERSONAL_API_KEY` (scope `feature_flag:write`), and the token of the test project in `POSTHOG_TEST_PROJECT_TOKEN`. The agent creates the 22 flags in both projects with the two keys (Q19), and never an account or a project;
- the gate G4 fails, a test of `PostHogStopTest` is unstable, or R2 shows an IP address;
- a step needs a library or a module that this document does not list, or a rule of `AGENTS.md` blocks it;
- M1 or M2 exceeds its alert level;
- the only attached device is a physical phone.

## Open points
- Confirm at implementation: the SHA of the three actions of GitHub Pages. Rule: the latest stable release of each on the day of step 3. Fallback: none, stop if one has no release.
- Confirm at implementation: `verify()` accepts the `extraTypes` of step 5. Rule: add a type only for a parameter that a definition builds itself, and name it in the comment. Fallback: the same list with the type that the message of `verify()` names.
- Confirm at implementation: `am crash` reaches the handler of PostHog. Rule: R2 receives the event. Fallback: a temporary `throw` in `MainActivity`, not committed.
- Confirm at implementation: the request of the PostHog API that creates a flag of the type "remote configuration". Rule: read the reference of the feature flags in the API of PostHog, create one flag in the test project, and check that the app reads its value. Fallback: the owner creates the flags by hand, from the table of `operations.md`.
- Deferred to L9: the reader of `genres`. Until then: the value is stored and read by no screen.
- Deferred to L16: what the app does below `min_supported_app_version`. Until then: the value is stored and read by no screen.
- Deferred to L16: the question to the F-Droid reviewers on the telemetry, the draft of the metadata, the crash of the published release, and the equality of `mapping.txt` between the two builds (gate G3). Until then: the scanner runs on each pull request.
- Deferred to L16: the behaviour at the limit of the free quota of the errors. Until then: the limit per process bounds the volume.
