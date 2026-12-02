package dev.artorias.obsidia.siege.client.render.entity.siege.base;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import mod.azure.azurelib.cache.object.GeoCube;
import mod.azure.azurelib.cache.object.GeoQuad;
import mod.azure.azurelib.cache.object.GeoVertex;
import mod.azure.azurelib.model.AzBakedModel;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.render.AzLayerRenderer;
import mod.azure.azurelib.render.AzRendererPipeline;
import mod.azure.azurelib.render.AzRendererPipelineContext;
import mod.azure.azurelib.render.entity.AzEntityModelRenderer;
import mod.azure.azurelib.render.entity.AzEntityRenderer;
import mod.azure.azurelib.render.entity.AzEntityRendererConfig;
import mod.azure.azurelib.render.entity.AzEntityRendererPipeline;
import mod.azure.azurelib.render.entity.AzEntityRendererPipelineContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * AzureLib renderer shared by all siege weapons: the model is animated by {@link SiegeWeaponAnimator}, turned to the
 * weapon's own yaw, flashes red when hurt, and has layers for the loaded ammo and the breaking cracks.
 *
 * @param <T> siege weapon entity class
 */
public class SiegeWeaponRenderer<T extends SiegeWeaponEntity> extends AzEntityRenderer<T> {
    /**
     * AzureLib renderer for a siege weapon with the model {@code geo/entity/<name>.geo.json} and the texture
     * {@code textures/entity/<name>.png}, the bones turned by the aim of its properties, {@link LoadedAmmoLayer} for
     * the loaded ammo and {@link BreakingCracksLayer} for breaking cracks.
     *
     * @param context         renderer provider context supplied by vanilla
     * @param properties      tuning of the weapon: its asset name and the bones turned by the aim
     * @param shadowRadius    radius of the entity shadow, in blocks
     * @param backFaceCulling whether to draw the model with back-face culling, for every closed model without
     *                        see-through texels: the back faces are then left out already on the CPU, and coplanar
     *                        opposite faces of zero-thickness planes, which AzureLib's default no-cull render type
     *                        draws both everywhere so they z-fight, are each drawn only from their own side
     * @param wheelBones      bones turned by the wheel angle while the weapon rolls
     */
    public SiegeWeaponRenderer(EntityRendererProvider.Context context, SiegeWeaponProperties properties, float shadowRadius,
                               boolean backFaceCulling, String... wheelBones) {
        this(context, properties, shadowRadius, backFaceCulling, () -> new SiegeWeaponAnimator<>(properties, wheelBones));
    }

    /**
     * AzureLib renderer for a siege weapon like {@link #SiegeWeaponRenderer(EntityRendererProvider.Context,
     * SiegeWeaponProperties, float, boolean, String...)}, animated by a subclass of {@link SiegeWeaponAnimator} that
     * also plays animations of the weapon's own state.
     *
     * @param context         renderer provider context supplied by vanilla
     * @param properties      tuning of the weapon: its asset name
     * @param shadowRadius    radius of the entity shadow, in blocks
     * @param backFaceCulling whether to draw the model with back-face culling, see the other constructor
     * @param animator        creates the animator of one weapon
     */
    public SiegeWeaponRenderer(EntityRendererProvider.Context context, SiegeWeaponProperties properties, float shadowRadius,
                               boolean backFaceCulling, Supplier<? extends SiegeWeaponAnimator<T>> animator) {
        this(context, properties, shadowRadius, backFaceCulling, animator, List.of(), List.of());
    }

    /**
     * AzureLib renderer for a siege weapon like {@link #SiegeWeaponRenderer(EntityRendererProvider.Context,
     * SiegeWeaponProperties, float, boolean, Supplier)}, whose ropes keep the density of their texture while they
     * move, see {@link ModelRenderer}.
     *
     * @param context         renderer provider context supplied by vanilla
     * @param properties      tuning of the weapon: its asset name
     * @param shadowRadius    radius of the entity shadow, in blocks
     * @param backFaceCulling whether to draw the model with back-face culling, see the first constructor
     * @param animator        creates the animator of one weapon
     * @param scaledRopes     ropes that animations shorten or stretch: their texture is cut or continued, not
     *                        squeezed or stretched
     * @param runningRopes    ropes whose texture runs along them while a drum turns
     */
    public SiegeWeaponRenderer(EntityRendererProvider.Context context, SiegeWeaponProperties properties, float shadowRadius,
                               boolean backFaceCulling, Supplier<? extends SiegeWeaponAnimator<T>> animator,
                               List<ScaledRope> scaledRopes, List<RunningRope> runningRopes) {
        super(config(properties, shadowRadius, backFaceCulling, animator, scaledRopes, runningRopes), context);
    }

