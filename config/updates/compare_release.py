#!/usr/bin/env python3
"""Compares two release builds of :app, before and after an update (UPD-6, docs/process/dependency-updates.md).

Usage: python3 -I compare_release.py <project before> <project after>

Each argument is the root of a checkout in which `./gradlew --no-build-cache :app:assembleRelease` has run. To compare
the resolved libraries too, first write the output of `:app:dependencies --configuration releaseRuntimeClasspath` in
`app/build/release-dependencies.txt` of both checkouts.

Obfuscated names change at each build input, so they are never compared. What is compared is what a regression changes:
the classes that survive R8, the names that R8 keeps, the keep rules, the merged manifest, the libraries, the APK.

Exit code: 0 when nothing differs, 1 when there is a difference to explain, 2 when a build output is missing.
"""

import hashlib
import re
import sys
import zipfile
from collections import Counter
from pathlib import Path

LIMIT = 40
MAPPING = Path("app/build/outputs/mapping/release")
APKS = Path("app/build/outputs/apk/release")
MANIFEST = Path("app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml")
DEPENDENCIES = Path("app/build/release-dependencies.txt")

CLASS_LINE = re.compile(r"^(\S+) -> (\S+):$")
COORDINATE = re.compile(r"([\w.\-]+:[\w.\-]+)(?::([^\s]+))?(?: -> (?:([\w.\-]+:[\w.\-]+):)?(\S+))?")
# The names that the compilers number: they move without any change of behaviour.
GENERATED = re.compile(r"\$\$ExternalSynthetic|\$\$Lambda|\$\$SyntheticClass|\$\$inlined|\$\d+(\$|$)")


class MissingOutput(Exception):
    pass


def read(path):
    if not path.is_file():
        raise MissingOutput(f"missing: {path}")
    return path.read_text(encoding="utf-8", errors="replace")


def parse_mapping(text):
    """Returns the classes that are in the APK: original name to final name."""
    classes = {}
    for line in text.splitlines():
        match = CLASS_LINE.match(line)
        if match and not match.group(2).startswith("R8$$REMOVED$$CLASS$$"):
            classes[match.group(1)] = match.group(2)
    return classes


def parse_rules(text):
    """Returns the lines of the merged R8 configuration, without comments: the comments hold paths of the machine."""
    lines = (line.strip() for line in text.splitlines())
    return Counter(line for line in lines if line and not line.startswith("#"))


def parse_dependencies(text):
    """Returns the resolved version of each library of a Gradle dependency tree."""
    resolved = {}
    for line in text.splitlines():
        head = re.match(r"^[|\s]*[+\\]--- (.*)$", line)
        if not head or head.group(1).startswith("project "):
            continue
        match = COORDINATE.match(head.group(1))
        if not match:
            continue
        name = match.group(3) or match.group(1)
        version = match.group(4) or match.group(2)
        if version and not version.startswith("{"):
            resolved[name] = version
    return resolved


def find_apk(root):
    apks = sorted((root / APKS).glob("*.apk"))
    if len(apks) != 1:
        raise MissingOutput(f"expected one APK in {root / APKS}, found {len(apks)}")
    return apks[0]


def read_apk(path):
    """Returns the size and the hash of each file of the APK. The signature is not in the result."""
    with zipfile.ZipFile(path) as apk:
        return {
            info.filename: (info.file_size, hashlib.sha256(apk.read(info)).hexdigest())
            for info in apk.infolist()
            if not info.filename.startswith("META-INF/") or not info.filename.endswith((".RSA", ".SF", ".MF"))
        }


def section(title, lines):
    """Prints a section and returns True when it has a difference."""
    print(f"\n## {title}")
    if not lines:
        print("no difference")
        return False
    for line in lines[:LIMIT]:
        print(line)
    if len(lines) > LIMIT:
        print(f"... and {len(lines) - LIMIT} more")
    return True


