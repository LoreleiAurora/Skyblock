#!/usr/bin/env python3
"""Collects .changeset/*.md entries, bumps mod_version in
gradle.properties, prepends to CHANGELOG.md, and deletes the
consumed changeset files. Prints 'no-changesets' and exits 0
when there is nothing to consume."""
import re
import sys
from pathlib import Path

BUMP = {'patch': 0, 'minor': 1, 'major': 2}
root = Path(__file__).resolve().parents[2]


def main() -> int:
    props = root / 'gradle.properties'
    changelog = root / 'CHANGELOG.md'
    csdir = root / '.changeset'

    entries: list[str] = []
    bumps: list[int] = []
    for f in sorted(csdir.glob('*.md')):
        if f.name.lower() == 'readme.md':
            continue
        m = re.match(r'^---\s*\n(.*?)\n---\s*\n?(.*)$', f.read_text(), re.S)
        if not m:
            print(f'ignoring malformed changeset: {f.name}')
            continue
        kind = m.group(1).strip().lower()
        desc = m.group(2).strip()
        if kind not in BUMP:
            print(f'ignoring {f.name}: unknown bump type {kind!r}')
            continue
        if not desc:
            print(f'ignoring {f.name}: empty description')
            continue
        bumps.append(BUMP[kind])
        entries.append(desc)
        f.unlink()

    if not entries:
        print('no-changesets')
        return 0

    text = props.read_text()
    current = re.search(r'mod_version=([^\s]+)', text).group(1)
    parts = re.sub(r'-snapshot$', '', current, flags=re.I).split('.')
    parts = [int(p) for p in parts] + [0] * (3 - len(parts))
    major, minor, patch = parts[:3]
    version = f'{major}.{minor}.{patch}'
    tag_exists = subprocess_tag_exists(f'v{version}')

    if tag_exists:
        # normal bump from the last released version
        top = max(bumps)
        if top == 2:
            major, minor, patch = major + 1, 0, 0
        elif top == 1:
            minor, patch = minor + 1, 0
        else:
            patch += 1
        version = f'{major}.{minor}.{patch}'
    # else: first release, publish the padded base version as-is

    props.write_text(
        text.replace(f'mod_version={current}', f'mod_version={version}')
    )

    section = f'## {version}\n\n' + '\n'.join(
        f'- {e}' for e in entries
    ) + '\n\n'
    old = changelog.read_text() if changelog.exists() else '# Changelog\n\n'
    if old.startswith('# Changelog'):
        changelog.write_text(
            old.replace('# Changelog\n\n', f'# Changelog\n\n{section}', 1)
        )
    else:
        changelog.write_text(section + old)

    print(f'prepared {current} -> {version}')
    return 0


def subprocess_tag_exists(tag: str) -> bool:
    import subprocess
    r = subprocess.run(
        ['git', 'rev-parse', '-q', '--verify', f'refs/tags/{tag}'],
        capture_output=True,
    )
    return r.returncode == 0


if __name__ == '__main__':
    sys.exit(main())
