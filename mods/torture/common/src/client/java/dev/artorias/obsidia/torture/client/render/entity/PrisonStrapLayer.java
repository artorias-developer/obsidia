package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.client.render.EntityLegs;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.IronMaidens;
import dev.artorias.obsidia.torture.entity.GuillotineSeatEntity;
import dev.artorias.obsidia.torture.entity.IronMaidenSeatEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import mod.azure.azurelib.model.AzBakedModel;
import mod.azure.azurelib.model.cache.AzBakedModelCache;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Render layer of every living entity renderer that straps a prisoner to the back wall of an iron maiden or to the bench of a
 * guillotine: two leather straps with buckles, each tight around the prisoner and its clothes as the model is posed in this
 * frame ({@link BodyTurn}). In the iron maiden they go over the chest and the waist, around the arms too, into the wall
 * behind them, out of the staples from which the straps of the empty one hang; behind shut doors nothing is drawn. On the
 * guillotine they go around the bench where they lie on the empty one, over the back with the arms and over the legs, the
 * buckles on top. Everything follows from the pose of the model, the scale of the entity and synced state, so every player
 * sees the same. Any other entity costs one field read and a type check per frame.
 *
 * @param <T> living entity class of the renderer
 * @param <M> model class of the renderer
 */
public class PrisonStrapLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    /**
     * Model of a piece of the strap and of its buckle.
     */
    public static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/maiden_strap.geo.json");
    /**
     * Texture of the strap and the buckle.
     */
    public static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/maiden_strap.png");

    private static final String STRAP_BONE = "strap";
    private static final String BUCKLE_BONE = "buckle";
    private static final float PIECE = 8.0F;
    private static final float THICKNESS = 0.5F;
    private static final float CLOTHES = 0.25F;
    private static final float CHESTPLATE_GAP = 1.0F;
    private static final float MODEL_FEET = (float) (PrisonerParts.MODEL_ORIGIN * ModelUnits.PIXELS_PER_BLOCK);
    private static final float[] MIDDLES = {12.5F, 17.5F};
    private static final float[] WALLS = {7.8F, 7.2F};
    private static final float WALL_HALF = 4.0F;
    private static final float LEGGINGS_GAP = 0.5F;
    private static final float[] BENCH_MIDDLES = {10.5F, 17.0F};
    private static final float BENCH_HALF = 5.25F;
    private static final float BENCH_TOP = 9.25F;
    private static final float BENCH_BOTTOM = 6.75F;
    private static @Nullable AzBakedModel parsed;
    private static @Nullable Part strap;
    private static @Nullable Part buckle;

    /**
     * Creates the layer.
     *
     * @param renderer the renderer this layer belongs to
     */
    public PrisonStrapLayer(RenderLayerParent<T, M> renderer) {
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
    public static <E extends LivingEntity, N extends EntityModel<E>> PrisonStrapLayer<E, N> forRenderer(LivingEntityRenderer<?, ?> renderer) {
        return new PrisonStrapLayer<>((LivingEntityRenderer<E, N>) renderer);
    }

    /**
     * Draws the straps if the entity is held by a guillotine or by an iron maiden whose doors are not shut and is visible.
     *
     * @param poseStack       pose stack in the model space of the renderer
     * @param bufferSource    render buffers
     * @param packedLight     packed light of the entity
     * @param entity          entity being rendered
     * @param limbSwing       limb swing, unused
     * @param limbSwingAmount limb swing amount, unused
     * @param partialTick     fraction of the current tick
     * @param ageInTicks      entity age in ticks, unused
     * @param netHeadYaw      head yaw, unused
     * @param headPitch       head pitch, unused
     */
    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(entity.getVehicle() instanceof PrisonSeatEntity seat) || !isStrapped(seat) || entity.isInvisible() || !load())
            return;

        M model = getParentModel();
        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null || parts.body() == null)
            return;

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutout(TEXTURE));

        poseStack.pushPose();
        EntityLegs.applyBodyPose(poseStack, model);

        if (seat instanceof GuillotineSeatEntity)
            strapToBench(poseStack, buffer, packedLight, entity, parts, seat.getStruggle(partialTick));
        else
            strapToWall(poseStack, buffer, packedLight, entity, parts);

        poseStack.popPose();
    }

    /**
     * Tells whether the prisoner of a seat wears straps that can be seen.
     *
     * @param seat the seat
     * @return {@code true} on a guillotine and in an iron maiden whose doors are not shut
     */
    private static boolean isStrapped(PrisonSeatEntity seat) {
        if (!(seat instanceof IronMaidenSeatEntity))
            return seat instanceof GuillotineSeatEntity;

        PrisonBlockEntity prison = seat.getPrison();

        return prison != null && (prison.isOpen() || prison.isMoving());
    }

    /**
     * Draws the straps of an iron maiden: their middles {@code MIDDLES} over the floor, where the staples are, so higher over
     * the feet of a prisoner standing in the base ({@link IronMaidens#getSink}), and around the inner side of the back wall,
     * {@code WALLS} behind the prisoner at these heights; all in pixels of the world.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param entity    the prisoner
     * @param parts     its parts
     */
    private static void strapToWall(PoseStack poseStack, VertexConsumer buffer, int light, LivingEntity entity, PrisonerParts parts) {
        float scale = PrisonerParts.getScale();
        float gap = getGap(entity, EquipmentSlot.CHEST, CHESTPLATE_GAP);
        float half = WALL_HALF / scale;
        float sink = (float) (IronMaidens.getSink(entity) * ModelUnits.PIXELS_PER_BLOCK);

        for (int i = 0; i < MIDDLES.length; i++) {
            float height = MODEL_FEET - (MIDDLES[i] + sink) / scale;

            if (!BodyTurn.start(parts, height))
                continue;

            BodyTurn.add(-half, WALLS[i] / scale);
            BodyTurn.add(half, WALLS[i] / scale);
            draw(poseStack, buffer, light, height, gap, false);
        }
    }

    /**
     * Draws the straps of a guillotine around the bench and what lies on it, also around the bench alone where a prisoner is
     * too short for them. The model lies on its front with its neck in the boards ({@link GuillotinePose#layDown}), so its Y
     * runs along the bench and its Z up. The middles of the straps lie {@code BENCH_MIDDLES} behind the middle of the main
     * part; {@code BENCH_HALF}, {@code BENCH_TOP} and {@code BENCH_BOTTOM} are half the width, the top and the bottom of the
     * straps of the empty bench; all in pixels of the world.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param entity    the prisoner
     * @param parts     its parts
     * @param free      how far it has pulled its arms out of the straps, 0 to 1
     */
    private static void strapToBench(PoseStack poseStack, VertexConsumer buffer, int light, LivingEntity entity, PrisonerParts parts, float free) {
        float scale = PrisonerParts.getScale();
        PartPose neck = (parts.head() != null ? parts.head() : parts.body()).getInitialPose();

        for (int i = 0; i < BENCH_MIDDLES.length; i++) {
            float height = neck.y + (BENCH_MIDDLES[i] - GuillotineSeatEntity.NECK_BEHIND_PIXELS) / scale;
            float gap = i == 0 ? getGap(entity, EquipmentSlot.CHEST, CHESTPLATE_GAP) : getGap(entity, EquipmentSlot.LEGS, LEGGINGS_GAP);
            float out = gap + THICKNESS;
            float half = BENCH_HALF / scale - out;
            float top = neck.z + (BENCH_TOP - GuillotineSeatEntity.NECK_HEIGHT_PIXELS) / scale - out;
            float bottom = neck.z + (BENCH_BOTTOM - GuillotineSeatEntity.NECK_HEIGHT_PIXELS) / scale + out;

            BodyTurn.startLying(parts, height, free);
            BodyTurn.add(neck.x - half, top);
            BodyTurn.add(neck.x + half, top);
            BodyTurn.add(neck.x - half, bottom);
            BodyTurn.add(neck.x + half, bottom);
            draw(poseStack, buffer, light, height, gap, true);
        }
    }

    /**
     * Returns how far the clothes and the armor of a prisoner stand out of its parts.
     *
     * @param entity the prisoner
     * @param slot   slot of the armor there
     * @param armor  how much further it stands out
     * @return the distance in model pixels
     */
    private static float getGap(LivingEntity entity, EquipmentSlot slot, float armor) {
        return CLOTHES + (entity.getItemBySlot(slot).isEmpty() ? 0.0F : armor);
    }

    /**
     * Draws the strap around the points taken last with its buckle.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param height    height of its middle
     * @param gap       how far it stands out of the parts
     * @param back      whether the buckle is on the back
     */
    private static void draw(PoseStack poseStack, VertexConsumer buffer, int light, float height, float gap, boolean back) {
        BodyTurn.drawClosed(poseStack, buffer, light, strap, PIECE, THICKNESS, height, gap);
        BodyTurn.drawBuckle(poseStack, buffer, light, buckle, height, gap + THICKNESS / 2.0F, back);
    }

    /**
     * Takes the parts out of the loaded model, again after a resource reload.
     *
     * @return {@code false} if the model is missing
     */
    private static boolean load() {
        AzBakedModel model = AzBakedModelCache.getInstance().getNullable(MODEL);

        if (model == null)
            return false;

        if (parsed != model) {
            strap = Part.of(model, STRAP_BONE);
            buckle = Part.of(model, BUCKLE_BONE);
            parsed = model;
        }

        return true;
    }
}
