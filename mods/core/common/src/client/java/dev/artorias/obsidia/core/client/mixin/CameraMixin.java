package dev.artorias.obsidia.core.client.mixin;

import dev.artorias.obsidia.core.client.render.SeatCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Eases the first-person camera of a player who has just taken a seat, see {@link SeatCamera}. The priority puts it after
 * the camera mixins of the other mods, which move the view of a seat.
 */
@Mixin(value = Camera.class, priority = 1100)
public abstract class CameraMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private CameraMixin() {
    }

    /**
     * Shadow of the camera's current position.
     *
     * @return the camera position in the world
     */
    @Shadow
    public abstract Vec3 getPosition();

    /**
     * Shadow of the setter of the camera's position.
     *
     * @param position new camera position in the world
     */
    @Shadow
    protected abstract void setPosition(Vec3 position);

    /**
     * Shadow of the camera's yaw.
     *
     * @return the yaw in degrees
     */
    @Shadow
    public abstract float getYRot();

    /**
     * Shadow of the camera's pitch.
     *
     * @return the pitch in degrees
     */
    @Shadow
    public abstract float getXRot();

    /**
     * Shadow of the setter of the camera's rotation.
     *
     * @param yaw   new yaw in degrees
     * @param pitch new pitch in degrees
     */
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    /**
     * Moves the camera towards the seat once it is placed there. Third-person views are left as they are.
     *
     * @param level       level the camera is in, unused
     * @param entity      entity the camera follows
     * @param detached    whether the camera is in a third-person view
     * @param mirror      whether the third-person view faces the entity, unused
     * @param partialTick fraction of the current tick
     * @param info        callback, unused
     */
    @Inject(method = "setup", at = @At("TAIL"))
    private void obsidia$easeToSeat(BlockGetter level, Entity entity, boolean detached, boolean mirror, float partialTick, CallbackInfo info) {
        if (detached)
            return;

        float progress = SeatCamera.advance(entity, getPosition(), partialTick);

        if (progress < 1.0F) {
            setPosition(SeatCamera.easePosition(getPosition(), progress));
            setRotation(SeatCamera.easeYaw(getYRot(), progress), SeatCamera.easePitch(getXRot(), progress));
        }

        SeatCamera.remember(getPosition(), getYRot(), getXRot());
    }
}
