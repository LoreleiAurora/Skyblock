/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.island;

import me.l5i.minecraft.skyblock.Skyblock;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

/**
 * Remembers which templates were placed, in the world
 * save. A placed island is never touched again, so
 * chests keep whatever the player left in them. A crash
 * before placement leaves the flag unset and the island
 * gets built on the next start.
 */
public final class PlacedIslands {
	private static final Identifier KEY =
			Identifier.fromNamespaceAndPath(
					Skyblock.MOD_ID,
					"placed_islands"
			);

	private PlacedIslands() {}

	public static void placeIfMissing(
			ServerLevel world,
			BlockPos origin,
			String name
	) {
		CompoundTag placed = world.getServer()
				.getCommandStorage()
				.get(KEY);

		if (placed.getBooleanOr(name, false)) {
			return;
		}

		IslandTemplates.place(world, origin, name);
		placed.putBoolean(name, true);
		world.getServer().getCommandStorage().set(KEY, placed);
	}
}
