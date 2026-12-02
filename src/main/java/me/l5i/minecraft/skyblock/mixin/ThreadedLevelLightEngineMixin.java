/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.mixin;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import me.l5i.minecraft.skyblock.island.SkyblockVersion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;

/**
 * Wipes each generated chunk to air before lighting
 * runs, so world generation can't fill the skyblock
 * void with stone, dirt, and trees. Skyblock worlds
 * only; in any other world vanilla generation is left
 * alone.
 */
@Mixin(ThreadedLevelLightEngine.class)
public abstract class ThreadedLevelLightEngineMixin {
	@Shadow
	@Final
	private ChunkMap chunkMap;

	@Inject(method = "initializeLight", at = @At("HEAD"))
	private void skyblock$clearBeforeLight(
			ChunkAccess chunk,
			boolean excludeBlocks,
			CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
	) {
		if (!(chunk instanceof ProtoChunk protoChunk)) {
			return;
		}

		ServerLevel level = ((ChunkMapMixin) (Object) this.chunkMap)
				.skyblock$getLevel();

		if (!SkyblockVersion.isActive(level)) {
			return;
		}

		ChunkPos pos = protoChunk.getPos();
		int startX = pos.getMinBlockX();
		int startZ = pos.getMinBlockZ();
		int minY = protoChunk.getMinY();
		int maxY = protoChunk.getMaxY();

		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		BlockState air = Blocks.AIR.defaultBlockState();

		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) {
				for (int y = minY; y <= maxY; y++) {
					cursor.set(startX + x, y, startZ + z);
					BlockState state = protoChunk.getBlockState(cursor);

					if (state.isAir()) {
						continue;
					}

					protoChunk.setBlockState(cursor, air, 0);
				}
			}
		}

		// Cleared blocks lose their block entities too.
		Set<BlockPos> bePositions = new HashSet<>(
				protoChunk.getBlockEntities().keySet()
		);
		bePositions.addAll(protoChunk.getBlockEntityNbts().keySet());

		for (BlockPos bePos : bePositions) {
			protoChunk.removeBlockEntity(bePos);
		}

		protoChunk.initializeLightSources();
	}
}
