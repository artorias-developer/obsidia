package dev.artorias.obsidia.client.render.entity.siege;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SiegeWeaponRenderer<T extends SiegeWeaponEntity> extends GeoEntityRenderer<T> {
	/**
	 * GeckoLib renderer for any siege weapon, using {@link SiegeWeaponModel} with the given asset name
	 * with {@link LoadedAmmoLayer} for the loaded ammo and {@link BreakingCracksLayer} for breaking cracks.
	 */
	public SiegeWeaponRenderer(EntityRendererProvider.Context context, String name, float shadowRadius) {
		super(context, new SiegeWeaponModel<>(name));
		this.shadowRadius = shadowRadius;
		addRenderLayer(new LoadedAmmoLayer<>(this));
		addRenderLayer(new BreakingCracksLayer<>(this));
	}

	/**
	 * GeckoLib only applies yaw for {@code LivingEntity} and passes 0 otherwise, which made the whole model
	 * always face south. The entity's own interpolated yaw is used instead, so the base faces where it was placed.
	 */
	@Override
	protected void applyRotations(T weapon, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
		super.applyRotations(weapon, poseStack, ageInTicks, weapon.getViewYRot(partialTick), partialTick, nativeScale);
	}
}
