package dev.artorias.obsidia.core.neoforge;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.model.ShapedEntities;
import dev.artorias.obsidia.core.block.BlockDamage;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * NeoForge entrypoint of the core.
 */
@Mod(ObsidiaCore.MOD_ID)
public class ObsidiaCoreNeoforge {
    /**
     * Initializes the core when the registries open, registers the payloads of all Obsidia mods, updates the block damage of every
     * server level once per tick, and marks the chunks of the shaped entities of the levels, see {@link ShapedEntities}.
     *
     * @param bus event bus of the mod
     */
    public ObsidiaCoreNeoforge(IEventBus bus) {
        NeoforgeInit.common(bus, ObsidiaCore::init);
        bus.addListener(NeoforgePlatform::registerPayloads);
        NeoForge.EVENT_BUS.addListener(LevelTickEvent.Post.class, event -> {
            if (event.getLevel() instanceof ServerLevel level)
                BlockDamage.of(level).tick();
        });
        ServerEntityLoads.register(entity -> ShapedEntities.onLoad(entity, entity.level()));
        NeoForge.EVENT_BUS.addListener(EntityLeaveLevelEvent.class, event -> ShapedEntities.onUnload(event.getEntity(), event.getLevel()));
    }
}
