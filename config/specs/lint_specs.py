#!/usr/bin/env python3
"""Mechanical determinism check of VNDBA lot specifications (rules SPEC-9 to SPEC-15).

Usage, from the repository root:
  python3 -I config/specs/lint_specs.py . docs/specs/<lot-id>      # a specification folder: every check
  python3 -I config/specs/lint_specs.py . <file.md> [<file.md>]   # any document: wording, status, link and rule-ID checks only

Exit code 0: no finding. Exit code 1: at least one finding (each is printed as path:line: message).
The documented contract is docs/process/writing-specs.md; the skeleton is docs/specs/_template/.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(sys.argv[1]).resolve()
TARGETS = [pathlib.Path(p) for p in sys.argv[2:]]

FILES = ["README.md", "contracts.md", "behaviour.md", "steps.md", "tests.md", "references.md", "errata.md"]
SECTIONS = {
    "README.md": ["Identification", "Scope", "Modules touched", "Rules applied", "Questions answered",
                  "Reading order", "Known risks", "Stop conditions", "Open points"],
    "contracts.md": ["Consumes", "Exposes", "Invariants"],
    "behaviour.md": ["Behaviour", "Parameters", "States", "Data and API", "Specification"],
    "steps.md": ["Steps", "Pull requests"],
    "tests.md": ["Tests", "Edge cases", "Acceptance criteria", "Measurements", "Gates"],
    "references.md": ["Hypotheses", "Prototypes and measurements", "Rejected options", "Sources"],
    "errata.md": ["Errata"],
}
VAGUE = [r"\bapproximately\b", r"\broughly\b", r"\baround \d", r"\babout \d", r"\bif needed\b", r"\bas needed\b",
         r"\bif necessary\b", r"\bas appropriate\b", r"\betc\b", r"\band so on\b", r"\bmaybe\b", r"\bperhaps\b",
         r"\bTBD\b", r"\bTODO\b", r"\bto be defined\b", r"\bto be decided\b", r"\bsuitable\b", r"\breasonable\b",
         r"\bsome\b", r"\bseveral\b", r"\bshould\b", r"\bor similar\b", r"\bor so\b", r"\bgenerally\b",
         r"\busually\b", r"\bvarious\b", r"\bproperly\b", r"\bappropriate(ly)?\b"]
OPEN_FORM = re.compile(r"^- (Deferred to [A-Za-z0-9]+: .+ Until then: .+|Confirm at implementation: .+ Rule: .+ Fallback: .+)$")
RULE_ID = re.compile(r"`([A-Z]{2,6}(?:-[A-Z]{2,5})?-I?\d+)`")

# SPEC-15: the levels are the first column of the test pyramid. These folders were published before the rule.
PYRAMID = ROOT / "docs" / "process" / "testing.md"
LEVELS_EXEMPT = {"L2", "L3", "L4"}

findings = []


def rel(p):
    try:
        return p.resolve().relative_to(ROOT).as_posix()
    except ValueError:
        return p.as_posix()


def add(path, line, msg):
    findings.append(f"{rel(path)}:{line}: {msg}")


def prose_lines(text):
    """Lines of the text with fenced code blocks blanked, keeping the line numbers."""
    out, fence = [], False
    for ln in text.split("\n"):
        if ln.startswith("```"):
            fence = not fence
            out.append("")
        else:
            out.append("" if fence else ln)
    return out


def slug(heading):
    return re.sub(r"[^\w\- ]", "", heading.lower().strip().replace("`", "")).replace(" ", "-")


KNOWN_IDS = set()
for doc in (ROOT / "docs").rglob("*.md"):
    if "docs/specs/" in doc.as_posix():
        continue
    _id = r"([A-Z]{2,6}(?:-[A-Z]{2,5})?-I?\d+)"
    KNOWN_IDS |= set(re.findall(rf"\|\s*`?{_id}`?\s*\|", doc.read_text()))  # table row: | ID | rule |
    KNOWN_IDS |= set(re.findall(rf"^\s*[-*]\s+`?{_id}`?:", doc.read_text(), re.M))  # bullet: - ID: rule


def content_rules(path, text, check_status):
    for i, ln in enumerate(prose_lines(text), 1):
        for pat in VAGUE:
            if re.search(pat, ln, re.I):
                add(path, i, f"vague wording {pat}: {ln.strip()[:80]}")
        if check_status and not ln.startswith("#"):
            m = re.search(r"\b(Recommended|Open)\b", ln)
            if m:
                add(path, i, f"status '{m.group(1)}' is allowed only in references.md: {ln.strip()[:80]}")
        for m in re.finditer(r"\]\(([^)#\s]*)(#[^)\s]*)?\)", ln):
            target, anchor = m.group(1), m.group(2)
            if target.startswith(("http://", "https://", "mailto:")):
                continue
            dest = (path.parent / target).resolve() if target else path
            if dest.is_dir():
                dest = dest / "README.md"
            if not dest.exists():
                add(path, i, f"broken link {target}")
            elif anchor and dest.suffix == ".md":
                heads = {slug(h) for h in re.findall(r"^#{1,6}\s+(.*)$", dest.read_text(), re.M)}
                if anchor[1:] not in heads:
                    add(path, i, f"broken anchor {target}{anchor}")
        for rid in RULE_ID.findall(ln):
            if rid not in KNOWN_IDS:
                add(path, i, f"rule ID {rid} is not defined in any document")


def section_bodies(text):
    parts = re.split(r"^## (.*)$", text, flags=re.M)
    return {parts[i]: parts[i + 1] for i in range(1, len(parts), 2)}


def table_rows(text):
    """Cells of the body rows of the first table of the text (the header and the separator are skipped)."""
    rows = []
    for ln in text.split("\n"):
        if ln.startswith("|"):
            rows.append([c.strip() for c in ln.strip().strip("|").split("|")])
        elif rows:
            break
    return rows[2:]


def test_level_rules(folder):
    path = folder / "tests.md"
    levels = [r[0] for r in table_rows(section_bodies(PYRAMID.read_text()).get("Test pyramid", ""))]
    if not levels:
        add(PYRAMID, 0, "no level found in the table of the section 'Test pyramid' (SPEC-15)")
        return
    body = section_bodies(path.read_text()).get("Tests", "")
    m = re.match(r"\s*### Test levels\n(.*?)(?=^### |\Z)", body, re.M | re.S)
    if not m:
        add(path, 0, "the section 'Tests' must start with '### Test levels' (SPEC-15)")
        return
    rows = table_rows(m.group(1))
    if [r[0] for r in rows] != levels:
        add(path, 0, f"test levels {[r[0] for r in rows]} differ from the test pyramid {levels} (SPEC-15)")
    if folder.name == "_template":
        return
    steps = folder / "steps.md"
    numbers = set(re.findall(r"^(\d+)\. ", section_bodies(steps.read_text()).get("Steps", ""), re.M)) \
        if steps.exists() else set()
    for row in rows:
        decision, detail = (row + ["", ""])[1:3]
        if decision == "Planned":
            cited = set(re.findall(r"\bstep (\d+)\b", detail))
            if not cited or cited - numbers:
                add(path, 0, f"level '{row[0]}' is planned without an existing 'step <n>' (SPEC-15)")
        elif decision == "Not planned":
            if not detail or re.fullmatch(r"(not (needed|applicable|planned)|none|n/a|-)\.?", detail, re.I):
                add(path, 0, f"level '{row[0]}' is not planned and gives no reason (SPEC-15)")
        else:
            add(path, 0, f"level '{row[0]}': the decision is 'Planned' or 'Not planned', not '{decision}' (SPEC-15)")


def folder_rules(folder):
    lot = folder.name
    for name in FILES:
        path = folder / name
        if not path.exists():
            add(folder, 0, f"missing file {name}")
            continue
        text = path.read_text()
        bodies = section_bodies(text)
        if list(bodies) != SECTIONS[name]:
            add(path, 0, f"sections {list(bodies)} differ from {SECTIONS[name]}")
        for title, body in bodies.items():
            if not body.strip():
                add(path, 0, f"section '{title}' is empty (write 'Not applicable: <reason>')")
        if not re.match(r"# .+\nPurpose: .+\nStatus: .+\n", text):
            add(path, 1, "the header must be '# title', then 'Purpose: ...', then 'Status: ...'")
        content_rules(path, text, check_status=(name != "references.md"))

    readme = folder / "README.md"
    if readme.exists():
        for ln in section_bodies(readme.read_text()).get("Open points", "").strip().split("\n"):
            if ln.strip() and ln.strip() != "None." and not OPEN_FORM.match(ln):
                add(readme, 0, f"open point outside the two allowed forms (SPEC-11): {ln[:80]}")

    contracts, tests = folder / "contracts.md", folder / "tests.md"
    if contracts.exists() and tests.exists():
        pat = rf"\b{re.escape(lot)}-I\d+\b"
        defined, covered = set(re.findall(pat, contracts.read_text())), set(re.findall(pat, tests.read_text()))
        for inv in sorted(defined - covered):
            add(tests, 0, f"invariant {inv} is covered by no test (SPEC-13)")
        for inv in sorted(covered - defined):
            add(tests, 0, f"test cites invariant {inv} that contracts.md does not define")

    if tests.exists() and lot not in LEVELS_EXEMPT:
        test_level_rules(folder)

    steps = folder / "steps.md"
    if steps.exists():
        body = section_bodies(steps.read_text()).get("Steps", "")
        for m in re.finditer(r"^(\d+)\. (.*?)(?=^\d+\. |\Z)", body, re.M | re.S):
            for label in ("Files:", "Done when:"):
                if label not in m.group(2):
                    add(steps, 0, f"step {m.group(1)} has no '{label}' line (SPEC-12)")


for target in TARGETS:
    target = target if target.is_absolute() else ROOT / target
    if target.is_dir():
        folder_rules(target)
    else:
        content_rules(target, target.read_text(), check_status=(target.name != "references.md"))

print("\n".join(findings) if findings else "OK: no finding")
print(f"[{len(findings)} finding(s)]")
sys.exit(1 if findings else 0)
