package dev.artorias.obsidia.furniture.quilt.client;

import dev.artorias.obsidia.furniture.client.ClothColors;
import dev.artorias.obsidia.furniture.client.ObsidiaFurnitureClient;
import dev.artorias.obsidia.furniture.registry.ModBlocks;
import dev.artorias.obsidia.furniture.registry.ModItems;
import java.util.stream.Stream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Quilt client initializer of Obsidia Furniture.
 */
@SuppressWarnings("deprecation")
public class ObsidiaFurnitureQuiltClient implements ClientModInitializer {
    /**
     * Creates the initializer. Quilt instantiates it through the {@code client} entrypoint.
     */
    public ObsidiaFurnitureQuiltClient() {
    }

    /**
     * Initializes the client side of the mod and registers its entity renderers.
     */
    @Override
    public void onInitializeClient() {
        ObsidiaFurnitureClient.init();
        ObsidiaFurnitureClient.registerEntityRenderers(EntityRendererRegistry::register);
        registerCloths();
    }

    /**
     * Registers the colours of the cloths and lets the tables have holes in their textures, which the fringes of the runners need.
     */
    private static void registerCloths() {
        Block[] tables = Stream.concat(ModBlocks.TABLES.values().stream(), ModBlocks.FEAST_TABLES.values().stream()).toArray(Block[]::new);

        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutoutMipped(), tables);
        ColorProviderRegistry.BLOCK.register(ClothColors::getBlockColor, tables);
        ColorProviderRegistry.ITEM.register(ClothColors::getItemColor, ModItems.CLOTHS.values().toArray(Item[]::new));
    }
}
