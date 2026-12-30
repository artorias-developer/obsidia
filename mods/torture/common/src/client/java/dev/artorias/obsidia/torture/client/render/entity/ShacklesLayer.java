package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import dev.artorias.obsidia.core.client.render.EntityLegs;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.BurningStakes;
import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Guillotines;
import dev.artorias.obsidia.torture.capture.IronMaidens;
import dev.artorias.obsidia.torture.capture.Shackles;
import mod.azure.azurelib.model.AzBakedModel;
import mod.azure.azurelib.model.cache.AzBakedModelCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Render layer of every living entity renderer that draws the shackles on a shackled entity
 * ({@link Shackles#isShackled}, known to every client): a cuff with a lock around the right ankle and a ball on a chain.
 * The shape is the Blockbench model {@link #MODEL}; the layer only places its bones.
 * <p>
 * The leg is found by its shape in any humanoid model ({@link EntityLegs}). The cuff turns with it and is as wide as the
 * leg needs, standing out of boots and leggings. The ball lies on the ground behind the foot at the length of the
 * chain, so it is dragged along by every step; a sitting entity holds it on its lap, where it does not stick out of a
 * boat or minecart, on an entity lying face down on a guillotine it hangs straight down from the foot, and on one hanged
 * on a gallows it hangs plumb down from the cuff however the body swings; on one standing on the stool of a gallows it
 * hangs down just behind the back edge of the stool; on one tied to a burning stake it lies on the log at the side of the pyre, a little in front of the foot,
 * the post being behind, and on one standing in an iron maiden beside the foot, clear of the wall behind. Everything follows from the pose of the model in this frame, so every player sees the same. A model
 * whose legs cannot be found, an invisible entity and entities drawn by other renderers (e.g. GeckoLib ones) show no
 * shackles. An entity without shackles costs one attribute lookup per frame.
 *
 * @param <T> living entity class of the renderer
 * @param <M> model class of the renderer
 */
public class ShacklesLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    /**
     * Model of the shackles.
     */
    public static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/shackles.geo.json");
    /**
     * Texture of the shackles.
     */
    public static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/shackles.png");
    /**
     * Height of the middle of the cuff above the sole, in model pixels.
     */
    public static final float CUFF_HEIGHT = 2.0F;
    /**
     * Half of the width of the cuff in the model, in model pixels.
     */
    public static final float CUFF_HALF_WIDTH = 2.75F;
    /**
     * How far the cuff stands out of the leg or the armor on it, in model pixels.
     */
    public static final float CUFF_THICKNESS = 0.75F;
    /**
     * Radius of the ball, in model pixels.
     */
    public static final float BALL_RADIUS = 2.5F;
    /**
     * Distance from where the chain leaves the cuff to the middle of the ball, in model pixels.
     */
    public static final float BALL_DISTANCE = 6.0F;
    /**
     * How far outwards from the foot the ball of a standing entity lies, in model pixels, so the other leg steps past it.
     */
    public static final float BALL_SIDE = 1.0F;

    private static final String CUFF_BONE = "cuff";
    private static final String LOCK_BONE = "lock";
    private static final String CHAIN_BONE = "chain";
    private static final String BALL_BONE = "ball";
    private static final float SITTING_LEG_PITCH = -1.0F;
    private static final float SAME_SIDE = 0.5F;
    private static final float STOOL_HALF_DEPTH = 3.5F;
    private static final float BENCH_HALF_WIDTH = 5.25F;
    private static final float STAKE_LOG_SIDE = 9.5F;
    private static final float STAKE_LOG_DROP = 2.0F;
    private static final float MAIDEN_WALL = 8.5F;
    private static final Vector3f CHAIN_AXIS = new Vector3f(0.0F, 0.0F, 1.0F);
    private static final Quaternionf ROTATION = new Quaternionf();
    private static final Vector3f ANCHOR = new Vector3f();
    private static final Vector3f BALL = new Vector3f();
    private static final Matrix3f TO_MODEL = new Matrix3f();
    @Nullable
    private static Parts parts;

    /**
     * Creates the layer.
     *
     * @param renderer the renderer this layer belongs to
     */
    public ShacklesLayer(RenderLayerParent<T, M> renderer) {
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
    public static <E extends LivingEntity, N extends EntityModel<E>> ShacklesLayer<E, N> forRenderer(LivingEntityRenderer<?, ?> renderer) {
        return new ShacklesLayer<>((LivingEntityRenderer<E, N>) renderer);
    }

    /**
     * Draws the shackles if the entity wears them and is visible.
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
        if (!Shackles.isShackled(entity) || entity.isInvisible())
            return;

        M model = getParentModel();
        EntityLegs.Leg leg = rightLeg(EntityLegs.of(model));
        Parts shackles = currentParts();

        if (leg == null || shackles == null)
            return;

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutout(TEXTURE));

        poseStack.pushPose();
        EntityLegs.applyBodyPose(poseStack, model);
        boolean lying = Guillotines.isHeld(entity);
        PrisonerParts prisoner = lying ? PrisonerParts.of(model) : null;

        draw(poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY, shackles, leg, EntityLegs.armorGap(entity),
             lying, prisoner != null && prisoner.isFourLegged(), Gallows.isHanged(entity), Gallows.isHeld(entity), BurningStakes.isHeld(entity),
             IronMaidens.isHeld(entity));
        poseStack.popPose();
    }

    /**
     * Picks the right leg: the visible one farthest to the entity's right, of several there within {@link #SAME_SIDE}
     * (front and hind legs of a creeper, a wolf or a cat) the one farthest back, so the ball lies behind the body and
     * not under it. A player's trouser layer has the
     * same place and comes after the leg itself.
     *
     * @param legs legs of the model
     * @return the right leg, or {@code null} if the model has no visible leg
     */
    @Nullable
    private static EntityLegs.Leg rightLeg(List<EntityLegs.Leg> legs) {
        EntityLegs.Leg right = null;

        for (int index = 0; index < legs.size(); index++) {
            EntityLegs.Leg leg = legs.get(index);

            if (!leg.part().visible)
                continue;

            float aside = right == null ? 0.0F : leg.x() - right.x();

            if (right == null || aside < -SAME_SIDE || aside <= SAME_SIDE && leg.z() > right.z())
                right = leg;
        }

        return right;
    }

    /**
     * Returns the parts of the loaded model, taken from it again after a resource reload.
     *
     * @return the parts, or {@code null} if the model is missing
     */
    @Nullable
    private static Parts currentParts() {
        AzBakedModel model = AzBakedModelCache.getInstance().getNullable(MODEL);

        if (model == null)
            return null;

        if (parts == null || parts.model() != model)
            parts = Parts.of(model);

        return parts;
    }

    /**
     * Draws the cuff and the lock on the leg, then the chain and the ball from where the chain leaves the cuff. On a
     * sitting entity, whose leg points forward, the cuff is turned round, so the chain leaves it upwards to the lap; on
     * an entity lying face down, so the chain leaves it downwards. A four-legged entity lying face down keeps its feet
     * on the bench, so the chain leaves the outer side of the cuff and the ball hangs beside the bench. On a hanged
     * entity the ball hangs plumb down. At a burning stake the chain leaves the outer side of the cuff and the ball lies
     * on the log beside the step.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param overlay   packed overlay
     * @param shackles  parts of the model
     * @param leg       the leg
     * @param gap       how far armor stands out of the leg
     * @param lying     whether the entity lies face down on a guillotine
     * @param beside    whether it lies with its feet on the bench (a four-legged entity), so the ball hangs beside it
     * @param hanged    whether the entity hangs on a gallows with the stool kicked away
     * @param onStool   whether the entity is held by a gallows, standing on its stool unless hanged
     * @param atStake   whether the entity is tied to a burning stake, whose post stands right behind its feet
     * @param inMaiden  whether the entity stands in an iron maiden, whose wall is close behind its feet
     */
    private static void draw(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, Parts shackles, EntityLegs.Leg leg, float gap,
                             boolean lying, boolean beside, boolean hanged, boolean onStool, boolean atStake, boolean inMaiden) {
        ModelPart part = leg.part();
        ModelPart.Cube cube = ((ModelPartAccessor) (Object) part).obsidia$getCubes().get(0);
        boolean sitting = !lying && part.xRot < SITTING_LEG_PITCH;
        boolean turned = sitting || lying && !beside;
        float x = leg.x();
        float y = leg.y();
        float z = leg.z();
        float cuffX = (cube.minX + cube.maxX) / 2.0F;
        float cuffY = cube.maxY - CUFF_HEIGHT;
        float cuffZ = (cube.minZ + cube.maxZ) / 2.0F;
        float halfX = (cube.maxX - cube.minX) / 2.0F + gap + CUFF_THICKNESS;
        float halfZ = (cube.maxZ - cube.minZ) / 2.0F + gap + CUFF_THICKNESS;

        ROTATION.rotationZYX(part.zRot, part.yRot, part.xRot);
        if (beside || atStake)
            ANCHOR.set(cuffX - halfX, cuffY, cuffZ);
        else
            ANCHOR.set(cuffX, cuffY, turned ? cuffZ - halfZ : cuffZ + halfZ);

        ANCHOR.rotate(ROTATION).add(x, y, z);

        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(ROTATION);
        poseStack.translate(cuffX, cuffY, cuffZ);

        if (turned)
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));

        poseStack.pushPose();
        poseStack.scale(halfX / CUFF_HALF_WIDTH, 1.0F, halfZ / CUFF_HALF_WIDTH);
        shackles.cuff().draw(poseStack.last(), buffer, light, overlay);
        poseStack.popPose();
        poseStack.translate(0.0F, 0.0F, CUFF_HALF_WIDTH - halfZ);
        shackles.lock().draw(poseStack.last(), buffer, light, overlay);
        poseStack.popPose();

        if (hanged)
            Minecraft.getInstance().gameRenderer.getMainCamera().rotation().transformInverse(BALL.set(0.0F, -1.0F, 0.0F)).mul(-1.0F, 1.0F, -1.0F)
                    .mul(TO_MODEL.set(poseStack.last().normal()).invert()).normalize(BALL_DISTANCE);
        else if (onStool)
            hangBehindStool();
        else if (atStake)
            lieBesideStake(y + cube.maxY);
        else if (inMaiden)
            lieInMaiden(y + cube.maxY);
        else if (beside)
            hangBesideBench();
        else
            placeBall(sitting, lying, y + cube.maxY);

        poseStack.pushPose();
        poseStack.translate(ANCHOR.x, ANCHOR.y, ANCHOR.z);
        poseStack.pushPose();
        poseStack.mulPose(ROTATION.rotationTo(CHAIN_AXIS, BALL));
        shackles.chain().draw(poseStack.last(), buffer, light, overlay);
        poseStack.popPose();
        poseStack.translate(BALL.x, BALL.y, BALL.z);
        shackles.ball().draw(poseStack.last(), buffer, light, overlay);
        poseStack.popPose();
    }

    /**
     * Puts into {@link #BALL} where the middle of the ball lies, measured from {@link #ANCHOR} and always
     * {@link #BALL_DISTANCE} away from it: at its height above the ground behind the foot, a little
     * outwards ({@link #BALL_SIDE}), or on the lap, in the
     * middle between the legs, or straight down from a lying entity, whose front faces the ground. What is left of the length of the chain goes backwards; if the height or the side
     * alone are farther than the chain reaches (a leg swung high, very long legs), the ball hangs at its end.
     *
     * @param sitting whether the entity sits
     * @param lying   whether the entity lies face down on a guillotine
     * @param ground  y of the ground under a standing entity
     */
    private static void placeBall(boolean sitting, boolean lying, float ground) {
        if (lying) {
            BALL.set(0.0F, 0.0F, -BALL_DISTANCE);
            return;
        }

        float down = sitting ? -BALL_RADIUS : ground - BALL_RADIUS - ANCHOR.y;

        down = Mth.clamp(down, -BALL_DISTANCE, BALL_DISTANCE);

        float reach = Mth.sqrt(BALL_DISTANCE * BALL_DISTANCE - down * down);
        float side = Mth.clamp(sitting ? -ANCHOR.x : -BALL_SIDE, -reach, reach);

        BALL.set(side, down, Mth.sqrt(Math.max(0.0F, reach * reach - side * side)));
    }

    /**
     * Puts into {@link #BALL} the ball of an entity standing on the stool of a gallows: hanging down behind the back edge
     * of the stool, just touching it, measured from {@link #ANCHOR} at the length of the chain. The stool, measured in
     * the pixels of the world, is brought to the pixels of the model by the scale the renderer draws the entity with.
     */
    private static void hangBehindStool() {
        float back = Mth.clamp(STOOL_HALF_DEPTH / PrisonerParts.getScale() + BALL_RADIUS - ANCHOR.z, 0.0F, BALL_DISTANCE);

        BALL.set(0.0F, Mth.sqrt(BALL_DISTANCE * BALL_DISTANCE - back * back), back);
    }

    /**
     * Puts into {@link #BALL} the ball of an entity tied to a burning stake: on the middle of the upper log at the side
     * of the pyre, lower than the narrow step under the feet, with the rest of the chain forwards, since the post stands
     * behind the feet; measured from {@link #ANCHOR} on the outer side of the cuff at the length of the chain. The log,
     * measured in the pixels of the world, is brought to the pixels of the model by the scale the renderer draws the
     * entity with.
     *
     * @param ground y of the step under the feet
     */
    private static void lieBesideStake(float ground) {
        float scale = PrisonerParts.getScale();
        float down = Mth.clamp(ground + STAKE_LOG_DROP / scale - BALL_RADIUS - ANCHOR.y, -BALL_DISTANCE, BALL_DISTANCE);
        float reach = Mth.sqrt(BALL_DISTANCE * BALL_DISTANCE - down * down);
        float side = Mth.clamp(STAKE_LOG_SIDE / scale + ANCHOR.x, 0.0F, reach);

        BALL.set(-side, down, -Mth.sqrt(reach * reach - side * side));
    }

    /**
     * Puts into {@link #BALL} the ball of an entity standing in an iron maiden: on the floor as far behind the foot as the
     * wall lets it, with the rest of the chain outwards, measured from {@link #ANCHOR} at the length of the chain. The
     * wall, measured in the pixels of the world, is brought to the pixels of the model by the scale the renderer draws the
     * entity with.
     *
     * @param ground y of the floor under the feet
     */
    private static void lieInMaiden(float ground) {
        float down = Mth.clamp(ground - BALL_RADIUS - ANCHOR.y, -BALL_DISTANCE, BALL_DISTANCE);
        float reach = Mth.sqrt(BALL_DISTANCE * BALL_DISTANCE - down * down);
        float back = Mth.clamp(MAIDEN_WALL / PrisonerParts.getScale() - BALL_RADIUS - ANCHOR.z, 0.0F, reach);

        BALL.set(-Mth.sqrt(reach * reach - back * back), down, back);
    }

    /**
     * Puts into {@link #BALL} the ball of a four-legged entity lying face down on a guillotine with its feet on the
     * bench: out from {@link #ANCHOR} just far enough to pass the side of the bench and its straps, the rest of the
     * chain down towards the ground, which the front of the lying entity faces. The bench, measured in the pixels of the
     * world, is brought to the pixels of the model by the scale the renderer draws the entity with.
     */
    private static void hangBesideBench() {
        float side = Mth.clamp(BENCH_HALF_WIDTH / PrisonerParts.getScale() + BALL_RADIUS + ANCHOR.x, 0.0F, BALL_DISTANCE);

        BALL.set(-side, 0.0F, -Mth.sqrt(BALL_DISTANCE * BALL_DISTANCE - side * side));
    }

    /**
     * Bones of the model, ready to be drawn in the space of vanilla's entity models.
     *
     * @param model the baked model they were taken from
     * @param cuff  cuff around the leg, around its middle
     * @param lock  lock on the front of the cuff, around the middle of the cuff
     * @param chain chain along z from where it leaves the cuff
     * @param ball  ball around its middle
     */
    private record Parts(AzBakedModel model, Part cuff, Part lock, Part chain, Part ball) {
        /**
         * Takes the bones out of a baked model.
         *
         * @param model the baked model
         * @return its parts
         */
        private static Parts of(AzBakedModel model) {
            return new Parts(model, Part.of(model, CUFF_BONE), Part.of(model, LOCK_BONE), Part.of(model, CHAIN_BONE), Part.of(model, BALL_BONE));
        }
    }
}