    /**
     * Builds the renderer configuration of a weapon.
     *
     * @param <T>             siege weapon entity class
     * @param properties      tuning of the weapon
     * @param shadowRadius    radius of the entity shadow, in blocks
     * @param backFaceCulling whether to draw the model with the cutout render type with back-face culling
     * @param animator        creates the animator of one weapon
     * @param scaledRopes     ropes whose texture keeps its density when they are scaled
     * @param runningRopes    ropes whose texture runs along them while a drum turns
     * @return the configuration
     */
    private static <T extends SiegeWeaponEntity> AzEntityRendererConfig<T> config(SiegeWeaponProperties properties, float shadowRadius,
                                                                               boolean backFaceCulling,
                                                                               Supplier<? extends SiegeWeaponAnimator<T>> animator,
                                                                               List<ScaledRope> scaledRopes,
                                                                               List<RunningRope> runningRopes) {
        ResourceLocation model = ObsidiaSiege.REGISTRAR.id("geo/entity/" + properties.name() + ".geo.json");
        ResourceLocation texture = ObsidiaSiege.REGISTRAR.id("textures/entity/" + properties.name() + ".png");
        AzEntityRendererConfig.Builder<T> builder = AzEntityRendererConfig.<T>builder(model, texture)
                .setAnimatorProvider(animator::get)
                .setShadowRadius(shadowRadius)
                .setModelRenderer((pipeline, layers) -> new ModelRenderer<>((AzEntityRendererPipeline<T>) pipeline, layers,
                        backFaceCulling ? RenderType.entityCutout(texture) : null, scaledRopes, runningRopes))
                .setPipelineContext(PipelineContext::new)
                .addRenderLayer(new LoadedAmmoLayer<>())
                .addRenderLayer(new BreakingCracksLayer<>());

        if (backFaceCulling)
            builder.setRenderType(RenderType.entityCutout(texture));

        return builder.build();
    }

    /**
     * A rope that animations shorten or stretch by scaling its bone on one axis: its side faces keep the density of
     * their texture, which stays fixed at one point of the rope (the holding point) while the rope's length changes
     * around it; the rest of the texture is cut off or continued beyond the other end. A rope stretched above its
     * modelled length reads texture beyond the end of its side faces away from the holding point: the texture of
     * each such face continues there for the extra length of the longest stretch (texels outside the face's UV). The
     * rope bone holds only the rope, its cubes not turned within the bone.
     *
     * @param bone         name of the bone holding the rope
     * @param heldAtPivot  whether the texture is held at the bone's pivot (a rope fixed where it pivots, wound or
     *                     stretched at its other end); otherwise it is held at the end of the rope away from the
     *                     pivot (a rope running out over its pivot, like over a pulley)
     */
    public record ScaledRope(String bone, boolean heldAtPivot) {
    }

    /**
     * A rope wound onto or off a drum: while the drum turns, the texture of the rope's side faces runs along the rope
     * towards the drum or away from it, by the length of rope the drum winds. The texture of each side face must
     * repeat every {@code periodPixels} along the rope and continue for one more period beyond the drum end of the
     * face (texels outside the face's UV); the rope bone holds only the rope, its cubes not turned within the bone.
     *
     * @param bone            name of the bone holding the rope
     * @param drum            name of the drum bone, turning around X
     * @param pixelsPerRadian model pixels the rope runs towards the drum per radian of the drum's turn, the turn
     *                        counted like the X rotation of Blockbench's keyframes
     * @param periodPixels    length after which the texture of the rope repeats, in model pixels
     */
    public record RunningRope(String bone, String drum, float pixelsPerRadian, float periodPixels) {
    }

