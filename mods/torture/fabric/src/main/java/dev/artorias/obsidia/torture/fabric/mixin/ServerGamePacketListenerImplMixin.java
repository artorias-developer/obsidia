package dev.artorias.obsidia.torture.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.artorias.obsidia.torture.item.WhipItem;
import dev.artorias.obsidia.torture.item.WhipStrikes;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets a player with the whip click entities as far as it reaches; this version has no attribute for the reach.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    /**
     * Shadow of the player of the connection.
     */
    @Shadow
    public ServerPlayer player;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerGamePacketListenerImplMixin() {
    }

    /**
     * Raises the distance at which the server accepts a click on an entity for a player with the whip. Any other click
     * costs an item check.
     *
     * @param distance vanilla's squared distance
     * @return the squared distance
     */
    @ModifyExpressionValue(method = "handleInteract", at = @At(value = "FIELD",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;MAX_INTERACTION_DISTANCE:D"))
    private double obsidia$reachWithWhip(double distance) {
        return this.player.getMainHandItem().is(ModItems.WHIP)
                ? Math.max(distance, Mth.square(WhipItem.getReach(this.player) + WhipStrikes.REACH_TOLERANCE)) : distance;
    }
}
