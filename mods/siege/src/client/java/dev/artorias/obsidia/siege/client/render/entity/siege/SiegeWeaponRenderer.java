package dev.artorias.obsidia.siege.client.render.entity.siege;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * GeckoLib renderer shared by all siege weapons, with layers for the loaded ammo and the breaking cracks.
 *
 * @param <T> siege weapon entity class
 */
public class SiegeWeaponRenderer<T extends SiegeWeaponEntity> extends GeoEntityRenderer<T> {
    /**
     * Whether the model is drawn with back-face culling instead of GeckoLib's default no-cull render type.
     */
    private final boolean backFaceCulling;

    /**
     * GeckoLib renderer for a siege weapon whose model aims the {@value SiegeWeaponModel#TURRET_BONE} and
     * {@value SiegeWeaponModel#TROUGH_BONE} bones and turns the {@value SiegeWeaponModel#WHEELS_BONE} bone, if it has one.
     *
     * @param context      renderer provider context supplied by vanilla
     * @param name         asset name of the weapon
     * @param shadowRadius radius of the entity shadow, in blocks
     */
    public SiegeWeaponRenderer(EntityRendererProvider.Context context, String name, float shadowRadius) {
        this(context, name, SiegeWeaponModel.TURRET_BONE, SiegeWeaponModel.TROUGH_BONE, shadowRadius, false, SiegeWeaponModel.WHEELS_BONE);
    }

    /**
     * GeckoLib renderer for any siege weapon, using {@link SiegeWeaponModel} with the given asset name, aim bones and
     * wheel bones, with {@link LoadedAmmoLayer} for the loaded ammo and {@link BreakingCracksLayer} for breaking cracks.
     *
     * @param context         renderer provider context supplied by vanilla
     * @param name            asset name of the weapon
     * @param yawBone         bone rotated around Y to the turret yaw
     * @param pitchBone       bone tilted around X to the body pitch, or null for a model that does not tilt
     * @param shadowRadius    radius of the entity shadow, in blocks
     * @param backFaceCulling whether to draw the model with back-face culling, needed when it has zero-thickness
     *                        planes whose opposite faces lie in the same plane
     * @param wheelBones      bones turned by the wheel angle while the weapon rolls
     */
    public SiegeWeaponRenderer(EntityRendererProvider.Context context, String name, String yawBone, @Nullable String pitchBone,
                               float shadowRadius, boolean backFaceCulling, String... wheelBones) {
        super(context, new SiegeWeaponModel<>(name, yawBone, pitchBone, wheelBones));
        this.shadowRadius = shadowRadius;
        this.backFaceCulling = backFaceCulling;
        addRenderLayer(new LoadedAmmoLayer<>(this));
        addRenderLayer(new BreakingCracksLayer<>(this));
    }

    /**
     * Uses the cutout render type with back-face culling when {@link #backFaceCulling} is set. GeckoLib's default
     * no-cull render type draws both coplanar faces of a zero-thickness plane everywhere, so they z-fight and flicker;
     * with culling each face is only drawn from its own side.
     *
     * @param weapon       weapon being rendered
     * @param texture      texture of the weapon model
     * @param bufferSource render buffers, passed through
     * @param partialTick  fraction of the current tick, passed through
     * @return the culling cutout render type, or GeckoLib's default one
     */
    @Override
    public RenderType getRenderType(T weapon, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        if (this.backFaceCulling)
            return RenderType.entityCutout(texture);

        return super.getRenderType(weapon, texture, bufferSource, partialTick);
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