    /**
     * Model renderer of a weapon: AzureLib turns entities that are not living by their yaw of the current tick, so
     * the model would jump between ticks while the weapon turns; the weapon's yaw interpolated between ticks is used
     * instead, so the base turns smoothly to where it was placed.
     * <p>
     * A model drawn with back-face culling leaves out the faces turned away from the camera already on the CPU, so
     * about half of its vertices are neither transformed, written nor uploaded; the GPU would discard exactly these
     * faces anyway, so the picture stays the same. This is done only in a pass seen from the pose stack origin with a
     * perspective projection (the world pass: vanilla keeps the camera rotation in the model-view matrix and gives
     * entities a pose stack holding only their offset from the camera); any other pass (a shader shadow pass, a GUI)
     * draws every face as before.
     * <p>
     * The test is made in the space of each cube: the camera is placed into it once per cube, so a face is judged from
     * its own corners without transforming them. This needs a cube pose that only turns, moves and scales equally on
     * every axis; a cube squashed by a scaling animation or a scaled parent is tested with its corners placed instead.
     * The planes of a cube's faces (winding normal and offset) never change, so they are computed once and kept in one
     * flat array in the order the cubes are drawn, each slot remembering its cube: a slot whose cube differs (another
     * model after a resource reload, a hidden bone shifting the order) is simply computed again.
     * <p>
     * Ropes keep the density of their texture while they move; only texture coordinates of the corners of their side
     * faces change, no face is added, and the rope bones are found once per baked model and then recognised by
     * identity. A scaled rope ({@link ScaledRope}, a bone that an animation scales on one axis) neither squeezes nor
     * stretches its texture: the side faces show the part of it as long as the rope is now, measured from the
     * holding point, reading the texture continued beyond the face when the rope is longer than modelled. A running
     * rope ({@link RunningRope}) shifts the texture of its side faces towards its drum by the
     * length the drum has wound, modulo the period of the texture. The cubes of a rope bone must not be turned within
     * the bone.
     *
     * @param <T> siege weapon entity class
     */
    private static final class ModelRenderer<T extends SiegeWeaponEntity> extends AzEntityModelRenderer<T> {
        private static final float CAMERA_SHIFT_MARGIN = 0.25F;
        private static final float UNIFORM_SCALE_TOLERANCE = 1.0E-4F;
        private static final int CUBE_QUADS = 6;
        private static final int PLANE_FLOATS = 5;
        private static final int CUBE_PLANE_FLOATS = CUBE_QUADS * PLANE_FLOATS;
        private static final int INITIAL_CACHED_CUBES = 64;
        private static final float PIXELS_PER_BLOCK = (float) ModelUnits.PIXELS_PER_BLOCK;
        private static final int NO_ROPE = 0;
        private static final int SCALED_ROPE = 1;
        private static final int RUNNING_ROPE = 2;
        private static final AzBone[] NO_BONES = new AzBone[0];
        private static final int QUAD_CORNERS = 4;
        private static final float ROPE_END_TOLERANCE = 1.0E-5F;

        @Nullable
        private final RenderType culledType;
        private final List<ScaledRope> scaledRopes;
        private final List<RunningRope> runningRopes;
        private final Vector3f first = new Vector3f();
        private final Vector3f second = new Vector3f();
        private final Vector3f third = new Vector3f();
        private boolean cullBackFaces;
        private boolean cubeCameraReady;
        private boolean cubeUniform;
        private boolean cubeMirrored;
        private float cubeScaleSquared;
        private float cameraX;
        private float cameraY;
        private float cameraZ;
        private GeoCube[] planeCubes = new GeoCube[INITIAL_CACHED_CUBES];
        private float[] planes = new float[INITIAL_CACHED_CUBES * CUBE_PLANE_FLOATS];
        private final float[] quadPlane = new float[PLANE_FLOATS];
        private int cubeCount;
        @Nullable
        private GeoQuad[] cubeQuads;
        private int planeOffset;
        @Nullable
        private AzBakedModel ropesModel;
        private AzBone[] scaledRopeBones = NO_BONES;
        private boolean[] scaledRopesHeldAtPivot = new boolean[0];
        private AzBone[] runningRopeBones = NO_BONES;
        private AzBone[] runningRopeDrums = NO_BONES;
        private RunningRope[] runningRopeTuning = new RunningRope[0];
        private int ropeMode = NO_ROPE;
        private int ropeAxis;
        private float ropeFactor;
        private float ropeEnd;
        private boolean ropeHeldAtPivot;
        private final Vector3f ropeDrumPivot = new Vector3f();

