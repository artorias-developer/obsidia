package dev.artorias.obsidia.torture.client.render.entity;

import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Pillories;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Pose of a prisoner held by a pillory: standing behind the boards, the body bent forward so that the neck lies in the
 * middle hole, the head in front of the boards, the arms stretched through the holes beside it. Set over the pose of the
 * model after vanilla posed it, every frame and for every entity the same way, from the sizes of the pillory's model, so
 * every player sees the same; only the head turns, within the room it has. Humanoid models and the villager and illager
 * ones have the needed parts under the names vanilla gives them; crossed arms are opened where the model has separate
 * ones and otherwise bend with the body. A four-legged model (the creeper, its neck at the bottom of the neck hole
 * already) stands upright right behind the boards at its own height instead ({@link #standBehind}). All of it costs a held entity only: vanilla's poses are restored after drawing,
 * since the model is shared by every entity of the renderer.
 */
public final class PilloryPose {
    private static final float GROUND = 24.016F;
    private static final float LIMB_LENGTH = 12.0F;
    private static final float HOLES_HEIGHT = 20.0F;
    private static final float HOLES_SIDE = 6.5F;
    private static final float FORWARD = 2.0F;
    private static final float CROUCH_DROP = 2.0F;
    private static final float NECK_BEHIND = 1.2F;
    private static final float CHIN_HEIGHT = 17.0F;
    private static final float BOARD_FRONT = 1.05F;
    private static final float HEAD_HALF_DEPTH = 4.0F;
    private static final float SHOULDER_BEHIND = 5.0F;
    private static final float SHOULDER_LENGTH = 2.0F;
    private static final float MAX_HEAD_UP = -25.0F * Mth.DEG_TO_RAD;
    private static final float MAX_HEAD_DOWN = 45.0F * Mth.DEG_TO_RAD;
    private static final float MAX_HEAD_TURN = Leading.MAX_HEAD_TURN * Mth.DEG_TO_RAD;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private PilloryPose() {
    }

    /**
     * Poses a model for an entity held by a pillory, after vanilla's {@code setupAnim}.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void apply(EntityModel<?> model, LivingEntity entity) {
        if (!Pillories.isHeld(entity))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        float scale = PrisonerParts.getScale();

        if (parts.isFourLegged()) {
            standBehind(parts, scale);
            return;
        }

        float lift = model instanceof PlayerModel<?> && entity.isCrouching() ? CROUCH_DROP / scale * entity.getScale() : 0.0F;
        float ground = GROUND - lift;
        float neck = ground - HOLES_HEIGHT / scale;
        float hip = ground - LIMB_LENGTH;
        float bend = (float) Math.acos(Mth.clamp((hip - neck) / LIMB_LENGTH, 0.0F, 1.0F));
        float back = (FORWARD + NECK_BEHIND) / scale;

        place(parts.body(), 0.0F, neck, back, bend);
        placeLeg(parts.rightLeg(), hip, back + LIMB_LENGTH * Mth.sin(bend));
        placeLeg(parts.leftLeg(), hip, back + LIMB_LENGTH * Mth.sin(bend));

        if (parts.head() != null) {
            parts.head().y = ground - CHIN_HEIGHT / scale;
            parts.head().z = (FORWARD - BOARD_FRONT) / scale - HEAD_HALF_DEPTH;
            parts.head().xRot = Mth.clamp(parts.head().xRot, MAX_HEAD_UP, MAX_HEAD_DOWN);
            parts.head().yRot = Mth.clamp(PrisonerParts.wrap(parts.head().yRot), -MAX_HEAD_TURN, MAX_HEAD_TURN);
        }

        float shoulder = (FORWARD + SHOULDER_BEHIND) / scale - SHOULDER_LENGTH;

        placeArm(parts.rightArm(), -HOLES_SIDE / scale, neck, shoulder);
        placeArm(parts.leftArm(), HOLES_SIDE / scale, neck, shoulder);

        if (parts.crossedArms() != null) {
            float restY = parts.crossedArms().getInitialPose().y;
            float restZ = parts.crossedArms().getInitialPose().z;

            parts.crossedArms().visible = parts.rightArm() == null;
            place(parts.crossedArms(), 0.0F, neck + restY * Mth.cos(bend) - restZ * Mth.sin(bend),
                    back + restY * Mth.sin(bend) + restZ * Mth.cos(bend), bend + parts.crossedArms().getInitialPose().xRot);
        }

        PrisonerParts.copyToOuterParts(model);
    }

    /**
     * Poses a four-legged model: at the heights of its rest pose, the body upright with its front against the back of
     * the boards, the legs under it moved back with it and the front ones further back until they stand behind the
     * boards and their cross beam, the head in front of the boards over the neck hole; only the head turns, within the
     * room it has.
     *
     * @param parts parts of the model, four-legged, with a body
     * @param scale size of a model pixel in world pixels
     */
    private static void standBehind(PrisonerParts parts, float scale) {
        ModelPart body = parts.body();
        float boards = (FORWARD + BOARD_FRONT) / scale;
        float shift = boards - PrisonerParts.front(body) - body.getInitialPose().z;

        place(body, body.getInitialPose().x, body.getInitialPose().y, body.getInitialPose().z + shift, 0.0F);

        placeLegBehind(parts.rightLeg(), shift, boards);
        placeLegBehind(parts.leftLeg(), shift, boards);
        placeLegBehind(parts.rightHindLeg(), shift, boards);
        placeLegBehind(parts.leftHindLeg(), shift, boards);

        if (parts.head() != null) {
            parts.head().z = (FORWARD - BOARD_FRONT) / scale - HEAD_HALF_DEPTH;
            parts.head().xRot = Mth.clamp(parts.head().xRot, MAX_HEAD_UP, MAX_HEAD_DOWN);
            parts.head().yRot = Mth.clamp(parts.head().yRot, -MAX_HEAD_TURN, MAX_HEAD_TURN);
        }
    }

    /**
     * Gives the parts their rest poses back after a held entity was drawn: vanilla sets only some of their positions
     * again for the next entity.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void restore(EntityModel<?> model, LivingEntity entity) {
        if (!Pillories.isHeld(entity))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        parts.resetPose();
        PrisonerParts.copyToOuterParts(model);
    }

    /**
     * Sets a part to a place, turned only around its side axis.
     *
     * @param part the part, or {@code null}
     * @param x    x of its pivot, in model pixels
     * @param y    y of its pivot
     * @param z    z of its pivot
     * @param xRot turn forward or back, in radians
     */
    private static void place(@Nullable ModelPart part, float x, float y, float z, float xRot) {
        if (part == null)
            return;

        part.setPos(x, y, z);
        part.setRotation(xRot, 0.0F, 0.0F);
    }

    /**
     * Stands a leg upright under the hip.
     *
     * @param leg the leg, or {@code null}
     * @param y   height of the hip, in model pixels
     * @param z   depth of the hip
     */
    private static void placeLeg(@Nullable ModelPart leg, float y, float z) {
        if (leg != null)
            place(leg, leg.x, y, z, 0.0F);
    }

    /**
     * Stands a leg of a four-legged model upright at its rest height, moved back with the body and at least behind the
     * boards.
     *
     * @param leg    the leg, or {@code null}
     * @param shift  how far the body moved back, in model pixels
     * @param boards depth of the back of the boards
     */
    private static void placeLegBehind(@Nullable ModelPart leg, float shift, float boards) {
        if (leg == null)
            return;

        PartPose rest = leg.getInitialPose();

        place(leg, rest.x, rest.y, Math.max(rest.z + shift, boards - PrisonerParts.front(leg)), 0.0F);
    }

    /**
     * Stretches an arm forward with its middle on the axis of its hole, whatever its width is.
     *
     * @param arm  the arm, or {@code null}
     * @param x    x of the middle of the hole, in model pixels
     * @param y    y of the middle of the hole
     * @param z    z of the pivot of the arm
     */
    private static void placeArm(@Nullable ModelPart arm, float x, float y, float z) {
        if (arm == null)
            return;

        List<ModelPart.Cube> cubes = ((ModelPartAccessor) (Object) arm).obsidia$getCubes();
        float middle = cubes.isEmpty() ? 0.0F : (cubes.get(0).minX + cubes.get(0).maxX) / 2.0F;

        arm.visible = true;
        place(arm, x - middle, y, z, -Mth.HALF_PI);
    }
}
