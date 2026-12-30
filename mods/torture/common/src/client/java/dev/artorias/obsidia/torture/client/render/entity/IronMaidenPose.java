package dev.artorias.obsidia.torture.client.render.entity;

import dev.artorias.obsidia.torture.capture.IronMaidens;
import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.LivingEntity;

/**
 * Pose of a prisoner standing in an iron maiden: straight, with its arms down, so nothing of it (the arms of a zombie)
 * reaches through the walls; only the head turns as vanilla turns it. Vanilla's poses are restored after drawing, since
 * the model is shared by every entity of the renderer.
 */
public final class IronMaidenPose {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private IronMaidenPose() {
    }

    /**
     * Stands the model of an entity held by an iron maiden straight, after vanilla's {@code setupAnim}.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void apply(EntityModel<?> model, LivingEntity entity) {
        PrisonerParts parts = IronMaidens.isHeld(entity) ? PrisonerParts.of(model) : null;

        if (parts == null)
            return;

        parts.stand();
        PrisonerParts.copyToOuterParts(model);
    }

    /**
     * Gives the model its rest pose back after an entity held by an iron maiden was drawn with it.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void restore(EntityModel<?> model, LivingEntity entity) {
        PrisonerParts parts = IronMaidens.isHeld(entity) ? PrisonerParts.of(model) : null;

        if (parts == null)
            return;

        parts.resetPose();
        PrisonerParts.copyToOuterParts(model);
    }
}