        /**
         * Creates the model renderer.
         *
         * @param pipeline   render pipeline of the weapon renderer
         * @param layers     layer renderer of the pipeline
         * @param culledType render type with back-face culling the model is drawn with, or null for a model drawn
         *                   without culling, whose faces are all written
         * @param scaledRopes    ropes whose texture keeps its density when they are scaled
         * @param runningRopes   ropes whose texture runs along them while a drum turns
         */
        private ModelRenderer(AzEntityRendererPipeline<T> pipeline, AzLayerRenderer<UUID, T> layers, @Nullable RenderType culledType,
                              List<ScaledRope> scaledRopes, List<RunningRope> runningRopes) {
            super(pipeline, layers);
            this.culledType = culledType;
            this.scaledRopes = scaledRopes;
            this.runningRopes = runningRopes;
        }

        /**
         * Renders the model, leaving out its back faces when this pass culls them, see the class description. A pass
         * drawn with another render type (the breaking cracks, an invisible or glowing weapon) writes every face.
         *
         * @param context    render context of the weapon, its pose stack holding the weapon's place in the pass
         * @param isReRender whether a layer draws the model again
         */
        @Override
        public void render(AzRendererPipelineContext<UUID, T> context, boolean isReRender) {
            this.cullBackFaces = this.culledType != null && context.renderType() == this.culledType
                    && isSeenFromOrigin(context.poseStack().last().pose());
            this.cubeCount = 0;
            this.ropeMode = NO_ROPE;

            if (context.bakedModel() != this.ropesModel)
                findRopeBones(context.bakedModel());

            super.render(context, isReRender);
        }

        /**
         * Finds the rope bones and the drums of the running ropes in a baked model, once per model; ropes and drums
         * the model does not have are left out.
         *
         * @param model baked model of the weapon
         */
        private void findRopeBones(AzBakedModel model) {
            this.ropesModel = model;
            List<ScaledRope> scaled = this.scaledRopes.stream().filter(rope -> model.getBoneOrNull(rope.bone()) != null).toList();
            this.scaledRopeBones = scaled.stream().map(rope -> model.getBoneOrNull(rope.bone())).toArray(AzBone[]::new);
            this.scaledRopesHeldAtPivot = new boolean[scaled.size()];

            for (int i = 0; i < scaled.size(); i++) {
                this.scaledRopesHeldAtPivot[i] = scaled.get(i).heldAtPivot();
            }

            List<RunningRope> found = this.runningRopes.stream()
                    .filter(rope -> model.getBoneOrNull(rope.bone()) != null && model.getBoneOrNull(rope.drum()) != null).toList();
            this.runningRopeTuning = found.toArray(RunningRope[]::new);
            this.runningRopeBones = found.stream().map(rope -> model.getBoneOrNull(rope.bone())).toArray(AzBone[]::new);
            this.runningRopeDrums = found.stream().map(rope -> model.getBoneOrNull(rope.drum())).toArray(AzBone[]::new);
        }

        /**
         * Tells whether a pass looks from the pose stack origin: the pose holds only a translation (vanilla's world
         * pass) and the projection is a perspective one.
         *
         * @param pose pose of the entity before its own transforms
         * @return whether the camera sits at the origin of the pose stack
         */
        private static boolean isSeenFromOrigin(Matrix4f pose) {
            if ((pose.properties() & Matrix4fc.PROPERTY_TRANSLATION) == 0)
                return false;

            Matrix4f projection = RenderSystem.getProjectionMatrix();

            return projection.m03() != 0.0F || projection.m13() != 0.0F || projection.m23() != 0.0F;
        }

