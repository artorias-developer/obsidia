package dev.artorias.obsidia.torture.forge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.torture.item.WhipItem;
import dev.artorias.obsidia.torture.item.WhipStrikes;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets a player with the whip click entities as far as it reaches; this version has no attribute for the reach.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerGamePacketListenerImplMixin() {
    }

    /**
     * Accepts a click on an entity within the reach of the whip. Forge asks the player whether it can reach the entity, where vanilla
     * compares the distance; the method it calls differs between Forge 47.3 and 47.4. Only a click that is too far otherwise costs an item check.
     *
     * @param clicking the player who clicked
     * @param entity   the clicked entity
     * @param padding  distance allowed beyond the reach
     * @param original the question of Forge, with the changes of other mods
     * @return whether the click is accepted
     */
    @WrapOperation(method = "handleInteract", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/world/entity/Entity;D)Z", remap = false),
            @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;canReachRaw(Lnet/minecraft/world/entity/Entity;D)Z", remap = false)
    })
    private boolean obsidia$reachWithWhip(ServerPlayer clicking, Entity entity, double padding, Operation<Boolean> original) {
        return original.call(clicking, entity, padding) || clicking.getMainHandItem().is(ModItems.WHIP)
                && clicking.isCloseEnough(entity, WhipItem.getReach(clicking) + WhipStrikes.REACH_TOLERANCE);
    }
}
