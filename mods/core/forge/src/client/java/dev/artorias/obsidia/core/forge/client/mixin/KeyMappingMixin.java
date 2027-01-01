package dev.artorias.obsidia.core.forge.client.mixin;

import dev.artorias.obsidia.core.client.api.ObsidiaKeyMappings;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyMappingLookup;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into {@code KeyMapping} that keeps the other key mappings in priority over Obsidia mappings bound to the
 * same physical key.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Shadow
    @Final
    private static Map<String, KeyMapping> ALL;

    @Shadow
    @Final
    private static KeyMappingLookup MAP;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private KeyMappingMixin() {
    }

    /**
     * Forge counts a click for the first mapping of the physical key only, so a mod binding on the same key (fire on F) could steal it from
     * a vanilla one (swap hands) at random. After every rebuild the Obsidia mappings are moved behind the others. They do not need the
     * clicks: they read the physical key state.
     *
     * @param info callback of the injected method, unused
     */
    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void obsidia$keepVanillaPriority(CallbackInfo info) {
        for (KeyMapping mapping : ALL.values()) {
            if (ObsidiaKeyMappings.isObsidiaMapping(mapping)) {
                MAP.remove(mapping);
                MAP.put(mapping.getKey(), mapping);
            }
        }
    }
}