def set_diff(before, after):
    return [f"- {item}" for item in sorted(before - after)] + [f"+ {item}" for item in sorted(after - before)]


def counter_diff(before, after):
    return [f"- {item}" for item in sorted((before - after).elements())] + [
        f"+ {item}" for item in sorted((after - before).elements())
    ]


def dict_diff(before, after):
    lines = []
    for name in sorted(before.keys() | after.keys()):
        if before.get(name) != after.get(name):
            lines.append(f"{name}: {before.get(name, 'absent')} -> {after.get(name, 'absent')}")
    return lines


def by_package(names):
    counts = Counter(".".join(name.split(".")[:3]) for name in names)
    return [f"{count:6} {package}" for package, count in counts.most_common()]


def stable_names(classes):
    return {name for name in classes if not GENERATED.search(name)}


def compare_classes(before, after):
    """Returns the sections about the classes, from the most dangerous to the least."""
    names_before, names_after = stable_names(before), stable_names(after)
    lost, new = names_before - names_after, names_after - names_before
    # A class that had its real name and has lost it breaks reflection, JNI, a manifest or a persisted name.
    renamed = sorted(name for name in names_before & names_after if before[name] == name and after[name] != name)
    return [
        ("Classes that kept their name and are now renamed", renamed),
        ("Classes of the app that left or entered the APK", set_diff(
            {name for name in lost if name.startswith("org.vndba.")},
            {name for name in new if name.startswith("org.vndba.")},
        )),
        ("Classes of libraries that left the APK, by package",
         by_package(name for name in lost if not name.startswith("org.vndba."))),
        ("Classes of libraries that entered the APK, by package",
         by_package(name for name in new if not name.startswith("org.vndba."))),
    ]


def compare_apk(before, after):
    lines = [f"- {name}" for name in sorted(before.keys() - after.keys())]
    lines += [f"+ {name}" for name in sorted(after.keys() - before.keys())]
    for name in sorted(before.keys() & after.keys()):
        if before[name] != after[name]:
            lines.append(f"{name}: {before[name][0]} -> {after[name][0]} bytes")
    return lines


def compare(root_before, root_after):
    roots = (root_before, root_after)
    apk_paths = [find_apk(root) for root in roots]
    sizes = [path.stat().st_size for path in apk_paths]
    print(f"APK: {sizes[0]} -> {sizes[1]} bytes ({sizes[1] - sizes[0]:+d})")

    apks = [read_apk(path) for path in apk_paths]
    manifests = [Counter(line.strip() for line in read(root / MANIFEST).splitlines()) for root in roots]
    rules = [parse_rules(read(root / MAPPING / "configuration.txt")) for root in roots]
    seeds = [set(read(root / MAPPING / "seeds.txt").splitlines()) for root in roots]
    mappings = [parse_mapping(read(root / MAPPING / "mapping.txt")) for root in roots]

    different = section("Merged manifest", counter_diff(*manifests))
    different |= section("R8 rules, those of the libraries included", counter_diff(*rules))
    for title, lines in compare_classes(*mappings):
        different |= section(title, lines)
    different |= section("What the keep rules match (seeds)", set_diff(*seeds))
    different |= section("Files of the APK", compare_apk(*apks))

    dependencies = [root / DEPENDENCIES for root in roots]
    if all(path.is_file() for path in dependencies):
        different |= section("Resolved libraries", dict_diff(*(parse_dependencies(read(path)) for path in dependencies)))
    else:
        print(f"\n## Resolved libraries\nNOT COMPARED: write {DEPENDENCIES} in both checkouts")
        different = True

    print("\nDIFFERENT: explain every line above in the pull request" if different else "\nIDENTICAL")
    return 1 if different else 0


def main(arguments):
    if len(arguments) != 2:
        print(__doc__)
        return 2
    try:
        return compare(Path(arguments[0]), Path(arguments[1]))
    except MissingOutput as error:
        print(error, file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
