package dev.artorias.obsidia.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.entity.projectile.BallistaBoltEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class BallistaBoltRenderer extends ArrowRenderer<BallistaBoltEntity> {
	public static final ResourceLocation ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");
	public static final ResourceLocation TIPPED_ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/tipped_arrow.png");
	public static final ResourceLocation SPECTRAL_ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/spectral_arrow.png");
	public static final float SCALE = 1.0F;

	/**
	 * Renders the bolt as the vanilla arrow it was made from (regular, tipped or spectral), scaled by {@link #SCALE}.
	 * Changing the scale requires scaling {@link BallistaBoltEntity#TAIL_OFFSET} too.
	 */
	public BallistaBoltRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/**
	 * Renders the vanilla arrow model scaled by {@link #SCALE}.
	 */
	@Override
	public void render(BallistaBoltEntity bolt, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
		poseStack.pushPose();
		poseStack.scale(SCALE, SCALE, SCALE);
		super.render(bolt, yaw, partialTick, poseStack, buffers, light);
		poseStack.popPose();
	}

	/**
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
