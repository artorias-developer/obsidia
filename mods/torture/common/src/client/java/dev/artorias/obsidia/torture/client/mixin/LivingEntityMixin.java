package dev.artorias.obsidia.torture.client.mixin;

import dev.artorias.obsidia.torture.capture.Leading;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drives the walk animation of a led prisoner on the client from the way it is moved, since vanilla counts it only for
 * entities moving on their own, never for riders, and keeps its body facing where the captor's body faces, so that only the
 * head turns.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityMixin() {
    }

    /**
     * Shadow of vanilla's update of the walk animation from the distance moved this tick.
     *
     * @param flying whether the entity counts vertical movement too
     */
    @Shadow
    public abstract void calculateEntityAnimation(boolean flying);

    /**
     * Before the own player ticks as a led prisoner, brings its view back within the turn of the head its body allows
     * ({@link Leading#limitHeadTurn}): the mouse or the captor, who ticks first, may have turned past it. The tick then
     * looks, and sends the view to the server, within the limit. Other entities cost a type check.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "rideTick", at = @At("HEAD"))
    private void obsidia$limitLedView(CallbackInfo info) {
        if (!((Object) this instanceof LocalPlayer self))
            return;

        Entity vehicle = self.getVehicle();

        if (vehicle == null || !Leading.isLedBy(self, vehicle))
            return;

        float turn = Mth.wrapDegrees(self.getYRot() - Leading.getLeadYaw(vehicle));

        self.setYRot(self.getYRot() + Leading.limitHeadTurn(turn) - turn);
    }

    /**
     * After a led prisoner was moved with its captor this tick, counts its walk from that movement, like vanilla does
     * for an entity on foot, and turns its body the way the captor's body faces, over vanilla's turn after the head.
     * Other riders cost a field read and a type check; nothing runs on the server.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "rideTick", at = @At("TAIL"))
    private void obsidia$walkWhenLed(CallbackInfo info) {
        LivingEntity self = (LivingEntity) (Object) this;
        Entity vehicle = self.getVehicle();

        if (vehicle != null && self.level().isClientSide && Leading.isLedBy(self, vehicle)) {
            calculateEntityAnimation(false);
            self.setYBodyRot(Leading.getLeadYaw(vehicle));
        }
    }
}
