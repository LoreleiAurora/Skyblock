# Skyblock

A simple original Skyblock mod for Minecraft (Fabric)

## Using the mod

Install [Fabric Loader](https://fabricmc.net/use/) plus
[Fabric API](https://modrinth.com/mod/fabric-api), drop the jar from a
[release](https://github.com/LoreleiAurora/Skyblock/releases) into your `mods`
folder, and pick the Skyblock world preset when creating a world.

Requires Minecraft 26.3 and Java 25 or newer.

## Building

You need JDK 26 and Git. Then:

```sh
./gradlew build
```

The mod jar ends up in `build/libs`, next to a sources jar. Snapshot
jars built by CI are versioned like `1.0-SNAPSHOT.<commit hash>` so
each one is traceable to the commit that produced it.

### Gradle commands

- `./gradlew build`: compile, lint, and jar. Also installs the git
  hooks (`core.hooksPath` → `.githooks`) on the first run.
- `./gradlew check`: the full gate CI runs: Spotless and Checkstyle.
- `./gradlew spotlessApply`: auto-format Java, JSON, and Gradle files.
- `./gradlew spotlessCheck`: check formatting without changing files.
- `./gradlew checkstyleMain`: Checkstyle on main sources only.
- `./gradlew runClient`: launch a Minecraft client with the mod.
- `./gradlew runServer`: launch a dedicated server with the mod.

## License

MIT, see [LICENSE.txt](LICENSE.txt).
