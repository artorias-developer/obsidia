package dev.artorias.obsidia.siege.client.render.entity.siege;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponProperties;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * GeckoLib model shared by all siege weapons: resolves the assets from the weapon name, aims the yaw and pitch
 * bones and turns the wheels every frame.
 *
 * @param <T> siege weapon entity class
 */
public class SiegeWeaponModel<T extends SiegeWeaponEntity> extends DefaultedEntityGeoModel<T> {
    /**
     * Default bone rotated around Y to the turret yaw.
     */
    public static final String TURRET_BONE = "turret";
    /**
     * Default bone tilted around X to the body pitch.
     */
    public static final String TROUGH_BONE = "trough";
    /**
     * Bone turned around X by the wheel angle of a weapon that rolls; models without it have no wheels.
     */
    public static final String WHEELS_BONE = "wheels";

    private final String yawBone;
    private final String pitchBone;

    /**
     * Model of any siege weapon. Assets are resolved by convention from the weapon name:
     * {@code geo/entity/<name>.geo.json}, {@code animations/entity/<name>.animation.json}, {@code textures/entity/<name>.png}.
     *
     * @param name      asset name of the weapon
     * @param yawBone   bone rotated around Y to the turret yaw, e.g. {@value #TURRET_BONE}
     * @param pitchBone bone tilted around X to the body pitch, e.g. {@value #TROUGH_BONE}
     */
    public SiegeWeaponModel(String name, String yawBone, String pitchBone) {
        super(ObsidiaSiege.REGISTRAR.id(name));
        this.yawBone = yawBone;
        this.pitchBone = pitchBone;
    }

    /**
     * Aims the weapon every frame: the yaw bone rotates around Y to the turret yaw relative to the base and the pitch
     * bone tilts around X to the body pitch. The aim is added to the rotation the bones have in the model, so a pitch
     * bone tilted back against a tilted parent (the cannon barrel on its carriage) stays level at zero pitch.
     * While a gunner rides a weapon that follows the view instantly, the gunner's interpolated rotation is used, so the
     * turret moves smoothly with every frame; a weapon turning at a limited speed uses its own aim interpolated between
     * ticks ({@link SiegeWeaponEntity#getTurretYaw(float)}); without a gunner the last synced aim is kept.
     * Angles are negated because GeckoLib bones face -Z. The {@value #WHEELS_BONE} bone, if the model has one, turns by
     * the wheel angle interpolated between ticks ({@link SiegeWeaponEntity#getWheelAngle(float)}), its top moving
     * forward while the weapon rolls forward.
     *
     * @param weapon     weapon being animated
     * @param instanceId GeckoLib instance id, unused
     * @param state      animation state providing the partial tick
     */
    @Override
    public void setCustomAnimations(T weapon, long instanceId, AnimationState<T> state) {
        float partialTick = state.getPartialTick();
        SiegeWeaponProperties properties = weapon.getProperties();
        Entity gunner = weapon.getFirstPassenger();
        float turretYaw = gunner != null && properties.yawSpeed() <= 0.0F
                ? Mth.wrapDegrees(gunner.getViewYRot(partialTick) - weapon.getViewYRot(partialTick))
                : weapon.getTurretYaw(partialTick);
        float bodyPitch = gunner != null && properties.pitchSpeed() <= 0.0F
                ? weapon.clampPitch(gunner.getViewXRot(partialTick))
                : weapon.getBodyPitch(partialTick);

        GeoBone yaw = getAnimationProcessor().getBone(this.yawBone);
        GeoBone pitch = getAnimationProcessor().getBone(this.pitchBone);

        if (yaw != null)
            yaw.setRotY(yaw.getInitialSnapshot().getRotY() - turretYaw * Mth.DEG_TO_RAD);

        if (pitch != null)
            pitch.setRotX(pitch.getInitialSnapshot().getRotX() - bodyPitch * Mth.DEG_TO_RAD);

        GeoBone wheels = getAnimationProcessor().getBone(WHEELS_BONE);

        if (wheels != null)
            wheels.setRotX(wheels.getInitialSnapshot().getRotX() - weapon.getWheelAngle(partialTick));
    }
}
