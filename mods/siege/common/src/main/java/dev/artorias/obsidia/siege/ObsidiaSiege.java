package dev.artorias.obsidia.siege;

import dev.artorias.obsidia.core.api.ModRegistrar;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.registry.ModAttachments;
import dev.artorias.obsidia.siege.registry.ModEntities;
import dev.artorias.obsidia.siege.registry.ModItems;
import dev.artorias.obsidia.siege.registry.ModMobEffects;
import dev.artorias.obsidia.siege.registry.ModParticles;
import dev.artorias.obsidia.siege.registry.ModPayloads;

/**
 * Common initializer of Obsidia Siege: loads the settings, registers particle types, mob effects, entities, items
 * and network payloads, and holds the mod id and the registration helper. The loader part of the mod calls it and
 * hooks the extra goals of hive bees and the load test command into the loader's events.
 */
public final class ObsidiaSiege {
    /**
     * Mod id, also the namespace of every registered id and asset.
     */
    public static final String MOD_ID = "obsidia_siege";
    /**
     * Registration helper of the mod namespace.
     */
    public static final ModRegistrar REGISTRAR = new ModRegistrar(MOD_ID);

    /**
     * Prevents instantiation; the class only holds the constants and the initialization of the mod.
     */
    private ObsidiaSiege() {
    }

    /**
     * Loads the settings from {@code config/obsidia_siege-server.json}, then registers all content. Every registry class
     * lives in {@code registry} and exposes an {@code init()}. Particle types go first, then mob effects, then entities, because items
     * reference their types; the items add themselves to the Obsidia creative tab. Called once by the loader part of
     * the mod.
     */
    public static void init() {
        SiegeConfig.FILE.load();
        ModParticles.init();
        ModMobEffects.init();
        ModAttachments.init();
        ModEntities.init();
        ModItems.init();
        ModPayloads.init();
    }
}