        /**
         * Prepares the texture of a rope bone before AzureLib draws its cubes, see the class description; draws
         * nothing itself. AzureLib calls this for every bone right before its cubes (it calls the base drawing of the
         * cubes directly, so that cannot be overridden).
         *
         * @param poseStack     pose stack of the bone, unused
         * @param bone          bone whose cubes are drawn next
         * @param bufferSource  buffer source of the pass, unused
         * @param buffer        vertex consumer of the pass, unused
         * @param partialTick   fraction of the current tick, unused
         * @param packedLight   packed light of the weapon, unused
         * @param packedOverlay packed overlay of the weapon, unused
         * @param red           red tint of the weapon, unused
         * @param green         green tint of the weapon, unused
         * @param blue          blue tint of the weapon, unused
         * @param alpha         opacity of the weapon, unused
         * @return false, AzureLib draws the cubes of the bone
         */
        @Override
        public boolean boneRenderOverride(PoseStack poseStack, AzBone bone, MultiBufferSource bufferSource, VertexConsumer buffer,
                                          float partialTick, int packedLight, int packedOverlay, float red, float green,
                                          float blue, float alpha) {
            this.ropeMode = NO_ROPE;

            for (int i = 0; i < this.scaledRopeBones.length; i++) {
                if (this.scaledRopeBones[i] == bone) {
                    prepareScaledRope(bone, this.scaledRopesHeldAtPivot[i]);
                    return false;
                }
            }

            for (int i = 0; i < this.runningRopeBones.length; i++) {
                if (this.runningRopeBones[i] == bone) {
                    prepareRunningRope(this.runningRopeTuning[i], this.runningRopeDrums[i]);
                    return false;
                }
            }

            return false;
        }

        /**
         * Prepares keeping the texture density of a scaled rope: the rope axis is the one whose scale differs most
         * from 1; a rope not scaled is drawn as usual.
         *
         * @param bone        rope bone
         * @param heldAtPivot whether the texture is held at the bone's pivot rather than at the far end of the rope
         */
        private void prepareScaledRope(AzBone bone, boolean heldAtPivot) {
            float scaleX = bone.getScaleX(), scaleY = bone.getScaleY(), scaleZ = bone.getScaleZ();
            float offX = Math.abs(scaleX - 1.0F), offY = Math.abs(scaleY - 1.0F), offZ = Math.abs(scaleZ - 1.0F);

            if (offX == 0.0F && offY == 0.0F && offZ == 0.0F)
                return;

            this.ropeMode = SCALED_ROPE;
            this.ropeHeldAtPivot = heldAtPivot;

            if (offX >= offY && offX >= offZ) {
                this.ropeAxis = 0;
                this.ropeFactor = scaleX;
                this.ropeEnd = bone.getPivotX() / PIXELS_PER_BLOCK;
            } else if (offY >= offZ) {
                this.ropeAxis = 1;
                this.ropeFactor = scaleY;
                this.ropeEnd = bone.getPivotY() / PIXELS_PER_BLOCK;
            } else {
                this.ropeAxis = 2;
                this.ropeFactor = scaleZ;
                this.ropeEnd = bone.getPivotZ() / PIXELS_PER_BLOCK;
            }
        }

        /**
         * Prepares shifting the texture of a running rope: the length wound by the drum's turn from its rest pose,
         * modulo the period of the texture, gives how far the texture is shifted towards the drum. AzureLib keeps
         * the X rotation of a bone with the opposite sign of Blockbench's keyframes. The rope axis and the drum end
         * are taken per cube in {@link #renderCube}.
         *
         * @param rope tuning of the rope
         * @param drum drum bone
         */
        private void prepareRunningRope(RunningRope rope, AzBone drum) {
            float wound = (drum.getInitialAzSnapshot().getRotX() - drum.getRotX()) * rope.pixelsPerRadian();
            float period = rope.periodPixels();
            float phase = wound % period;

            if (phase < 0.0F)
                phase += period;

            this.ropeMode = RUNNING_ROPE;
            this.ropeFactor = phase == 0.0F ? 0.0F : period - phase;
            this.ropeDrumPivot.set(drum.getPivotX(), drum.getPivotY(), drum.getPivotZ()).div(PIXELS_PER_BLOCK);
        }

        /**
         * Renders the child bones of a bone, ending the texture handling of a rope bone first, so neither the children
         * nor anything drawn after the bone is affected.
         *
         * @param context    render context of the weapon
         * @param bone       bone whose children are drawn
         * @param isReRender whether a layer draws the model again
         */
        @Override
        protected void renderChildBones(AzRendererPipelineContext<UUID, T> context, AzBone bone, boolean isReRender) {
            this.ropeMode = NO_ROPE;
            super.renderChildBones(context, bone, isReRender);
        }

