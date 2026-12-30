# ADR 0030: The generic helpers of the instrumented tests live in `:core:uitesting`

Purpose: record where the helpers that an instrumented Compose test needs live, and why they are not in `:core:testing`.
Status: Accepted
Date: 2026-12-24

## Context
- [ADR 0028](0028-shared-test-modules.md) puts the generic test code in `:core:testing`, a pure JVM module.
- Lot L5 has two instrumented test classes that share helpers to wait for a node, to click it and to open a tab. They were in `ComposeSteps.kt` of `:app`. Almost all of them are generic.
- `:app` is the only module that has instrumented tests today.

## Decision
Status: Decided by the project owner on 2026-12-24, in the review of the pull request 196.
- `:core:uitesting` is an Android library that holds the generic helpers of the instrumented Compose tests: `TIMEOUT_MILLIS`, `button`, `openTab`, `waitFor`, `waitForDisplayed` and `click`. They extend `ComposeTestRule`, so they know no Activity.
- Added by lot L6 on 2026-12-25: `enterText`, and `LaunchEffectsRule`, which receives the class of the Activity as a parameter and so stays generic. Added by lot L8 on 2026-12-30: `pressBack`.
- `ARCH-DEP-11` covers it: a module reaches it from a test configuration only, and `checkModuleGraph` rejects a production edge to it.
- What knows VNDBA stays in `:app`: `scrollAndClick`, which avoided a button of the debug build until lot L7 hid it, `FakeVndb` and `SessionTestRule`.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Put the helpers in `:core:testing` | The module is pure JVM and serves the JVM unit tests of every root. It would become an Android library that brings the Compose test libraries to all of them (`ARCH-MOD-10`) |
| Keep the helpers in `:app` until a second module needs them | It is the rule for a test double of one module. The owner chose to separate the generic code now |

## Consequences
- A module that gains instrumented tests declares `androidTestImplementation(projects.core.uitesting)`, which also brings the Compose test library.
- No library is added: the module uses entries that the version catalog already has.
- Rule changed with this record: `ARCH-DEP-11` names the third module.
- This record completes [ADR 0028](0028-shared-test-modules.md) and changes none of its decisions.

## Evidence summary
- `ModuleGraphRulesTest.aTestModuleOnAProductionClasspathFails` checks that a production edge to `:core:uitesting` is rejected.
- The instrumented tests of `:app` use the helpers through the module.
