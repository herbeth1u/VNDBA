# Product overview

Purpose: state what VNDBA is, for whom, and the principles every feature must respect.
Status: draft for 5.0.0, last reviewed 2026-12-15

## What the app is
VNDBA is a native Android client for [VNDB](https://vndb.org), the visual novel database, built on the VNDB "kana" (v2) HTTP API.
It lets a VNDB user browse their own visual novel list, search the whole database, read VN details, and edit their list.
Version 5.0.0 is a full rewrite from scratch. No code of earlier versions is reused.

## Principles
Status of every item: Decided (by the project owner).

| ID | Principle |
|---|---|
| PROD-1 | Offline-first. The local database is what the UI reads for the user's list. Cached screens stay readable without a network. |
| PROD-2 | One-way synchronisation, remote to local. The app never keeps data that the VNDB account does not hold (no local-only data). |
| PROD-3 | Edits are online only. List edits are sent directly to VNDB and then reflected locally. They are disabled offline and in read-only mode. |
| PROD-4 | Free and open source (GPL-3.0-only) and distributed through F-Droid only. No Google proprietary dependency, no Firebase, no Play Services. |
| PROD-5 | The UI is in English only. The VNDB API provides no translations. |
| PROD-6 | Telemetry (crash reports and remote configuration) is opt-in and off by default. Details are in the [telemetry docs](../telemetry/README.md). |
| PROD-7 | The app never blocks at startup on preferences, remote configuration or the network. Every preference and every remote-config key has a local default. See [preferences](preferences.md). |
| PROD-8 | Adaptive from the first screen: two cases only, below 600 dp and from 600 dp. See [UI principles](ui-principles.md). |

## Target users
- A VNDB account holder who keeps a visual novel list (statuses, votes, labels, wishlist) and wants to read and edit it on an Android phone or tablet.
- A reader who is not logged in and only wants to search VNs and read details. Authentication is never forced: this user discovers the app freely and sees non-blocking prompts to log in. See [navigation and screens](navigation-and-screens.md).

## Version target
- Target release: 5.0.0.
- Application id: `org.vndba.app`.
- minSdk 26 (Android 8.0). compileSdk 37.2, targetSdk 37. See [build and toolchain](../architecture/build-and-toolchain.md).
- Colours: Material 3 with a dark, a light and a dynamic scheme (decided by the owner on 2026-12-15, built in lot L1). The default follows the system light or dark setting. Dynamic colours are used on API 31 and above; otherwise, and when dynamic colours are off, the scheme is derived from the colours of the app icon: indigo, lilac and cream (owner, 2026-12-31; before, the blue `#2979FF` of the 3.x UI). The user changes both in [Preferences](preferences.md).

## Previous versions
The last published release before this rewrite was 2.2.2. A later development line (3.x) was never published. Nothing from earlier versions is carried over as code: the product ideas kept from the 3.x UI are listed in [UI principles](ui-principles.md), and the technical decisions are made again from measurements.

## How this documentation is organised
See the [documentation index](../README.md). Product behaviour lives in `docs/product`. Technical rules live in `docs/architecture`. Rules carry stable IDs (for example `ARCH-DEP-1`) so that reviews, tests and agent instructions can cite them.

## Open points
- The app icon: the final adaptive icon is delivered in lot L1, with the artwork and its licence provided by the owner (Open); lot L16 only produces the 512 by 512 store image.
