package dev.artorias.obsidia.siege;

import dev.artorias.obsidia.core.api.ModRegistrar;
import dev.artorias.obsidia.siege.command.SiegeTestCommand;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.HiveBees;
import dev.artorias.obsidia.siege.registry.ModEntities;
import dev.artorias.obsidia.siege.registry.ModItems;
import dev.artorias.obsidia.siege.registry.ModMobEffects;
import dev.artorias.obsidia.siege.registry.ModParticles;
import dev.artorias.obsidia.siege.registry.ModPayloads;
import net.fabricmc.api.ModInitializer;

/**
 * Common initializer of Obsidia Siege: loads the settings, registers particle types, mob effects, entities, items
 * and network payloads, and holds the mod id and the registration helper.
 */
public class ObsidiaSiege implements ModInitializer {
    /**
     * Mod id, also the namespace of every registered id and asset.
     */
    public static final String MOD_ID = "obsidia_siege";
    /**
     * Registration helper of the mod namespace.
     */
    public static final ModRegistrar REGISTRAR = new ModRegistrar(MOD_ID);

    /**
     * Creates the initializer. Fabric instantiates it through the {@code main} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaSiege() {
    }

    /**
     * Loads the settings from {@code config/obsidia_siege.json}, then registers all content. Every registry class
     * lives in {@code registry} and exposes an {@code init()}. Particle types go first, then mob effects, then entities, because items
     * reference their types; the items add themselves to the Obsidia creative tab. Then the extra goals of bees released
     * by a beehive ({@link HiveBees}), then the load test command, in the development environment only
     * ({@link SiegeTestCommand}).
     */
    @Override
    public void onInitialize() {
        SiegeConfig.FILE.load();
        ModParticles.init();
        ModMobEffects.init();
        ModEntities.init();
        ModItems.init();
        ModPayloads.init();
        HiveBees.init();
        SiegeTestCommand.init();
    }
}
