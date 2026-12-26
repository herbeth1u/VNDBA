# ADR 0032: Telemetry in one lot: one volume limit, one test build, and a VNDB client that connects at its first use

Purpose: record how the telemetry is delivered, where the consent is stored, how messages are masked and errors limited, how PostHog stops, and how the remote configuration reaches its readers.
Status: Accepted. Amends [0014](0014-telemetry.md), [0015](0015-consent-flow-and-welcome-screen.md), [0020](0020-startup-reactions-in-the-app-view-model.md), [0022](0022-vndb-client-in-two-support-modules.md), [0027](0027-list-synchronisation-by-a-full-read.md) and [0031](0031-preferences-image-levels-and-theme-at-startup.md)
Date: 2026-12-26

## Context
- The first design split the telemetry into six lots, T1 to T6, an acceptance recipe and a lot LL for the privacy policy. They share one design, and four of them deliver nothing that can be used alone.
- [ADR 0014](0014-telemetry.md) reserved the test project of PostHog to an independent shell app, and left the volume limits as a proposal.
- [ADR 0015](0015-consent-flow-and-welcome-screen.md) put the consent in a module of its own, `:data:consent`. Since then, lot L6 created `:data:preferences`, which stores every other choice of the user.
- [ADR 0020](0020-startup-reactions-in-the-app-view-model.md) makes the effect of a reaction hold the splash until it returns. The stop of PostHog can take 3 seconds.
- [ADR 0022](0022-vndb-client-in-two-support-modules.md) and [ADR 0027](0027-list-synchronisation-by-a-full-read.md) left open how the remote values reach the VNDB client and the synchronisation, and with which bounds.
- [ADR 0031](0031-preferences-image-levels-and-theme-at-startup.md) reports a failed read of the preferences. Once the consent is in this file, a report reads the file that has just failed.
- Startup is never blocked (`PROD-7`), nothing is sent without a consent (`SEC-10`, `TEL-3`), and `:app`, `:feature` and `:domain` do not see `:support` (`ARCH-DEP-10`).

