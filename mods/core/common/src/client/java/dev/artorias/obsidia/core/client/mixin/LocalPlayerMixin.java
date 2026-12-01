package dev.artorias.obsidia.core.client.mixin;

import dev.artorias.obsidia.core.model.ShapeSupport;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client mixin into {@code LocalPlayer}: the player standing on a shaped entity (a siege weapon) is carried along
 * when it moves or turns ({@link ShapeSupport}). The client moves its own player, so only it does the work; other
 * players see the result through the usual position updates.
 * <p>
 * The turn of a tick is drawn spread over that tick like the turning model under the player: vanilla stores the
 * previous rotations after the carry and draws the view of a player on foot without interpolation, so the view, head
 * and body would otherwise jump by the whole turn once per tick.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Unique
    private final ShapeSupport obsidia$support = new ShapeSupport();
    @Unique
    private float obsidia$turn;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LocalPlayerMixin() {
    }

    /**
     * Carries the player by what the hitbox under its feet did since the last tick, before its own movement, after
     * the previous position was stored, so the step is drawn interpolated.
     *
     * @param info callback of the injected method, unused
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void obsidia$carry(CallbackInfo info) {
        this.obsidia$turn = this.obsidia$support.carry((LocalPlayer) (Object) this);
    }

    /**
     * Moves the previous yaw, head and body rotations back by the turn of this tick's carry, which vanilla stored
     * with the turn already applied, then remembers the hitbox under the player's feet after its own movement.
     *
     * @param info callback of the injected method, unused
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void obsidia$anchor(CallbackInfo info) {
        LocalPlayer player = (LocalPlayer) (Object) this;

        if (this.obsidia$turn != 0.0F) {
            player.yRotO -= this.obsidia$turn;
            player.yHeadRotO -= this.obsidia$turn;
            player.yBodyRotO -= this.obsidia$turn;
        }

        this.obsidia$support.anchor(player);
    }

    /**
     * Interpolates the view yaw within a tick in which the player was turned by a carry, like vanilla does for a
     * riding player; the mouse turns the previous yaw too, so looking around stays immediate.
     *
     * @param partialTick fraction of the current tick
     * @param info        callback of the injected method, returns the interpolated yaw
     */
    @Inject(method = "getViewYRot", at = @At("HEAD"), cancellable = true)
    private void obsidia$interpolateCarriedYaw(float partialTick, CallbackInfoReturnable<Float> info) {
        LocalPlayer player = (LocalPlayer) (Object) this;

        if (this.obsidia$turn != 0.0F && !player.isPassenger())
            info.setReturnValue(Mth.lerp(partialTick, player.yRotO, player.getYRot()));
    }
}
