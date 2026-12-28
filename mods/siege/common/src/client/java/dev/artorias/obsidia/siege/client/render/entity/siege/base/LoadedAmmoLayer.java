package dev.artorias.obsidia.siege.client.render.entity.siege.base;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import mod.azure.azurelib.common.render.AzRendererPipelineContext;
import mod.azure.azurelib.common.render.layer.AzRenderLayer;
import mod.azure.azurelib.common.util.client.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * AzureLib render layer that draws the ammo loaded on a siege weapon with the renderer of the projectile it becomes.
 *
 * @param <T> siege weapon entity class
 */
public class LoadedAmmoLayer<T extends SiegeWeaponEntity> implements AzRenderLayer<UUID, T> {
    /**
     * Bone whose pivot holds the tail of the loaded ammo.
     */
    public static final String AMMO_BONE = "projectile_slot";
    /**
     * Maximum number of dummy projectiles cached per weapon type; the cache is cleared when it is reached,
     * so endless component variants cannot grow it without bound.
     */
    public static final int MAX_DUMMIES_PER_WEAPON = 32;
    /**
     * Maximum number of loaded stacks whose dummy projectile is remembered; the stacks are forgotten when it is reached.
     */
    public static final int MAX_KNOWN_STACKS = 256;

    private static final Hash.Strategy<ItemStack> SAME_ITEM_SAME_COMPONENTS = new SameItemSameComponents();

    private static final Map<EntityType<?>, Map<ItemStack, SiegeProjectileEntity>> DUMMIES = new HashMap<>();
    private static final Map<ItemStack, SiegeProjectileEntity> KNOWN_STACKS = new Reference2ObjectOpenHashMap<>();
    @Nullable
    private static Level dummyLevel;

    @Nullable
    private AzBakedModel ammoBoneModel;
    @Nullable
    private AzBone ammoBone;

    /**
     * Renders the loaded ammo on the {@value #AMMO_BONE} bone, from loading until the projectile is launched. One
     * instance serves every weapon of the renderer it is added to.
     */
    public LoadedAmmoLayer() {
    }

    /**
     * Prepares nothing.
     *
     * @param context render context of the weapon, unused
     */
    @Override
    public void preRender(AzRendererPipelineContext<UUID, T> context) {
    }

    /**
     * Draws nothing over the whole model; the ammo is drawn on its bone.
     *
     * @param context render context of the weapon, unused
     */
    @Override
    public void render(AzRendererPipelineContext<UUID, T> context) {
    }

    /**
     * Draws the ammo with the renderer of the projectile it will become, so loaded and flying ammo look the same.
     * Weapons that keep their ammo out of sight ({@link SiegeWeaponEntity#showsLoadedAmmo()}) draw nothing.
     * A never-spawned projectile is created by the weapon and pointed along the barrel (-Z in bone space,
     * which is yaw 180 for arrow-like renderers), shifted forward so its tail sits on the bone pivot. The bone is
     * compared by identity with the one found by name once per baked model ({@link #findAmmoBone}), never by name for
     * every bone and frame.
     *
     * @param context render context of the weapon, its pose stack positioned at the current bone
     * @param bone    bone currently rendered; only {@value #AMMO_BONE} gets the ammo
     */
    @Override
    public void renderForBone(AzRendererPipelineContext<UUID, T> context, AzBone bone) {
        T weapon = context.animatable();

        if (bone != findAmmoBone(context.bakedModel()) || !weapon.showsLoadedAmmo())
            return;

        ItemStack ammo = weapon.getLoadedAmmo();

        if (ammo.isEmpty())
            return;

        SiegeProjectileEntity projectile = getDummy(weapon, ammo);
        double tailOffset = projectile.getTailOffset();
        PoseStack poseStack = context.poseStack();

        projectile.setYRot(180.0F);
        projectile.yRotO = 180.0F;
        projectile.setXRot(0.0F);
        projectile.xRotO = 0.0F;

        poseStack.pushPose();
        RenderUtils.translateToPivotPoint(poseStack, bone);
        poseStack.translate(0.0, 0.0, -tailOffset);
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(projectile)
                .render(projectile, 180.0F, context.partialTick(), poseStack, context.multiBufferSource(), context.packedLight());
        poseStack.popPose();
    }

    /**
     * Returns the {@value #AMMO_BONE} bone of the weapon's baked model, looked up by name only when the model changes
     * (first render, resource reload).
     *
     * @param model baked model being rendered
     * @return the ammo bone, or null for a model without one
     */
    @Nullable
    private AzBone findAmmoBone(AzBakedModel model) {
        if (model != this.ammoBoneModel) {
            this.ammoBoneModel = model;
            this.ammoBone = model.getBoneOrNull(AMMO_BONE);
        }

        return this.ammoBone;
    }

    /**
     * Returns the projectile used only for drawing the loaded ammo.
     *
     * @param weapon weapon that creates the projectile; a change of its level clears the cache
     * @param ammo   ammo lying on the weapon
     * @return a never-spawned projectile for the ammo, cached per weapon type and per item with its components,
     * so loaded weapons with different ammo (e.g. arrows with different potions) each reuse their own projectile
     * instead of recreating it every frame; the very stack seen before, which stays on the weapon until its ammo changes, is found
     * without hashing its components
     */
    private static SiegeProjectileEntity getDummy(SiegeWeaponEntity weapon, ItemStack ammo) {
        if (dummyLevel != weapon.level()) {
            clearDummies();
            dummyLevel = weapon.level();
        }

        SiegeProjectileEntity known = KNOWN_STACKS.get(ammo);

        if (known != null)
            return known;

        Map<ItemStack, SiegeProjectileEntity> dummies = DUMMIES.computeIfAbsent(weapon.getType(), LoadedAmmoLayer::newDummyMap);
        SiegeProjectileEntity projectile = dummies.get(ammo);

        if (projectile == null) {
            if (dummies.size() >= MAX_DUMMIES_PER_WEAPON)
                dummies.clear();

            projectile = weapon.createProjectile(ammo);
            dummies.put(ammo.copy(), projectile);
        }

        if (KNOWN_STACKS.size() >= MAX_KNOWN_STACKS)
            KNOWN_STACKS.clear();

        KNOWN_STACKS.put(ammo, projectile);

        return projectile;
    }

    /**
     * Creates the dummy projectile map of one weapon type.
     *
     * @param type weapon type the map belongs to, unused
     * @return an empty map keyed by item and components, ignoring the stack count
     */
    private static Map<ItemStack, SiegeProjectileEntity> newDummyMap(EntityType<?> type) {
        return new Object2ObjectOpenCustomHashMap<>(SAME_ITEM_SAME_COMPONENTS);
    }

    /**
     * Drops every cached dummy projectile and the level they were created in. Called by the loader part of the mod
     * when the client leaves a world, so the cached projectiles do not keep the old level and everything in it in
     * memory.
     */
    public static void clearDummies() {
        DUMMIES.clear();
        KNOWN_STACKS.clear();
        dummyLevel = null;
    }

    /**
     * Hash strategy that tells stacks apart by item and components only, ignoring the count.
     */
    private static final class SameItemSameComponents implements Hash.Strategy<ItemStack> {
        /**
         * Creates the strategy; one instance serves every dummy map.
         */
        private SameItemSameComponents() {
        }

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
         * @param first  first stack, may be null
         * @param second second stack, may be null
         * @return whether both are the same stack, or both are not null with the same item and components
         */
        @Override
        public boolean equals(@Nullable ItemStack first, @Nullable ItemStack second) {
            return first == second || first != null && second != null && ItemStack.isSameItemSameComponents(first, second);
        }
    }
}
