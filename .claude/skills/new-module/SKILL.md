---
name: new-module
description: Use when creating a new Gradle module in VNDBA (a `:feature`, `:domain`, `:data`, `:support` or `:core` module), or when moving code into a different module. Do not use for adding a library (use add-dependency) or for adding a screen inside an existing feature (use new-screen).
---

# New module

Read first: `AGENTS.md`, `docs/architecture/modules.md`, `docs/architecture/dependency-rules.md`.

## Decide the root
1. Name the module after what it does, not after a layer. Code names derive from `vnlist`, not `myvnlist` (`ARCH-MOD-2`).
2. Pick the root from the matrix of `docs/architecture/dependency-rules.md` (`ARCH-DEP-1`). Roots are only `:app`, `:feature`, `:domain`, `:data`, `:support`, `:core` (`ARCH-MOD-1`).
3. Check each edge of the new module against the matrix before writing any Gradle line. Note the special cases: `ARCH-DEP-2`, `ARCH-DEP-4`, `ARCH-DEP-5`, `ARCH-DEP-10`.
4. Features never depend on each other (`ARCH-MOD-8`).

## `:core` is generic
- Nothing specific to VNDB or VNDBA goes in `:core` (`ARCH-DEP-3`, `ARCH-MOD-3`). No type or package named after VN, Vndb or Vndba.
- If the code is VNDB-specific, it belongs in a `:data` module, or in a `:support` module when two or more `:data` modules need it (`ARCH-MOD-6`).
- Do not create a catch-all module (`:data:vndb`, `:common`, `:utils`).

## Files to create
- `build.gradle.kts` using the convention plugins of `build-logic` and aliases of `gradle/libs.versions.toml` only (`BUILD-6`, `DEPS-3`). Pure JVM unless it needs Android APIs (`ARCH-MOD-10`).
- The source folders and the package that matches the folders.
- The line in `settings.gradle.kts` that includes the module.
- A Koin module for it, with `includes(...)` for the modules it needs (`ARCH-MOD-9`). Add it to the root Koin module of `:app` only if it is a top-level module.
- Its tests (see below). The class under test comes from Koin, and the shared fakes are reused, not copied (`TEST-13`): section "Koin tests" of `docs/process/testing.md`.

## Extra for a `:data` module
- A Repository and a DataSource (`ARCH-MOD-4`). No SQL across modules (`ARCH-DEP-6`).
- If it uses Room: entities and DAOs only, `room3-runtime` as `api`, no KSP and no Room plugin in the module, junction tables `withoutRowId = true`, a DAO test on its own small database (`ARCH-DATA-3`, `ARCH-DATA-5`, `ARCH-DATA-6`, `ARCH-DEP-7`). Details: `docs/architecture/data-layer.md`.
- If it uses DataStore: copy the pieces of the section "A DataStore file" of `docs/architecture/data-layer.md`, with the names changed (`ARCH-DATA-17`).
- Register its entities in the `@Database` of `:app` and its DAOs in Koin (`ARCH-DATA-4`).
- The API side is in `docs/api/field-sets.md` and `docs/api/filters-and-sorting.md`.

## Checks to run
Once the commands are documented in `docs/process/testing.md` and `docs/architecture/quality-gates.md`:
- The architecture tests (module graph task and Konsist) and the Koin tests.
- Spotless, Detekt, the Compose stability task for modules with composables.
- All unit tests before the pull request.

## Stop and ask the owner if
- The needed edge is not allowed by the matrix.
- The module does not fit under a root.
- Two `:data` modules seem to need the same VNDB-specific code and no `:support` module exists yet.
- You would add a library, or a rule would need to change. Write a decision record instead of working around it.
