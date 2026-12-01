package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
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
 * Client mixin into the camera that moves the first-person view of siege weapon gunners away from their eyes, see
 * {@link SiegeWeaponEntity#getGunnerCameraOffset}.
 */
@Mixin(Camera.class)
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
     * Moves the first-person camera of a siege weapon gunner by the weapon's camera offset once vanilla has
     * placed it at the gunner's eyes. Third-person views orbit the gunner as usual; the passenger of the ammo seat
     * looks from their own eyes.
     *
     * @param level       level the camera is in, unused
     * @param entity      entity the camera follows
     * @param detached    whether the camera is in a third-person view
     * @param mirror      whether the third-person view faces the entity, unused
     * @param partialTick fraction of the current tick
     * @param info        callback, unused
     */
    @Inject(method = "setup", at = @At("TAIL"))
    private void obsidia$gunnerCameraOffset(BlockGetter level, Entity entity, boolean detached, boolean mirror, float partialTick, CallbackInfo info) {
        if (!detached && entity.getVehicle() instanceof SiegeWeaponEntity weapon && weapon.getGunner() == entity)
            setPosition(getPosition().add(weapon.getGunnerCameraOffset(entity, partialTick)));
    }
}
