package dev.artorias.obsidia.furniture.neoforge;

import dev.artorias.obsidia.core.neoforge.NeoforgeInit;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.command.ShowroomCommand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * NeoForge entrypoint of the furniture mod.
 */
@Mod(ObsidiaFurniture.MOD_ID)
public class ObsidiaFurnitureNeoforge {
    /**
     * Initializes the mod when the registries open. The showroom command exists only in a development environment.
     *
     * @param bus event bus of the mod
     */
    public ObsidiaFurnitureNeoforge(IEventBus bus) {
        NeoforgeInit.common(bus, ObsidiaFurniture::init);

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment())
            NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> ShowroomCommand.register(event.getDispatcher()));
    }
}
