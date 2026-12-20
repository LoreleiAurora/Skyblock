# Skyblock

A simple original Skyblock mod for Minecraft (Fabric)

Every generated chunk is wiped to air, and a small island is placed at
spawn instead. You start on that island and expand from there. The world
generation side of things is quiet, so the void stays the void.

## Features

- Void world generation, with an island placed at spawn at server start
- Island structures paste with their bounding boxes intact,
  untouched by the chunk wipe
- Four map versions to choose from (1.0, 1.1, 2.0, 2.1), stored as a
  game rule, with their own main, nether, and end islands
- Structure templates bundled in the mod, pasted with vanilla's worldgen
  placement so nothing triggers side effects before you touch it
- A block whitelist with its own game rules, hidden from the vanilla
  game rules panel and `/gamerule`, editable in a dedicated screen
- An options screen listing the available versions
- Works on the client and on dedicated servers

## Using the mod

Install [Fabric Loader](https://fabricmc.net/use/) plus
[Fabric API](https://modrinth.com/mod/fabric-api), drop the jar from a
[release](https://github.com/LoreleiAurora/Skyblock/releases) into your `mods`
folder, and pick the Skyblock world preset when creating a world.

Requires Minecraft 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, or 26.4.1,
and Java 25 or newer. Each Minecraft version ships its own jar.

## Building

You need JDK 25 or newer and Git. Then:

```sh
./gradlew buildAll
```

One jar per supported Minecraft version ends up in
`build/libs/<minecraft version>`, next to a sources jar. Snapshot
jars built by CI are versioned like `1.0-SNAPSHOT.<commit hash>` so
each one is traceable to the commit that produced it.

### Gradle commands

- `./gradlew buildAll`: compile, lint, and jar for every supported
  Minecraft version. Also installs the git hooks (`core.hooksPath`
  → `.githooks`) on the first run.
- `./gradlew check`: the full gate CI runs: Spotless and Checkstyle.
- `./gradlew lintAll`: Spotless on the shared source plus Checkstyle
  on every version.
- `./gradlew spotlessApply`: auto-format Java, JSON, and Gradle files.
- `./gradlew spotlessCheck`: check formatting without changing files.
- `./gradlew runClient`: launch a Minecraft client with the mod.
- `./gradlew runServer`: launch a dedicated server with the mod.
- `./gradlew :26.3:runServer`: same, pinned to a specific version
  (or `runClient`).

## Contributing

Contributions are welcome. The repo has a lint setup borrowed from
FabricMC, and the CI enforces it, so a few house rules:

- Run `./gradlew spotlessApply` before you commit. A pre-commit hook
  (installed automatically on the first build) blocks unformatted or
  unlinted commits.
- If your change is user facing, add a changeset file under
  `.changeset/` describing it. Releases are collected from those files:

  ```md
  ---
  patch
  ---
  Fix islands floating one block too high
  ```

- Write commit messages in Conventional Commits format:

  ```
  feat(island): add nether island exit portal
  fix(screen): clamp whitelist page size
  chore: bump gradle wrapper
  ```

  Valid types are `feat`, `fix`, `chore`, `docs`, `refactor`, `test`,
  and `style`. Valid scopes mirror the project areas: `island`,
  `screen`, `mixin`, `assets`, `gradle`, `ci`, `release`, and `deps`
  (Renovate's dependency updates), or you can leave the scope off. Anything changeset or version-bump related
  uses the `release` scope, e.g.
  `chore(release): add island exit portal changeset`: the automated
  release PR lands as `chore(release): X.Y.Z`. The commit-msg hook
  (installed alongside the pre-commit hook on the first build) and a
  CI check on every PR both enforce this.

- Keep pull requests focused. One change per PR reads better in review.

## Releases

On every merge to `main`, the Release workflow collects the changeset
files into a single version bump PR that updates the mod version and
`CHANGELOG.md`. Merging that PR tags the release and attaches the mod
jar to a GitHub Release. You never tag by hand.

## License

MIT, see [LICENSE.txt](LICENSE.txt).
