# ADR 0016: One HTTP stack on OkHttp, one OkHttpClient per library built by a factory of `:core:network`

Purpose: record the HTTP stack (Ktor with the OkHttp engine, Coil and PostHog on OkHttp) and that each library has its own `OkHttpClient`, built by one factory of `:core:network`.
Status: Accepted. Amended by 0022
Date: 2026-12-14

This record supersedes [ADR 0008](0008-one-http-stack.md): it keeps its stack and replaces the single shared `OkHttpClient` instance.

Amended by [ADR 0022](0022-vndb-client-in-two-support-modules.md): the `OkHttpClient` of the Ktor client is registered by `:support:vndbclient` under the name `vndb`, built by the factory of `:core:network`.

## Context
- Three components make HTTP calls: the VNDB client (Ktor), image loading (Coil 3) and telemetry (PostHog core, which ships OkHttp 4.12.1). Gradle resolves OkHttp to one version, 5.5.1, for the whole build.
- Each extra HTTP stack means another TLS, DNS, pool and timeout configuration, and another way to mock the network in tests.
- Their needs differ: only the VNDB client has the token, the rate limiter and the VNDB `User-Agent`; images need a disk cache; telemetry must carry nothing of VNDB.
- A shared instance forces every library-specific behaviour into interceptors that must know which request they see, and a global change touches the three.
- `:core` is generic (`ARCH-DEP-3`) and `:core` modules may depend on each other.

## Decision
Status: Decided; Measured (that each library works on OkHttp); Open (the upload of PostHog, see below).
- One HTTP stack, OkHttp: Ktor 3.6.2 with the OkHttp engine, Coil 3.7.0 with `coil-network-okhttp` (`DEPS-9`, default cache behaviour kept, `ARCH-DATA-14`), PostHog core on its own OkHttp. Gradle resolves OkHttp to 5.5.1, which wins by conflict resolution over PostHog's 4.12.1 (`DEPS-7`).
- `:core:network` exposes a way to create a new `OkHttpClient`: a factory that applies the logic common to the three libraries and accepts the parameters that are specific to the caller.
- Each library defines in its Koin module an `OkHttpClient` built with that factory, registered as a named singleton to avoid Koin conflicts:
  - Ktor in `:core:network`;
  - Coil in `:core:media`;
  - PostHog in `:core:logging-posthog`.
- The VNDB token is added by the VNDB client only (`SEC-2`). No client gets an `Authorization` header globally.
- PostHog is the core artifact `com.posthog:posthog` behind a wrapper. `com.posthog:posthog-android` is never used (`DEPS-8`).
- Network tests use `mockwebserver3` 5.5.1 and the Ktor mock engine (see [fixtures and tests](../api/fixtures-and-tests.md)).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| One shared `OkHttpClient` ([ADR 0008](0008-one-http-stack.md)) | The libraries need different behaviour; sharing makes the VNDB specifics leak to images and telemetry, and a request-aware interceptor is needed to keep them apart |
| Three unrelated clients, each configured alone | The common logic would be copied three times and drift |
| Ktor CIO engine next to PostHog's OkHttp 4.12.1 | Two HTTP stacks (CIO and OkHttp 4) |
| Ktor Android engine (`HttpURLConnection`) | Two HTTP stacks (the platform one and OkHttp 4) |
| `posthog-android` | Flagged by the F-Droid scanner. Never used |
| Pin OkHttp 4.12.1 now | Only a fallback if the PostHog upload fails under 5.5.1 |

## Consequences
- Three connection pools instead of one. The cost is accepted for the isolation.
- A change of the common logic (timeouts, TLS, DNS) is made once, in the factory.
- Gradle upgrades PostHog's OkHttp from 4.12.1 to 5.5.1 silently, and resolves okio to a compatible version.
- Documents to keep consistent: [dependencies](../architecture/dependencies.md) (`DEPS-7`), [client rules](../api/client-rules.md) (`API-CLI-1`), [data layer](../architecture/data-layer.md) (`ARCH-DATA-14`), [security and privacy](../architecture/security-and-privacy.md) and the scope of lot L2.
- Lot L2 specifies the factory and its parameters. The module `:core:media` is created with Coil.
- Ktor's `ktor-serialization-kotlinx-json` brings `kaml` and `snakeyaml-engine-kmp` through `ktor-openapi-schema` (open point).
- Image URLs contain the image id, so a changed cover has a new URL. Coil does not honour `Cache-Control` by default; reuse of an image id was never checked.

## Evidence summary
- The Ktor OkHttp engine, with PostHog 7.4.4 next to it, ran with OkHttp 5.5.1. PostHog 7.4.4 compiled with the same `PostHogConfig` API as 7.4.3 and has the same transitive list (gson 2.10.1, okio 3.11.0).
- CIO and Android engines each left two HTTP stacks (PostHog's OkHttp 4.12.1 resolved in both cases).
- One real Ktor call `GET /stats` through `ContentNegotiation` returned 200 and decoded through the OkHttp 5.5.1 client on API 26 (emulator, indicative).
- Coil and Ktor each worked on an `OkHttpClient` on API 26 and API 36.1. Coil, first pass: 5 loads from the network, 1 call each. Second pass: 5 loads from the disk and 0 OkHttp calls (an `EventListener` counted `callStart`), 12 to 111 ms.
- A cache entry 310 days old, past a `max-age` of 300 days, was still served from the disk: Coil's default strategy ignores `Cache-Control`. The image host answers `304 Not Modified` to conditional requests.
- The F-Droid scanner 2.4.6 found nothing on Ktor, OkHttp 5.5.1, Coil or PostHog core, and flagged `posthog-android`.
- Not verified: three clients built by a factory; the PostHog upload under OkHttp 5.5.1, through its own client (gate G4, lot T3).

## Open points
- Which parameters the factory takes, and whether it is a function, a class or a builder: lot L2.
- Where `:core:media` is created: with the first image.
- PostHog upload under OkHttp 5.5.1 (gate G4, lot T3). If it fails: pin OkHttp 4.12.1 and record a new ADR.
- The `kaml` and `snakeyaml-engine-kmp` transitive dependencies: closed on 2026-12-20, R8 leaves no class of them in the release dex ([ADR 0022](0022-vndb-client-in-two-support-modules.md)).
- Reuse of image ids: decides whether `coil-network-cache-control` is needed.
- Retry, backoff and the User-Agent string: see [client rules](../api/client-rules.md).
