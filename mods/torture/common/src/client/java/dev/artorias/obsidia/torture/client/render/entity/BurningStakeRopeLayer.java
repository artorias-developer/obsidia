package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.client.render.EntityLegs;
import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.capture.BurningStakes;
import dev.artorias.obsidia.torture.client.render.block.BurningStakeRenderer;
import mod.azure.azurelib.common.model.cache.AzBakedModelCache;
import mod.azure.azurelib.common.model.AzBakedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Render layer of every living entity renderer that winds the rope around a prisoner tied to a burning stake
 * ({@link BurningStakes#isHeld}, known to every client) and the post behind it: one turn around the body at the middle
 * of each rope wound around the post ({@link #WRAP_MIDDLES}), the legs left free, each tight around the body, the arms
 * and the clothes as the model is posed in this frame ({@link BurningStakePose}, {@link HurtPose}) and around the
 * post; a turn above or below the body of a small prisoner is left out. A turn follows the outline of the parts
 * cut at its height, closed around the post ({@link BodyTurn}). The rope is drawn out of the piece of twisted rope in the bone
 * {@code rope} of the burning stake model, so it has the texture of the stake. Everything follows from the pose of the
 * model and the scale of the entity, so every player sees the same. An entity not tied to a stake costs one field read
 * and a type check per frame.
 *
 * @param <T> living entity class of the renderer
 * @param <M> model class of the renderer
 */
public class BurningStakeRopeLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final float PIECE = 2.0F;
    private static final float ROPE = 1.0F;
    private static final float CLOTHES = 0.25F;
    private static final float CHESTPLATE_GAP = 1.0F;
    /**
     * Heights of the middles of the ropes wound around the post of the model ({@code WRAPS} of its model script), in
     * pixels over the foot of the stake.
     */
    private static final float[] WRAP_MIDDLES = {22.5F, 30.0F};
    private static final float STEP_TOP = (float) (BurningStakeBlock.STEP_TOP * ModelUnits.PIXELS_PER_BLOCK);
    private static final float MODEL_FEET = (float) (PrisonerParts.MODEL_ORIGIN * ModelUnits.PIXELS_PER_BLOCK);
    private static final float POST_FROM_PRISONER = 4.0F;
    private static final float POST_HALF = 2.0F;

    private static @Nullable AzBakedModel ropeModel;
    private static @Nullable Part rope;

    /**
     * Creates the layer.
     *
     * @param renderer the renderer this layer belongs to
     */
    public BurningStakeRopeLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    /**
     * Creates the layer for one renderer, with the renderer's own entity and model types. The loader part of the mod
     * adds it to every living entity renderer, players included.
     *
     * @param <E>      living entity class of the renderer
     * @param <N>      model class of the renderer
     * @param renderer the renderer
     * @return the layer for the renderer
     */
    @SuppressWarnings("unchecked")
    public static <E extends LivingEntity, N extends EntityModel<E>> BurningStakeRopeLayer<E, N> forRenderer(LivingEntityRenderer<?, ?> renderer) {
        return new BurningStakeRopeLayer<>((LivingEntityRenderer<E, N>) renderer);
    }

    /**
     * Draws the rope if the entity is tied to a burning stake and is visible.
     *
     * @param poseStack       pose stack in the model space of the renderer
     * @param bufferSource    render buffers
     * @param packedLight     packed light of the entity
     * @param entity          entity being rendered
     * @param limbSwing       limb swing, unused
     * @param limbSwingAmount limb swing amount, unused
     * @param partialTick     fraction of the current tick, unused
     * @param ageInTicks      entity age in ticks, unused
     * @param netHeadYaw      head yaw, unused
     * @param headPitch       head pitch, unused
     */
    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!BurningStakes.isHeld(entity) || entity.isInvisible())
            return;

        M model = getParentModel();
        PrisonerParts parts = PrisonerParts.of(model);
        Part piece = currentRope();

        if (parts == null || parts.body() == null || piece == null)
            return;

        float scale = PrisonerParts.getScale();
        float gap = CLOTHES + (entity.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0.0F : CHESTPLATE_GAP);
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutout(BurningStakeRenderer.TEXTURE));

        poseStack.pushPose();
        EntityLegs.applyBodyPose(poseStack, model);

        for (float middle : WRAP_MIDDLES) {
            wind(poseStack, buffer, packedLight, piece, parts, MODEL_FEET - (middle - STEP_TOP) / scale, gap, scale);
        }

        poseStack.popPose();
    }

    /**
     * Returns the piece of rope of the loaded stake model, taken from it again after a resource reload.
     *
     * @return the piece, or {@code null} if the model is missing
     */
    private static @Nullable Part currentRope() {
        AzBakedModel model = AzBakedModelCache.getInstance().getNullable(BurningStakeRenderer.MODEL);

        if (model == null)
            return null;

        if (rope == null || ropeModel != model) {
            rope = Part.of(model, BurningStakeRenderer.ROPE_BONE);
            ropeModel = model;
        }

        return rope;
    }

    /**
     * Winds one turn of rope around the parts and the post, centred at a height; none if no part reaches the height.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param piece     piece of rope
     * @param parts     parts of the prisoner: the rope goes around the body and the arms
     * @param height    height of the middle of the turn, in model pixels with y pointing down
     * @param gap       how far clothes and armor stand out of the parts
     * @param scale     size of a model pixel in world pixels
     */
    private static void wind(PoseStack poseStack, VertexConsumer buffer, int light, Part piece, PrisonerParts parts, float height, float gap,
                             float scale) {
        if (!BodyTurn.start(parts, height))
            return;

        float post = POST_FROM_PRISONER / scale;
        float half = POST_HALF / scale;

        BodyTurn.add(-half, post - half);
        BodyTurn.add(half, post - half);
        BodyTurn.add(-half, post + half);
        BodyTurn.add(half, post + half);
        BodyTurn.draw(poseStack, buffer, light, piece, PIECE, ROPE, height, gap);
    }
}
