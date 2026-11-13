package dev.artorias.obsidia.client.render.entity.siege;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.entity.projectile.SiegeProjectile;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.RenderUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * GeckoLib render layer that draws the ammo loaded on a siege weapon with the renderer of the projectile it becomes.
 *
 * @param <T> siege weapon entity class
 */
public class LoadedAmmoLayer<T extends SiegeWeaponEntity> extends GeoRenderLayer<T> {
	/**
	 * Bone whose pivot holds the tail of the loaded ammo.
	 */
	public static final String AMMO_BONE = "bolt_slot";

	private final Map<Item, Projectile> dummies = new HashMap<>();
	private final Map<Item, ItemStack> dummyAmmo = new HashMap<>();
	@Nullable
	private Level dummyLevel;

	/**
	 * Renders the loaded ammo on the {@value #AMMO_BONE} bone, from loading until the projectile is launched.
	 *
	 * @param renderer the weapon renderer this layer belongs to
	 */
	public LoadedAmmoLayer(GeoRenderer<T> renderer) {
		super(renderer);
	}

	/**
	 * Draws the ammo with the renderer of the projectile it will become, so loaded and flying ammo look the same.
	 * A never-spawned projectile is created by the weapon and pointed along the barrel (-Z in bone space,
	 * which is yaw 180 for arrow-like renderers), shifted forward so its tail sits on the bone pivot.
	 *
	 * @param poseStack     pose stack positioned at the current bone
	 * @param weapon        weapon being rendered
	 * @param bone          bone currently rendered; only {@value #AMMO_BONE} gets the ammo
	 * @param renderType    render type of the weapon, unused
	 * @param bufferSource  render buffers the projectile renderer draws into
	 * @param buffer        vertex buffer of the weapon, unused
	 * @param partialTick   fraction of the current tick
	 * @param packedLight   packed light
	 * @param packedOverlay packed overlay, unused
	 */
	@Override
	public void renderForBone(PoseStack poseStack, T weapon, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
							  VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
		if (!AMMO_BONE.equals(bone.getName()))
			return;

		ItemStack ammo = weapon.getLoadedAmmo();

		if (ammo.isEmpty())
			return;

		Projectile projectile = getDummy(weapon, ammo);
		double tailOffset = projectile instanceof SiegeProjectile siegeProjectile ? siegeProjectile.getTailOffset() : 0.0;

		projectile.setYRot(180.0F);
		projectile.yRotO = 180.0F;
		projectile.setXRot(0.0F);
		projectile.xRotO = 0.0F;

		poseStack.pushPose();
		RenderUtil.translateToPivotPoint(poseStack, bone);
		poseStack.translate(0.0, 0.0, -tailOffset);
		Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(projectile)
				.render(projectile, 180.0F, partialTick, poseStack, bufferSource, packedLight);
		poseStack.popPose();
	}

	/**
	 * Returns the projectile used only for drawing the loaded ammo.
	 *
	 * @param weapon weapon that creates the projectile; a change of its level clears the cache
	 * @param ammo   ammo lying on the weapon
	 * @return a never-spawned projectile for the ammo, cached per ammo item so several loaded weapons do not keep
	 * recreating it every frame; recreated when the stack's components change (e.g. another potion) or the level changes
	 */
	private Projectile getDummy(T weapon, ItemStack ammo) {
		if (this.dummyLevel != weapon.level()) {
			this.dummies.clear();
			this.dummyAmmo.clear();
			this.dummyLevel = weapon.level();
		}

		Item item = ammo.getItem();
		Projectile projectile = this.dummies.get(item);

		if (projectile == null || !ItemStack.isSameItemSameComponents(this.dummyAmmo.get(item), ammo)) {
			projectile = weapon.createProjectile(ammo);
			this.dummies.put(item, projectile);
			this.dummyAmmo.put(item, ammo.copy());
		}

		return projectile;
	}
}
