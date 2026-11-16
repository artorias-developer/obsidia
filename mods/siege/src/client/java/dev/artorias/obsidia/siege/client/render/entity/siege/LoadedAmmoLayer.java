package dev.artorias.obsidia.siege.client.render.entity.siege;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.siege.entity.projectile.SiegeProjectile;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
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
    public static final String AMMO_BONE = "projectile_slot";
    /**
     * Maximum number of dummy projectiles cached per weapon type; the cache is cleared when it is reached,
     * so endless component variants cannot grow it without bound.
     */
    public static final int MAX_DUMMIES_PER_WEAPON = 32;

    private static final Hash.Strategy<ItemStack> SAME_ITEM_SAME_COMPONENTS = new Hash.Strategy<>() {
        /**
         * Hashes a stack by its item and components, ignoring the count, matching {@link #equals}.
         *
         * @param stack stack to hash, may be null
         * @return the hash of the item and components, 0 for null
         */
        @Override
        public int hashCode(@Nullable ItemStack stack) {
            return stack == null ? 0 : ItemStack.hashItemAndComponents(stack);
        }

        /**
         * Compares two stacks by item and components, ignoring the count, so every stack of the same ammo shares one
         * dummy projectile.
         *
         * @param a first stack, may be null
         * @param b second stack, may be null
         * @return whether both are the same stack, or both are not null with the same item and components
         */
        @Override
        public boolean equals(@Nullable ItemStack a, @Nullable ItemStack b) {
            return a == b || a != null && b != null && ItemStack.isSameItemSameComponents(a, b);
        }
    };

    private static final Map<EntityType<?>, Map<ItemStack, Projectile>> DUMMIES = new HashMap<>();
    @Nullable
    private static Level dummyLevel;

    /**
     * Renders the loaded ammo on the {@value #AMMO_BONE} bone, from loading until the projectile is launched.
     *
     * @param renderer the weapon renderer this layer belongs to
     */
    public LoadedAmmoLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    /**
     * Clears the dummy projectile cache when the client leaves a world, so the cached projectiles do not keep
     * the old level and everything in it in memory.
     */
    public static void init() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clearDummies());
    }

    /**
     * Draws the ammo with the renderer of the projectile it will become, so loaded and flying ammo look the same.
     * Weapons that keep their ammo out of sight ({@link SiegeWeaponEntity#showsLoadedAmmo()}) draw nothing.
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
        if (!AMMO_BONE.equals(bone.getName()) || !weapon.showsLoadedAmmo())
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
     * @return a never-spawned projectile for the ammo, cached per weapon type and per item with its components,
     * so loaded weapons with different ammo (e.g. arrows with different potions) each reuse their own projectile
     * instead of recreating it every frame
     */
    private static Projectile getDummy(SiegeWeaponEntity weapon, ItemStack ammo) {
        if (dummyLevel != weapon.level()) {
            clearDummies();
            dummyLevel = weapon.level();
        }

        Map<ItemStack, Projectile> dummies = DUMMIES.computeIfAbsent(weapon.getType(), LoadedAmmoLayer::newDummyMap);
        Projectile projectile = dummies.get(ammo);

        if (projectile == null) {
            if (dummies.size() >= MAX_DUMMIES_PER_WEAPON)
                dummies.clear();

            projectile = weapon.createProjectile(ammo);
            dummies.put(ammo.copy(), projectile);
        }

        return projectile;
    }

    /**
     * Creates the dummy projectile map of one weapon type.
     *
     * @param type weapon type the map belongs to, unused
     * @return an empty map keyed by item and components, ignoring the stack count
     */
    private static Map<ItemStack, Projectile> newDummyMap(EntityType<?> type) {
        return new Object2ObjectOpenCustomHashMap<>(SAME_ITEM_SAME_COMPONENTS);
    }

    /**
     * Drops every cached dummy projectile and the level they were created in.
     */
    private static void clearDummies() {
        DUMMIES.clear();
        dummyLevel = null;
    }
}
