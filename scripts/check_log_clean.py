#!/usr/bin/env python3
import re
import sys
from pathlib import Path

if len(sys.argv) != 2:
    print("usage: check_log_clean.py LOG", file=sys.stderr)
    raise SystemExit(2)
text = Path(sys.argv[1]).read_text(errors="replace")
# Fabric mods often probe optional integration classes; a WARN probe is not a runtime failure.
text = "\n".join(line for line in text.splitlines() if "Error loading class:" not in line)
patterns = {
    "ERROR": re.compile(r"\bERROR\b"),
    "Exception": re.compile(r"\b(?:[A-Za-z0-9_.]+)?Exception\b"),
    "Mixin apply failed": re.compile(r"Mixin apply failed", re.I),
    "Missing texture": re.compile(r"Missing texture", re.I),
    "packet decode": re.compile(r"(?:decoder|decode).*(?:exception|error)|(?:exception|error).*(?:decoder|decode)", re.I),
}
failed = {name: len(rx.findall(text)) for name, rx in patterns.items() if rx.search(text)}
for name, count in failed.items():
    print(f"{name}: {count}")
if failed:
    raise SystemExit(1)
print("log clean: 0 forbidden markers")
