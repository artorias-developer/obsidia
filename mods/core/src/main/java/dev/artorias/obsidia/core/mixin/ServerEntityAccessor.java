package dev.artorias.obsidia.core.mixin;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * Common accessor of the server-side entity tracker: lets an entity replace the synced data that the tracker caches
 * for players who start tracking it, e.g. after refreshing synced values in {@code getAddEntityPacket}.
 */
@Mixin(ServerEntity.class)
public interface ServerEntityAccessor {
    /**
     * Replaces the cached synced data the tracker sends right after the spawn packet to a player who starts tracking
     * the entity. Vanilla refreshes it only when it sends changed data to all trackers, once per update interval.
     *
     * @param values every synced value that differs from its default
     */
    @Accessor("trackedDataValues")
    void obsidia$setTrackedDataValues(List<SynchedEntityData.DataValue<?>> values);
}
