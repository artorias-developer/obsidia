package dev.artorias.obsidia.siege.client.render.entity.siege;

import dev.artorias.obsidia.siege.client.render.entity.siege.base.SiegeWeaponAnimator;
import dev.artorias.obsidia.siege.entity.siege.MultiBarrelCannonEntity;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Animator of the multi-barrel cannon: besides aiming it and turning its wheels like every weapon, it turns the
 * {@value #BARRELS_BONE} bone, the disc with its barrels, around the disc axis by the angle counted from synced state
 * ({@link MultiBarrelCannonEntity#getDrumAngle(float)}), so the disc turns the next barrel to the front after every
 * shot alike on every client.
 */
public class MultiBarrelCannonAnimator extends SiegeWeaponAnimator<MultiBarrelCannonEntity> {
    /**
     * Bone of the disc with its barrels, turned around Y on the disc axis.
     */
    public static final String BARRELS_BONE = "barrels";

    @Nullable
    private AzBakedModel barrelsModel;
    @Nullable
    private AzBone barrels;

    /**
     * Creates the animator of one multi-barrel cannon.
     *
     * @param wheelBones bones turned around X by the wheel angle
     */
    public MultiBarrelCannonAnimator(String... wheelBones) {
        super(MultiBarrelCannonEntity.PROPERTIES, wheelBones);
    }

    /**
     * Aims the cannon like every weapon, then turns the disc by its angle at this frame. The bone is looked up only
     * when the model changed.
     *
     * @param cannon      cannon being animated
     * @param partialTick fraction of the current tick
     */
    @Override
    public void setCustomAnimations(MultiBarrelCannonEntity cannon, float partialTick) {
        super.setCustomAnimations(cannon, partialTick);

        AzBakedModel model = context().boneCache().getBakedModel();

        if (model != this.barrelsModel) {
            this.barrelsModel = model;
            this.barrels = model.getBoneOrNull(BARRELS_BONE);
        }

        if (this.barrels != null)
            this.barrels.setRotY(this.barrels.getInitialAzSnapshot().getRotY() + cannon.getDrumAngle(partialTick) * Mth.DEG_TO_RAD);
    }
}
