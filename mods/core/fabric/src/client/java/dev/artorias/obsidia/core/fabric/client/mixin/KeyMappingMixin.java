package dev.artorias.obsidia.core.fabric.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.client.api.ObsidiaKeyMappings;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Client mixin into {@code KeyMapping} that keeps vanilla key mappings in priority over Obsidia mappings bound to the
 * same physical key.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Shadow
    @Final
    private static Map<String, KeyMapping> ALL;

    @Shadow
    @Final
    private static Map<InputConstants.Key, KeyMapping> MAP;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private KeyMappingMixin() {
    }

    /**
     * Vanilla keeps one mapping per physical key, so a mod binding on the same key (fire on F) could steal it from
     * a vanilla one (swap hands) at random. After every rebuild the non-Obsidia mappings are put back on top.
     * Obsidia mappings do not need the map: they read the physical key state.
     *
     * @param info callback of the injected method, unused
     */
    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void obsidia$keepVanillaPriority(CallbackInfo info) {
        for (KeyMapping mapping : ALL.values()) {
            if (!ObsidiaKeyMappings.isObsidiaMapping(mapping))
                MAP.put(ObsidiaClientPlatform.INSTANCE.getBoundKey(mapping), mapping);
        }
    }
}
