package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.item.WhipItem;
import dev.artorias.obsidia.torture.item.WhipStrikes;
import dev.artorias.obsidia.torture.mixin.LivingEntityAccessor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drives the walk animation of a led prisoner on the client from the way it is moved, since vanilla counts it only for
 * entities moving on their own, never for riders, and keeps its body facing where the captor's body faces, so that only the
 * head turns. Also gives the swing of a whip the time its lash needs and plays its crack.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Unique
    private static final double OBSIDIA$CRACK_DISTANCE = 6.0;
    @Unique
    private static final float OBSIDIA$CRACK_VOLUME = 1.5F;
    @Unique
    private static final float OBSIDIA$CRACK_PITCH = 1.0F;
    @Unique
    private static final int OBSIDIA$SWISH_TICKS = 3;
    @Unique
    private static final SoundEvent OBSIDIA$CRACK = SoundEvent.createVariableRangeEvent(ObsidiaTorture.REGISTRAR.id("item.whip.crack"));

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
     * Makes the swing of a whip longer on clients, so the lash can be seen flying out and back; vanilla's swing is over
     * after 6 ticks. The server keeps vanilla's length, which it uses only to decide when to send the next swing. An
     * entity that is not swinging costs a field read.
     *
     * @param duration vanilla's length of the swing, in ticks
     * @return the length of the swing, in ticks
     */
    @ModifyReturnValue(method = "getCurrentSwingDuration", at = @At("RETURN"))
    private int obsidia$slowWhipSwing(int duration) {
        LivingEntity self = (LivingEntity) (Object) this;

        if (!self.swinging || !self.level().isClientSide || !(self.getItemInHand(self.swingingArm).getItem() instanceof WhipItem))
            return duration;

        return duration + WhipItem.EXTRA_SWING_TICKS;
    }

    /**
     * Plays the swish and the crack of a whip, one sound that starts {@code OBSIDIA$SWISH_TICKS} before the lash reaches the
     * target, so it cracks in that tick, for every swing the client draws, in front of the entity where the tip is. The server lands the hit in the same tick of its own swing ({@link WhipStrikes}) and
     * sends no sound. An entity that is not swinging costs a field read.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "updateSwingTime", at = @At("TAIL"))
    private void obsidia$crackWhip(CallbackInfo info) {
        LivingEntity self = (LivingEntity) (Object) this;

        if (!self.swinging || !self.level().isClientSide || !(self.getItemInHand(self.swingingArm).getItem() instanceof WhipItem)
                || self.swingTime != Math.max(0, WhipStrikes.getCrackTick(((LivingEntityAccessor) self).obsidia$getSwingDuration()) - OBSIDIA$SWISH_TICKS))
            return;

        Vec3 tip = self.getEyePosition().add(self.getLookAngle().scale(OBSIDIA$CRACK_DISTANCE));

        self.level().playLocalSound(tip.x, tip.y, tip.z, OBSIDIA$CRACK, self.getSoundSource(), OBSIDIA$CRACK_VOLUME, OBSIDIA$CRACK_PITCH, false);
    }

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
