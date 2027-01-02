#!/usr/bin/env python3
"""Keeps the stonecutter version tables in lockstep with upstream:
one PR per new Minecraft line (adding a version node with the
matching Fabric API build), plus same-line Fabric API patch PRs.
Renovate cannot express the tie, so this script owns the pair.

Phases (run as subcommands):
  prepare  diff current versions vs upstream, stage branches
  smoke    boot a dedicated server for each staged branch
  submit   push branches and open pull requests

State between phases lives in /tmp/fabric-update.json (same runner).
"""
import json
import os
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path


def outputs(**values: object) -> None:
    """Publishes job step outputs for the workflow gates."""
    out = os.environ.get('GITHUB_OUTPUT')
    if not out:
        return
    with open(out, 'a') as f:
        for name, value in values.items():
            f.write(f'{name}={value}\n')

root = Path(__file__).resolve().parents[2]
props_path = root / 'stonecutter.properties.toml'
settings_path = root / 'settings.gradle'
META_GAME = 'https://meta.fabricmc.net/v2/versions/game'
MAVEN_META = (
    'https://maven.fabricmc.net/'
    'net/fabricmc/fabric-api/fabric-api/maven-metadata.xml'
)
REPO = 'LoreleiAurora/Skyblock'
STATE = Path('/tmp/fabric-update.json')


def read_tables() -> dict[str, dict]:
    """Parses stonecutter.properties.toml into
    {line: {compat, releases, fabric}}."""
    tables: dict[str, dict] = {}
    current: tuple[str, dict] | None = None
    for line in props_path.read_text().splitlines():
        header = re.match(r'^\["([^"]+)"\]\s*$', line)
        if header:
            current = (header.group(1), {})
            tables[header.group(1)] = current[1]
            continue
        if current is None:
            continue
        compat = re.match(r'^mod\.mc_compat = "([^"]+)"\s*$', line)
        if compat:
            current[1]['compat'] = compat.group(1)
            continue
        releases = re.match(r'^mod\.mc_releases = \[([^\]]*)\]\s*$', line)
        if releases:
            current[1]['releases'] = re.findall(r'"([^"]+)"', releases.group(1))
            continue
        fabric = re.match(r'^deps\.fabric_api = "([^"]+)"\s*$', line)
        if fabric:
            current[1]['fabric'] = fabric.group(1)
    return tables


def write_tables(tables: dict[str, dict], order: list[str]) -> None:
    """Rewrites only the table bodies; the preamble and any other
    tables stay untouched."""
    text = props_path.read_text()
    preamble = text.split('\n["', 1)[0]
    blocks = []
    for name in order:
        t = tables[name]
        releases = ', '.join(f'"{r}"' for r in t['releases'])
        blocks.append(
            f'\n["{name}"]\n'
            f'mod.mc_compat = "{t["compat"]}"\n'
            f'mod.mc_releases = [{releases}]\n'
            f'deps.fabric_api = "{t["fabric"]}"\n'
        )
    props_path.write_text(preamble + ''.join(blocks))


def order_in_file() -> list[str]:
    return re.findall(r'(?m)^\["([^"]+)"\]\s*$', props_path.read_text())


def set_versions(order: list[str], newest: str) -> None:
    text = settings_path.read_text()
    listed = ', '.join(f"'{v}'" for v in order)
    text = re.sub(
        r'(?m)^\t\tversions .*$',
        f'\t\tversions {listed}',
        text,
    )
    text = re.sub(
        r"^\t\tvcsVersion = '[^']*'",
        f"\t\tvcsVersion = '{newest}'",
        text,
        flags=re.M,
    )
    settings_path.write_text(text)


def set_active(newest: str) -> None:
    path = root / 'stonecutter.gradle'
    text = path.read_text()
    text = re.sub(
        r"^stonecutter\.active '[^']*'",
        f"stonecutter.active '{newest}'",
        text,
        flags=re.M,
    )
    path.write_text(text)


def fetch_json(url: str):
    with urllib.request.urlopen(url, timeout=30) as r:
        return json.load(r)


def fetch_text(url: str) -> str:
    with urllib.request.urlopen(url, timeout=30) as r:
        return r.read().decode()


def git(*args: str) -> None:
    subprocess.run(['git', *args], cwd=root, check=True)


def decide() -> list[dict]:
    """Returns every applicable update: a new Minecraft version node
    and/or a same-line Fabric API patch. Independent branches."""
    tables = read_tables()

    game = fetch_json(META_GAME)
    newest_mc = next(
        (v['version'] for v in game if v.get('stable')), None
    )

    versions = re.findall(
        r'<version>([^<]+)</version>', fetch_text(MAVEN_META)
    )

    def builds_for(line: str) -> list[str]:
        return [v for v in versions if v.endswith('+' + line)]

    updates = []

    if newest_mc and newest_mc not in tables:
        builds = builds_for(newest_mc)
        if builds:
            api = builds[-1]
            updates.append({
                'kind': 'minecraft',
                'minecraft': newest_mc,
                'fabric': api,
                'title': f'chore(deps): add minecraft {newest_mc}',
                'body': (
                    f'Adds Minecraft {newest_mc} with Fabric API {api} '
                    'as a new stonecutter version node. Verified by '
                    'build and server smoke test.'
                ),
            })
        else:
            print(f'no fabric-api build for {newest_mc} yet, waiting')

    for line in tables:
        current = tables[line]['fabric']
        latest = builds_for(line)
        if latest and latest[-1] != current:
            api = latest[-1]
            updates.append({
                'kind': 'fabric',
                'minecraft': line,
                'fabric': api,
                'title': f'chore(deps): update fabric-api to {api}',
                'body': (
                    f'Fabric API for {line}: {current} -> {api}. '
                    'Verified by build and server smoke test.'
                ),
            })

    return updates


