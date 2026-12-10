/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.island;

import com.mojang.serialization.Codec;
import me.l5i.minecraft.skyblock.Skyblock;

import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

/**
 * The map versions and the game rule that stores the
 * choice. The rule also marks the world: the registry
 * default is 0, which no user-facing option writes and
 * which means the world was not created with the
 * Skyblock preset. The preset screen always writes
 * 1-4. The mixins and server setup no-op on 0.
 */
public enum SkyblockVersion {
	V1_0(1,
			"main_1_0", new BlockPos(-1, 63, -1),
			null, null,
			null, null,
			new BlockPos(0, 65, 0)),
	V1_1(2,
			"main_1_1", new BlockPos(-4, 63, -4),
			null, null,
			null, null,
			new BlockPos(-3, 65, 0)),
	V2_0(3,
			"main_2_0", new BlockPos(-1, 64, -1),
			"sand_2_0", new BlockPos(-68, 64, -1),
			"nether_2_0", new BlockPos(-1, 63, -1),
			new BlockPos(0, 66, 0)),
	V2_1(4,
			"main_2_1", new BlockPos(-3, 64, -4),
			"sand_2_1", new BlockPos(-68, 64, -1),
			"nether_2_1", new BlockPos(-1, 63, -1),
			new BlockPos(0, 66, -3));

	/** User-visible minimum. 0 is the "not a skyblock
	 *  world" marker and never offered in the UI. */
	public static final int RULE_MIN = 1;
	public static final int RULE_MAX = 4;

	public static GameRule<Integer> RULE;

	public final int ruleValue;
	public final String mainTemplate;
	public final BlockPos mainOrigin;
	public final String sandTemplate;
	public final BlockPos sandOrigin;
	public final String netherTemplate;
	public final BlockPos netherOrigin;
	/** The map's own spawn point, above the bedrock. */
	public final BlockPos spawnPos;

	SkyblockVersion(
			int ruleValue,
			String mainTemplate,
			BlockPos mainOrigin,
			String sandTemplate,
			BlockPos sandOrigin,
			String netherTemplate,
			BlockPos netherOrigin,
			BlockPos spawnPos
	) {
		this.ruleValue = ruleValue;
		this.mainTemplate = mainTemplate;
		this.mainOrigin = mainOrigin;
		this.sandTemplate = sandTemplate;
		this.sandOrigin = sandOrigin;
		this.netherTemplate = netherTemplate;
		this.netherOrigin = netherOrigin;
		this.spawnPos = spawnPos;
	}

	/** Maps a rule value to a version. 0 and unknown
	 *  values yield null: not a skyblock world. */
	public static SkyblockVersion fromRuleValue(int value) {
		for (SkyblockVersion version : values()) {
			if (version.ruleValue == value) return version;
		}

		return null;
	}

	/** Reads the selection from the world's game rules.
	 *  Null means the world was not created with the
	 *  Skyblock preset. */
	public static SkyblockVersion current(ServerLevel level) {
		Integer value = level.getGameRules().get(RULE);
		return value == null
				? null
				: fromRuleValue(value);
	}

	/** True when the world was created with the Skyblock
	 *  preset. Cheap enough for the worldgen hot path. */
	public static boolean isActive(ServerLevel level) {
		Integer value = level.getGameRules().get(RULE);
		return value != null && value != 0;
	}

	/** Registers the selection rule so it persists in
	 *  level.dat and can be changed via /gamerule. The
	 *  registry default 0 marks worlds that never went
	 *  through the Skyblock preset. */
	public static void registerRule() {
		GameRule<Integer> rule = new GameRule<Integer>(
				GameRuleCategory.MISC,
				GameRuleType.INT,
				new IntegerArgument(
						MinMaxBounds.Bounds.between(0, RULE_MAX)),
				GameRuleTypeVisitor::visitInteger,
				Codec.intRange(0, RULE_MAX),
				Integer::intValue,
				0,
				FeatureFlagSet.of()
		);
		RULE = Registry.register(
				BuiltInRegistries.GAME_RULE,
				Identifier.fromNamespaceAndPath(
						Skyblock.MOD_ID,
						"skyblock_version"
				),
				rule
		);
	}
}
