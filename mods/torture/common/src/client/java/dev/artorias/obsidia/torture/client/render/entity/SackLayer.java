package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.client.mixin.AgeableListModelAccessor;
import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Sacks;
import java.util.List;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.cache.AzBakedModelCache;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Render layer of every living entity renderer that draws the sack over the head of an entity wearing one
 * ({@link Sacks#isSacked}, known to every client). The shape is the Blockbench model {@link #MODEL}; the layer places its
 * bones on the head and widens them to its size: the bag over the head, the tie with its rope and the hem below it
 * around the neck. The head itself with everything on it (hat, nose, ears) is not drawn under a sack
 * ({@link #hideHead}), so nothing sticks out of the cloth. On a gallows the tie is left out and the bag reaches down to
 * the noose, which ties it instead. An entity without a sack costs one look at its head slot per frame.
 *
 * @param <T> living entity class of the renderer
 * @param <M> model class of the renderer
 */
public class SackLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    /**
     * Model of the sack.
     */
    public static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/sack.geo.json");
    /**
     * Texture of the sack.
     */
    public static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/sack.png");
    /**
     * How far the bag stands out of the sides of the head, in model pixels.
     */
    public static final float GAP = 0.75F;
    /**
     * How far the top of the sack stands over the head, in model pixels.
     */
    public static final float TOP_GAP = 1.65F;

    private static final String BAG_BONE = "bag";
    private static final String TIE_BONE = "tie";
    private static final float BAG_HALF_WIDTH = 4.75F;
    private static final float BAG_BOTTOM = 1.15F;
    private static final float BAG_HEIGHT = 8.5F;
    private static final float PIXEL = (float) (1.0 / ModelUnits.PIXELS_PER_BLOCK);
    private static final float BABY_HEAD_SCALE = 1.5F;
    @Nullable
    private static Parts parts;

    /**
     * Creates the layer.
     *
     * @param renderer the renderer this layer belongs to
     */
    public SackLayer(RenderLayerParent<T, M> renderer) {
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
    public static <E extends LivingEntity, N extends EntityModel<E>> SackLayer<E, N> forRenderer(LivingEntityRenderer<?, ?> renderer) {
        return new SackLayer<>((LivingEntityRenderer<E, N>) renderer);
    }

    /**
     * Draws the sack if the entity wears one, unless the blade of a guillotine has taken its head off. Like other worn
     * items it is also seen on an invisible entity.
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
        if (!Sacks.isSacked(entity) || GuillotinePose.isBeheaded(entity))
            return;

        M model = getParentModel();
        ModelPart head = findHead(model);
        Parts sack = currentParts();

        if (head == null || sack == null)
            return;

        ModelPart.Cube cube = getCubes(head).getFirst();
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutout(TEXTURE));
        float wide = ((cube.maxX - cube.minX) / 2.0F + GAP) / BAG_HALF_WIDTH;
        float deep = ((cube.maxZ - cube.minZ) / 2.0F + GAP) / BAG_HALF_WIDTH;
        float top = cube.maxY - cube.minY + TOP_GAP;
        float bottom = Gallows.isHeld(entity) ? 0.0F : BAG_BOTTOM;

        poseStack.pushPose();
        applyBabyHead(poseStack, model);
        head.translateAndRotate(poseStack);
        poseStack.scale(PIXEL, PIXEL, PIXEL);
        poseStack.translate((cube.minX + cube.maxX) / 2.0F, cube.maxY, (cube.minZ + cube.maxZ) / 2.0F);

        if (bottom > 0.0F) {
            poseStack.pushPose();
            poseStack.scale(wide, 1.0F, deep);
            sack.tie().draw(poseStack.last(), buffer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }

        poseStack.translate(0.0F, -bottom, 0.0F);
        poseStack.scale(wide, (top - bottom) / BAG_HEIGHT, deep);
        sack.bag().draw(poseStack.last(), buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    /**
     * Leaves the head of a model and the hat over it out while an entity with a sack is drawn, after the model was posed.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void hideHead(EntityModel<?> model, LivingEntity entity) {
        setHeadVisible(model, entity, false);
    }

    /**
     * Shows the head again after an entity with a sack was drawn, since the model is shared.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void restoreHead(EntityModel<?> model, LivingEntity entity) {
        setHeadVisible(model, entity, true);
    }

    /**
     * Shows or hides the head and the hat of a model if the drawn entity wears a sack.
     *
     * @param model   the model
     * @param entity  the drawn entity
     * @param visible whether they are drawn
     */
    private static void setHeadVisible(EntityModel<?> model, LivingEntity entity, boolean visible) {
        if (!Sacks.isSacked(entity))
            return;

        ModelPart head = findHead(model);

        if (head == null)
            return;

        head.visible = visible;

        if (model instanceof HumanoidModel<?> humanoid)
            humanoid.hat.visible = visible;
    }

    /**
     * Finds the head of a model, whose first cube is the head itself, without a nose or snout.
     *
     * @param model the model
     * @return the head, or {@code null} for a model of another build
     */
    private static @Nullable ModelPart findHead(EntityModel<?> model) {
        PrisonerParts prisoner = PrisonerParts.of(model);
        ModelPart head = prisoner == null ? null : prisoner.head();

        return head == null || getCubes(head).isEmpty() ? null : head;
    }

    /**
     * Returns the own cubes of a part.
     *
     * @param part the part
     * @return its cubes
     */
    private static List<ModelPart.Cube> getCubes(ModelPart part) {
        return ((ModelPartAccessor) (Object) part).obsidia$getCubes();
    }

    /**
     * Scales and moves the pose of a baby's head like vanilla's models with a baby form do before drawing it.
     *
     * @param poseStack pose stack in the model space of the renderer, pushed by the caller
     * @param model     the model
     */
    private static void applyBabyHead(PoseStack poseStack, EntityModel<?> model) {
        if (!(model instanceof AgeableListModel<?> ageable) || !model.young)
            return;

        AgeableListModelAccessor baby = (AgeableListModelAccessor) ageable;

        if (baby.obsidia$isHeadScaled()) {
            float scale = BABY_HEAD_SCALE / baby.obsidia$getBabyHeadScale();

            poseStack.scale(scale, scale, scale);
        }

        poseStack.translate(0.0F, baby.obsidia$getBabyYHeadOffset() * PIXEL, baby.obsidia$getBabyZHeadOffset() * PIXEL);
    }

    /**
     * Returns the parts of the loaded model, taken from it again after a resource reload.
     *
     * @return the parts, or {@code null} if the model is missing
     */
    private static @Nullable Parts currentParts() {
        AzBakedModel model = AzBakedModelCache.getInstance().getNullable(MODEL);

        if (model == null)
            return null;

        if (parts == null || parts.model() != model)
            parts = new Parts(model, Part.of(model, BAG_BONE), Part.of(model, TIE_BONE));

        return parts;
    }

    /**
     * Bones of the model, ready to be drawn in the space of vanilla's entity models.
     *
     * @param model the baked model they were taken from
     * @param bag   bag over the head, from the middle of its bottom
     * @param tie   rope around the neck and the hem below it, from the bottom of the head
     */
    private record Parts(AzBakedModel model, Part bag, Part tie) {
    }
}
