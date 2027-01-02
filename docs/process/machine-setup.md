# Developer machine setup

Purpose: list what a developer machine needs to build and test VNDBA: JDK 21, Android Studio Gradle settings, an emulator, a Linux environment with fdroidserver, the `VNDB_TOKEN` variable and shell pitfalls.
Status: draft for 5.0.0, last reviewed 2026-12-28

The developer machine can run Windows, macOS or Linux. Nothing here depends on one operating system unless the section says so. Build and test commands exist only after lot L0.

## Rules
| ID | Rule | Status |
|---|---|---|
| MACH-1 | One JDK only: 21, found by Gradle from `gradle/gradle-daemon-jvm.properties` (`BUILD-3`). No `org.gradle.java.home` in any committed file (`BUILD-4`). | Decided |
| MACH-2 | `VNDB_TOKEN` is a user environment variable. It is never printed, echoed, written to a file or put in a chat message (`SEC-8`). | Decided |
| MACH-3 | Long commands run in the background. A tool call longer than about 2 minutes times out in Claude Agent. | Measured |
| MACH-4 | Shell scripts written for earlier experiments mention other JDKs. They are not copied as they are. | Decided |

## Checklist
1. A JDK 21 is installed in a location that Gradle detects.
2. `JAVA_HOME` is unset or points to that JDK 21.
3. Android Studio shows the Daemon JVM criteria "Java 21" in Settings, Build Tools, Gradle.
4. `.idea/gradle.xml` has no `gradleJvm` entry that points to another JDK.
5. The Android SDK has platform 37.2 and build-tools that include `dexdump`.
6. An Android Virtual Device (AVD) with the latest stable Android version (API 37.2) exists and boots. A second one with API 26 serves the questions about the `minSdk` (`TEST-14`, [testing](testing.md#rules)).
7. A Linux environment (native Linux, or WSL2 on Windows) has `fdroidserver` 2.4.6 in a virtual environment.
8. `VNDB_TOKEN` is set in the user environment.
9. `gh` is installed and authenticated for pull requests (otherwise push the branch and give the compare URL).

## JDK 21
- Gradle does not download a JDK: no Foojay ([ADR 0005](../decisions/0005-one-jdk-21-one-source-of-truth.md)). Each machine must provide JDK 21 in a place Gradle detects: `JAVA_HOME`, `~/.jdks`, `~/.gradle/jdks`, Program Files, or package-manager locations.
- Without a matching JDK 21 Gradle refuses to run the build ("Unable to download toolchain matching the requirements ... No defined toolchain download url"). This is the guard that keeps any other JDK out.
- Measured with a launcher JDK other than 21 and a JDK 21 found by auto-detection: `gradlew --version` reported "Daemon JVM: Compatible with Java 21, any vendor" and `assembleDebug` succeeded in the project folder.
- A stale `JAVA_HOME` that points to another JDK makes Gradle refuse the build: set it to a JDK 21 or remove it.
- `./gradlew updateDaemonJvm` cannot be used: it needs a download repository. The file `gradle/gradle-daemon-jvm.properties` is written by hand with the single line `toolchainVersion=21`.
- Do not use JDK 17 or 25 anywhere, and do not set a vendor (`BUILD-5`).
- Android Studio's bundled runtime is a JetBrains runtime, newer than 21. It runs the IDE; the project build uses the Daemon JVM criteria.

## Android Studio Gradle settings
- Settings, Build Tools, Gradle must show the Daemon JVM criteria "Java 21".
- `.idea/gradle.xml` must not keep a `gradleJvm` entry that points to the bundled runtime or another JDK.
- Which of the two wins when they disagree was not tested (Open).
- Studio is the host of Claude Agent and of the `mcp__ide-tools__studio_*` tools (shell, file, search, logcat, screenshots, adb input, Compose previews). Gradle and the `android` CLI run through the shell.

## Compose previews
A preview is rendered with the variant that is selected in Build Variants, `debug` or `release`. Both work. Measured on 2027-01-02, with `release` selected.
- `ClassNotFoundException: androidx.compose.ui.tooling.ComposeViewAdapter` ("Missing ComposeViewAdapter"): `ui-tooling` is not in the selected variant. `debug` always has it. `release` gets it from `ComposeConventionPlugin` during a Gradle sync only (`idea.sync.active`), so that no release build contains it. Run a Gradle sync.
- `ClassNotFoundException` on a class of VNDBA: the selected variant is not built. Build it from Android Studio (Build, or the tool `gradle_build` with `compileDebugSources` or `compileReleaseSources` of the module). A build from a terminal was not enough.
- Do not add `ui-tooling` to `implementation`: it would be in the release APK.

## Emulator
- The default AVD has the latest stable Android version (`TEST-14`, [testing](testing.md#emulator-tests)). The project does not require a specific device model.
- Boot headless, in the background: `emulator -avd <avd-name> -no-window -no-snapshot -no-audio -no-boot-anim -gpu swiftshader_indirect`. Wait for `sys.boot_completed=1`. Cold boot took 94 seconds (one run, software GPU, emulator, indicative).
- Stop with `adb emu kill`.
- Use the `adb` that is on `PATH`.
- Screenshots: `android screen capture -o` fails for paths inside the repository. Write under a folder outside the repository and copy.
- `android layout` prints terminal control codes: strip them in scripts.
- No physical phone is available. Every runtime figure is "emulator, indicative".

## Linux environment and fdroidserver
- fdroidserver needs Linux: a native Linux machine, or WSL2 Ubuntu on Windows.
- `fdroidserver` 2.4.6 in a Python virtual environment (`~/fdroid`).
- `fdroid scanner` in APK mode needs `dexdump` in the Android build-tools under `ANDROID_HOME`.
- `sdkmanager` is not on `PATH`; platform 37.2 was installed manually.
- The scanner in source mode does not read the version catalog and its exit code is unreliable: parse the JSON `errors`. In APK mode the JSON is empty: use `--exit-code` and read the log ([fdroid](fdroid.md)).
- fdroidserver 2.4.6 needs Python 3.9 or newer. A WSL Ubuntu 20.04 has Python 3.8 and cannot run it without an upgrade.
- The rehearsal of the F-Droid build is described in [fdroid](fdroid.md).

## The VNDB token
- `VNDB_TOKEN` holds the token of the test account, in the user environment. It carries `listread` and `listwrite`.
- Read it inside code or scripts only. Never print or log it, and never pass it on a command line that is logged.
- Tests that use it are read-only, except the editing tests of lot L10 ([list editing](../api/list-editing.md), [fixtures and tests](../api/fixtures-and-tests.md)).
- It is not a GitHub secret of the release and is never available to pull requests.
- If you are unsure whether a command could leak it, do not run the command.

## Shell pitfalls
The first four apply to Windows PowerShell 5.1 only.
- `-i` and `--info` are swallowed by script parameters. Quote Gradle properties such as `-Pname=value` and use a different flag when a script takes parameters.
- CSV output uses decimal commas.
- An unsigned `.ps1` file is refused by the execution policy. An agent runs `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` first, in the same command, because each tool call is a new session. This scope ends with the process. The policy of the user or of the machine is never changed (owner, 2026-12-25).
- A `Remove-Item` on a folder name that is also a module name can delete sources. Check the target before deleting.
- Files must use LF line endings (`.editorconfig`, `.gitattributes`): a rewrite by a script can turn them to CRLF and fail `spotlessCheck`.
- `Set-Content -Encoding utf8` and `Out-File` write a byte order mark in PowerShell 5.1. A Kotlin file that starts with one makes Detekt report `FunctionNaming` on every `@Composable` of the file (observed 2026-12-16, lot L1, pull request 5), and `utf8NoBOM` does not exist there. Edit sources with the editor tools, not with a script. If it happened, the file starts with the bytes `EF BB BF`: cut them.
- `>` and `Out-File` also corrupt binary output (a screenshot from `adb exec-out`): write the file on the device and `adb pull` it.
- Tool calls longer than about 2 minutes time out: run long builds in the background and poll.
- A physical phone and an emulator can be connected at the same time. `adb` then refuses every command ("more than one device/emulator"), and a command with `-s` or `ANDROID_SERIAL` runs on one device only. Run `adb devices` first, set `$env:ANDROID_SERIAL = 'emulator-5554'` for the session, and never run `wm size`, `wm density` or any setting change on the owner's phone.
- On a gesture-navigation emulator `adb shell input swipe` from the bottom edge does not open the app drawer; open the app info page instead (`am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:<id>`) to see the launcher icon.

## Open points
- Which of the Daemon JVM criteria and a leftover `gradleJvm` wins in Android Studio.
