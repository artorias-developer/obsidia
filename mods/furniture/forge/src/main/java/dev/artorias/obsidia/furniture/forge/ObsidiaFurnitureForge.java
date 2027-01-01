package dev.artorias.obsidia.furniture.forge;

import dev.artorias.obsidia.core.forge.ForgeInit;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.command.ShowroomCommand;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge entrypoint of the furniture mod.
 */
@Mod(ObsidiaFurniture.MOD_ID)
public class ObsidiaFurnitureForge {
    /**
     * Initializes the mod when the registries open. The showroom command exists only in a development environment.
     */
    public ObsidiaFurnitureForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeInit.common(bus, ObsidiaFurniture::init);

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment())
            ForgeInit.listen(MinecraftForge.EVENT_BUS, RegisterCommandsEvent.class, event -> ShowroomCommand.register(event.getDispatcher()));
    }
}
