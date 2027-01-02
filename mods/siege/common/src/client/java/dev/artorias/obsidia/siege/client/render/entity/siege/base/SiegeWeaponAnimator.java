package dev.artorias.obsidia.siege.client.render.entity.siege.base;

import dev.artorias.obsidia.core.client.animation.AnimationControllers;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequence;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequenceBuilder;
import mod.azure.azurelib.common.animation.impl.AzEntityAnimator;
import mod.azure.azurelib.common.animation.play_behavior.AzPlayBehaviors;
import mod.azure.azurelib.common.animation.primitive.AzBakedAnimation;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * AzureLib animator of one siege weapon: plays its reload and fire animations from synced state and aims the yaw and
 * pitch bones and turns the wheels every frame. Everything is driven by the client from what the server already syncs,
 * so the server sends no animation commands.
 * <ul>
 *     <li>{@link SiegeWeaponEntity#STATE_UNLOADED}: no animation; the bones ease back to rest.</li>
 *     <li>{@link SiegeWeaponEntity#STATE_RELOADING}: the reload animation, holding its last frame. The animation is
 *     {@link SiegeWeaponProperties#reloadTicks()} long and is stretched to last {@link SiegeWeaponEntity#getReloadTicks()}.
 *     Its time is the drawing counted by the client ({@link SiegeWeaponEntity#getReloadAnimationTicks}), so it freezes on
 *     its current frame while drawing is paused ({@link SiegeWeaponEntity#isDrawingPaused()}), continues from it
 *     afterwards and starts from the middle on a client that sees drawing from its middle.</li>
 *     <li>{@link SiegeWeaponEntity#STATE_LOADED}: the last frame of the reload animation.</li>
 *     <li>Firing: from the fire event of a shot until drawing starts again ({@link SiegeWeaponEntity#showsFireAnimation()})
 *     the fire animation plays once and holds its last frame, the released pose.</li>
 * </ul>
 * A weapon whose model has no reload animation (the cannon) is only aimed.
 *
 * @param <T> siege weapon entity class
 */
public class SiegeWeaponAnimator<T extends SiegeWeaponEntity> extends AzEntityAnimator<T> {
    /**
     * Default bone turned around X by the wheel angle of a weapon that rolls; models without it have no wheels.
     */
    public static final String WHEELS_BONE = "wheels";

    private static final String CONTROLLER = "main";
    private static final int NONE = 0;
    private static final int RELOAD = 1;
    private static final int FIRE = 2;

    private final ResourceLocation animations;
    private final String reloadName;
    private final AzAnimationSequence reloadSequence;
    private final AzAnimationSequence fireSequence;
    private final String yawBone;
    @Nullable
    private final String pitchBone;
    private final String[] wheelBones;
    @Nullable
    private AzAnimationController<T> controller;
    @Nullable
    private Boolean animated;
    private int playing = NONE;
    private int shotsSeen;
    @Nullable
    private AzBakedModel bonesModel;
    @Nullable
    private AzBone cachedYawBone;
    @Nullable
    private AzBone cachedPitchBone;
    private AzBone[] cachedWheelBones = new AzBone[0];

    /**
     * Creates the animator of one weapon. The animations are {@code animation.<name>.reload} and
     * {@code animation.<name>.fire} in {@code animations/entity/<name>.animation.json}.
     *
     * @param properties tuning of the weapon: its asset name and the bones turned by the aim
     * @param wheelBones bones turned around X by the wheel angle, e.g. {@value #WHEELS_BONE}; bones missing from the
     *                   model are skipped
     */
    public SiegeWeaponAnimator(SiegeWeaponProperties properties, String... wheelBones) {
        String name = properties.name();

        this.animations = ObsidiaSiege.REGISTRAR.id("animations/entity/" + name + ".animation.json");
        this.reloadName = "animation." + name + ".reload";
        this.reloadSequence = new AzAnimationSequenceBuilder()
                .queue(this.reloadName, stage -> stage.withPlayBehavior(AzPlayBehaviors.HOLD_ON_LAST_FRAME))
                .build();
        this.fireSequence = new AzAnimationSequenceBuilder()
                .queue("animation." + name + ".fire", stage -> stage.withPlayBehavior(AzPlayBehaviors.HOLD_ON_LAST_FRAME))
                .build();
        this.yawBone = properties.yawBone();
        this.pitchBone = properties.pitchBone();
        this.wheelBones = wheelBones;
        addUpdateHook(this::updateAnimation);
    }

    /**
     * Adds the single controller both animations play on, without transitions between them.
     *
     * @param controllers container the controller is added to
     */
    @Override
    public void registerControllers(AzAnimationControllerContainer<T> controllers) {
        this.controller = AzAnimationController.builder(this, CONTROLLER).setTransitionLength(0).build();
        controllers.add(this.controller);
    }

    /**
     * Returns the controller every animation of the weapon plays on, for subclasses that play animations of their own
     * state on it.
     *
     * @return the controller, or null before the controllers are registered
     */
    @Nullable
    protected AzAnimationController<T> getController() {
        return this.controller;
    }

    /**
     * Returns the animation file of the weapon.
     *
     * @param weapon weapon being animated, unused
     * @return {@code animations/entity/<name>.animation.json} in the mod namespace
     */
    @Override
    public @NotNull ResourceLocation getAnimationLocation(T weapon) {
        return this.animations;
    }

    /**
     * Picks the animation for the synced state every frame before the controller updates, see the class description,
     * and sets the reload animation to the drawing counted by the client.
     *
     * @param weapon      weapon being animated
     * @param partialTick fraction of the current tick
     */
    private void updateAnimation(T weapon, float partialTick) {
        if (this.controller == null || !isAnimated(weapon))
            return;

        byte state = weapon.getState();
        int wanted = weapon.showsFireAnimation() ? FIRE
                : state == SiegeWeaponEntity.STATE_RELOADING || state == SiegeWeaponEntity.STATE_LOADED ? RELOAD : NONE;

        if (wanted == FIRE && (this.playing != FIRE || weapon.getClientShots() != this.shotsSeen))
            AnimationControllers.start(this.controller, this.fireSequence);
        else if (wanted == RELOAD && this.playing != RELOAD)
            AnimationControllers.start(this.controller, this.reloadSequence);
        else if (wanted == NONE && this.playing != NONE)
            AnimationControllers.stop(this.controller);

        this.playing = wanted;
        this.shotsSeen = weapon.getClientShots();

        if (wanted != RELOAD || this.controller.currentAnimation() == null)
            return;

        double length = this.controller.currentAnimation().animation().length();
        double drawn = weapon.getReloadAnimationTicks(partialTick);
        double tick = drawn < 0.0 ? length : drawn * weapon.getProperties().reloadTicks() / weapon.getReloadTicks();

        AnimationControllers.seek(this.controller, Math.min(tick, length));
    }

    /**
     * Tells whether the weapon's model has animations, checked once.
     *
     * @param weapon weapon being animated
     * @return whether the animation file holds the reload animation
     */
    private boolean isAnimated(T weapon) {
        if (this.animated == null) {
            AzBakedAnimation reload = getAnimation(weapon, this.reloadName);

            this.animated = reload != null;
        }

        return this.animated;
    }

    /**
     * Aims the weapon every frame: the yaw bone rotates around Y to the turret yaw relative to the base and the pitch
     * bone tilts around X to the body pitch. The aim is added to the rotation the bones have in the model, so a pitch
     * bone tilted back against a tilted parent (the cannon barrel on its carriage) stays level at zero pitch.
     * While a gunner rides a weapon that follows the view instantly, the gunner's interpolated rotation is used, so the
     * turret moves smoothly with every frame; a weapon turning at a limited speed uses its own aim interpolated between
     * ticks ({@link SiegeWeaponEntity#getTurretYaw(float)}); without a gunner, and until the view of a new one has
     * arrived ({@link SiegeWeaponEntity#isFollowingView()}), the last synced aim is kept.
     * Angles are negated because the bones face -Z. A model without a pitch bone does not tilt. The wheel bones the
     * model has turn by the wheel angle interpolated between ticks ({@link SiegeWeaponEntity#getWheelAngle(float)}),
     * their tops moving forward while the weapon rolls forward.
     *
     * @param weapon      weapon being animated
     * @param partialTick fraction of the current tick
     */
    @Override
    public void setCustomAnimations(T weapon, float partialTick) {
        findBones(context().boneCache().getBakedModel());

        SiegeWeaponProperties properties = weapon.getProperties();
        Entity gunner = weapon.getGunner();
        boolean followsView = gunner != null && weapon.isFollowingView();
        float turretYaw = followsView && properties.yawSpeed() <= 0.0F
                ? Mth.wrapDegrees(gunner.getViewYRot(partialTick) + weapon.getYawOffset() - weapon.getViewYRot(partialTick))
                : weapon.getTurretYaw(partialTick);
        float bodyPitch = followsView && properties.pitchSpeed() <= 0.0F
                ? weapon.clampPitch(gunner.getViewXRot(partialTick) + weapon.getPitchOffset())
                : weapon.getBodyPitch(partialTick);

        if (this.cachedYawBone != null)
            this.cachedYawBone.setRotY(this.cachedYawBone.getInitialAzSnapshot().getRotY() - turretYaw * Mth.DEG_TO_RAD);

        if (this.cachedPitchBone != null)
            this.cachedPitchBone.setRotX(this.cachedPitchBone.getInitialAzSnapshot().getRotX() - bodyPitch * Mth.DEG_TO_RAD);

        if (this.cachedWheelBones.length == 0)
            return;

        float wheelAngle = weapon.getWheelAngle(partialTick);

        for (AzBone wheel : this.cachedWheelBones) {
            wheel.setRotX(wheel.getInitialAzSnapshot().getRotX() - wheelAngle);
        }
    }

    /**
     * Looks the aimed and the wheel bones up by name only when the weapon's model changed (its first frame, a resource
     * reload), instead of every frame.
     *
     * @param model model of this weapon the bones belong to
     */
    private void findBones(AzBakedModel model) {
        if (model == this.bonesModel)
            return;

        this.bonesModel = model;
        this.cachedYawBone = model.getBoneOrNull(this.yawBone);
        this.cachedPitchBone = this.pitchBone != null ? model.getBoneOrNull(this.pitchBone) : null;

        int count = 0;
        AzBone[] found = new AzBone[this.wheelBones.length];

        for (String name : this.wheelBones) {
            AzBone wheel = model.getBoneOrNull(name);

            if (wheel != null)
                found[count++] = wheel;
        }

        this.cachedWheelBones = Arrays.copyOf(found, count);
    }
}
