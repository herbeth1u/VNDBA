# ADR 0010: F-Droid distribution

Purpose: record why the app is distributed through F-Droid only and which constraints that sets on licence, libraries and build.
Status: Accepted
Date: 2026-12-14

## Context
- The project owner wants a free and open source client for a free and open database, distributed where such software is expected.
- F-Droid builds from source, scans sources and the APK for non-free or tracking components, and has its own build server.
- The earlier line used libraries that F-Droid would not accept. The rewrite must pass the scanner from the first line.

## Decision
Status: Decided.
- The app is free and open source (`GPL-3.0-only`) and distributed through F-Droid only (`PROD-4`). Categories: `Game Helper` and `Internet`. Anti-features: none declared at first.
- Every library is free and open source, official, well maintained, and comes from Maven Central or Google Maven. No JitPack. No Google proprietary library, no Firebase, no Play Services (`DEPS-2`).
- Only stable library versions are used. Experimental APIs of a stable version are allowed (`DEPS-1`).
- `versionCode` and `versionName` are literals (`BUILD-7`). Release builds are reproducible (`BUILD-9`). No Foojay (`BUILD-4`). Correction of fact, 2026-12-15: this line also banned the Gradle Plugin Portal; see [ADR 0017](0017-gradle-plugin-portal-allowed-for-build-logic.md). The Portal is banned again, for availability and not because F-Droid rejects it, by [ADR 0018](0018-build-logic-without-kotlin-dsl-and-the-plugin-portal.md) (`BUILD-4`).
- Signing path B: the developer signs with a new keystore, and the certificate SHA-256 is declared in the F-Droid metadata (see [ADR 0009](0009-build-signature-and-release-by-github-actions.md)).
- The F-Droid scanner runs in APK mode in CI with `--exit-code`, and the verdict reads its exit code, its JSON and its log (`QUAL-9`). Correction of fact, 2026-12-14: this line said that the JSON is parsed; the source of fdroidserver 2.4.6 shows that in APK mode the problems are only logged. Second correction, 2026-12-15: the JSON of an APK scan is empty (measured in CI), not `{}` as the source reading said; the verdict accepts both.
- `com.posthog:posthog-android` is never used (`DEPS-8`).

Status: Recommended.
- A local `fdroid build` is rehearsed on the skeleton at lot L0 (gate G2). The fastlane layout and the metadata draft are written at lot L16.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Another store | Distribution is F-Droid only (`PROD-4`). The signed APK is also a GitHub release asset, which is the `Binaries:` target of the F-Droid metadata |
| F-Droid signing the build itself | Signing path B was chosen (developer signature, new keystore) |
| Declaring anti-features in advance | Only what is strictly necessary: none at first. `Tracking` does not apply to telemetry that is opt-in, off by default, with informed consent and minimal data |
| Category `Visual Novel` | It exists, but only readers and engines of visual novels use it |
| Category `Games` | It does not exist in the list that was read (118 categories) |

## Consequences
- The library choices are limited. A new library needs a proposal and a validation by the owner (`DEPS-5`), and the scanner runs on every release build.
- The scanner reads the project and the APK. In source mode it does not read the version catalog and its exit code is unreliable, so the JSON is parsed. The APK mode is the real guard and needs `dexdump`; there the JSON is empty (or `{}`) and the verdict comes from `--exit-code` and the log. It does not inspect `.so` files.
- F-Droid replaces `gradlew` files and does not need `gradle-wrapper.jar`. The build server has no JDK resolver, so the recipe installs JDK 21 itself.
- `compileSdk` 37.2 must be downloadable on the build server (gate G2). Fallback: an older Compose BOM.
- Measured: telemetry through PostHog core passes the scanner. Its project token is public by design and committed as a constant so that F-Droid builds include it and stay reproducible; it is not copied into documentation (`SEC-2`).

## Evidence summary
- Gate G1 passed: the F-Droid scanner 2.4.6 found nothing on the full stack (Room, bundled SQLite driver, DataStore, Coil, Ktor, OkHttp 5.5.1, Koin, Navigation 3, PostHog core, Compose). It flagged `posthog-android` and the "Dependency metadata" block of the signing block.
- APK mode catches what the source mode does not. Source mode does not read the version catalog.
- The F-Droid category list has 118 categories. `Visual Novel`, `Game Helper`, `Reading` and `Internet` exist, `Games` does not. Comparable clients: two anime and manga clients use Internet, Multimedia and Reading, and a board game database client uses `Game Helper`. The owner chose `Game Helper` and `Internet`.
- Comparable clients of anime and manga databases declare the anti-feature `NonFreeNet`; the board game client declares none.
- `apksigcopier` reproduced the developer-signed APK exactly on the spike (see ADR 0009).
- Not tested: a real submission to `fdroiddata`, the build server's JDK, platform 37.2 on the build server, and `.so` file licences (the scanner does not inspect them).

## Open points
- Gate G2: local `fdroid build` and the availability of platform 37.2 (lot L0).
- The licence of the SQLite source compiled in the bundled library, and of the `androidx.test` libraries: not read.
- Reviewers of the F-Droid submission may require `NonFreeNet` or `TetheredNet`. None is declared at first. Whether the VNDB site code is open was not verified.
