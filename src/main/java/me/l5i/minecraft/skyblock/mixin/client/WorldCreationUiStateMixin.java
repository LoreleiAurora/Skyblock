/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.mixin.client;

import java.util.Optional;

import me.l5i.minecraft.skyblock.SkyblockClient;
import me.l5i.minecraft.skyblock.island.SkyblockVersion;
import me.l5i.minecraft.skyblock.screen.SkyblockOptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Hooks the Skyblock preset into world creation.
 * getPresetEditor feeds the Customize button, since
 * EDITORS is an immutable map, of course it is.
 * setWorldType marks the world the moment the preset is
 * picked, so Create without ever opening the options
 * screen still gives a void start; switching to any
 * other world type clears the marker again.
 */
@Mixin(WorldCreationUiState.class)
public abstract class WorldCreationUiStateMixin {
	@Shadow
	private GameRules gameRules;

	@Inject(
			method = "getPresetEditor",
			at = @At("HEAD"),
			cancellable = true
	)
	private void skyblock$editor(
			CallbackInfoReturnable<PresetEditor> cir
	) {
		WorldCreationUiState self = (WorldCreationUiState) (Object) this;
		WorldCreationUiState.WorldTypeEntry entry = self.getWorldType();

		if (entry == null || entry.preset() == null) {
			return;
		}

		Optional<?> key = entry.preset().unwrapKey();

		if (key.equals(Optional.of(SkyblockClient.SKYBLOCK_PRESET))) {
			cir.setReturnValue(
					(parent, context) -> new SkyblockOptionsScreen(parent)
			);
		}
	}

	@Inject(method = "setWorldType", at = @At("TAIL"))
	private void skyblock$markSelection(
			WorldCreationUiState.WorldTypeEntry worldType,
			CallbackInfo ci
	) {
		// The UiState constructor can reach this before
		// gameRules exists; recreated worlds carry their
		// rules through the creation options instead.
		if (this.gameRules == null) {
			return;
		}

		Optional<?> key = worldType == null
				|| worldType.preset() == null
				? Optional.empty()
				: worldType.preset().unwrapKey();

		if (key.equals(Optional.of(SkyblockClient.SKYBLOCK_PRESET))) {
			// Fresh selections get the default version; a
			// version picked in the options screen survives
			// until Done overwrites it.
			Integer current = this.gameRules.get(
					SkyblockVersion.RULE
			);

			if (current == null || current == 0) {
				this.gameRules.set(
						SkyblockVersion.RULE,
						SkyblockVersion.V2_1.ruleValue,
						null
				);
			}
		} else {
			// Leaving the preset clears the marker, so a
			// normal world never gets its chunks wiped.
			this.gameRules.set(SkyblockVersion.RULE, 0, null);
		}
	}
}
