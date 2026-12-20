/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.mixin;

import me.l5i.minecraft.skyblock.island.IslandPlacement;
import me.l5i.minecraft.skyblock.island.SkyblockVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;

/**
 * Rejects worldgen writes outside the generating chunk,
 * so feature blocks from neighbors cannot leak into an
 * already-cleared chunk. Skyblock worlds only; in any
 * other world vanilla behavior is left alone.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin {
	@Inject(
			method = "ensureCanWrite",
			at = @At("HEAD"),
			cancellable = true
	)
	private void skyblock$rejectOutsideWrites(
			BlockPos pos,
			CallbackInfoReturnable<Boolean> cir
	) {
		ServerLevel level = ((WorldGenRegion) (Object) this).getLevel();

		if (!SkyblockVersion.isActive(level)) {
			return;
		}

		ChunkPos target = new ChunkPos(
				pos.getX() >> 4,
				pos.getZ() >> 4
		);

		if (IslandPlacement.isChunkCleared(level, target)) {
			cir.setReturnValue(false);
		}
	}
}
