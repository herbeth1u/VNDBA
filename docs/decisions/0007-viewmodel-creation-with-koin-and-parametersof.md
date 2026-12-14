# ADR 0007: ViewModel creation with `koinViewModel` and `parametersOf`

Purpose: record how a ViewModel is created and how a navigation key reaches it.
Status: Accepted
Date: 2026-12-14

## Context
- A detail screen needs its navigation key (for example a VN id) in its ViewModel as soon as the first frame is composed.
- The first design said that `koinViewModel()` takes no argument and delivers the key through a `LaunchedEffect` and an `onKeyChange` function. It was measured, found to work, and then superseded: the project owner chose `parametersOf` after the report and asked for no further test.
- Navigation 3 does not put the fields of a navigation key into `SavedStateHandle`.

## Decision
Status: Decided; Measured (that it works).
- A ViewModel is created by `koinViewModel` in a function named `*Route` only. It is never a parameter of a composable (`ARCH-STATE-10`).
- `koinViewModel { parametersOf(key) }` is allowed and is the way to pass a navigation key. The first composed frame already knows the key.
- A navigation key is never read from `SavedStateHandle` by assumption. `SavedStateHandle` is used only for UI state that must survive process death (`ARCH-STATE-14`).
- ViewModels are declared in Koin so that Koin can inject `SavedStateHandle` and combine it with `parametersOf`.
- A Koin `verify()` test checks the graph (see [ADR 0013](0013-quality-gates.md)). A test with the real `parametersOf` and the `SavedStateHandle` is part of the lot that writes the first screen with a key.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| `koinViewModel()` with no argument and the key delivered by `LaunchedEffect` and `onKeyChange` | Works on the tested patterns, but the key can change inside the ViewModel without the route knowing, and the first frame has no key; forgetting the `LaunchedEffect` compiles and leaves the screen on "Loading" forever. See "The turning point" below |
| Key passed as the default arguments of the `SavedStateHandle` (no `LaunchedEffect`) | Measured and works (median 154 ms), but the key can change in place with the same loss in edge cases. Not retained: see "The turning point" below |
| A rule "`koinViewModel()` takes no argument" | Dropped: it forbids the allowed pattern |

### The turning point
Status: Decided (project owner, pull request review). The two alternatives that avoid `parametersOf` (key through `LaunchedEffect` and `onKeyChange`, key through the `SavedStateHandle`) seemed to work on the tested patterns. What decided against them is that the key of a navigation route could be changed inside an existing ViewModel while the key of the route itself was not updated. The changed key was then lost in edge cases such as deep links or back behaviour.

Only two functional behaviours are correct when a key changes:
1. Stack a new screen, with a new ViewModel and the new key, on top of the first one.
2. Replace the existing screen in the back stack with a new screen, with a new ViewModel and the new key.

Neither alternative could enforce one of these two behaviours. Both let the developer, and an AI agent, believe that the key can be changed safely in place. `parametersOf` is the only variant that makes the key immutable: one screen, one ViewModel, one key, and no navigation loss. The rule is a design guarantee, not a performance result (the measured start times do not differ).

## Consequences
- A key is passed in one obvious place, the Route, and a ViewModel that needs it receives it in its constructor.
- A ViewModel created by plain `koinViewModel()` has a `SavedStateHandle` that already holds the intent extras of the Activity: a key name equal to an extra would collide.
- Changing the key inside the same ViewModel instance is not supported by `parametersOf`: the app navigates again, which creates a new entry and a new ViewModel. This is accepted because it is not a requirement.
- Two entries with different keys get two ViewModel instances, and a pop clears the ViewModel of the popped entry (checked in the navigation spike).

## Evidence summary
Measured on an API 36.1 emulator (indicative), 10 cold starts per variant, time to first content.
- Medians: 154 ms (key as `SavedStateHandle` arguments), 161 ms (key through `LaunchedEffect` and `onKeyChange`) and 182 ms (`parametersOf`). The ranges overlap, so no difference is measurable.
- Nine JVM tests of the first variant passed, a Konsist rule failed on a violating sample and device checks passed. The lost-key-on-rotation caveat of the `LaunchedEffect` variant was fixed by keeping the key in the `SavedStateHandle`.
- In the navigation spike, two keys with different ids gave two ViewModel instances, and a pop of the second logged that its ViewModel was cleared.
- Koin injects `SavedStateHandle` automatically and combines it with `parametersOf`; a JVM test proves it.
- The `parametersOf` variant itself had no further test after the owner's decision.

## Open points
- Whether a Konsist rule must check that a `*Route` with a key parameter really passes it: not needed while `parametersOf` is used.
