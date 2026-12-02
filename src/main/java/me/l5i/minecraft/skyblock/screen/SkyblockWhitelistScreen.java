/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.screen;

import java.util.List;
import java.util.Optional;

import me.l5i.minecraft.skyblock.island.BlockWhitelist;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.AbstractGameRulesScreen;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Block whitelist selection, built on vanilla's game
 * rules screen: search box plus one toggle row per
 * block. Edits live in the temporary GameRules instance
 * handed in by the options screen, which applies them
 * on Done; nothing is written to the world creation
 * state until then.
 */
public final class SkyblockWhitelistScreen
		extends AbstractGameRulesScreen {
	private final Screen optionsParent;

	public SkyblockWhitelistScreen(
			Screen optionsParent,
			GameRules rules
	) {
		super(
				rules,
				result -> SkyblockWhitelistScreen
						.onExit(result, optionsParent)
		);
		this.optionsParent = optionsParent;
	}

	/** The temporary rules, with the keep rules visible.
	 *  The vanilla visitor path hides them
	 *  (GameRuleMixin), so this override calls the
	 *  visitor directly. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	static GameRules createRules() {
		return new GameRules((List) BlockWhitelist.rules()) {
			@Override
			public void visitGameRuleTypes(
					GameRuleTypeVisitor visitor
			) {
				for (GameRule<Boolean> rule
						: BlockWhitelist.rules()) {
					visitor.visitBoolean(rule);
				}
			}
		};
	}

	private static void onExit(
			Optional<GameRules> result,
			Screen optionsParent
	) {
		// Edits are already in the shared rules instance;
		// the options screen copies them out on Done.
		Minecraft.getInstance().setScreenAndShow(optionsParent);
	}

	@Override
	protected void initContent() {
		this.ruleList = new RuleList(this.gameRules);
		this.layout.addToContents(this.ruleList);
	}

	@Override
	protected void onDone() {
		this.closeAndApplyChanges();
	}

	@Override
	public void onClose() {
		this.closeAndDiscardChanges();
	}
}
