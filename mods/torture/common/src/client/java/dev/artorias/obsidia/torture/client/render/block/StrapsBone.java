package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.client.render.entity.PrisonerParts;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import org.jetbrains.annotations.Nullable;

/**
 * Bone {@code straps} of one iron maiden or guillotine: the straps of the empty block, hidden while a prisoner wears them
 * ({@code PrisonStrapLayer}, {@link PrisonerParts#isBound}). AzureLib draws every animated block entity from its own copy
 * of the baked model, so each animator keeps the bone of its block, found once per model and not in every frame.
 */
final class StrapsBone {
    private static final String NAME = "straps";

    private @Nullable AzBakedModel model;
    private @Nullable AzBone bone;

    /**
     * Creates the holder; the bone is found at the first frame.
     */
    StrapsBone() {
    }

    /**
     * Shows or hides the straps of the model drawn next.
     *
     * @param drawn  model of the render context; one from the cache would leave every block as it was first seen
     * @param prison the drawn block
     */
    void update(AzBakedModel drawn, PrisonBlockEntity prison) {
        if (drawn != this.model) {
            this.model = drawn;
            this.bone = drawn.getBoneOrNull(NAME);
        }

        if (this.bone != null)
            this.bone.setHidden(PrisonerParts.isBound(prison));
    }
}
