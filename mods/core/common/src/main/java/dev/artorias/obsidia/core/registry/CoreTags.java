package dev.artorias.obsidia.core.registry;

import dev.artorias.obsidia.core.ObsidiaCore;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.block.Block;

/**
 * Tags of the core shared by the content of several Obsidia mods.
 */
public final class CoreTags {
    /**
     * Blocks the client draws no selection outline around when the crosshair is on them, like the siege weapons
     * ({@code obsidia_core:no_outline}); they stay breakable, usable and pickable as usual.
     */
    public static final TagKey<Block> NO_OUTLINE = ObsidiaCore.REGISTRAR.blockTag("no_outline");
    /**
     * Effects that bind the legs, like the ropes of a siege bola ({@code obsidia_core:leg_bindings}); they are removed
     * when the legs get bound another way, like shackles of the torture mod, which fit such a
     * target at any health.
     */
    public static final TagKey<MobEffect> LEG_BINDINGS = ObsidiaCore.REGISTRAR.mobEffectTag("leg_bindings");

    /**
     * Prevents instantiation; the class only holds static tag keys.
     */
    private CoreTags() {
    }
}
