/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.island;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.serialization.Codec;
import me.l5i.minecraft.skyblock.Skyblock;

import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

/**
 * One game rule per block, discovered from the block
 * registry. Toggled in the Block Whitelist screen; the
 * chunk clear mixin reads them and keeps those blocks
 * (and their block entities) when wiping a chunk.
 */
public final class BlockWhitelist {
	private static final List<GameRule<Boolean>> RULES =
			new ArrayList<>();
	private static final Map<GameRule<Boolean>, Block>
			BLOCK_BY_RULE = new HashMap<>();
	private static final Map<ServerLevel, Set<Block>>
			KEEP_BY_LEVEL = new ConcurrentHashMap<>();

	private BlockWhitelist() {}

	public static void registerRules() {
		for (Block block : BuiltInRegistries.BLOCK) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			if (id == null) continue;
			String path = id.getPath();
			if (path.equals("air")
					|| path.equals("cave_air")
					|| path.equals("void_air")) {
				continue;
			}

			GameRule<Boolean> rule = new GameRule<Boolean>(
					GameRuleCategory.MISC,
					GameRuleType.BOOL,
					BooleanArgument.INSTANCE,
					GameRuleTypeVisitor::visitBoolean,
					Codec.BOOL,
					value -> value ? 1 : 0,
					Boolean.FALSE,
					FeatureFlagSet.of()
			);
			Registry.register(
					BuiltInRegistries.GAME_RULE,
					Identifier.fromNamespaceAndPath(
							Skyblock.MOD_ID,
							// Namespace included so two mods can
							// never collide on the same path.
							"keep_" + id.getNamespace()
									+ "/" + path
					),
					rule
			);
			RULES.add(rule);
			BLOCK_BY_RULE.put(rule, block);
		}
	}

	/** Cached on first use, so chunks generated before
	 *  the server start event are covered. Lives for the
	 *  server's lifetime, so mid-game /gamerule changes
	 *  apply on the next start. */
	public static Set<Block> keep(ServerLevel level) {
		return KEEP_BY_LEVEL.computeIfAbsent(
				level,
				BlockWhitelist::computeKeep
		);
	}

	private static Set<Block> computeKeep(ServerLevel level) {
		Set<Block> selected = new HashSet<>();

		for (GameRule<Boolean> rule : RULES) {
			Boolean value = level.getGameRules().get(rule);

			if (Boolean.TRUE.equals(value)) {
				selected.add(BLOCK_BY_RULE.get(rule));
			}
		}

		return Set.copyOf(selected);
	}

	public static List<GameRule<Boolean>> rules() {
		return RULES;
	}

	public static Block blockOf(GameRule<?> rule) {
		return BLOCK_BY_RULE.get(rule);
	}
}
