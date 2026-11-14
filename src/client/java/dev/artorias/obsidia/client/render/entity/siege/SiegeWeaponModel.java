package dev.artorias.obsidia.client.render.entity.siege;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * GeckoLib model shared by all siege weapons: resolves the assets from the weapon name and aims the
 * {@value #TURRET_BONE} and {@value #TROUGH_BONE} bones every frame.
 *
 * @param <T> siege weapon entity class
 */
public class SiegeWeaponModel<T extends SiegeWeaponEntity> extends DefaultedEntityGeoModel<T> {
	/**
	 * Bone rotated around Y to the turret yaw.
	 */
	public static final String TURRET_BONE = "turret";
	/**
	 * Bone tilted around X to the body pitch.
	 */
	public static final String TROUGH_BONE = "trough";

	/**
	 * Model of any siege weapon. Assets are resolved by convention from the weapon name:
	 * {@code geo/entity/<name>.geo.json}, {@code animations/entity/<name>.animation.json}, {@code textures/entity/<name>.png}.
	 * The geometry must contain a {@value #TURRET_BONE} bone (yaw) and a {@value #TROUGH_BONE} bone (pitch).
	 *
	 * @param name asset name of the weapon
	 */
	public SiegeWeaponModel(String name) {
		super(Obsidia.id(name));
	}

	/**
	 * Aims the weapon every frame: {@value #TURRET_BONE} rotates around Y to the gunner's yaw relative to the base
	 * and {@value #TROUGH_BONE} tilts around X to the gunner's pitch, clamped to the weapon limits.
	 * While mounted the gunner's interpolated rotation is used, so the turret moves smoothly between ticks;
	 * without a gunner the last synced aim is kept. Angles are negated because GeckoLib bones face -Z.
	 *
	 * @param weapon     weapon being animated
	 * @param instanceId GeckoLib instance id, unused
	 * @param state      animation state providing the partial tick
	 */
	@Override
	public void setCustomAnimations(T weapon, long instanceId, AnimationState<T> state) {
		float partialTick = state.getPartialTick();
		Entity gunner = weapon.getFirstPassenger();
		float turretYaw;
		float bodyPitch;

		if (gunner != null) {
			turretYaw = Mth.wrapDegrees(gunner.getViewYRot(partialTick) - weapon.getViewYRot(partialTick));
			bodyPitch = weapon.clampPitch(gunner.getViewXRot(partialTick));
		}
		else {
			turretYaw = weapon.getTurretYaw();
			bodyPitch = weapon.getBodyPitch();
		}

		GeoBone turret = getAnimationProcessor().getBone(TURRET_BONE);
		GeoBone trough = getAnimationProcessor().getBone(TROUGH_BONE);

		if (turret != null)
			turret.setRotY(-turretYaw * Mth.DEG_TO_RAD);

		if (trough != null)
			trough.setRotX(-bodyPitch * Mth.DEG_TO_RAD);
	}
}
