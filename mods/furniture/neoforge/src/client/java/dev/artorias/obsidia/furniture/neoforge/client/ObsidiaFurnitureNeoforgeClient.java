package dev.artorias.obsidia.furniture.neoforge.client;

import dev.artorias.obsidia.core.neoforge.NeoforgeInit;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.client.ClothColors;
import dev.artorias.obsidia.furniture.client.ObsidiaFurnitureClient;
import dev.artorias.obsidia.furniture.registry.ModBlocks;
import dev.artorias.obsidia.furniture.registry.ModItems;
import java.util.stream.Stream;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * NeoForge client entrypoint of the furniture mod.
 */
@Mod(value = ObsidiaFurniture.MOD_ID, dist = Dist.CLIENT)
public class ObsidiaFurnitureNeoforgeClient {
    /**
     * Registers the renderers and the colours of the cloths, on the tables and as items; a clothed table is drawn with holes.
     *
     * @param bus event bus of the mod
     */
    @SuppressWarnings("deprecation")
    public ObsidiaFurnitureNeoforgeClient(IEventBus bus) {
        NeoforgeInit.client(bus, ObsidiaFurnitureClient::init);
        bus.addListener(EntityRenderersEvent.RegisterRenderers.class, event ->
                ObsidiaFurnitureClient.registerEntityRenderers(event::registerEntityRenderer));
        bus.addListener(FMLClientSetupEvent.class, event ->
                getTables().forEach(table -> ItemBlockRenderTypes.setRenderLayer(table, RenderType.cutoutMipped())));
        bus.addListener(RegisterColorHandlersEvent.Block.class, event ->
                event.register(ClothColors::getBlockColor, getTables().toArray(Block[]::new)));
        bus.addListener(RegisterColorHandlersEvent.Item.class, event ->
                event.register(ClothColors::getItemColor, ModItems.CLOTHS.values().toArray(Item[]::new)));
    }

    /**
     * Returns the blocks a cloth can lie on.
     *
     * @return the tables and the feast tables
     */
    private static Stream<Block> getTables() {
        return Stream.concat(ModBlocks.TABLES.values().stream(), ModBlocks.FEAST_TABLES.values().stream());
    }
}
