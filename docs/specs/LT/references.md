# Lot LT - References
Purpose: keep the evidence behind the decisions of lot LT: hypotheses, prototypes, measurements, rejected options and sources.
Status: draft, last reviewed 2026-12-26

## Hypotheses
| ID | Hypothesis | Verdict | Evidence |
|---|---|---|---|
| H1 | PostHog 7.4.4 uploads through an `OkHttpClient` 5.5.1 that we give it (gate G4) | Confirmed on the JVM | [P1](#p1-the-upload-and-the-flags) |
| H2 | One request brings every flag, with payloads of any JSON type, and a disabled flag keeps its payload | Confirmed | [P1](#p1-the-upload-and-the-flags) |
| H3 | A success of the reload means that the flags are there | False: an answer limited by the quota is a success too | [P1](#p1-the-upload-and-the-flags) |
| H4 | A flush, an opt-out and a close are enough to stop | False: a request can still leave (accepted, Q17), and a file can stay | [P2](#p2-the-stop) |
| H5 | PostHog can start again in the same process | Confirmed, with `persistOptOut = false` only | [P2](#p2-the-stop) |
| H6 | A crash is written before the process dies | Confirmed | [P3](#p3-the-crash) |
| H7 | The masking of the first design is stable when it runs twice | False for a URL with a query. Corrected | [P4](#p4-the-masking) |
| H8 | The IP address is not stored by PostHog | Confirmed by its documentation, when "Discard client IP data" is on. To read in the project of the owner (R2) | [Sources](#sources) |

## Prototypes and measurements
The prototypes P1 to P3 ran on the JVM, on Windows, with OkHttp 5.5.1, `mockwebserver3` 5.5.1 and clear text, on 2026-12-26. They are indicative and not committed.

### P1 The upload and the flags
- `setup` sends `GET /array/<token>/config`. An error sends `POST /i/v1/analytics/events`, not compressed, with `Authorization: Bearer <token>`. The `distinct_id` is the UUID given, `$exception_list` holds the causes and the suppressed exceptions, and `$geoip_disable` is set.
- The body of `/flags/?v=2` has `$anon_distinct_id`, `$device_id`, `geoip_disable`, `api_key`, `group_properties`, `distinct_id`, `timezone` and `groups`. The time zone is therefore on the privacy page.
- The payloads arrive as `Double`, `Integer`, `String` or `ArrayList`. A disabled flag returns its payload. A malformed payload and an absent one both give null.
- A 500 gives `errorsLoading = true` after one request. In the source of the library, an answer limited by the quota gives `errorsLoading = false` and leaves the flags as they were: in a new process, none.
- `/config` uses `eu-assets.i.posthog.com` only when the host is the default one.

### P2 The stop
| Case | Runs | Duration of the stop | After it |
|---|---|---|---|
| The server answers | 10, then 10 | 26 to 53 ms, then 51 to 77 ms | 3 events of 3 received, no late request, no file |
| The server answers 500 | 10 | 3,004 to 3,025 ms | no late request, no file with the repeated deletion |
| The server is down | 3 | 3,015 to 3,025 ms | the same |
| The server holds its answer, with the gate | 3 | 3,007 to 3,024 ms | the same |

- These runs had a gate in the HTTP client that blocked every request after the refusal. The gate is not in the lot (Q17). Without it, a request that was waiting left 24 to 78 ms after the opt-out.
- Without the repeated deletion, 3 runs of 5 left one `.event`. With it, 0 or 1 repetition was needed. 40 repetitions of 25 ms are one second.
- With the opt-out persisted by default, a new consent in the same process captured nothing. With `persistOptOut = false`, it sent one `/config` and one event, with one crash handler.
- `PostHog.with` leaves 7 threads per instance after `close()`. The shared instance has 6 executor threads and 3 timers.

### P3 The crash
- `beforeSend` runs on the crashing thread. The handler of before is called once, and one event of level `fatal` is stored. After a stop, a crash sends nothing and stores nothing.
- A `/config` with "exception autocapture" switched off removes the handler.
- From the earlier design: with a flush at the start, the crash of the process before is sent in 0.55 to 1.2 s (18 runs of 18), against 30.5 to 30.9 s without.
- A `beforeSend` that throws drops the event.

### P4 The masking
A model of the nine rules in Python, with the first 26 pairs of the corpus and 200,000 random messages, on 2026-12-26.
- The corpus gives the expected results.
- With the rules of the first design, 27,343 messages of 200,000 changed at the second pass: the expression 6 stops at the `>` of `?<query>`, so the second pass added a `>`. With the two exceptions of [maskUrl](behaviour.md#maskurl-and-maskpath), none of 200,000 changed.
- When the parts are separated by a space, no sensitive value was left. When they are glued, 32 messages kept a JWT, because `\b` does not match between two letters. The leak is accepted.

### P5 The screens
The images of [behaviour](behaviour.md#the-welcome-screen) are rendered by `android preview render` from a prototype that is not committed, on 2026-12-26. The first rendering showed two defects, corrected in the text: at the font scale 2 the labels of the two buttons broke in the middle of the word, and the link was not aligned with the text above it.

### P6 The conversion of the flags
Read with kotlinx.serialization 1.13.0 on the JVM, on 2026-12-26, with `decodeFromJsonElement(serializer(type), element)`. The results are the rows with a payload in [the conversions](tests.md#the-conversions-of-a-flag). `NaN` and an infinite number fail to convert to a `Double`. A list read as an `Int` or as a `String` throws an `IndexOutOfBoundsException`, so the reader catches every `Exception`.

### P7 The messages of the decoder
Read with kotlinx.serialization 1.13.0, on 2026-12-26, for seven bodies that hold a marker. A message ends with `JSON input:` and the body, which the rule 1 of the masking removes. When an element is decoded alone (`VndbApi.decode`), the message can also quote the wrong value before that, for example `Failed to parse literal 'SECRETBODY' as an int value`: this leak is accepted, and the Welcome screen and the privacy page say that a part of an answer can be sent. A `MissingFieldException` names the field and the class only.

## Rejected options
| Option | Why it is rejected |
|---|---|
| Seven lots, T1 to T6 and the recipe | They share one design, and four of them deliver nothing that can be used alone. One lot in seven pull requests keeps the reviews small |
| LL as a lot of its own | The page describes what the telemetry sends, so both change together (owner, Q1) |
| A shell application for the test project | One more application module to maintain, for what a local release build does (owner, Q10) |
| A limit per identical error, with a fingerprint | PostHog groups the errors. One limit per process bounds the volume (owner, Q7) |
| Leave the body out of the messages of the network errors | Messages are treated in the same way whatever the exception, and `PhScrub` masks them (owner, Q18) |
| Drop an event whose masking failed | The error is lost. With `<redacted>` in place of its messages, its type and its trace still arrive (Q18) |
| Wait for the end of the dispatch before the first screen | A refusal can take 3 s, on a splash |
| A gate in the HTTP client that blocks the requests after a refusal | A request that ends within a second of the change is not a violation of the choice, and does not deserve more logic (owner, Q17) |
| `collectLatest` on the consent | It cancels a stop in progress |
| Read the 13 values of the VNDB client at each request | The bucket and the timeouts are built once. A change of value during a session has no use |
| `:data:config` depends on `:support:vndbclient` | The configuration would know one of its readers (owner, Q16) |
| A module `:data:vndbclient` for the binding of the settings | One more module for one definition. It would remove the hidden need of the four other `:data` modules, which a test covers |
| Open `:support` to `:app`, `:feature` and `:domain` | A screen could call `VndbApi` and go round the repositories (`ARCH-DEP-10`). It would only move one definition |
| Keep the last good value of an invalid flag | A null has one meaning, and deleting a flag must bring its default back (owner, Q15) |
| Read them in the Koin definition, with `runBlocking` | It blocks the thread that creates the ViewModel (`PROD-7`) |
| Reporting the read failure of the three stores | The report reads the same stores: endless loop |
| A module `:data:consent` with its own file | The consent is a choice of the user like the others, and one repository is enough (owner, Q14) |
| The anonymous identifier in the preferences too | It is not a choice of the user, and no screen shows it (owner, Q14) |
| `ACTION_VIEW` for the page | The app already has custom tabs (owner, Q3) |
| Deobfuscation by PostHog | Its tool is not a validated library, and `retrace` is enough |

## Sources
Read on 2026-12-26, except the source code of PostHog 7.4.4 (`com.posthog:posthog` sources, Maven Central).
- [PostHog, scopes of the API](https://posthog.com/docs/api/scopes) and [API overview](https://posthog.com/docs/api): the scope `feature_flag:write`, and the host `https://eu.posthog.com` of the private API. The body of the request that creates a flag could not be read, so it is a point to confirm.
- [PostHog, events retention](https://posthog.com/docs/data/events-retention): one year on the free plan. The retention of the errors is not given on its own.
- [PostHog, data storage and privacy](https://posthog.com/docs/privacy/data-storage): "Discard client IP data" in the settings of the project.
- [VNDB, privacy policy and licensing](https://vndb.org/d17): the address that the page links to.
- The first design: [foundation](../../telemetry/00-foundation.md), and the lots that this one supersedes.