        /**
         * Renders a cube; in a pass that culls back faces the planes of its faces are taken from the cache, and the
         * camera is placed into the space of the cube when its first quad is tested. A cube of a running rope takes
         * its longest side as the rope axis and the drum pivot on that axis as the drum end.
         *
         * @param context render context of the weapon
         * @param cube    cube of a bone
         */
        @Override
        protected void renderCube(AzRendererPipelineContext<UUID, T> context, GeoCube cube) {
            this.cubeCameraReady = false;

            if (this.ropeMode == RUNNING_ROPE) {
                double x = cube.size().x, y = cube.size().y, z = cube.size().z;
                this.ropeAxis = x >= y && x >= z ? 0 : y >= z ? 1 : 2;
                this.ropeEnd = this.ropeDrumPivot.get(this.ropeAxis);
            }

            if (this.cullBackFaces)
                findCubePlanes(cube);

            super.renderCube(context, cube);
        }

        /**
         * Points the quad tests at the cached planes of a cube, the next one drawn in this pass, computing them first
         * when its slot held another cube. A cube with more quads than a slot holds gets no slot; its planes are
         * computed for every quad.
         *
         * @param cube cube about to be drawn
         */
        private void findCubePlanes(GeoCube cube) {
            GeoQuad[] quads = cube.quads();

            if (quads.length > CUBE_QUADS) {
                this.cubeQuads = null;
                return;
            }

            int index = this.cubeCount++;

            if (index == this.planeCubes.length) {
                this.planeCubes = Arrays.copyOf(this.planeCubes, index * 2);
                this.planes = Arrays.copyOf(this.planes, index * 2 * CUBE_PLANE_FLOATS);
            }

            int offset = index * CUBE_PLANE_FLOATS;

            if (this.planeCubes[index] != cube) {
                this.planeCubes[index] = cube;

                for (int i = 0; i < quads.length; i++) {
                    if (quads[i] != null)
                        writePlane(quads[i], this.planes, offset + i * PLANE_FLOATS);
                }
            }

            this.cubeQuads = quads;
            this.planeOffset = offset;
        }

        /**
         * Writes the plane of a quad in the space of its cube: the winding normal of its first three corners, the
         * normal's dot product with the first corner, and the squared length of the normal times the squared camera
         * shift margin.
         *
         * @param quad   quad of a cube
         * @param out    array the five values are written to
         * @param offset index of the first value
         */
        private static void writePlane(GeoQuad quad, float[] out, int offset) {
            GeoVertex[] vertices = quad.vertices();
            Vector3f a = vertices[0].position();
            Vector3f b = vertices[1].position();
            Vector3f c = vertices[2].position();
            float bx = b.x - a.x, by = b.y - a.y, bz = b.z - a.z;
            float cx = c.x - a.x, cy = c.y - a.y, cz = c.z - a.z;
            float nx = by * cz - bz * cy, ny = bz * cx - bx * cz, nz = bx * cy - by * cx;

            out[offset] = nx;
            out[offset + 1] = ny;
            out[offset + 2] = nz;
            out[offset + 3] = nx * a.x + ny * a.y + nz * a.z;
            out[offset + 4] = CAMERA_SHIFT_MARGIN * CAMERA_SHIFT_MARGIN * (nx * nx + ny * ny + nz * nz);
        }

        /**
         * Writes a quad unless it is turned away from the camera in a pass that culls back faces.
         *
         * @param context   render context of the weapon
         * @param quad      quad of a cube
         * @param poseState pose of the cube
         * @param normal    normal of the quad in the pose
         */
        @Override
        protected void createVerticesOfQuad(AzRendererPipelineContext<UUID, T> context, GeoQuad quad, Matrix4f poseState, Vector3f normal) {
            if (this.cullBackFaces) {
                if (!this.cubeCameraReady)
                    placeCameraInCube(poseState);

                if (this.cubeUniform ? facesAwayInCube(quad) : facesAway(quad, poseState))
                    return;
            }

            if (this.ropeMode != NO_ROPE && context.getTextureOverride() == null && writeRopeQuad(context, quad, poseState, normal))
                return;

            super.createVerticesOfQuad(context, quad, poseState, normal);
        }

