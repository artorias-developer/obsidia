package dev.artorias.obsidia.siege.neoforge;

import dev.artorias.obsidia.core.neoforge.NeoforgeInit;
import dev.artorias.obsidia.core.neoforge.ServerEntityLoads;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.command.SiegeTestCommand;
import dev.artorias.obsidia.siege.entity.HiveBees;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * NeoForge entrypoint of the siege mod.
 */
@Mod(ObsidiaSiege.MOD_ID)
public class ObsidiaSiegeNeoforge {
    /**
     * Initializes the mod when the registries open and gives the bees of thrown hives their goals back when they load. The test
     * command exists only in a development environment.
     *
     * @param bus event bus of the mod
     */
    public ObsidiaSiegeNeoforge(IEventBus bus) {
        NeoforgeInit.common(bus, ObsidiaSiege::init);
        ServerEntityLoads.register(HiveBees::onLoad);

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment())
            NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> SiegeTestCommand.register(event.getDispatcher()));
    }
}
