package dev.artorias.obsidia;

import dev.artorias.obsidia.registry.ModCreativeTabs;
import dev.artorias.obsidia.registry.ModEntities;
import dev.artorias.obsidia.registry.ModItems;
import dev.artorias.obsidia.registry.ModPayloads;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Obsidia implements ModInitializer {
	public static final String MOD_ID = "obsidia";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/**
	 * Registers all content. Every registry class lives in {@code registry} and exposes an {@code init()}.
	 * Entities go first because items reference their types.
	 */
	@Override
	public void onInitialize() {
		ModEntities.init();
		ModItems.init();
		ModCreativeTabs.init();
		ModPayloads.init();
	}

	/**
	 * @return a resource location in the mod namespace
	 */
	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