        /**
         * Writes a side face of a rope with its texture coordinates moved, see the class description. Each corner is
         * paired with its neighbour at the other end of the rope. A scaled rope gives each corner the texture
         * coordinates its own place would have if the texture were scaled by the rope's scale around the holding
         * point: the texture coordinates of the holding point (found between the corner and its pair) plus the
         * corner's own distance from them times the scale, so a corner at the holding point keeps its own. A running
         * rope moves every corner towards the drum end by the shift over
         * the face's length, reading the texture continued beyond that end.
         *
         * @param context   render context of the weapon
         * @param quad      quad of a rope cube
         * @param poseState pose of the cube
         * @param normal    normal of the quad in the pose
         * @return whether the quad was written; an end face of the rope, whose corners all lie at one end, is not
         */
        private boolean writeRopeQuad(AzRendererPipelineContext<UUID, T> context, GeoQuad quad, Matrix4f poseState, Vector3f normal) {
            GeoVertex[] vertices = quad.vertices();

            if (vertices.length != QUAD_CORNERS)
                return false;

            int axis = this.ropeAxis;
            float min = vertices[0].position().get(axis), max = min;

            for (int i = 1; i < QUAD_CORNERS; i++) {
                float along = vertices[i].position().get(axis);
                min = Math.min(min, along);
                max = Math.max(max, along);
            }

            if (max - min < ROPE_END_TOLERANCE)
                return false;

            float far = Math.abs(max - this.ropeEnd) >= Math.abs(min - this.ropeEnd) ? max : min;
            boolean scaled = this.ropeMode == SCALED_ROPE;
            float hold = this.ropeHeldAtPivot ? this.ropeEnd : far;
            float factor = scaled ? 1.0F - this.ropeFactor : this.ropeFactor / ((max - min) * PIXELS_PER_BLOCK);
            VertexConsumer buffer = context.vertexConsumer();
            float red = context.red();
            float green = context.green();
            float blue = context.blue();
            float alpha = context.alpha();
            int overlay = context.packedOverlay();
            int light = context.packedLight();

            for (int i = 0; i < QUAD_CORNERS; i++) {
                GeoVertex vertex = vertices[i];
                float along = vertex.position().get(axis);
                GeoVertex next = vertices[(i + 1) % QUAD_CORNERS];
                GeoVertex pair = Math.abs(next.position().get(axis) - along) >= ROPE_END_TOLERANCE
                        ? next : vertices[(i + QUAD_CORNERS - 1) % QUAD_CORNERS];
                float u = vertex.texU(), v = vertex.texV();

                if (scaled) {
                    float towardsHold = factor * (hold - along) / (pair.position().get(axis) - along);
                    u += (pair.texU() - u) * towardsHold;
                    v += (pair.texV() - v) * towardsHold;
                } else {
                    boolean atFar = Math.abs(along - far) < ROPE_END_TOLERANCE;
                    float sign = atFar ? -1.0F : 1.0F;
                    u += (u - pair.texU()) * sign * factor;
                    v += (v - pair.texV()) * sign * factor;
                }

                Vector3f position = poseState.transformPosition(vertex.position(), this.first);
                buffer.vertex(position.x, position.y, position.z, red, green, blue, alpha, u, v, overlay, light, normal.x, normal.y,
                        normal.z);
            }

            return true;
        }

        /**
         * Places the camera at the pose stack origin into the space of a cube, when the cube pose turns and scales
         * equally on every axis: the columns of its linear part are then equally long and at right angles, so its
         * inverse is the transpose divided by the squared scale.
         *
         * @param pose pose of the cube
         */
        private void placeCameraInCube(Matrix4f pose) {
            this.cubeCameraReady = true;

            float ax = pose.m00(), ay = pose.m01(), az = pose.m02();
            float bx = pose.m10(), by = pose.m11(), bz = pose.m12();
            float cx = pose.m20(), cy = pose.m21(), cz = pose.m22();
            float scaleSquared = ax * ax + ay * ay + az * az;
            float tolerance = scaleSquared * UNIFORM_SCALE_TOLERANCE;

            this.cubeUniform = scaleSquared > 0.0F
                    && Math.abs(bx * bx + by * by + bz * bz - scaleSquared) <= tolerance
                    && Math.abs(cx * cx + cy * cy + cz * cz - scaleSquared) <= tolerance
                    && Math.abs(ax * bx + ay * by + az * bz) <= tolerance
                    && Math.abs(ax * cx + ay * cy + az * cz) <= tolerance
                    && Math.abs(bx * cx + by * cy + bz * cz) <= tolerance;

            if (!this.cubeUniform)
                return;

            float tx = pose.m30(), ty = pose.m31(), tz = pose.m32();

            this.cubeScaleSquared = scaleSquared;
            this.cubeMirrored = ax * (by * cz - bz * cy) + ay * (bz * cx - bx * cz) + az * (bx * cy - by * cx) < 0.0F;
            this.cameraX = -(ax * tx + ay * ty + az * tz) / scaleSquared;
            this.cameraY = -(bx * tx + by * ty + bz * tz) / scaleSquared;
            this.cameraZ = -(cx * tx + cy * ty + cz * tz) / scaleSquared;
        }