## Decision
Status: Decided by the project owner on 2026-12-26 (Q1 to Q19 of the [specification](../specs/LT/README.md#questions-answered)).
- **Privacy policy** (Q1 to Q3). The page is part of LT. It is at `https://herbeth1u.github.io/VNDBA/privacy/`, gives the contact address of the project, and opens in a custom tab.
- **Screens** (Q4, Q5, Q12, Q13). The texts of the Welcome screen are fixed. "Your IP address is not stored" needs the setting "Discard client IP data" of PostHog. Preferences gets a section "Privacy" with the switch "Send crash reports" and the row "Privacy policy", without a dialog. A specification shows its screens (`SPEC-18`). The texts of the app say "a crash reporting tool"; only the page names PostHog.
- **Volume** (Q7, `TEL-12`). At most 20 non-fatal reports per process, with a remote key. There is no limit per identical error, and a crash always passes.
- **Remote bounds** (Q8, Q9). The remote address of the token page is `https`, on `vndb.org` or one of its subdomains. The numbers of VNDB have a minimum and no maximum: 60 s for the fresh age of the list, 3,600 s for the age of the full read.
- **Tests** (Q10, Q11, `TEL-1`, `TEL-14`). The real service is tested with a local release build whose token is replaced by the Gradle property `vndba.posthogToken`. There is no shell app. CI and F-Droid always use the production token. Instrumented Compose tests and one journey go beyond the JVM. No Robolectric.
- **Consent** (Q14, `TEL-15`). It is a preference, `UserPreferences.crashReports`, in `:data:preferences`. The module `:data:consent` is not created. The anonymous identifier stays in `:data:telemetry`.
- **Flags** (Q15, Q16, `TEL-7`). `reader.flag<T>(key)` returns the converted value or null. A flag that is absent, not convertible or out of its bounds gives its default. The settings of the VNDB client are plain values of `RemoteConfig`; `:data:session` hands them to the client, and `:data:config` depends on no `:support` module.
- **Stop** (Q17, `TEL-I2`). A request that was already waiting when the user refuses can still end, within about a second. No logic is added for it. The rest of the stop is kept: wait, opt out, close, delete.
- **Masking** (Q18, replaces Q6; `TEL-I7`). `PhScrub` is the only place that masks, in the same way for every exception. The network errors keep their complete message, `Malformed` included, and an error that is eligible is always sent. This amends the invariant L2-I12 of lot L2.
- **Flags in PostHog** (Q19). The agent creates them, in the test project and in the production project, with a personal key of the owner.

Status: Decided, by the merge of the specification, for the choices of the architect.
- The telemetry is one lot, in seven pull requests.
- "Decline" comes before "Accept", with the same style and the same width.
- The splash waits for the stored consent, never for PostHog. The effect only starts the dispatch in `viewModelScope` (`ARCH-STATE-17`).
- One `reload()` runs at a time and reads the stored consent itself, so the last choice wins.
- The parameters `settings` and `httpClient` of `PostHogAnalytics` are `Lazy`: they break a cycle of Koin.
- A failed read of the three stores (preferences, identifier, remote configuration) is not reported, because the report reads them. A corrupted file still is.
- When the masking fails, the event is sent with `<redacted>` in place of its messages.
- An answer without any known flag is a failure, so the quota cannot erase the stored values (`TEL-13`).
- The VNDB client reads its settings once per process, before its first request.
- The number of retries and the list of waits fall back to their defaults together.
- The key `genres` has no namespace.
- The documents of the first design stayed, as superseded, until the end of the lot. They are deleted, and the links of the merged specifications lead to LT (owner, 2026-12-27).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Seven lots, T1 to T6 and the recipe, and LL apart | They share one design. The page describes what the telemetry sends, so both change together |
| A shell app for the test project | One more application module to maintain, for what a local release build does |
| A limit per identical error, with a fingerprint | PostHog groups the errors, and one limit per process bounds the volume |
| Leave the body out of the messages of the network errors | Messages are treated in the same way whatever the exception, and `PhScrub` masks them |
| Drop an event whose masking failed | The error is lost, while its type and its trace can still be sent |
| Wait for the end of the dispatch before the first screen | A refusal can take 3 s, on a splash |
| A gate in the HTTP client that blocks the requests after a refusal | A request that ends within a second of the change is not a violation of the choice |
| `collectLatest` on the consent | It cancels a stop in progress |
| Read the thirteen values of the VNDB client at each request | The bucket and the timeouts are built once, and a change during a session has no use |
| Read them in the Koin definition, with `runBlocking` | It blocks the thread that creates the ViewModel (`PROD-7`) |
| `:data:config` depends on `:support:vndbclient` | The configuration would know one of its readers |
| A module `:data:vndbclient` for the binding of the settings | One more module for one definition |
| Open `:support` to `:app`, `:feature` and `:domain` | A screen could call `VndbApi` and go round the repositories (`ARCH-DEP-10`) |
| Keep the last good value of an invalid flag | A null has one meaning, and deleting a flag must bring its default back |
| Report the read failure of the three stores | The report reads the same stores: endless loop |
| A module `:data:consent` with its own file | The consent is a choice of the user like the others, and one repository is enough |
| The anonymous identifier in the preferences too | It is not a choice of the user, and no screen shows it |
| `ACTION_VIEW` for the page | The app already has custom tabs |
| Deobfuscation by PostHog | Its tool is not a validated library, and `retrace` is enough |

## Consequences
- This record changes `TEL-1`, `TEL-7`, `TEL-12` to `TEL-15`, `TEL-17`, `TEL-I2`, `TEL-I7`, `TEL-I8`, `API-CLI-13`, `ARCH-STATE-17` and `SPEC-16`.
- A new remote key is added to `:data:config`, to the table of [preferences](../product/preferences.md#remote-configuration) and to the operations document of the telemetry.
- A search term or a part of an answer from VNDB can be in the message of a report. The Welcome screen and the privacy policy say it. This is accepted (`TEL-5`).
- A crash before PostHog has started is lost. This is accepted.
- A new value of a VNDB client flag applies at the next process.
- `:data:vnlist`, `:data:vndetails`, `:data:vncards` and `:data:stats` get the settings of the client only because `:data:session` is loaded. `AppModuleTest` checks it.
- A wrong remote value can slow the app or exceed the limit of VNDB. The owner tries a value in the test project first.
- The privacy page is a promise: it changes before the data that is sent.

## Evidence summary
Measured on 2026-12-26 on the JVM (Windows, OkHttp 5.5.1, a local server, clear text), indicative, with throwaway prototypes. The details are in the [references of lot LT](../specs/LT/references.md#prototypes-and-measurements).
- Upload: PostHog 7.4.4 sends an error through an `OkHttpClient` 5.5.1 that the project gives it. An answer to the flags that is limited by the quota counts as a success for the library (read in its source).
- Stop: 26 to 77 ms when the server answers (20 runs), 3,004 to 3,025 ms when it fails, is down or holds its answer (16 runs). Without a gate, a waiting request leaves 24 to 78 ms after the opt-out. Without a repeated deletion, 3 runs of 5 left one event on disk.
- Restart: with the opt-out persisted, a new consent in the same process captured nothing. With `persistOptOut = false` it works.
- Masking: with the rules of the first design, 27,343 random messages of 200,000 changed at a second pass; with the corrected ones, none.
- Not tested: the real service, a physical device, and the behaviour at the quota of the errors.

## Open points
- The upload under OkHttp 5.5.1 in the module itself, then on the real service (gate G4): lot LT, pull requests 4 and 7.
- The opinion of the F-Droid reviewers on the telemetry, and the behaviour at the quota of the errors: lot L16.
