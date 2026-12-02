/*
 * Copyright (c) 2026 Lorelei Aurora
 *
 * Licensed under MIT, see LICENSE.txt
 */

package me.l5i.minecraft.skyblock.mixin.client;

import java.util.Optional;

import me.l5i.minecraft.skyblock.SkyblockClient;
import me.l5i.minecraft.skyblock.screen.SkyblockOptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

/**
 * Opens the Skyblock settings page when the Skyblock
 * preset is selected. Hooked here because EDITORS is an
 * immutable map, of course it is.
 */
@Mixin(WorldCreationUiState.class)
public abstract class WorldCreationUiStateMixin {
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
}
