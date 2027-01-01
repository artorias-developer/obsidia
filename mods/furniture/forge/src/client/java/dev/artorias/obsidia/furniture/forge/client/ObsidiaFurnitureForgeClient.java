package dev.artorias.obsidia.furniture.forge.client;

import dev.artorias.obsidia.core.forge.ForgeInit;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge client part of the furniture mod.
 */
@Mod.EventBusSubscriber(modid = ObsidiaFurniture.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ObsidiaFurnitureForgeClient {
    /**
     * Prevents instantiation; Forge calls the static listener.
     */
    private ObsidiaFurnitureForgeClient() {
    }

    /**
     * Registers the renderers and the colours of the cloths, on the tables and as items; a clothed table is drawn with holes.
     *
     * @param construction the construction of the mod, which comes before every other event
     */
    @SubscribeEvent
    @SuppressWarnings("deprecation")
    public static void construct(FMLConstructModEvent construction) {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeInit.client(bus, ObsidiaFurnitureClient::init);
        ForgeInit.listen(bus, EntityRenderersEvent.RegisterRenderers.class, event ->
                ObsidiaFurnitureClient.registerEntityRenderers(event::registerEntityRenderer));
        ForgeInit.listen(bus, FMLClientSetupEvent.class, event ->
                getTables().forEach(table -> ItemBlockRenderTypes.setRenderLayer(table, RenderType.cutoutMipped())));
        ForgeInit.listen(bus, RegisterColorHandlersEvent.Block.class, event ->
                event.register(ClothColors::getBlockColor, getTables().toArray(Block[]::new)));
        ForgeInit.listen(bus, RegisterColorHandlersEvent.Item.class, event ->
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
