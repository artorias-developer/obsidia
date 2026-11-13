package dev.artorias.obsidia.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.client.registry.ModKeyMappings;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
	@Shadow
	@Final
	private static Map<String, KeyMapping> ALL;

	@Shadow
	@Final
	private static Map<InputConstants.Key, KeyMapping> MAP;

	/**
	 * Vanilla keeps one mapping per physical key, so a mod binding on the same key (fire on F) could steal it from
	 * a vanilla one (swap hands) at random. After every rebuild the non-Obsidia mappings are put back on top.
	 * Obsidia mappings do not need the map: they read the physical key state.
	 */
	@Inject(method = "resetMapping", at = @At("TAIL"))
	private static void obsidia$keepVanillaPriority(CallbackInfo ci) {
		for (KeyMapping mapping : ALL.values()) {
			if (!mapping.getName().startsWith(ModKeyMappings.PREFIX))
				MAP.put(KeyBindingHelper.getBoundKeyOf(mapping), mapping);
		}
	}
}
