package dev.artorias.obsidia.torture.client.mixin;

import dev.artorias.obsidia.torture.client.render.entity.GallowsPose;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Swings the first-person view of a player hanging from a gallows together with its drawn body and the noose
 * ({@link GallowsPose#swingEyes}).
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    /**
     * Shadow of the rotation what faces the camera is drawn with.
     */
    @Shadow
    @Final
    private Quaternionf rotation;
    /**
     * Shadow of the direction of the view.
     */
    @Shadow
    @Final
    private Vector3f forwards;
    /**
     * Shadow of the direction to the top of the view.
     */
    @Shadow
    @Final
    private Vector3f up;
    /**
     * Shadow of the direction to the left of the view.
     */
    @Shadow
    @Final
    private Vector3f left;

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
     * Turns the first-person camera of a hanging player around the bottom of the beam once vanilla has placed it at the
     * eyes. Third-person views orbit the player as usual. Other players cost a field read and a type check per frame.
     *
     * @param level       level the camera is in, unused
     * @param entity      entity the camera follows
     * @param detached    whether the camera is in a third-person view
     * @param mirror      whether the third-person view faces the entity, unused
     * @param partialTick fraction of the current tick
     * @param info        callback, unused
     */
    @Inject(method = "setup", at = @At("TAIL"))
    private void obsidia$swingHanged(BlockGetter level, Entity entity, boolean detached, boolean mirror, float partialTick, CallbackInfo info) {
        if (detached || !(entity.getVehicle() instanceof GallowsSeatEntity))
            return;

        Vec3 feet = new Vec3(Mth.lerp(partialTick, entity.xo, entity.getX()), Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ()));
        Vector3f eyes = getPosition().subtract(feet).toVector3f();
        Quaternionf swing = GallowsPose.swingEyes(eyes, entity, partialTick);

        if (swing == null)
            return;

        setPosition(feet.add(eyes.x, eyes.y, eyes.z));
        this.rotation.premul(swing);
        this.forwards.rotate(swing);
        this.up.rotate(swing);
        this.left.rotate(swing);
    }
}
