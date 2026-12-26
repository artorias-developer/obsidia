package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.item.WhipItem;
import dev.artorias.obsidia.torture.item.WhipStrikes;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Refuses on the server what a player with tied hands ({@link Prisons#isTied}) would do with its items outside of menu
 * clicks: choosing a hotbar slot, swapping the hands, dropping, picking and laying out a recipe. The client does not even
 * ask, so this only meets packets sent before it knew or by a changed client; it gets the true state back. Costs a field
 * read and a type check per such packet, on the server thread. Also lets a player with the whip click entities as far as it
 * reaches; this version has no attribute for the reach.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Unique
    private static final String OBSIDIA$THREAD_CHECK = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";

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

    /**
     * Keeps the chosen hotbar slot.
     *
     * @param packet the packet
     * @param info   callback of the injection, cancelled for a player with tied hands
     */
    @Inject(method = "handleSetCarriedItem", at = @At(value = "INVOKE", target = OBSIDIA$THREAD_CHECK, shift = At.Shift.AFTER), cancellable = true)
    private void obsidia$keepSlot(ServerboundSetCarriedItemPacket packet, CallbackInfo info) {
        if (Prisons.isTied(this.player)) {
            this.player.connection.send(new ClientboundSetCarriedItemPacket(this.player.getInventory().selected));
            info.cancel();
        }
    }

    /**
     * Keeps an item from being picked out of the inventory.
     *
     * @param packet the packet
     * @param info   callback of the injection, cancelled for a player with tied hands
     */
    @Inject(method = "handlePickItem", at = @At(value = "INVOKE", target = OBSIDIA$THREAD_CHECK, shift = At.Shift.AFTER), cancellable = true)
    private void obsidia$keepPicked(ServerboundPickItemPacket packet, CallbackInfo info) {
        if (Prisons.isTied(this.player)) {
            this.player.connection.send(new ClientboundSetCarriedItemPacket(this.player.getInventory().selected));
            info.cancel();
        }
    }

    /**
     * Keeps a recipe from being laid out.
     *
     * @param packet the packet
     * @param info   callback of the injection, cancelled for a player with tied hands
     */
    @Inject(method = "handlePlaceRecipe", at = @At(value = "INVOKE", target = OBSIDIA$THREAD_CHECK, shift = At.Shift.AFTER), cancellable = true)
    private void obsidia$keepRecipe(ServerboundPlaceRecipePacket packet, CallbackInfo info) {
        if (Prisons.isTied(this.player)) {
            this.player.containerMenu.sendAllDataToRemote();
            info.cancel();
        }
    }

    /**
     * Keeps the items in the hands from being swapped or dropped; other actions stay vanilla's.
     *
     * @param packet the packet
     * @param info   callback of the injection, cancelled for a player with tied hands
     */
    @Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", target = OBSIDIA$THREAD_CHECK, shift = At.Shift.AFTER), cancellable = true)
    private void obsidia$keepHands(ServerboundPlayerActionPacket packet, CallbackInfo info) {
        ServerboundPlayerActionPacket.Action action = packet.getAction();

        if ((action == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND || action == ServerboundPlayerActionPacket.Action.DROP_ITEM
                || action == ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS) && Prisons.isTied(this.player)) {
            this.player.containerMenu.sendAllDataToRemote();
            info.cancel();
        }
    }
}
