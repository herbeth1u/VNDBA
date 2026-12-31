#!/usr/bin/env python3
"""Compares the Android platform and the JDK of the project with the latest stable ones (UPD-2).

Usage: python3 -I check_platforms.py <project root>

Renovate has no source for the Android platforms, and it cannot be limited to the LTS versions of the JDK. The workflow
`platform-updates` runs this script every week and fails when a new version exists: GitHub then notifies the owner.
A version that the owner has seen and postponed is in `postponed.json`, beside this script, and is not reported again.

Exit code: 0 when nothing is new, 1 when a version is new, 2 when a source or a file of the project cannot be read.
"""

import json
import re
import sys
import urllib.request
import xml.etree.ElementTree as ElementTree
from pathlib import Path

SDK_URL = "https://dl.google.com/android/repository/repository2-3.xml"
JDK_URL = "https://api.adoptium.net/v3/info/available_releases"
ANDROID_CONFIGURATION = "build-logic/convention/src/main/kotlin/AndroidConfiguration.kt"
# No suffix: `-beta1`, `-ext25` and the previews with a code name are not stable platforms.
STABLE_PLATFORM = re.compile(r"^platforms;android-(\d+)(?:\.(\d+))?$")


def find(pattern, text, what):
    match = re.search(pattern, text, re.MULTILINE)
    if not match:
        raise ValueError(f"{what} was not found in the project: update {Path(__file__).name}")
    return match


def project_versions(configuration, jvm_properties):
    compile_sdk = find(r"release\((\d+)\)(?:\s*\{\s*minorApiLevel\s*=\s*(\d+)\s*\})?\s*$", configuration, "compileSdk")
    return {
        "compileSdk": (int(compile_sdk.group(1)), int(compile_sdk.group(2) or 0)),
        "targetSdk": int(find(r"TARGET_SDK = (\d+)", configuration, "targetSdk").group(1)),
        "jdk": int(find(r"^toolchainVersion=(\d+)", jvm_properties, "the JDK").group(1)),
    }


def latest_platform(repository_xml):
    paths = (package.get("path", "") for package in ElementTree.fromstring(repository_xml).iter("remotePackage"))
    matches = filter(None, map(STABLE_PLATFORM.match, paths))
    versions = [(int(match.group(1)), int(match.group(2) or 0)) for match in matches]
    if not versions:
        raise ValueError("no stable platform was found in the SDK repository")
    return max(versions)


def new_versions(project, platform, jdk_lts, postponed):
    """Returns the messages about the versions that are newer than the project and that nobody has postponed."""
    name = f"{platform[0]}.{platform[1]}"
    candidates = [
        ("compileSdk", platform > project["compileSdk"], name, "{}.{}".format(*project["compileSdk"])),
        ("targetSdk", platform[0] > project["targetSdk"], str(platform[0]), str(project["targetSdk"])),
        ("jdk", jdk_lts > project["jdk"], str(jdk_lts), str(project["jdk"])),
    ]
    return [
        f"{key}: {latest} is available, the project uses {current}"
        for key, is_newer, latest, current in candidates
        if is_newer and latest not in postponed.get(key, {})
    ]


def download(url):
    # Adoptium answers 403 to the default user agent of Python.
    request = urllib.request.Request(url, headers={"User-Agent": "version-check/1.0"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return response.read()


def main(arguments):
    root = Path(arguments[0] if arguments else ".")
    try:
        project = project_versions(
            (root / ANDROID_CONFIGURATION).read_text(encoding="utf-8"),
            (root / "gradle/gradle-daemon-jvm.properties").read_text(encoding="utf-8"),
        )
        postponed = json.loads((root / "config/updates/postponed.json").read_text(encoding="utf-8"))
        platform = latest_platform(download(SDK_URL))
        jdk_lts = int(json.loads(download(JDK_URL))["most_recent_lts"])
    except (OSError, ValueError, KeyError, ElementTree.ParseError) as error:
        print(f"::error::the check could not run: {error}")
        return 2
    messages = new_versions(project, platform, jdk_lts, postponed)
    for message in messages:
        print(f"::error::{message}. Follow docs/process/dependency-updates.md")
    if not messages:
        print(f"nothing new: platform {platform[0]}.{platform[1]}, JDK LTS {jdk_lts}")
    return 1 if messages else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
