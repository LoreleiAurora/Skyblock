/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

import net.fabricmc.api.ClientModInitializer;

public final class SkyblockClient implements ClientModInitializer {
	public static final ResourceKey<WorldPreset> SKYBLOCK_PRESET =
			ResourceKey.create(
					Registries.WORLD_PRESET,
					Identifier.fromNamespaceAndPath(
							Skyblock.MOD_ID,
							"skyblock"
					)
			);

	@Override
	public void onInitializeClient() {}
}
