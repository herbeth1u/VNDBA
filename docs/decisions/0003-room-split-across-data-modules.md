# ADR 0003: Room split: entities and DAOs in `:data`, `@Database` in `:app`, no `:core:database`

Purpose: record how Room is spread over the modules and what that costs.
Status: Accepted
Date: 2026-12-14

## Context
- Each `:data` module owns its data and must not know the others (`ARCH-MOD-4`, `ARCH-DEP-6`). At the same time all tables live in one SQLite database, and Room needs a single `@Database` class that lists every entity.
- `:core` must stay generic ([ADR 0002](0002-core-generic-support-root-session-and-stats.md)), so a shared database module that holds VNDB entities cannot live there.
- The first design had a single module `data-room` carrying all entities, and the first module plan a `:core:database`.

## Decision
Status: Decided (placement); Measured (that it works).
- Each `:data` module that uses Room carries its own entities and DAOs and ignores in which database they are assembled (`ARCH-DATA-3`).
- The `@Database` class, its builder and the SQLite driver are in `:app`, which groups all the DAOs. Koin provides the DAOs to the DataSources (`ARCH-DATA-4`). The `*_Impl` classes are generated in `:app`.
- There is no `:core:database` and no shared database module.
- `:data` modules that use Room are pure JVM modules with `api("androidx.room3:room3-runtime")` and no KSP and no Room plugin. KSP, the Room plugin and `schemaDirectory` are applied in `:app` only. The runtime is an `api` dependency because a DAO that uses `@RawQuery` needs `RoomRawQuery`, which lives in the runtime artifact.
- A DAO references only tables of its own module. Tables joined by one query belong to the same module. A Repository that needs another module's data composes in memory with that module's Repository (`ARCH-DEP-6`, `ARCH-DATA-7`).
- Every `:data` module that owns entities tests its DAOs on a small test database of its own, with `kspTest` and the JVM bundled driver (`ARCH-DATA-5`).

Status: Recommended.
- Architecture tests: `@Entity` and `@Dao` only in `:data`, `@Database` only in `:app`, every `@Entity` listed in the `entities` of the `@Database`, no `@Entity` or `@Dao` marked `internal` (`ARCH-DEP-7`).

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| A shared `:core:database` module with all entities | `:core` is generic only |
| One data module (`data-room`) holding every entity (first spike) | Not the direction chosen: modules own their data and ignore each other |
| KSP and the Room plugin in every `:data` module | It works, but its main-source KSP run generates nothing and does not validate SQL; it is needed only on the test source set (`kspTest`) |
| `room3-common` instead of `room3-runtime` in `:data` | Enough only when no DAO uses `RoomRawQuery`. With `@RawQuery` the build failed with three `Unresolved reference 'RoomRawQuery'` errors |

## Consequences
- An SQL error or an entity error surfaces only when `:app` is compiled, not when the `:data` module is compiled. A wrong `@Query` (`ORDER BY` on an unknown column) built fine in `:data` and failed in `:app`.
- Adding an entity is a change in two places: the `:data` module and the `entities` list of the `@Database`. Forgetting the list compiles in `:data` and fails in the annotation processing of `:app`. The check above exists for that reason.
- The `*_Impl` classes of a DAO are generated in `:app`, in the DAO's own package: split packages across Gradle modules. This is harmless on Android.
- The schema JSON is exported from `:app` only. Re-exporting with the same version number after an entity change overwrote the file without an error, so migration discipline comes from review and from migration tests (see [data layer](../architecture/data-layer.md)).
- Pure-JVM Room has no `@ConstructedBy` expect and actual: Room loads `*_Impl` by reflection, so one R8 keep rule is needed (`ARCH-DATA-9`).
- Reactivity is per table name inside the one database. A write through one module does not re-emit another module's `@RawQuery` flow unless its `observedEntities` list the written tables. A `Flow` composed in memory from two Repositories follows both.
- Room 3 callbacks and migrations are suspend and take a `SQLiteConnection`.

## Evidence summary
Measured on a spike with two pure-JVM `:data` modules and one Android `:app` (JDK 21, KSP 2.3.15, Room 3.0.3, bundled driver 2.7.1). Each data module had a junction table with `withoutRowId`, a normal table, a DAO with `@Query`, `@Upsert`, `@Insert` and `@RawQuery(observedEntities = ...)`, a DataSource and a Repository; one Repository composed another.
- First build: `:data:alpha:test`, `:data:beta:test` and `:app:assembleDebug` passed in 1 min 02 s. With no KSP in the `:data` modules, `:app:assembleDebug` took 15 s and generated `AppDb_Impl` and the two DAO implementations.
- The exported schema in `:app` listed the four tables, and the two junction tables ended with `WITHOUT ROWID`. Adding a nullable column to an entity of a `:data` module and rebuilding took 13 s and the schema picked it up.
- A test database inside each `:data` module (`kspTest`, JVM bundled driver) passed: 4 tests, including the `WITHOUT ROWID` assertion read from `sqlite_master`.
- Device self-test (R8 release build, API 36.1 emulator, indicative): a write through one module did not re-emit the other module's flow; a write into the junction table re-emitted its own flow; the composed flow followed an upstream title change.
- R8 with only the `RoomDatabase` keep rule ran correctly, and the F-Droid scanner 2.4.6 found nothing.
- Not tested: `internal` entities and DAOs (visibility from the generated code in `:app`), whether the single R8 rule is necessary, and an API 26 run of the split.

## Open points
- Visibility of `internal` entities and DAOs from the code generated in `:app`: tested at lot L0 (the check forbids them until then).
- `AutoMigration` and `MigrationTestHelper`: the first migration after 5.0.0, tested on the real database (lot L16, [0024](0024-local-sorting-and-filtering-and-the-details-cache.md)).