        /**
         * Tells the same as {@link #facesAway} from the plane of the quad in the space of its cube (cached, see
         * {@link #findCubePlanes}) and the camera placed into the cube by {@link #placeCameraInCube}: the pose scales
         * every distance along the winding normal by the scale and the normal's length by the squared scale, and a
         * mirroring pose reverses the winding.
         *
         * @param quad quad of the cube
         * @return whether the GPU would discard the quad as a back face from anywhere near the origin
         */
        private boolean facesAwayInCube(GeoQuad quad) {
            float[] plane = this.planes;
            int offset = -1;
            GeoQuad[] quads = this.cubeQuads;

            if (quads != null) {
                for (int i = 0; i < quads.length; i++) {
                    if (quads[i] == quad) {
                        offset = this.planeOffset + i * PLANE_FLOATS;
                        break;
                    }
                }
            }

            if (offset < 0) {
                plane = this.quadPlane;
                offset = 0;
                writePlane(quad, plane, 0);
            }

            float distance = plane[offset + 3]
                    - (plane[offset] * this.cameraX + plane[offset + 1] * this.cameraY + plane[offset + 2] * this.cameraZ);

            if (this.cubeMirrored)
                distance = -distance;

            return distance > 0.0F && distance * distance * this.cubeScaleSquared > plane[offset + 4];
        }

        /**
         * Tells whether a quad is turned away from the camera at the origin, like the GPU decides it: by the winding of
         * its first three placed corners, not by its stored normal, which AzureLib flips for flat cubes. The quad must
         * face away by more than {@value #CAMERA_SHIFT_MARGIN} blocks: view bobbing moves the real eye a little off
         * the origin, and a face seen almost edge-on from there must still be written.
         *
         * @param quad      quad of a cube
         * @param poseState pose of the cube
         * @return whether the GPU would discard the quad as a back face from anywhere near the origin
         */
        private boolean facesAway(GeoQuad quad, Matrix4f poseState) {
            GeoVertex[] vertices = quad.vertices();
            Vector3f a = poseState.transformPosition(vertices[0].position(), this.first);
            Vector3f b = poseState.transformPosition(vertices[1].position(), this.second).sub(a);
            Vector3f c = poseState.transformPosition(vertices[2].position(), this.third).sub(a);
            Vector3f normalOfWinding = b.cross(c);
            float distance = normalOfWinding.dot(a);

            return distance > 0.0F && distance * distance > CAMERA_SHIFT_MARGIN * CAMERA_SHIFT_MARGIN * normalOfWinding.lengthSquared();
        }

        /**
         * Turns the model by the weapon's yaw interpolated between ticks.
         *
         * @param weapon      weapon being rendered
         * @param poseStack   pose stack the rotation is applied to
         * @param ageInTicks  entity age in ticks, passed through
         * @param rotationYaw yaw computed by AzureLib, ignored
         * @param partialTick fraction of the current tick, used to interpolate the yaw
         * @param nativeScale model scale, passed through
         */
        @Override
        protected void applyRotations(T weapon, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
            super.applyRotations(weapon, poseStack, ageInTicks, weapon.getViewYRot(partialTick), partialTick, nativeScale);
        }
    }

    /**
     * Pipeline context of a weapon: AzureLib only tints living entities red when hurt. The weapon flashes red after
     * taking damage like a mob, except for its own gunner, who sees the weapon's hearts instead; other players always
     * see the flash. A dying weapon is red for everyone until it vanishes.
     *
     * @param <T> siege weapon entity class
     */
    private static final class PipelineContext<T extends SiegeWeaponEntity> extends AzEntityRendererPipelineContext<T> {
        /**
         * Creates the context.
         *
         * @param pipeline render pipeline of the weapon renderer
         */
        private PipelineContext(AzRendererPipeline<UUID, T> pipeline) {
            super(pipeline);
        }

        /**
         * Returns the overlay of the weapon.
         *
         * @param weapon      weapon being rendered
         * @param u           overlay u coordinate supplied by AzureLib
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
}
