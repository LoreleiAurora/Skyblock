#!/usr/bin/env python3
"""Prints the CHANGELOG.md section for a given version to stdout."""
import re
import sys
from pathlib import Path

root = Path(__file__).resolve().parents[2]
version = sys.argv[1]
text = (root / 'CHANGELOG.md').read_text()
m = re.search(
    r'^## ' + re.escape(version) + r'\n\n(.*?)(?=^## |\Z)',
    text,
    re.S | re.M,
)
if not m:
    print(f'no changelog section for {version}', file=sys.stderr)
    sys.exit(1)
print(m.group(1).rstrip())
