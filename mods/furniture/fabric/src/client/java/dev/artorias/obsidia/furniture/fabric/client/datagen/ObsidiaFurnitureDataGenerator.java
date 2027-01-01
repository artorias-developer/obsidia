package dev.artorias.obsidia.furniture.fabric.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/**
 * Fabric data generation entry point of the mod.
 */
public class ObsidiaFurnitureDataGenerator implements DataGeneratorEntrypoint {
    /**
     * Creates the entry point. Fabric instantiates it through the {@code fabric-datagen} entrypoint.
     */
    public ObsidiaFurnitureDataGenerator() {
    }

    /**
     * Adds the data providers.
     *
     * @param fabricDataGenerator the generator the pack is created in
     */
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
        fabricDataGenerator.createPack().addProvider(ModRecipeProvider::new);
    }
}
