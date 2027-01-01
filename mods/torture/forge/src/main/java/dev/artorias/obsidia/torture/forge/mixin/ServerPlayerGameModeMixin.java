package dev.artorias.obsidia.torture.forge.mixin;

import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Refuses to let a confined player start breaking a block. Giving up on a block is let through, so the server forgets it.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerPlayerGameModeMixin() {
    }

    /**
     * Refuses the start and shows the player the untouched block again.
     *
     * @param pos      position of the block
     * @param action   what the player does to the block
     * @param face     clicked side, unused
     * @param maxY     height limit of the level, unused
     * @param sequence number of the action, unused
     * @param info     callback of the injection, cancelled for a confined player
     */
    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void obsidia$refuseConfined(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face, int maxY, int sequence, CallbackInfo info) {
        if (action != ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK || Prisons.onBlockAttacked(this.player) == InteractionResult.PASS)
            return;

        this.player.connection.send(new ClientboundBlockUpdatePacket(this.player.level(), pos));
        info.cancel();
    }
}
