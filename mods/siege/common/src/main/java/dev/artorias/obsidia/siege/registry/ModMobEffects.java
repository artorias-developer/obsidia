package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.effect.EntangledEffect;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

/**
 * Mob effects of the mod.
 */
public final class ModMobEffects {
    /**
     * Legs bound by a ballista bola, see {@link EntangledEffect}.
     */
    public static final Holder<MobEffect> ENTANGLED = ObsidiaSiege.REGISTRAR.mobEffect("entangled", new EntangledEffect());

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private ModMobEffects() {
    }

    /**
     * Loads the class, which registers the effects.
     */
    public static void init() {
    }
}
