# ADR 0008: One HTTP stack: Ktor with the OkHttp engine, one shared OkHttp

Purpose: record the HTTP client stack and why a single `OkHttpClient` serves VNDB calls, images and telemetry.
Status: Superseded by 0016
Date: 2026-12-14

## Context
- Three components make HTTP calls: the VNDB client (Ktor), image loading (Coil 3) and telemetry (PostHog core, which ships OkHttp 4.12.1).
- Each extra HTTP stack means another TLS, DNS, pool and timeout configuration, and another way to mock the network in tests.
- Gradle resolves OkHttp to one version for the whole build.

## Decision
Status: Decided; Measured (that it works).
- One HTTP stack: Ktor 3.6.2 with the OkHttp engine, and one `OkHttpClient` instance shared by Ktor, Coil and PostHog. Gradle resolves OkHttp to 5.5.1, which wins by conflict resolution over PostHog's 4.12.1 (`DEPS-7`).
- The Coil network artifact is `coil-network-okhttp` (`DEPS-9`). Coil 3.7.0 keeps its default cache behaviour (`ARCH-DATA-14`).
- PostHog is the core artifact `com.posthog:posthog` behind a wrapper. `com.posthog:posthog-android` is never used (`DEPS-8`).
- Network tests use `mockwebserver3` 5.5.1 and the Ktor mock engine (see [fixtures and tests](../api/fixtures-and-tests.md)).

Status: Open (unverified).
- PostHog event upload (`POST /batch`) under OkHttp 5.5.1 was not verified. Gate G4, lot T1. Fallback: pin OkHttp 4.12.1, which the Ktor OkHttp engine does not officially target.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Ktor CIO engine next to PostHog's OkHttp 4.12.1 | Two HTTP stacks (CIO and OkHttp 4) |
| Ktor Android engine (`HttpURLConnection`) | Two HTTP stacks (the platform one and OkHttp 4) |
| Separate `OkHttpClient` instances for Ktor, Coil and PostHog | Three pools and three configurations of timeouts, TLS and DNS |
| `posthog-android` | Flagged by the F-Droid scanner. Never used |
| Pin OkHttp 4.12.1 now | Only a fallback if the PostHog upload fails under 5.5.1 |

## Consequences
- One place configures the client: timeouts, rate-limit interceptor of the VNDB client, `User-Agent`, TLS. The VNDB client rules are in [client rules](../api/client-rules.md).
- The VNDB token must never reach the telemetry or image requests: a shared client must not add the `Authorization` header globally. The header is added by the VNDB client only (`SEC-2`).
- Gradle upgrades PostHog's OkHttp from 4.12.1 to 5.5.1 silently. It also resolves okio to a compatible version.
- Ktor's `ktor-serialization-kotlinx-json` brings `kaml` and `snakeyaml-engine-kmp` through `ktor-openapi-schema` (open point).
- Image URLs contain the image id, so a changed cover has a new URL. Coil does not honour `Cache-Control` by default; reuse of an image id was never checked.

## Evidence summary
- The Ktor OkHttp engine, with PostHog 7.4.4 next to it, ran with OkHttp 5.5.1. PostHog 7.4.4 compiled with the same `PostHogConfig` API as 7.4.3 and has the same transitive list (gson 2.10.1, okio 3.11.0).
- CIO and Android engines each left two HTTP stacks (PostHog's OkHttp 4.12.1 resolved in both cases).
- One real Ktor call `GET /stats` through `ContentNegotiation` returned 200 and decoded through the OkHttp 5.5.1 client on API 26 (emulator, indicative).
- The same `OkHttpClient` given to Coil and Ktor worked on API 26 and API 36.1. Coil, first pass: 5 loads from the network, 1 call each. Second pass: 5 loads from the disk and 0 OkHttp calls (an `EventListener` counted `callStart`), 12 to 111 ms.
- A cache entry 310 days old, past a `max-age` of 300 days, was still served from the disk: Coil's default strategy ignores `Cache-Control`. The image host answers `304 Not Modified` to conditional requests.
- The F-Droid scanner 2.4.6 found nothing on Ktor, OkHttp 5.5.1, Coil or PostHog core, and flagged `posthog-android`.
- Not verified: the PostHog upload under OkHttp 5.5.1.

## Open points
- PostHog upload under OkHttp 5.5.1 (gate G4, lot T1). If it fails: pin OkHttp 4.12.1 and record a new ADR.
- The `kaml` and `snakeyaml-engine-kmp` transitive dependencies: closed on 2026-12-20, R8 leaves no class of them in the release dex ([ADR 0022](0022-vndb-client-in-two-support-modules.md)).
- Reuse of image ids: decides whether `coil-network-cache-control` is needed.
- Retry, backoff and the User-Agent string: see [client rules](../api/client-rules.md).
