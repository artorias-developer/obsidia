package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Pillories;
import dev.artorias.obsidia.torture.item.WhipStrikes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Delays the hit of a whip until its lash cracks and bends a player held by a pillory.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private PlayerMixin() {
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
     * hole and its hitbox is as high as the bent body. Other players cost a field read and a type check per tick.
     *
     * @param info callback of the injection, cancelled for a held player
     */
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void obsidia$bendInPillory(CallbackInfo info) {
        Player self = (Player) (Object) this;

        if (!Pillories.isHeld(self))
            return;

        self.setPose(Pose.CROUCHING);
        info.cancel();
    }
}
