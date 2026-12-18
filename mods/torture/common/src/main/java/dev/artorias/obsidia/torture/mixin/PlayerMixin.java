package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Pillories;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.item.WhipStrikes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a shackled player on the ground, as this version has no jump strength attribute for players, delays the hit
 * of a whip until its lash cracks and keeps the pose of a player held by a pillory, a guillotine or a gallows.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private PlayerMixin() {
    }

    /**
     * Cancels the jump of a shackled player before the player override counts it (statistic, exhaustion). Runs on every
     * side, so the local player does not jump either.
     *
     * @param info callback info, cancelled for a shackled player
     */
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void obsidia$noShackledJump(CallbackInfo info) {
        if (Shackles.isShackled((LivingEntity) (Object) this))
            info.cancel();
    }

    /**
     * Replaces an attack with the whip by one that lands later ({@link WhipStrikes}). Other attacks cost an item check.
     *
     * @param target the attacked entity
     * @param info   callback of the injection
     */
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void obsidia$delayWhip(Entity target, CallbackInfo info) {
        if (WhipStrikes.delay((Player) (Object) this, target))
            info.cancel();
    }

    /**
     * Keeps a player held by a pillory in the crouching pose, on every side, so its eyes are at the height of the neck
     * hole and its hitbox is as high as the bent body, and one held by a guillotine or a gallows in the standing pose, so its eyes
     * stay where its seat puts them, whether it sneaks or not. Other players cost a field read and a type check per tick.
     *
     * @param info callback of the injection, cancelled for a held player
     */
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void obsidia$keepHeldPose(CallbackInfo info) {
        Player self = (Player) (Object) this;

        if (!Prisons.isHeld(self))
            return;

        self.setPose(Pillories.isHeld(self) ? Pose.CROUCHING : Pose.STANDING);
        info.cancel();
    }
}
