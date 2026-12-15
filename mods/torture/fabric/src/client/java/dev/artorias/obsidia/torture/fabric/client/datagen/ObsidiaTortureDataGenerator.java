package dev.artorias.obsidia.torture.fabric.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/**
 * Fabric data generation entry point; registers the mod's data providers.
 */
public class ObsidiaTortureDataGenerator implements DataGeneratorEntrypoint {
    /**
     * Creates the entry point. Fabric instantiates it through the {@code fabric-datagen} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaTortureDataGenerator() {
    }

    /**
     * Entry point for {@code ./gradlew runDatagen}. Providers (lang, models, recipes, loot tables) are added here.
     *
     * @param fabricDataGenerator the Fabric data generator that creates the pack the providers write into
     */
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
        FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();

        pack.addProvider(ModRecipeProvider::new);
    }
}
