/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.island;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import me.l5i.minecraft.skyblock.Skyblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Loads the bundled island templates and pastes them
 * with vanilla's placeInWorld. Placement flags skip
 * on-place side effects and shape updates (same as
 * worldgen structure placement), so floating sand stays
 * up until a player touches it.
 */
public final class IslandTemplates {
	private static final int PLACE_FLAGS =
			Block.UPDATE_CLIENTS
					| Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

	private IslandTemplates() {}

	/** Not cached: a cache would pin block references
	 *  to the first world's registry. A broken template
	 *  is a packaging bug, so the checked IOException
	 *  gets rethrown unchecked. */
	public static StructureTemplate get(
			RegistryAccess registries,
			String name
	) {
		InputStream in = Skyblock.class.getResourceAsStream(
				"/data/l5i_skyblock/structure/"
						+ name + ".nbt"
		);

		if (in == null) {
			throw new IllegalStateException(
					"Missing template resource: " + name
			);
		}

		CompoundTag tag;

		try {
			tag = NbtIo.readCompressed(
					in,
					NbtAccounter.unlimitedHeap()
			);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}

		StructureTemplate template = new StructureTemplate();
		template.load(
				registries.lookupOrThrow(Registries.BLOCK),
				tag
		);
		return template;
	}

	public static void place(
			ServerLevel world,
			BlockPos origin,
			String name
	) {
		StructureTemplate template = get(
				world.registryAccess(),
				name
		);
		template.placeInWorld(
				world,
				origin,
				origin,
				new StructurePlaceSettings().setKnownShape(true),
				RandomSource.create(),
				PLACE_FLAGS
		);
	}
}
