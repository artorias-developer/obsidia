package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Tells a player who carries passengers about them. Vanilla sends a changed passenger list only to the players
 * tracking the vehicle, and a player never tracks themselves, since in vanilla players carry nobody; a mod that puts an
 * entity on a player (a led prisoner) would leave that player's client without it.
 */
@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {
    /**
     * Shadow of the entity this tracker sends.
     */
    @Shadow
    @Final
    private Entity entity;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerEntityMixin() {
    }

    /**
     * Sends the changed passenger list of a player to that player too, after vanilla sent it to the trackers. Runs only
     * when the passengers of an entity change; other packets cost a type check.
     *
     * @param broadcast sends to the trackers
     * @param packet    the packet
     * @param original  vanilla's call
     */
    @WrapOperation(method = "sendChanges", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V", ordinal = 0))
    private void obsidia$sendPassengersToSelf(Consumer<Packet<?>> broadcast, Object packet, Operation<Void> original) {
        original.call(broadcast, packet);

        if (packet instanceof ClientboundSetPassengersPacket passengers && this.entity instanceof ServerPlayer player)
            player.connection.send(passengers);
    }
}
