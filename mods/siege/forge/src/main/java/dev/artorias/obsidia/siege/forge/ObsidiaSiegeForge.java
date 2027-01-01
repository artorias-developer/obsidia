package dev.artorias.obsidia.siege.forge;

import dev.artorias.obsidia.core.forge.ForgeInit;
import dev.artorias.obsidia.core.forge.ServerEntityLoads;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.command.SiegeTestCommand;
import dev.artorias.obsidia.siege.entity.HiveBees;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge entrypoint of the siege mod.
 */
@Mod(ObsidiaSiege.MOD_ID)
public class ObsidiaSiegeForge {
    /**
     * Initializes the mod when the registries open and gives the bees of thrown hives their goals back when they load. The test
     * command exists only in a development environment.
     */
    public ObsidiaSiegeForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeInit.common(bus, ObsidiaSiege::init);
        ServerEntityLoads.register(HiveBees::onLoad);

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment())
            ForgeInit.listen(MinecraftForge.EVENT_BUS, RegisterCommandsEvent.class, event -> SiegeTestCommand.register(event.getDispatcher()));
    }
}
