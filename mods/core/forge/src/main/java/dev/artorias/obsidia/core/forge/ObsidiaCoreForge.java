package dev.artorias.obsidia.core.forge;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.block.BlockDamage;
import dev.artorias.obsidia.core.model.ShapedEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge entrypoint of the core.
 */
@Mod(ObsidiaCore.MOD_ID)
public class ObsidiaCoreForge {
    /**
     * Initializes the core when the registries open, updates the block damage of every
     * server level once per tick, and marks the chunks of the shaped entities of the levels, see {@link ShapedEntities}.
     *
     * <p>A player recreated alive, as after the End, keeps the values attached to it, see {@link AttachedValues}.
     */
    public ObsidiaCoreForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeInit.common(bus, ObsidiaCore::init);
        ForgeInit.listen(MinecraftForge.EVENT_BUS, TickEvent.LevelTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level)
                BlockDamage.of(level).tick();
        });
        ServerEntityLoads.register(entity -> ShapedEntities.onLoad(entity, entity.level()));
        ForgeInit.listen(MinecraftForge.EVENT_BUS, EntityLeaveLevelEvent.class, event -> ShapedEntities.onUnload(event.getEntity(), event.getLevel()));
        ForgeInit.listen(MinecraftForge.EVENT_BUS, PlayerEvent.Clone.class, event -> {
            if (!event.isWasDeath())
                ((AttachedValues) event.getEntity()).obsidia$setAttachedValues(((AttachedValues) event.getOriginal()).obsidia$getAttachedValues());
        });
    }
}
