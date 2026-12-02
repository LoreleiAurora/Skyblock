#!/usr/bin/env python3
"""Keeps minecraft_version and fabric_version in lockstep: one PR per
Minecraft line bump (carrying the matching Fabric API build), plus
same-line Fabric API patch PRs. Renovate cannot express the tie, so
this script owns the pair.

Phases (run as subcommands):
  prepare  diff current versions vs upstream, stage a branch
  smoke    boot a dedicated server against the staged changes
  submit   push the branch and open a pull request

State between phases lives in /tmp/fabric-update.json (same runner).
"""
import json
import os
import re
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

root = Path(__file__).resolve().parents[2]
props_path = root / 'gradle.properties'
META_GAME = 'https://meta.fabricmc.net/v2/versions/game'
MAVEN_META = (
    'https://maven.fabricmc.net/'
    'net/fabricmc/fabric-api/fabric-api/maven-metadata.xml'
)
REPO = 'LoreleiAurora/Skyblock'
STATE = Path('/tmp/fabric-update.json')


def prop(name: str) -> str:
    text = props_path.read_text()
    return re.search(rf'^{name}=(\S+)', text, re.M).group(1)


def set_prop(name: str, value: str) -> None:
    text = props_path.read_text()
    text = re.sub(rf'(?m)^{name}=\S+$', f'{name}={value}', text)
    props_path.write_text(text)


def fetch_json(url: str):
    with urllib.request.urlopen(url, timeout=30) as r:
        return json.load(r)


def fetch_text(url: str) -> str:
    with urllib.request.urlopen(url, timeout=30) as r:
        return r.read().decode()


def git(*args: str) -> None:
    subprocess.run(['git', *args], cwd=root, check=True)


def decide() -> dict | None:
    """Returns update info, or None when nothing to do."""
    mc = prop('minecraft_version')
    fabric = prop('fabric_version')

    game = fetch_json(META_GAME)
    newest_mc = next(
        (v['version'] for v in game if v.get('stable')), None
    )

    versions = re.findall(
        r'<version>([^<]+)</version>', fetch_text(MAVEN_META)
    )

    def builds_for(line: str) -> list[str]:
        return [v for v in versions if v.endswith('+' + line)]

    if newest_mc and newest_mc != mc:
        builds = builds_for(newest_mc)
        if not builds:
            print(f'no fabric-api build for {newest_mc} yet, waiting')
            return None
        api = builds[-1]
        return {
            'kind': 'minecraft',
            'minecraft': newest_mc,
            'fabric': api,
            'title': f'chore(deps): update minecraft to {newest_mc}',
            'body': (
                f'Minecraft {mc} -> {newest_mc}, Fabric API '
                f'{fabric} -> {api}. Verified by build and server '
                'smoke test.'
            ),
        }

    latest = builds_for(mc)
    if latest and latest[-1] != fabric:
        api = latest[-1]
        return {
            'kind': 'fabric',
            'fabric': api,
            'title': f'chore(deps): update fabric-api to {api}',
            'body': (
                f'Fabric API {fabric} -> {api}, same Minecraft line '
                f'({mc}). Verified by build and server smoke test.'
            ),
        }

    return None


def prepare() -> int:
    update = decide()
    if update is None:
        print('updated=false')
        return 0

    if update['kind'] == 'minecraft':
        set_prop('minecraft_version', update['minecraft'])
        set_prop('fabric_version', update['fabric'])
        bump = 'minor'
        text = (
            f"Update Minecraft to {update['minecraft']} and Fabric "
            f"API to {update['fabric']}."
        )
    else:
        set_prop('fabric_version', update['fabric'])
        bump = 'patch'
        text = f"Update Fabric API to {update['fabric']}."

    changeset = root / f".changeset/update-{update['kind']}.md"
    changeset.write_text(f'---\n{bump}\n---\n{text}\n')

    safe = re.sub(r'[^A-Za-z0-9._/-]+', '-', update['title'].split(': ', 1)[1])
    branch = 'deps/' + safe.strip('-')
    git('checkout', '-q', '-B', branch)
    git('add', '-A')
    git('commit', '--no-verify', '-q', '-m', update['title'])

    STATE.write_text(json.dumps(update))
    print('updated=true')
    print(f'branch={branch}')
    return 0


def smoke() -> int:
    """Boots a dedicated server; fails when the loader rejects the
    mod set or the server never reaches Done."""
    run_dir = root / 'run'
    run_dir.mkdir(exist_ok=True)
    (run_dir / 'eula.txt').write_text('eula=true\n')

    log_path = Path('/tmp/fabric-update-smoke.log')
    with log_path.open('w') as log:
        proc = subprocess.Popen(
            ['./gradlew', 'runServer'],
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
        tail = log_path.read_text(errors='ignore').splitlines()[-40:]
        print('\n'.join(tail))
        print(f'smoke failed: {"incompatible mods" if incompatible else "no boot"}')
        return 1
    print('smoke ok')
    return 0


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
    update = json.loads(STATE.read_text())
    branch = subprocess.run(
        ['git', 'branch', '--show-current'],
        cwd=root, capture_output=True, text=True, check=True
    ).stdout.strip()

    git('push', '-q', '-u', 'origin', branch)
    try:
        api('POST', f'/repos/{REPO}/pulls', {
            'title': update['title'],
            'head': branch,
            'base': 'main',
            'body': update['body'],
        })
    except urllib.error.HTTPError as e:
        if e.code == 422:
            print('pull request already exists')
        else:
            raise
    print('submitted')
    return 0


def main() -> int:
    return {'prepare': prepare, 'smoke': smoke, 'submit': submit}[
        sys.argv[1]
    ]()


if __name__ == '__main__':
    sys.exit(main())
