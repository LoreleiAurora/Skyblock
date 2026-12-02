/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock;

import me.l5i.minecraft.skyblock.island.IslandPlacement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * Skyblock void world mod. Mixins clear every generated
 * chunk to air; islands get placed from structure
 * templates at server start.
 */
public class Skyblock implements ModInitializer {
	public static final String MOD_ID = "l5i_skyblock";

	public static final Logger LOGGER =
			LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED
				.register(this::onServerStarted);
	}

	private void onServerStarted(MinecraftServer server) {
		ServerLevel overworld = server.overworld();

		LOGGER.info("Placing Skyblock islands");

		// These need to exist before the player spawn search
		// runs. One tick late and the finder decides there's
		// no valid spawn and drops you at the bottom of the
		// void. I know. I was there.
		overworld.setRespawnData(
				LevelData.RespawnData.of(
						Level.OVERWORLD,
						new BlockPos(0, 66, -3),
						0.0f,
						0.0f
				)
		);
		IslandPlacement.placeAll(server);
	}
}
