/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;

/**
 * Exposes the level the chunk map works on, so the
 * light engine mixin can read the skyblock marker rule
 * without threading a level through the call chain.
 */
@Mixin(ChunkMap.class)
public interface ChunkMapMixin {
	@Accessor("level")
	ServerLevel skyblock$getLevel();
}
