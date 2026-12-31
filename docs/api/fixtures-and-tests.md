# Testing the API client

Purpose: define how the VNDB client is tested: fake HTTP in unit tests, public fixtures only, contract tests with a token outside continuous integration, and the handling of the token.
Status: draft for 5.0.0, last reviewed 2026-12-14

The test stack is in [quality gates](../architecture/quality-gates.md) (`QUAL-8`). The client is built in lot L2 and its writing parts in lot L10.

## Rules
| ID | Rule | Status |
|---|---|---|
| API-TEST-1 | Unit and integration tests of the client use a fake HTTP layer, never the real API: `MockEngine` of `ktor-client-mock`, or `mockwebserver3` 5.5.1 when the test must go through the real OkHttp stack. The split is Decided in lot L2: `MockEngine` proves everything above the wire (`HttpCaller`, `VndbApi`, the DataSources, the DTOs); `mockwebserver3` proves the OkHttp stack (the factory, the `User-Agent`, gzip, redirects, the `Authorization` header on the wire). A unit test gets its `MockEngine` from `FakeVndbServer` ([Shared test code](../process/testing.md#shared-test-code)). | Decided |
| API-TEST-2 | Fixtures contain only public VN data: public entries of VNDB (VN, character, release, ranking and search results). A fixture never contains a user's list, a user name, a user id, a token or a note. | Decided |
| API-TEST-3 | Contract tests run the real client against the real API with the token of the test account. They run on a developer machine or on demand, never in continuous integration. A contract test is a class whose name ends with `ContractTest`; the Gradle task `test` excludes these classes and the task `contractTest` runs only them, so `check` never runs one. The contract test of `:domain:descriptionparser` reads public texts with the HTTP client of the JDK and without a token, because `:domain` cannot use the client of the app. | Decided |
| API-TEST-4 | The token of the contract tests is read from the environment variable `VNDB_TOKEN` only. It is never put in a file, never printed, never logged, never part of a test name or an assertion message (`SEC-2`, `SEC-8`). A test that needs the token and does not find it is skipped with a message that does not contain the variable value. | Decided |
| API-TEST-5 | A test never writes to VNDB, except the editing integration tests of lot L10, under the policy of [list editing](list-editing.md) (`SEC-7`). | Decided |
| API-TEST-6 | Every field set has a decoding test on a public fixture, and every pitfall of [pitfalls](pitfalls.md) that concerns decoding has a test on a fixture that contains it. | Recommended |
| API-TEST-7 | The typed filter builder is tested by comparing the produced JSON with an expected JSON document, and by tests that show that a rejected combination cannot be built ([filters and sorting](filters-and-sorting.md)). | Recommended |
| API-TEST-8 | Contract tests respect the rate policy of [client rules](client-rules.md). They are few and use small field sets. | Recommended |
| API-TEST-9 | Every property of every DTO has a row in [DTO nullability](dto-nullability.md) with the verdict `ok`, and `DtoNullabilityDocumentTest` fails on a missing row, a row of nothing, a duplicate or a `mismatch`. Each module that owns a DTO has a `DtoNullabilityTest` that decodes a fixture (`edge-*-nulls.json`) in which every nullable value and every nullable element is `null`, and asserts that it decodes as `null`: `NetworkJson` coerces a `null` of a property that has a default, so a decode that does not fail proves nothing. A change of a DTO updates the table in the same pull request. | Decided |

## What to cover with fakes
| Area | Cases |
|---|---|
| Decoding | Each set of [field sets](field-sets.md) on a fixture. A fixture with `released` as `TBA`, as `YYYY`, as `YYYY-MM` and as null. A blank `latin` and a null `alttitle`. A character with `sex` and `gender` arrays, and one whose elements are `null` (`[null,"b"]`). An entry with a null image and no length. A relation with an unknown `relation` value. A response with an unknown extra key |
| Envelope | `more` true and false, an empty `results`, a missing `count` |
| Errors | `400` with a text body, `401`, `404`, `429` with and without `Retry-After`, `500`, `502`, a timeout, a body that is not JSON, no network. Each maps to the client error types of [overview](overview.md) |
| Throttling | The token bucket spaces requests, a `429` backs off, the timeout is at least 10 seconds. Use a test clock, not a real wait |
| Compression | One layer decodes gzip (`API-CLI-6`) |
| Pagination | A list read across pages follows `more` and stops at the end |
| Sync | First sync, incremental stop at a strictly lower `lastmod`, equal `lastmod` kept, full read by id, resume, removals ([sync](sync.md)) |
| Headers | The `Authorization` header is sent only to the VNDB host, and the token does not appear in any log line |

## Contract tests
- Purpose: detect that the API changed or that a documented assumption of this folder is wrong. Examples: the rankings requests still return 25 sensible results, `/ulist` sorts by `lastmod`, `count` on `/ulist` is still rejected, the field sets still decode.
- They run with `VNDB_TOKEN` set in the developer's environment. They are read-only, except in lot L10.
- A failing contract test updates the documents of this folder (the pitfall or the field set), not only the code.
- The measured behaviours of these documents come from live calls of 2026-12-10. A contract test can re-measure a figure; the figures here stay "PC to API, indicative".

## Handling the token
- The token has the scope that the app asks for: `listread` and `listwrite`. Treat a leak as a leak of write access to the list.
- Never paste the token in a pull request, an issue, a chat or a log. Never commit a file that contains it. If a tool prints request headers, do not use it for these tests.
- When a failure needs a request to be shown, show the method, the path and the status, not the headers.

## Fixtures (lot L2)
Status: Decided.
- Fixtures live in `src/test/resources/fixtures/` of the module that owns the DTO they decode. There is no shared fixture module. The function `fixture(name)` of `:core:testing` reads a file of the module that runs the test.
- Three kinds, told apart by the file prefix. `real-*` is the exact bytes of one response of the public API, recorded once with `curl.exe --compressed` and no token, with `results` set small (1 to 3). `edge-*` is written by hand to hold one pitfall of [pitfalls](pitfalls.md) and nothing else. An invented file (for example the `/authinfo` and `/ulist` ones, which need a token) holds only `u0`, `fixture-user`, titles of public VNs and made-up numbers (`API-TEST-2`).
- A fixture is refreshed by recording the request again and replacing the file. A contract test that finds a shape the fixture does not have adds an `edge-*` case, fixes the DTO and writes the change in the errata of the lot.
- The specification of lot L2 lists every fixture and the contents of the hand-made ones ([behaviour](../specs/L2/behaviour.md#fixtures)).

## Contract tests (lot L2)
Status: Decided.
- Run with `./gradlew contractTest`, never part of `check` or of continuous integration. A test that needs the token reads `VNDB_TOKEN` and is skipped with the message `VNDB_TOKEN is not set` when it is missing. Its classes come from Koin over `liveVndbModule()`, and its token from `requireToken()`, both of `:support:vndbtesting`.
- A class sends at most 20 requests, only reads, and uses the same DataSource and `VndbApi` as the app, with the `User-Agent` `VNDBA-contract-test`.

## Open points
- Behaviour of the contract tests on a mobile network: not measured.
