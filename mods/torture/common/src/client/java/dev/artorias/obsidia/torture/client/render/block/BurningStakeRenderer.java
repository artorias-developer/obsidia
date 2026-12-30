package dev.artorias.obsidia.torture.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.Easing;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.block.entity.BurningStakeBlockEntity;
import dev.artorias.obsidia.torture.client.render.entity.PrisonerParts;
import mod.azure.azurelib.common.model.cache.AzBakedModelCache;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import mod.azure.azurelib.common.render.block.AzBlockEntityRenderer;
import mod.azure.azurelib.common.render.block.AzBlockEntityRendererConfig;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * AzureLib renderer of a burning stake: the model {@code geo/entity/burning_stake.geo.json} with the texture
 * {@code textures/entity/burning_stake.png}, drawn at the foot of the post, the corner the four columns share, turned by
 * AzureLib to the facing of the block; it has no animations. The model is closed and has no see-through texels, so it is
 * drawn with back-face culling. Its bone {@code rope}, the piece the rope around a tied prisoner is drawn of
 * ({@code BurningStakeRopeLayer}), is hidden, and so is its bone {@code wraps}, the rope wound around the post, while a
 * prisoner is tied to it ({@link PrisonerParts#isBound}), whose own rope goes around both. Over the pyre it draws vanilla's fire (the animated {@code fire_0} and {@code fire_1}
 * sprites of the block atlas, fully lit, seen from both sides): an outer ring of flames over the edge of the pile, an
 * inner one around the post and two crossed tall ones through it, each plane a height of its own. Their height and width
 * follow the size of the fire ({@link BurningStakeBlockEntity#getFire}), so it grows and dies down smoothly and the same
 * on every client; a stake without fire costs one field read.
 */
public class BurningStakeRenderer extends AzBlockEntityRenderer<BurningStakeBlockEntity> {
    /**
     * Model of the burning stake; its rope is also wound around held prisoners ({@code BurningStakeRopeLayer}).
     */
    public static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/burning_stake.geo.json");
    /**
     * Texture of the burning stake and of the rope around held prisoners.
     */
    public static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/burning_stake.png");
    /**
     * Bone of the rope, hidden on the stake and wound around held prisoners instead.
     */
    public static final String ROPE_BONE = "rope";
    private static final float HALF_BLOCK = 0.5F;
    private static final float PIXEL = (float) (1.0 / ModelUnits.PIXELS_PER_BLOCK);
    private static final float LEAST_WIDTH = 0.4F;
    private static final int FULL_LIGHT = LightTexture.FULL_BRIGHT;
    /**
     * Planes of the fire in pixels around the foot of the post: middle X and Z, turn around Y (0 along X), full width,
     * bottom, full height, sprite ({@code 0} or {@code 1}) and whether the sprite is mirrored.
     */
    private static final float[][] FLAMES = {
            {-6, -7, 0, 12, 3, 20, 0, 0}, {6, -7, 0, 12, 3, 17, 1, 1},
            {-6, 7, 0, 12, 3, 18, 1, 0}, {6, 7, 0, 12, 3, 21, 0, 1},
            {-7, -6, 90, 12, 3, 19, 1, 1}, {-7, 6, 90, 12, 3, 22, 0, 0},
            {7, -6, 90, 12, 3, 18, 0, 1}, {7, 6, 90, 12, 3, 20, 1, 0},
            {0, -3.5F, 0, 10, 6, 28, 0, 0}, {0, 3.5F, 0, 10, 6, 31, 1, 1},
            {-3.5F, 0, 90, 10, 6, 30, 1, 0}, {3.5F, 0, 90, 10, 6, 27, 0, 1},
            {0, 0, 45, 20, 6, 36, 0, 1}, {0, 0, -45, 20, 6, 33, 1, 0}
    };
    private static final int X = 0;
    private static final int Z = 1;
    private static final int TURN = 2;
    private static final int WIDTH = 3;
    private static final int BOTTOM = 4;
    private static final int HEIGHT = 5;
    private static final int SPRITE = 6;
    private static final int MIRROR = 7;
    private static final String WRAPS_BONE = "wraps";
    private static final float[] FLAME_COS = new float[FLAMES.length];
    private static final float[] FLAME_SIN = new float[FLAMES.length];
    private static @Nullable AzBakedModel hiddenIn;
    private static @Nullable AzBone wraps;

    static {
        for (int i = 0; i < FLAMES.length; i++) {
            float angle = FLAMES[i][TURN] * Mth.DEG_TO_RAD;

            FLAME_COS[i] = (float) Math.cos(angle);
            FLAME_SIN[i] = (float) Math.sin(angle);
        }
    }

    /**
     * Creates the renderer of every burning stake.
     */
    public BurningStakeRenderer() {
        super(AzBlockEntityRendererConfig.<BurningStakeBlockEntity>builder(MODEL, TEXTURE)
                .setRenderType(RenderType.entityCutout(TEXTURE))
                .build());
    }

    /**
     * Draws the model and the fire at the foot of the post, half a block towards the back and the right columns from the
     * middle of the main part.
     *
     * @param stake         the stake
     * @param partialTick   fraction of the current tick
     * @param poseStack     pose stack at the corner of the main part
     * @param source        render buffers
     * @param packedLight   packed light
     * @param packedOverlay packed overlay
     */
    @Override
    public void render(@NotNull BurningStakeBlockEntity stake, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource source,
                       int packedLight, int packedOverlay) {
        Direction front = stake.getBlockState().getValue(BurningStakeBlock.FACING);
        Direction left = front.getClockWise();
        float x = -(left.getStepX() + front.getStepX()) * HALF_BLOCK;
        float z = -(left.getStepZ() + front.getStepZ()) * HALF_BLOCK;

        hideRope();

        if (wraps != null)
            wraps.setHidden(PrisonerParts.isBound(stake));

        poseStack.pushPose();
        poseStack.translate(x, 0.0F, z);
        super.render(stake, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();

        float fire = stake.getFire(partialTick);

        if (fire <= 0.0F)
            return;

        poseStack.pushPose();
        poseStack.translate(HALF_BLOCK + x, 0.0F, HALF_BLOCK + z);
        drawFire(poseStack, source.getBuffer(Sheets.cutoutBlockSheet()), Easing.smooth(fire));
        poseStack.popPose();
    }

    /**
     * Hides the bone {@code rope} of the loaded model and finds its bone {@code wraps}, again after a resource reload
     * loaded a new one.
     */
    private static void hideRope() {
        AzBakedModel model = AzBakedModelCache.getInstance().getNullable(MODEL);

        if (model == null || model == hiddenIn)
            return;

        AzBone rope = model.getBoneOrNull(ROPE_BONE);

        if (rope != null)
            rope.setHidden(true);

        wraps = model.getBoneOrNull(WRAPS_BONE);
        hiddenIn = model;
    }

    /**
     * Draws the planes of the fire around the foot of the post.
     *
     * @param poseStack pose stack at the foot of the post
     * @param buffer    buffer of the block atlas
     * @param size      eased size of the fire, 0 to 1
     */
    private static void drawFire(PoseStack poseStack, VertexConsumer buffer, float size) {
        TextureAtlasSprite first = ModelBakery.FIRE_0.sprite();
        TextureAtlasSprite second = ModelBakery.FIRE_1.sprite();
        float widthShare = LEAST_WIDTH + (1.0F - LEAST_WIDTH) * size;

        for (int i = 0; i < FLAMES.length; i++) {
            float[] flame = FLAMES[i];
            TextureAtlasSprite sprite = flame[SPRITE] == 0 ? first : second;
            float half = flame[WIDTH] * widthShare * PIXEL / 2.0F;
            float dx = FLAME_COS[i] * half;
            float dz = FLAME_SIN[i] * half;
            float cx = flame[X] * PIXEL;
            float cz = flame[Z] * PIXEL;
            float y0 = flame[BOTTOM] * PIXEL;
            float y1 = y0 + flame[HEIGHT] * size * PIXEL;
            float u0 = flame[MIRROR] == 0 ? sprite.getU0() : sprite.getU1();
            float u1 = flame[MIRROR] == 0 ? sprite.getU1() : sprite.getU0();
            PoseStack.Pose pose = poseStack.last();

            vertex(pose, buffer, cx - dx, y0, cz - dz, u0, sprite.getV1());
            vertex(pose, buffer, cx + dx, y0, cz + dz, u1, sprite.getV1());
            vertex(pose, buffer, cx + dx, y1, cz + dz, u1, sprite.getV0());
            vertex(pose, buffer, cx - dx, y1, cz - dz, u0, sprite.getV0());
            vertex(pose, buffer, cx - dx, y1, cz - dz, u0, sprite.getV0());
            vertex(pose, buffer, cx + dx, y1, cz + dz, u1, sprite.getV0());
            vertex(pose, buffer, cx + dx, y0, cz + dz, u1, sprite.getV1());
            vertex(pose, buffer, cx - dx, y0, cz - dz, u0, sprite.getV1());
        }
    }

    /**
     * Adds one fully lit corner of a flame, as vanilla draws the fire on a burning entity.
     *
     * @param pose   pose of the pose stack
     * @param buffer buffer of the block atlas
     * @param x      X in blocks
     * @param y      Y in blocks
     * @param z      Z in blocks
     * @param u      U of the atlas
     * @param v      V of the atlas
     */
    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_LIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
