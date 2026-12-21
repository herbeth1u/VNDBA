# ADR 0004: Room 3 with the bundled SQLite driver instead of the framework SQLite

Purpose: record why the database uses Room 3 with a bundled SQLite and not the SQLite of the Android framework.
Status: Accepted. Amended by 0024
Date: 2026-12-14

## Context
- minSdk is 26. The SQLite version of the Android framework depends on the Android version, so the same SQL can work on one device and fail on another. Room does not validate SQL against minSdk.
- The local database mirrors the user's VNDB list and needs UPSERT, portable NULL ordering and, if possible, full-text search for the list filter (`ARCH-DATA-11`).
- Room 3 can run on any `SQLiteDriver`, including a bundled one.

## Decision
Status: Decided; Measured.
- Room 3.0.3 with KSP 2.3.15 and the bundled SQLite driver (`androidx.sqlite` 2.7.1). The framework SQLite is not used (`ARCH-DATA-2`).
- The list query uses `@RawQuery` over one SQL builder with a portable NULL ordering `(expr IS NULL), expr DIR, id`, because the bundled and framework versions must not change the order (`ARCH-DATA-8`).
- The only R8 rule for Room is `-keep class * extends androidx.room3.RoomDatabase { <init>(); }` (`ARCH-DATA-9`).

Status: Recommended.
- FTS5 is strongly recommended for 5.0.0 because the bundled driver provides it. Where it is used is specified at lots L3 and L7 (`ARCH-DATA-11`).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Framework SQLite, with SQL valid on SQLite 3.18 (the version on API 26) | No UPSERT, no `NULLS LAST` and no FTS5 on API 26. The synchronisation benchmark failed on the UPSERT statement. Kept as a fallback only |
| Framework SQLite with a manual fallback per API level | Two code paths for the same query, and a class of errors that no tool catches |

## Consequences
- The SQLite version is the same on every device: SQL can be written once and tested on the JVM.
- Cost in size: 4.67 MiB more in the universal release APK (four `libsqliteJni.so` files, 1.14 to 1.28 MB each; 1.28 MB for arm64 alone). The universal APK is a decision of `BUILD-11`.
- The F-Droid scanner does not inspect `.so` files, so it cannot flag these libraries, and it also cannot confirm them. The licence of the SQLite source compiled inside was not read. This is an open point.
- Room 3 callbacks and migrations are suspend and take a `SQLiteConnection`.
- Amended by [0024](0024-local-sorting-and-filtering-and-the-details-cache.md): the list query is a fixed `@Query` and FTS5 is not used.

## Evidence summary
Measured on emulators (emulator, indicative), with a 3,000-entry synchronisation benchmark.
- Framework SQLite on an API 26 emulator is 3.18.2: no UPSERT, no `NULLS LAST`, no FTS5 (FTS4 and recursive CTE work). An API 36.1 emulator has 3.50.4 and no FTS5 either. The bundled driver is 3.50.1 on both.
- On API 26 with the framework driver the benchmark failed on the UPSERT statement.
- The bundled driver synchronised 3,000 entries in 255.9 ms on API 26 and in 278 to 332 ms on API 36. The framework driver took 1,251 to 1,340 ms on API 36.
- Read performance with the bundled driver (emulator, indicative): a page of 50 rows took 4 to 6 ms; reading all 3,000 rows about 20 to 30 ms. These are single-digit milliseconds, so only gaps of four times or more are conclusions.
- A 72-state equivalence check of the list query (nine sort orders in both directions combined with filters, NULL ordering included) passed in the spike. It becomes a real test.
- The F-Droid scanner 2.4.6 found nothing on the full stack. The provider of the `.so` files is `androidx.sqlite:sqlite-bundled-android`, whose POM states Apache-2.0.

## Open points
- The licence of the SQLite source compiled in the bundled library: not read.
- FTS5: which text is indexed and the design of its tables: lots L3 and L7.
- Behaviour of Java 21 APIs that would need desugaring on API 26: not tested.
