---
name: vndb-api
description: Use when writing or changing anything that calls the VNDB kana API v2 in VNDBA (queries, field sets, filters, DTOs, sync, rankings, statistics, list editing, fixtures, contract tests), or when a test needs the VNDB token. Do not use for local Room code that never touches the API.
---

# VNDB API

The API is documented in `docs/api/`. Read the document that matches the task before writing a request:
- `docs/api/overview.md`: base URL, authentication, endpoints, query model, errors, headers.
- `docs/api/client-rules.md`: rate limits, request budget, retries, timeouts, compression, cache lifetimes.
- `docs/api/field-sets.md`: the exact `fields` strings and the DTO rules, the title rule, the length rule.
- `docs/api/filters-and-sorting.md`: the filter syntax, the verified filters and sort keys, the local sorts.
- `docs/api/pitfalls.md`: every verified trap, with the required client behaviour (`API-PIT-*`).
- `docs/api/sync.md`, `docs/api/rankings-and-stats.md`, `docs/api/list-editing.md`, `docs/api/fixtures-and-tests.md`.

## Before writing a request
1. Find the field set in `docs/api/field-sets.md`. Reuse it; a screen never builds a `fields` string by hand (`API-FLD-1`). Never select the `vns` or `tags` of related entities (`API-CLI-7`).
2. Build filters with the typed builder, never with a string (`API-FLT-1`). Check the filter and the sort key against `docs/api/filters-and-sorting.md` and the pitfalls (`API-PIT-13` to `API-PIT-17`, `API-PIT-22`).
3. Check the budget and the rules of the client: one HTTP stack, the token bucket, the timeout, the backoff, one compression layer (`API-CLI-1` to `API-CLI-6`, `API-CLI-9`).
4. Map failures to the documented error types (`API-CLI-13`). Never log request headers (`SEC-2`, `API-CLI-12`).
5. DTOs are lenient and every nullable field is nullable (`API-FLD-2`, `API-PIT-1` to `API-PIT-8`).

## The token and writes
- The VNDB token comes from `VNDB_TOKEN` in tests and from the encrypted store in the app. It is never printed, logged, written to a file, or put in a chat message or a pull request (`SEC-2`, `SEC-8`).
- Do not write to VNDB. No `PATCH`, no `DELETE`, no request that mutates data, except in the editing integration tests that `docs/api/list-editing.md` allows, under the policy of `docs/api/list-editing.md` (`SEC-7`, `API-TEST-5`, `API-EDIT-4`). Those tests restore the original state, delete only what they created, and never empty the account.
- Edits in the app are online only and need `listwrite` (`PROD-3`, `API-EDIT-1`, `API-EDIT-2`).

## Tests
- Unit tests use a fake HTTP layer, with public fixtures only (`API-TEST-1`, `API-TEST-2`). Every field set has a decoding test and every pitfall a test (`API-TEST-6`).
- A Repository or a DataSource under test comes from Koin, over a fake server loaded after the real module (`TEST-13`): section "Koin tests" of `docs/process/testing.md`. Do not write another fake of the client.
- Contract tests run against the real API, outside CI, read-only, and respect the rate policy (`API-TEST-3`, `API-TEST-4`, `API-TEST-8`).
- Do not refetch the same live request: keep a fixture. Be gentle with the limits of 200 requests per 5 minutes and 1 second of execution time per minute.
- Use the build and test commands documented in `docs/process/testing.md`; if none is documented yet, say so.

## Stop and ask the owner if
- The needed field, filter or sort is not in the documents: it is an open point, not a guess. Verify it read-only and write the finding in the documents.
- A request would mutate data outside the integration tests that `docs/api/list-editing.md` allows.
- A behaviour of the API contradicts a document. Report the contradiction.
- The task needs a second HTTP stack or a library (`DEPS-7`, `DEPS-5`).
