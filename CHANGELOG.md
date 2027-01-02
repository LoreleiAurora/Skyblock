# Changelog

## 1.1.1

- Publish the multi-version release to Modrinth.

## 1.1.0

- Selecting the Skyblock world type now marks the world right away, so creating it without opening the options screen still gives a void start.
- Add support for Minecraft 26.1 through 26.4.1 with per-version Stonecutter builds.

## 1.0.0

- The chunk wipe can now leave chosen blocks behind. The options screen
gains a Block Whitelist page where every block gets its own toggle;
whitelisted blocks and their block entities, like end portal frames
or loot chests, survive the wipe. The toggles are real game rules,
but they're hidden from the vanilla game rules panel and /gamerule so
the panel doesn't drown in per-block entries.
- A small island is placed at spawn when the server starts, with a
matching island in the nether. Islands are pasted from bundled
structure templates before the spawn search runs, with on-place side
effects skipped so floating sand doesn't immediately fall.
- Four map versions are now available when creating a Skyblock world:
1.0, 1.1, 2.0, and 2.1. Each comes with its own islands for the
overworld, and for 2.0 and up a nether island and a sand island as
well. The choice is stored in a game rule and picked on the options
screen.
- The Skyblock world preset now has its own options screen at world
creation, where you pick the terrain generator. Opening it marks the
world as a Skyblock world, so even leaving through Escape gives you a
proper void start instead of vanilla generation. Vanilla worlds are
left completely alone now: chunk wiping and island placement only
happen in worlds created with the preset.
- Every chunk the world generator produces is wiped to air before
lighting runs, so vanilla world generation can't fill the Skyblock
void with stone, dirt, and trees.

