package dev.artorias.obsidia.client.render.entity.siege;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * GeckoLib renderer shared by all siege weapons, with layers for the loaded ammo and the breaking cracks.
 *
 * @param <T> siege weapon entity class
 */
public class SiegeWeaponRenderer<T extends SiegeWeaponEntity> extends GeoEntityRenderer<T> {
	/**
	 * GeckoLib renderer for any siege weapon, using {@link SiegeWeaponModel} with the given asset name
	 * with {@link LoadedAmmoLayer} for the loaded ammo and {@link BreakingCracksLayer} for breaking cracks.
	 *
	 * @param context      renderer provider context supplied by vanilla
	 * @param name         asset name of the weapon
	 * @param shadowRadius radius of the entity shadow, in blocks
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
	 *
	 * @param weapon      weapon being rendered
	 * @param poseStack   pose stack the rotation is applied to
	 * @param ageInTicks  entity age in ticks, passed through
	 * @param rotationYaw yaw computed by GeckoLib, ignored
	 * @param partialTick fraction of the current tick, used to interpolate the yaw
	 * @param nativeScale model scale, passed through
	 */
	@Override
	protected void applyRotations(T weapon, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
		super.applyRotations(weapon, poseStack, ageInTicks, weapon.getViewYRot(partialTick), partialTick, nativeScale);
	}

	/**
	 * GeckoLib only tints {@code LivingEntity} red when hurt. The weapon flashes red after taking damage like a mob,
	 * except for its own gunner, who sees the weapon's hearts instead; other players always see the flash.
	 * A dying weapon is red for everyone until it vanishes.
	 *
	 * @param weapon      weapon being rendered
	 * @param u           overlay u coordinate supplied by GeckoLib
	 * @param partialTick fraction of the current tick, unused
	 * @return the packed overlay with the red hurt tint while flashing or dying, no overlay otherwise
	 */
	@Override
	public int getPackedOverlay(T weapon, float u, float partialTick) {
		if (weapon.isDying() || weapon.isHurtFlashing() && !weapon.hasPassenger(Minecraft.getInstance().player))
			return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(true));

		return OverlayTexture.NO_OVERLAY;
	}
}