def prepare() -> int:
    # Actions runners have no git identity configured.
    git('config', 'user.name', 'fabric-updates[bot]')
    git('config', 'user.email', 'fabric-updates@users.noreply.github.com')

    updates = decide()
    if not updates:
        print('updated=false')
        outputs(updated='false')
        return 0

    base = subprocess.run(
        ['git', 'rev-parse', 'HEAD'],
        cwd=root, capture_output=True, text=True, check=True
    ).stdout.strip()

    entries = []
    for update in updates:
        # Each branch grows from the same base, so concurrent
        # updates never carry each other's changes.
        safe = re.sub(
            r'[^A-Za-z0-9._/-]+', '-',
            update['title'].split(': ', 1)[1]
        )
        branch = 'deps/' + safe.strip('-')
        git('checkout', '-q', '-B', branch, base)

        tables = read_tables()
        order = order_in_file()
        if update['kind'] == 'minecraft':
            tables[update['minecraft']] = {
                'compat': update['minecraft'],
                'releases': [update['minecraft']],
                'fabric': update['fabric'],
            }
            order.append(update['minecraft'])
            write_tables(tables, order)
            set_versions(order, update['minecraft'])
            set_active(update['minecraft'])
            bump = 'minor'
            text = (
                f'Add support for Minecraft {update["minecraft"]} and '
                f'Fabric API {update["fabric"]}.'
            )
        else:
            tables[update['minecraft']]['fabric'] = update['fabric']
            write_tables(tables, order)
            bump = 'patch'
            text = (
                f'Update Fabric API for {update["minecraft"]} to '
                f'{update["fabric"]}.'
            )

        changeset = root / f'.changeset/update-{update["kind"]}.md'
        changeset.write_text(f'---\n{bump}\n---\n{text}\n')

        git('add', '-A')
        git('commit', '--no-verify', '-q', '-m', update['title'])
        entries.append({**update, 'branch': branch, 'smoke': 'pending'})

    STATE.write_text(json.dumps({'updates': entries}))
    print('updated=true')
    print(f'branches={len(entries)}')
    outputs(
        updated='true',
        branches=str(len(entries)),
        titles=json.dumps([u['title'] for u in updates]),
    )
    return 0


def smoke() -> int:
    """Boots a dedicated server for the touched version node per
    branch; fails when the loader rejects the mod set or the server
    never reaches Done. Marks each entry so submit() only opens
    verified pull requests."""
    run_dir = root / 'run'
    run_dir.mkdir(exist_ok=True)
    (run_dir / 'eula.txt').write_text('eula=true\n')

    state = json.loads(STATE.read_text())
    failed = 0
    for entry in state['updates']:
        git('checkout', '-q', entry['branch'])

        node = entry['minecraft']
        # Loom runs each version's server in the node's own
        # run directory, so the eula goes there.
        node_dir = root / 'versions' / node / 'run'
        node_dir.mkdir(parents=True, exist_ok=True)
        (node_dir / 'eula.txt').write_text('eula=true\n')

        log_path = Path('/tmp/fabric-update-smoke.log')
        with log_path.open('w') as log:
            proc = subprocess.Popen(
                ['./gradlew', f':{node}:runServer'],
                cwd=root,
                stdout=log,
                stderr=subprocess.STDOUT,
            )
            booted = False
            incompatible = False
            for _ in range(120):
                time.sleep(2)
                text = log_path.read_text(errors='ignore')
                if 'Incompatible mods' in text:
                    incompatible = True
                    break
                if 'Done (' in text:
                    booted = True
                    break
            subprocess.run(['pkill', '-f', 'KnotServer'])
            proc.wait(timeout=60)

        if not booted:
            failed += 1
            entry['smoke'] = 'fail'
            tail = log_path.read_text(errors='ignore').splitlines()[-40:]
            print('\n'.join(tail))
            print(f"{entry['branch']}: smoke failed "
                  f'({"incompatible mods" if incompatible else "no boot"})')
        else:
            entry['smoke'] = 'ok'
            print(f"{entry['branch']}: smoke ok")

    STATE.write_text(json.dumps(state))
    return 1 if failed else 0


def api(method: str, path: str, payload: dict | None = None):
    token = os.environ['GITHUB_TOKEN']
    req = urllib.request.Request(
        f'https://api.github.com{path}',
        data=json.dumps(payload).encode() if payload else None,
        method=method,
        headers={
            'Authorization': f'Bearer {token}',
            'Accept': 'application/vnd.github+json',
        },
    )
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)


def submit() -> int:
    state = json.loads(STATE.read_text())

    failed = 0
    for entry in state['updates']:
        if entry['smoke'] != 'ok':
            failed += 1
            continue

        git('checkout', '-q', entry['branch'])
        git('push', '-q', '-u', 'origin', entry['branch'])
        try:
            pr = api('POST', f'/repos/{REPO}/pulls', {
                'title': entry['title'],
                'head': entry['branch'],
                'base': 'main',
                'body': entry['body'],
            })
            api(
                'POST',
                f'/repos/{REPO}/issues/{pr["number"]}/labels',
                {'labels': ['dependencies']},
            )
            api(
                'POST',
                f'/repos/{REPO}/pulls/{pr["number"]}/requested_reviewers',
                {'reviewers': ['LoreleiAurora']},
            )
        except urllib.error.HTTPError as e:
            if e.code == 422:
                print('pull request already exists')
            else:
                raise
        print(f"{entry['branch']}: submitted")

    return 1 if failed else 0


def main() -> int:
    return {'prepare': prepare, 'smoke': smoke, 'submit': submit}[
        sys.argv[1]
    ]()


if __name__ == '__main__':
    sys.exit(main())
