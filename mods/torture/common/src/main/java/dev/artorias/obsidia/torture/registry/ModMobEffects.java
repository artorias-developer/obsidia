package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.effect.ShackledEffect;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

/**
 * Mob effects of the mod.
 */
public final class ModMobEffects {
    /**
     * Icon of the ball and chain on the leg, see {@link ShackledEffect}.
     */
    public static final Holder<MobEffect> SHACKLED = ObsidiaTorture.REGISTRAR.mobEffect("shackled", new ShackledEffect());

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private ModMobEffects() {
    }

    /**
     * Loads the class, which registers the effects. Called by {@code ObsidiaTorture.init()}.
     */
    public static void init() {
    }
}
