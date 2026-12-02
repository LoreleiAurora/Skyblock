/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.island;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Places the Skyblock 2.1 islands: the main and sand
 * islands into the overworld, the nether island into
 * the nether.
 */
public final class IslandPlacement {
	private static final String MAIN_TEMPLATE = "main_2_1";
	private static final BlockPos MAIN_ORIGIN =
			new BlockPos(-3, 64, -4);
	private static final String SAND_TEMPLATE = "sand_2_1";
	private static final BlockPos SAND_ORIGIN =
			new BlockPos(-68, 64, -1);
	private static final String NETHER_TEMPLATE = "nether_2_1";
	private static final BlockPos NETHER_ORIGIN =
			new BlockPos(-1, 63, -1);

	private IslandPlacement() {}

	public static void placeAll(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		PlacedIslands.placeIfMissing(
				overworld,
				MAIN_ORIGIN,
				MAIN_TEMPLATE
		);
		PlacedIslands.placeIfMissing(
				overworld,
				SAND_ORIGIN,
				SAND_TEMPLATE
		);

		ServerLevel nether = server.getLevel(Level.NETHER);

		if (nether == null) {
			return;
		}

		PlacedIslands.placeIfMissing(
				nether,
				NETHER_ORIGIN,
				NETHER_TEMPLATE
		);
	}
}
