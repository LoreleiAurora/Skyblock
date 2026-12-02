/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.island;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public final class IslandPlacement {
	private IslandPlacement() {}

	public static void placeAll(
			MinecraftServer server,
			SkyblockVersion version
	) {
		ServerLevel overworld = server.overworld();
		PlacedIslands.placeIfMissing(
				overworld,
				version.mainOrigin,
				version.mainTemplate
		);

		if (version.sandTemplate != null) {
			PlacedIslands.placeIfMissing(
					overworld,
					version.sandOrigin,
					version.sandTemplate
			);
		}

		ServerLevel nether = server.getLevel(Level.NETHER);

		if (nether == null || version.netherTemplate == null) {
			return;
		}

		PlacedIslands.placeIfMissing(
				nether,
				version.netherOrigin,
				version.netherTemplate
		);
	}
}
