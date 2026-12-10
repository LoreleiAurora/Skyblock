/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.screen;

import me.l5i.minecraft.skyblock.island.BlockWhitelist;
import me.l5i.minecraft.skyblock.island.SkyblockVersion;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

/**
 * Skyblock world settings: map version and terrain
 * generator. Applied to the world creation state on
 * Done; Escape discards, except the version rule: it
 * doubles as the skyblock-world marker and is written
 * as soon as the screen opens, so leaving via Escape
 * still marks the world.
 */
public final class SkyblockOptionsScreen extends Screen {
	private enum Terrain {
		NORMAL("Normal"),
		LARGE_BIOMES("Large Biomes"),
		AMPLIFIED("Amplified"),
		SUPERFLAT("Superflat");

		final Component label;

		Terrain(String label) {
			this.label = Component.literal(label);
		}
	}

	private static final int BUTTON_WIDTH = 310;
	private static final int BUTTON_HEIGHT = 20;
	private static final int SPACING = 5;

	private final CreateWorldScreen parent;
	private final WorldCreationUiState uiState;

	private SkyblockVersion version;
	private Terrain terrain;
	/** Null until the whitelist screen is opened; the
	 *  toggles get copied into the world state on Done. */
	private GameRules whitelistRules;

	public SkyblockOptionsScreen(CreateWorldScreen parent) {
		super(Component.literal("Skyblock Options"));
		this.parent = parent;
		this.uiState = parent.getUiState();

		Integer value = this.uiState.getGameRules()
				.get(SkyblockVersion.RULE);
		SkyblockVersion selected = value == null
				? null
				: SkyblockVersion.fromRuleValue(value);
		this.version = selected == null
				? SkyblockVersion.V2_1
				: selected;
		this.terrain = currentTerrain(this.uiState.getSettings());

		// Marker refresh: selecting the preset already
		// marks the world (WorldCreationUiStateMixin);
		// this re-writes on open so the screen's own
		// default always holds. Done overwrites with the
		// picked version.
		this.uiState.getGameRules().set(
				SkyblockVersion.RULE,
				this.version.ruleValue,
				null
		);
	}

	@Override
	protected void init() {
		int x = (this.width - BUTTON_WIDTH) / 2;
		int y = 40;

		this.addRenderableWidget(
				CycleButton.builder(
								v -> Component.literal(
										"Version: Skyblock "
												+ v.name()
														.substring(1)
														.replace('_', '.')),
								this.version
						)
						.withValues(
								SkyblockVersion.V1_0,
								SkyblockVersion.V1_1,
								SkyblockVersion.V2_0,
								SkyblockVersion.V2_1
						)
						.create(
								x, y, BUTTON_WIDTH, BUTTON_HEIGHT,
								Component.literal("Version"),
								(button, value) -> this.version = value
						)
		);
		y += BUTTON_HEIGHT + SPACING;

		this.addRenderableWidget(
				CycleButton.builder(
								t -> Component.literal(
										"Terrain: "
												+ t.label.getString()),
								this.terrain
						)
						.withValues(Terrain.values())
						.create(
								x, y, BUTTON_WIDTH, BUTTON_HEIGHT,
								Component.literal("Terrain"),
								(button, value) -> this.terrain = value
						)
		);
		y += BUTTON_HEIGHT + SPACING;

		this.addRenderableWidget(
				Button.builder(
								Component.literal("Block Whitelist…"),
								button -> this.openWhitelist()
						)
						.bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT)
						.build()
		);
		y += BUTTON_HEIGHT + 2 * SPACING;

		this.addRenderableWidget(
				Button.builder(
								CommonComponents.GUI_DONE,
								button -> this.applyAndClose()
						)
						.bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT)
						.build()
		);
	}

	private void openWhitelist() {
		if (this.whitelistRules == null) {
			this.whitelistRules = SkyblockWhitelistScreen.createRules();

			for (GameRule<Boolean> rule : BlockWhitelist.rules()) {
				this.whitelistRules.set(
						rule,
						this.uiState.getGameRules().get(rule),
						null
				);
			}
		}

		this.minecraft.setScreenAndShow(
				new SkyblockWhitelistScreen(this, this.whitelistRules)
		);
	}

	private void applyAndClose() {
		this.uiState.getGameRules().set(
				SkyblockVersion.RULE,
				this.version.ruleValue,
				null
		);

		if (this.whitelistRules != null) {
			for (GameRule<Boolean> rule : BlockWhitelist.rules()) {
				this.uiState.getGameRules().set(
						rule,
						this.whitelistRules.get(rule),
						null
				);
			}
		}

		if (this.terrain != currentTerrain(this.uiState.getSettings())) {
			this.uiState.updateDimensions(
					(registries, dimensions) ->
							dimensions.replaceOverworldGenerator(
									registries,
									buildGenerator(registries)
							)
			);
		}

		this.minecraft.setScreenAndShow(this.parent);
	}

	@Override
	public void onClose() {
		this.minecraft.setScreenAndShow(this.parent);
	}

	private static Terrain currentTerrain(WorldCreationContext context) {
		ChunkGenerator generator =
				context.selectedDimensions().overworld();

		if (generator instanceof FlatLevelSource) {
			return Terrain.SUPERFLAT;
		}

		if (generator instanceof NoiseBasedChunkGenerator noise) {
			if (noise.stable(key("minecraft:amplified"))) {
				return Terrain.AMPLIFIED;
			}

			if (noise.stable(key("minecraft:overworld"))) {
				return Terrain.NORMAL;
			}
		}

		return Terrain.NORMAL;
	}

	private static ResourceKey<NoiseGeneratorSettings> key(String id) {
		return ResourceKey.create(
				Registries.NOISE_SETTINGS,
				Identifier.parse(id)
		);
	}

	private ChunkGenerator buildGenerator(
			HolderGetter.Provider registries
	) {
		return switch (this.terrain) {
			case NORMAL -> noiseGenerator(
					registries,
					"minecraft:overworld",
					"minecraft:overworld"
			);
			case LARGE_BIOMES -> noiseGenerator(
					registries,
					"minecraft:overworld",
					"minecraft:large_biomes"
			);
			case AMPLIFIED -> noiseGenerator(
					registries,
					"minecraft:amplified",
					"minecraft:overworld"
			);
			case SUPERFLAT -> new FlatLevelSource(
					FlatLevelGeneratorSettings.getDefault(
							registries.lookupOrThrow(Registries.BIOME),
							registries.lookupOrThrow(Registries.STRUCTURE_SET),
							registries.lookupOrThrow(Registries.PLACED_FEATURE)
					)
			);
		};
	}

	private static ChunkGenerator noiseGenerator(
			HolderGetter.Provider registries,
			String settingsId,
			String biomePresetId
	) {
		return new NoiseBasedChunkGenerator(
				MultiNoiseBiomeSource.createFromPreset(
						registries
								.lookupOrThrow(
										Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST
								)
								.getOrThrow(
										ResourceKey.create(
												Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST,
												Identifier.parse(biomePresetId)
										)
								)
				),
				registries
						.lookupOrThrow(Registries.NOISE_SETTINGS)
						.getOrThrow(key(settingsId))
		);
	}
}
