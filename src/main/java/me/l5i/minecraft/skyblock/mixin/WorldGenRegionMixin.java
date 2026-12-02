/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;

/**
 * Rejects worldgen writes outside the generating chunk,
 * so feature blocks from neighbors cannot leak into an
 * already-cleared chunk.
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
		ChunkPos center = ((WorldGenRegion) (Object) this).getCenter();

		if (center.x() == (pos.getX() >> 4)
				&& center.z() == (pos.getZ() >> 4)) {
			return;
		}

		cir.setReturnValue(false);
	}
}
