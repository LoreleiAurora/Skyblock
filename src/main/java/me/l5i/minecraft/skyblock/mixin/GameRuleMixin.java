/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.mixin;

import me.l5i.minecraft.skyblock.Skyblock;
import me.l5i.minecraft.skyblock.island.BlockWhitelist;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

/**
 * Hides the block whitelist rules from the vanilla game
 * rules panel and /gamerule; the Block Whitelist screen
 * reads and writes them directly. Whitelist rules also
 * display under the block's own translation key.
 */
@Mixin(GameRule.class)
public abstract class GameRuleMixin {
	@Inject(method = "callVisitor", at = @At("HEAD"), cancellable = true)
	private void skyblock$hideWhitelistRules(
			GameRuleTypeVisitor visitor,
			CallbackInfo ci
	) {
		if (isKeepRule()) {
			ci.cancel();
		}
	}

	@Inject(
			method = "getDescriptionId",
			at = @At("HEAD"),
			cancellable = true
	)
	private void skyblock$blockDescriptionId(
			CallbackInfoReturnable<String> cir
	) {
		if (!isKeepRule()) {
			return;
		}

		Block block = BlockWhitelist.blockOf(
				(GameRule<?>) (Object) this
		);

		if (block != null) {
			cir.setReturnValue(block.getDescriptionId());
		}
	}

	@Unique
	private boolean isKeepRule() {
		Identifier id = ((GameRule<?>) (Object) this).getIdentifier();
		return id.getNamespace().equals(Skyblock.MOD_ID)
				&& id.getPath().startsWith("keep_");
	}
}
