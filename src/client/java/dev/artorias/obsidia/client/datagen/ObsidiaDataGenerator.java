package dev.artorias.obsidia.client.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

public class ObsidiaDataGenerator implements DataGeneratorEntrypoint {
	/**
	 * Entry point for {@code ./gradlew runDatagen}. Providers (lang, models, recipes, loot tables) are added here.
	 */
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
		pack.addProvider(ModRecipeProvider::new);
	}
}
