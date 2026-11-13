package dev.artorias.obsidia.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.entity.projectile.BallistaBoltEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Renderer of the ballista bolt: the vanilla arrow model with the texture of the arrow kind the bolt was made from.
 */
public class BallistaBoltRenderer extends ArrowRenderer<BallistaBoltEntity> {
	/**
	 * Vanilla texture of a regular arrow.
	 */
	public static final ResourceLocation ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");
	/**
	 * Vanilla texture of a tipped arrow.
	 */
	public static final ResourceLocation TIPPED_ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/tipped_arrow.png");
	/**
	 * Vanilla texture of a spectral arrow.
	 */
	public static final ResourceLocation SPECTRAL_ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/spectral_arrow.png");
	/**
	 * Scale of the arrow model.
	 */
	public static final float SCALE = 1.0F;

	/**
	 * Renders the bolt as the vanilla arrow it was made from (regular, tipped or spectral), scaled by {@link #SCALE}.
	 * Changing the scale requires scaling {@link BallistaBoltEntity#TAIL_OFFSET} too.
	 *
	 * @param context renderer provider context supplied by vanilla
	 */
	public BallistaBoltRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/**
	 * Renders the vanilla arrow model scaled by {@link #SCALE}.
	 *
	 * @param bolt        bolt being rendered
	 * @param yaw         entity yaw passed by vanilla
	 * @param partialTick fraction of the current tick
	 * @param poseStack   pose stack the scale is applied to
	 * @param buffers     render buffers to draw into
	 * @param light       packed light
	 */
	@Override
	public void render(BallistaBoltEntity bolt, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
		poseStack.pushPose();
		poseStack.scale(SCALE, SCALE, SCALE);
		super.render(bolt, yaw, partialTick, poseStack, buffers, light);
		poseStack.popPose();
	}

	/**
	 * Picks the arrow texture from the ammo item synced with the bolt.
	 *
	 * @param bolt bolt being rendered
	 * @return the vanilla texture of the arrow kind the bolt was made from
	 */
	@Override
	public ResourceLocation getTextureLocation(BallistaBoltEntity bolt) {
		ItemStack ammo = bolt.getAmmo();

		if (ammo.is(Items.SPECTRAL_ARROW))
			return SPECTRAL_ARROW_TEXTURE;

		if (ammo.is(Items.TIPPED_ARROW))
			return TIPPED_ARROW_TEXTURE;

		return ARROW_TEXTURE;
	}
}
