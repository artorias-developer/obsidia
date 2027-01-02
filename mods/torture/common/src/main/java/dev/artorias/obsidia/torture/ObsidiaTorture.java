package dev.artorias.obsidia.torture;

import dev.artorias.obsidia.core.api.BoundHands;
import dev.artorias.obsidia.core.api.ModRegistrar;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Seats;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.registry.ModAttachments;
import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import dev.artorias.obsidia.torture.registry.ModBlocks;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import dev.artorias.obsidia.torture.registry.ModEntities;
import dev.artorias.obsidia.torture.registry.ModItems;
import dev.artorias.obsidia.torture.registry.ModMenus;
import dev.artorias.obsidia.torture.registry.ModMobEffects;
import dev.artorias.obsidia.torture.registry.ModPayloads;

/**
 * Common initializer of Obsidia Torture: loads the settings, registers the item data components, the entity
 * attachments, the blocks, block entity types, entity types, items, mob effects and network payloads, and holds the mod id and the registration
 * helper. The loader part of the mod calls it and hooks the capture rules ({@code Shackles}) into the loader's events.
 */
public final class ObsidiaTorture {
    /**
     * Mod id, also the namespace of every registered id and asset.
     */
    public static final String MOD_ID = "obsidia_torture";
    /**
     * Registration helper of the mod namespace.
     */
    public static final ModRegistrar REGISTRAR = new ModRegistrar(MOD_ID);

    /**
     * Prevents instantiation; the class only holds the constants and the initialization of the mod.
     */
    private ObsidiaTorture() {
    }

    /**
     * Loads the settings from {@code config/obsidia_torture-server.json}, then registers all content. Every registry class
     * lives in {@code registry} and exposes an {@code init()}. Data components go before the items that use them,
     * blocks before the block entity types and the items that reference them; the items add themselves to the
     * Obsidia creative tab. Called once by the loader part of the mod.
     */
    public static void init() {
        TortureConfig.FILE.load();
        ModDataComponents.init();
        ModAttachments.init();
        ModBlocks.init();
        ModBlockEntities.init();
        ModEntities.init();
        ModItems.init();
        ModMobEffects.init();
        ModMenus.init();
        ModPayloads.init();
        Leading.init();
        Seats.init();
        Prisons.init();
        BoundHands.register(player -> Prisons.isHeld(player) || Shackles.isShackled(player));
    }
}
