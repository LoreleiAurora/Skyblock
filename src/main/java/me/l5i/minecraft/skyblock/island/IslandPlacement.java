/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.island;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public final class IslandPlacement {
	private IslandPlacement() {}

	private static final Map<ResourceKey<Level>, Set<ChunkPos>>
			CLEARED = new ConcurrentHashMap<>();

	public static void placeAll(
			MinecraftServer server,
			SkyblockVersion version
	) {
		ServerLevel overworld = server.overworld();
		placeIfMissing(overworld, version.mainOrigin, version.mainTemplate);

		if (version.sandTemplate != null) {
			placeIfMissing(overworld, version.sandOrigin, version.sandTemplate);
		}

		ServerLevel nether = server.getLevel(Level.NETHER);

		if (nether == null || version.netherTemplate == null) {
			return;
		}

		placeIfMissing(nether, version.netherOrigin, version.netherTemplate);
	}

	private static void placeIfMissing(
			ServerLevel world,
			BlockPos origin,
			String template
	) {
		int cx = origin.getX() >> 4;
		int cz = origin.getZ() >> 4;

		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				ChunkPos pos = new ChunkPos(cx + dx, cz + dz);
				ChunkAccess chunk = world.getChunkSource().getChunk(
						cx + dx,
						cz + dz,
						ChunkStatus.FULL,
						true
				);

				if (!isChunkCleared(world, pos)) {
					clearBlocks(world, chunk, pos);
					markChunkCleared(world, pos);
				}
			}
		}

		PlacedIslands.placeIfMissing(world, origin, template);
	}

	/** Strips every non-whitelisted block from a chunk,
	 *  mirroring the light engine mixin, for chunks that
	 *  escaped the worldgen pass. */
	private static void clearBlocks(
			ServerLevel world,
			ChunkAccess chunk,
			ChunkPos pos
	) {
		Set<Block> keep = BlockWhitelist.keep(world);
		int startX = pos.getMinBlockX();
		int startZ = pos.getMinBlockZ();
		int minY = chunk.getMinY();
		int maxY = chunk.getMaxY();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		BlockState air = Blocks.AIR.defaultBlockState();

		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) {
				for (int y = minY; y <= maxY; y++) {
					cursor.set(startX + x, y, startZ + z);
					BlockState state = chunk.getBlockState(cursor);

					if (state.isAir() || keep.contains(state.getBlock())) {
						continue;
					}

					if (chunk instanceof ProtoChunk protoChunk) {
						protoChunk.setBlockState(cursor, air, 0);
					} else if (chunk instanceof LevelChunk levelChunk) {
						levelChunk.setBlockState(cursor, air, 0);
					}
				}
			}
		}

		if (chunk instanceof ProtoChunk protoChunk) {
			for (BlockPos bePos : Set.copyOf(protoChunk.getBlockEntities().keySet())) {
				BlockState state = protoChunk.getBlockState(bePos);

				if (keep.contains(state.getBlock())) {
					continue;
				}

				protoChunk.removeBlockEntity(bePos);
			}
		}
	}

	/** True once a chunk has been cleared to air. */
	public static boolean isChunkCleared(
			ServerLevel world,
			ChunkPos pos
	) {
		Set<ChunkPos> cleared = CLEARED.get(world.dimension());

		return cleared != null && cleared.contains(pos);
	}

	/** True when this is the first clear pass for the
	 *  chunk, so re-lit chunks keep placed islands. */
	public static boolean markChunkCleared(
			ServerLevel world,
			ChunkPos pos
	) {
		return CLEARED.computeIfAbsent(world.dimension(), k -> ConcurrentHashMap.newKeySet())
				.add(pos);
	}

	/** Drops per-world chunk tracking between world loads:
	 *  the client reuses the JVM, and stale entries would
	 *  skip clearing a newly loaded world's chunks. */
	public static void reset() {
		CLEARED.clear();
	}
}
