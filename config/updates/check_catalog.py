#!/usr/bin/env python3
"""Checks that a version of the catalog, its release notes and the documents agree (UPD-3, DEPS-10).

Usage: python3 -I check_catalog.py <project root>

Renovate changes a version and nothing else, so its pull request fails here until an agent has finished it.
Exit code: 0 when everything agrees, 1 otherwise.
"""

import re
import sys
from pathlib import Path

VERSION = re.compile(r'^(\w+)\s*=\s*"([^"]+)"$')
URL = re.compile(r"^# (https://\S+)$")
VERSION_IN_URL = re.compile(r"\d+(?:\.\d+)+")


def check(catalog, dependencies):
    """Returns the problems of the [versions] table."""
    lines = [line.strip() for line in catalog.splitlines()]
    if "[versions]" not in lines:
        return ["the catalog has no [versions] table"]
    documented = {
        version
        for row in dependencies.splitlines()
        if row.startswith("|") and row.count("|") > 3
        for version in re.findall(r"\d+(?:\.\d+)+[\w.\-]*", row.split("|")[2])
    }
    problems = []
    count = 0
    previous = ""
    for line in lines[lines.index("[versions]") + 1:]:
        if line.startswith("["):
            break
        match = VERSION.match(line)
        if match:
            count += 1
            name, version = match.groups()
            url = URL.match(previous)
            if not url:
                problems.append(f"{name}: no URL of the release notes on the line above it (DEPS-10)")
            else:
                in_url = VERSION_IN_URL.findall(url.group(1))
                if in_url and version not in in_url:
                    problems.append(f"{name}: the version is {version}, and the URL is the one of {in_url[-1]} (DEPS-10)")
            if version not in documented:
                problems.append(f"{name}: {version} is not in the table of docs/architecture/dependencies.md")
        previous = line
    if count == 0:
        problems.append("no version was found in the [versions] table")
    return problems


def main(arguments):
    root = Path(arguments[0] if arguments else ".")
    problems = check(
        (root / "gradle/libs.versions.toml").read_text(encoding="utf-8"),
        (root / "docs/architecture/dependencies.md").read_text(encoding="utf-8"),
    )
    for problem in problems:
        print(problem)
    print("FAILED: finish the update (docs/process/dependency-updates.md)" if problems else "the catalog is consistent")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
