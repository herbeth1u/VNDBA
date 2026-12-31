# ADR 0040: Renovate proposes the updates, and an agent verifies each one before the merge

Purpose: record how the versions of the project are kept up to date, and why no update is merged automatically.
Status: Accepted
Date: 2026-12-31

## Context
- The owner checked by hand the versions of the libraries, the plugins, the test tools, Gradle, the JDK and the Android platform.
- A version is not alone: the URL of its release notes is above it (`DEPS-10`), the documents name it, and some documents describe workarounds that an update makes obsolete.
- An update can break the app without a failing test: the instrumented tests run on the debug build, without R8, and `targetSdk` changes the behaviour of the system.
- The issues of the GitHub repository are disabled.

## Decision
- The GitHub app Renovate opens the pull requests, with `.github/renovate.json5` (`UPD-1`). It was accepted by the owner on 2026-12-31. It never merges.
- A weekly workflow follows the Android platform and the LTS versions of the JDK (`UPD-2`). It fails when a version is new, so it needs no permission to write.
- An agent finishes and verifies each pull request with the skill `update-dependencies` and the document [dependency updates](../process/dependency-updates.md) (`UPD-3` to `UPD-10`).
- `check_catalog.py`, in the required job `checks`, keeps the pull request of Renovate red until the URL and the documents are updated.
- `compare_release.py` compares the release build with the one of the base commit: manifest, R8 rules, classes kept and renamed, libraries, files of the APK (`UPD-6`). It runs locally only, never in CI (owner, 2026-12-31): it would double the build time of `release-build`.

## Alternatives considered
| Alternative | Why it was not retained |
|---|---|
| Dependabot | It updates the catalog and the Gradle wrapper. No equivalent of the custom rules of Renovate was found for the versions outside the catalog format (`ktlint`, `fdroidserver`, `apksigcopier`) |
| Renovate in a workflow of the repository | No third party has access, but it needs a token with write access, stored and renewed by the owner |
| Automatic merge when CI is green | CI does not test the release build on a device, nor an update over an installed version |
| Renovate rewrites the URL of the release notes | The documents would still be wrong, and an agent has to work on the pull request anyway |
| The comparison of the two `mapping.txt` files as text | The obfuscated names move at each change, so the difference is large and says nothing |

## Consequences
- The owner reads a report and merges. The updates wait until an agent is asked to treat them.
- Renovate, a third party, can write to the repository. The rules of the branch `v5` still apply: a pull request, the required checks, and the merge by the owner.
- The scripts are in Python, without a dependency. They run in CI and in WSL.
- Scheduled workflows run on the default branch only. GitHub suspends them after 60 days without activity in a public repository.

## Evidence summary
Measured on 2026-12-31.
- Renovate 45.60.6, in a local dry run on a copy of the build files where every version was lowered: it proposes the 32 versions of the catalog, Gradle, `fdroidserver`, `apksigcopier` and the image of the runners. On the real versions of `v5` it proposes KSP, `activity-compose`, PostHog and the image of the runners.
- Without a rule on the repositories, Renovate proposes no update of KSP: it stops at Google Maven, whose copy of KSP ends at 1.5.30, and it does not look for a plugin marker on Maven Central.
- `compare_release.py` on the update of KSP from 2.3.15 to 2.3.16: the two APKs are identical, byte for byte. On a scratch build with `activity-compose` 1.13.1 in place of 1.13.0, it reports the three artifacts of `androidx.activity` that moved and 20 bytes more in `classes.dex`, and no change of the manifest, the rules or the classes.
- `check_platforms.py` reads the two sources: platform 37.2 and JDK 25, which is postponed.
- Not tested: the hosted app itself, and the updates of the GitHub Actions, which need a token that the dry run did not have.

## Open points
- Those of [dependency updates](../process/dependency-updates.md#open-points).
