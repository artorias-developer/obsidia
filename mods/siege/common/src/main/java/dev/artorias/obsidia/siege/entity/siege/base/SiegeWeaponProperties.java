package dev.artorias.obsidia.siege.entity.siege.base;

import dev.artorias.obsidia.core.api.ModelUnits;
import net.minecraft.SharedConstants;
import dev.artorias.obsidia.siege.config.base.ArmedWeaponConfig;
import dev.artorias.obsidia.siege.config.base.RollingWeaponConfig;
import dev.artorias.obsidia.siege.config.base.SiegeWeaponConfig;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Immutable tuning of a {@link SiegeWeaponEntity}: timings, aim limits and turning speed, throwing angle, rolling speed, recoil, gunner seat and ammo seat,
 * aim pivots, ammo slot position, accepted ammo, health, break hardness and the bones turned by the aim. Created with {@link #builder(String)}.
 *
 * @param name               asset name; animations are looked up as {@code animation.<name>.reload} and {@code animation.<name>.fire}
 * @param ammoTag            item tag of the accepted ammo, see {@link SiegeWeaponEntity#isAmmo}; null for a weapon that
 *                           takes no ammo and strikes instead of shooting, see {@link SiegeWeaponEntity#strike}
 * @param reloadTicks        length of the reload, should match the reload animation; the default of
 *                           {@link ArmedWeaponConfig#reloadSeconds}, the animation is played faster or slower to last
 *                           the configured time
 * @param fireTicks          how long the weapon stays in the firing state, should match the fire animation
 * @param launchTicks        tick of the firing state at which the projectile leaves, i.e. when the fire animation releases it,
 *                           or at which a weapon without ammo strikes
 * @param minPitch           highest aim in degrees (negative is up)
 * @param maxPitch           lowest aim in degrees
 * @param seatDistance       how far behind the turret pivot the gunner stands, in blocks
 * @param seatHeight         gunner attachment height above the weapon's feet, in blocks
 * @param seatRight          how far to the right of the turret axis the gunner stands, relative to the seat yaw, in
 *                           blocks; negative is to the left
 * @param cameraOffset       offset of the gunner's first-person camera from the gunner's eyes, in blocks, relative to
 *                           the seat yaw: x to the right, y up, z forward; lets the gunner stand elsewhere than the
 *                           view
 * @param cameraFollowsPitch whether the gunner's first-person camera turns around the pitch pivot together with the
 *                           weapon body, keeping the same place relative to the ammo slot at every pitch
 * @param yawSpeed           highest turning speed around the vertical axis in degrees per tick; 0 or less turns
 *                           instantly to the gunner's view
 * @param pitchSpeed         highest tilting speed in degrees per tick; 0 or less tilts instantly to the gunner's view
 * @param lobAngle           for a throwing weapon, the fixed elevation in degrees above the horizon the projectile
 *                           leaves at; the weapon then throws at the point under the crosshair instead of tilting,
 *                           see {@link SiegeWeaponEntity#getThrowTarget}; 0 or less for a weapon aimed with its body
 *                           pitch
 * @param rollSpeed          default speed the gunner rolls the weapon at with the movement keys, in blocks per tick;
 *                           0 or less keeps the weapon in place
 * @param wheelRadius        radius of the wheels turned while the weapon rolls, in blocks; 0 or less for no wheels
 * @param recoilDistance     how far every shot pushes the weapon back along its aim, in blocks; 0 or less for no recoil
 * @param recoilTicks        how many ticks the recoil lasts, slowing down to the end
 * @param yawPivotBack       distance of the yaw bone pivot behind the weapon's origin, in blocks
 * @param pitchPivotHeight   height of the pitch bone pivot above the weapon's feet, in blocks
 * @param pitchPivotBack     distance of the pitch bone pivot behind the yaw bone pivot at rest, in blocks
 * @param ammoSlotForward    distance of the {@code projectile_slot} bone pivot in front of the pitch pivot, in blocks
 * @param ammoSlotUp         height of the {@code projectile_slot} bone pivot above the pitch pivot, in blocks
 * @param maxHealth          health points; 2 points are one heart in the HUD, 20 points are one row; the default of
 *                           {@link SiegeWeaponConfig#maxHealth}
 * @param ammoSeat           whether a second player can sit on the {@code projectile_slot} in place of the ammo and be
 *                           launched by the next shot, see {@link SiegeWeaponEntity#SEAT_AMMO}
 * @param breakHardness      block-like hardness for breaking by holding the attack key while nobody rides the weapon
 *                           (oak planks are 2); the default of {@link SiegeWeaponConfig#breakHardness}
 * @param yawBone            bone of the model turned around Y by the turret yaw
 * @param pitchBone          bone of the model tilted around X by the body pitch, or null for a model that does not
 *                           tilt (a throwing weapon)
 * @param armed              whether the weapon reloads and fires; an unarmed one (the mantlet) is only rolled and
 *                           turned by its gunner: the reload and fire keys do nothing and the crosshair stays vanilla
 */
public record SiegeWeaponProperties(
        String name,
        @Nullable TagKey<Item> ammoTag,
        int reloadTicks,
        int fireTicks,
        int launchTicks,
        float minPitch,
        float maxPitch,
        float yawSpeed,
        float pitchSpeed,
        float lobAngle,
        float rollSpeed,
        double wheelRadius,
        double recoilDistance,
        int recoilTicks,
        double seatDistance,
        double seatHeight,
        double seatRight,
        Vec3 cameraOffset,
        boolean cameraFollowsPitch,
        double yawPivotBack,
        double pitchPivotHeight,
        double pitchPivotBack,
        double ammoSlotForward,
        double ammoSlotUp,
        float maxHealth,
        boolean ammoSeat,
        float breakHardness,
        String yawBone,
        @Nullable String pitchBone,
        boolean armed
) {
    /**
     * Creates the tuning of a {@link SiegeWeaponEntity}; the components are described on the record.
     */
    public SiegeWeaponProperties {
    }

    /**
     * Tells whether the weapon takes ammo.
     *
     * @return whether it has an ammo tag; without one it strikes instead of shooting, see
     *         {@link SiegeWeaponEntity#strike}
     */
    public boolean usesAmmo() {
        return this.ammoTag != null;
    }

    /**
     * Starts building the properties of a weapon.
     *
     * @param name asset name of the weapon
     * @return a builder with defaults suitable for a medium sized weapon
     */
    public static Builder builder(String name) {
        return new Builder(name);
    }

    /**
     * Fluent builder of {@link SiegeWeaponProperties}, starting from defaults suitable for a medium sized weapon.
     * Time values are given in seconds and model positions in Blockbench pixels, then converted to ticks and blocks.
     */
    public static final class Builder {
        private final String name;
        @Nullable
        private TagKey<Item> ammoTag;
        private int reloadTicks = 100;
        private int fireTicks = 20;
        private int launchTicks = 1;
        private float minPitch = -30.0F;
        private float maxPitch = 20.0F;
        private float yawSpeed = 0.0F;
        private float pitchSpeed = 0.0F;
        private float lobAngle = 0.0F;
        private float rollSpeed = 0.0F;
        private double wheelRadius = 0.0;
        private double recoilDistance = 0.0;
        private int recoilTicks = 1;
        private double seatDistance = 1.6;
        private double seatHeight = 0.3;
        private double seatRight = 0.0;
        private Vec3 cameraOffset = Vec3.ZERO;
        private boolean cameraFollowsPitch = false;
        private double yawPivotBack = 0.0;
        private double pitchPivotHeight = 0.9;
        private double pitchPivotBack = 0.0;
        private double ammoSlotForward = 0.5;
        private double ammoSlotUp = 0.0;
        private float maxHealth = 40.0F;
        private boolean ammoSeat = false;
        private float breakHardness = 1.5F;
        private boolean armed = true;
        private String yawBone = "turret";
        @Nullable
        private String pitchBone = "trough";

        /**
         * Starts a builder for the weapon with the given asset name.
         *
         * @param name asset name of the weapon
         */
        private Builder(String name) {
            this.name = name;
        }

        /**
         * Sets the item tag of the accepted ammo. Without this call the weapon takes no ammo: it has no ammo bar and
         * strikes when the fire animation reaches {@link #launchSeconds}, see {@link SiegeWeaponEntity#strike}.
         *
         * @param tag item tag listing the ammo, under {@code data/<mod id>/tags/items/}
         * @return this builder
         */
        public Builder ammo(TagKey<Item> tag) {
            this.ammoTag = tag;
            return this;
        }

        /**
         * Sets the reload duration in seconds.
         *
         * @param seconds reload duration, rounded to whole ticks
         * @return this builder
         */
        public Builder reloadSeconds(float seconds) {
            this.reloadTicks = Math.round(seconds * SharedConstants.TICKS_PER_SECOND);
            return this;
        }

        /**
         * Sets the firing state duration in seconds.
         *
         * @param seconds firing state duration, rounded to whole ticks
         * @return this builder
         */
        public Builder fireSeconds(float seconds) {
            this.fireTicks = Math.round(seconds * SharedConstants.TICKS_PER_SECOND);
            return this;
        }

        /**
         * Sets the moment the projectile leaves, or a weapon without ammo strikes, in seconds after firing starts,
         * rounded to whole ticks (minimum 1).
         *
         * @param seconds delay from the start of firing to the launch
         * @return this builder
         */
        public Builder launchSeconds(float seconds) {
            this.launchTicks = Math.max(1, Math.round(seconds * SharedConstants.TICKS_PER_SECOND));
            return this;
        }

        /**
         * Sets the pitch limits in degrees, negative is up.
         *
         * @param min highest aim in degrees
         * @param max lowest aim in degrees
         * @return this builder
         */
        public Builder pitch(float min, float max) {
            this.minPitch = min;
            this.maxPitch = max;
            return this;
        }

        /**
         * Limits how fast the weapon follows the gunner's view, so it turns after the view with a delay. Without this
         * call the weapon follows the view instantly.
         *
         * @param yawDegreesPerSecond   highest turning speed around the vertical axis, in degrees per second
         * @param pitchDegreesPerSecond highest tilting speed, in degrees per second
         * @return this builder
         */
        public Builder turnSpeed(float yawDegreesPerSecond, float pitchDegreesPerSecond) {
            this.yawSpeed = yawDegreesPerSecond / SharedConstants.TICKS_PER_SECOND;
            this.pitchSpeed = pitchDegreesPerSecond / SharedConstants.TICKS_PER_SECOND;
            return this;
        }

        /**
         * Makes the weapon throw instead of aiming: the projectile always leaves at the given elevation, turned
         * towards the point under the gunner's crosshair, and the weapon chooses how hard to throw it so it lands
         * there, see {@link SiegeWeaponEntity#getThrowTarget}. The ammo slot does not tilt. Meant for models without a
         * pitch bone, such as a catapult whose arm always swings upwards.
         *
         * @param launchAngleDegrees elevation above the horizon the projectile leaves at, in degrees
         * @return this builder
         */
        public Builder lob(float launchAngleDegrees) {
            this.lobAngle = launchAngleDegrees;
            return this;
        }

        /**
         * Lets the gunner roll the weapon with the movement keys; its {@code wheels} bone turns as it rolls. The speed is
         * the default of {@code RollingWeaponConfig.rollSpeed}, which the weapon's settings section must extend.
         * Without this call the weapon stays in place.
         *
         * @param blocksPerSecond   rolling speed, in blocks per second
         * @param wheelRadiusPixels radius of the wheels from their axle (the {@code wheels} bone pivot) to the rim, in
         *                          pixels
         * @return this builder
         */
        public Builder rolling(float blocksPerSecond, double wheelRadiusPixels) {
            this.rollSpeed = blocksPerSecond / SharedConstants.TICKS_PER_SECOND;
            this.wheelRadius = wheelRadiusPixels / ModelUnits.PIXELS_PER_BLOCK;
            return this;
        }

        /**
         * Makes every shot push the weapon back along its aim, slowing down until it stops, like a gun carriage
         * rolling back after the shot. Without this call the weapon stays in place when it fires.
         *
         * @param blocks  distance the weapon is pushed back, in blocks
         * @param seconds how long the recoil lasts, rounded to whole ticks (minimum 1)
         * @return this builder
         */
        public Builder recoil(double blocks, float seconds) {
            this.recoilDistance = blocks;
            this.recoilTicks = Math.max(1, Math.round(seconds * SharedConstants.TICKS_PER_SECOND));
            return this;
        }

        /**
         * Sets where the gunner stands: distance behind the turret pivot and height, in blocks.
         *
         * @param distance distance behind the turret pivot, in blocks
         * @param height   attachment height above the weapon's feet, in blocks
         * @return this builder
         */
        public Builder seat(double distance, double height) {
            return seat(distance, height, 0.0);
        }

        /**
         * Sets where the gunner stands: distance behind the turret pivot, height and sideways shift, in blocks.
         *
         * @param distance distance behind the turret pivot, in blocks
         * @param height   attachment height above the weapon's feet, in blocks
         * @param right    distance to the right of the turret axis, in blocks; negative moves left
         * @return this builder
         */
        public Builder seat(double distance, double height, double right) {
            this.seatDistance = distance;
            this.seatHeight = height;
            this.seatRight = right;
            return this;
        }

        /**
         * Moves the gunner's first-person camera away from the gunner's eyes, relative to the yaw the gunner stands
         * behind, so the gunner can be drawn elsewhere than the view, e.g. closer to the weapon. Without this the
         * camera stays at the gunner's eyes.
         *
         * @param right   distance to the right, in blocks; negative moves left
         * @param up      distance upwards, in blocks; negative moves down
         * @param forward distance forwards, in blocks; negative moves back
         * @return this builder
         */
        public Builder cameraOffset(double right, double up, double forward) {
            this.cameraOffset = new Vec3(right, up, forward);
            return this;
        }

        /**
         * Makes the gunner's first-person camera turn around the pitch pivot together with the weapon body, so the
         * view line keeps the same place relative to the ammo slot at every pitch. The camera then rises and moves
         * forwards when aiming down and the other way when aiming up. Without this the camera tilts in place.
         *
         * @return this builder
         */
        public Builder cameraFollowsPitch() {
            this.cameraFollowsPitch = true;
            return this;
        }

        /**
         * Sets where the ammo lies, matching the model in Blockbench pixels: the pitch bone pivot height
         * and the {@code projectile_slot} pivot offset from it (forward along the barrel and up).
         *
         * @param pitchPivotHeight height of the pitch bone pivot above the weapon's feet, in pixels
         * @param forward          distance of the {@code projectile_slot} pivot in front of the pitch pivot, in pixels
         * @param up               height of the {@code projectile_slot} pivot above the pitch pivot, in pixels
         * @return this builder
         */
        public Builder ammoSlotPixels(double pitchPivotHeight, double forward, double up) {
            this.pitchPivotHeight = pitchPivotHeight / ModelUnits.PIXELS_PER_BLOCK;
            this.ammoSlotForward = forward / ModelUnits.PIXELS_PER_BLOCK;
            this.ammoSlotUp = up / ModelUnits.PIXELS_PER_BLOCK;
            return this;
        }

        /**
         * Sets where the aim pivots lie along the weapon, in Blockbench pixels, for models whose yaw bone does not
         * turn around the origin or whose pitch bone does not lie on the yaw axis; both are 0 by default. Measured in
         * the rest pose of the model, after the rotations of the parent bones.
         *
         * @param yawPivotBack   distance of the yaw bone pivot behind the origin (+Z in the model), in pixels
         * @param pitchPivotBack distance of the pitch bone pivot behind the yaw bone pivot (+Z in the model), in pixels
         * @return this builder
         */
        public Builder pivotOffsetPixels(double yawPivotBack, double pitchPivotBack) {
            this.yawPivotBack = yawPivotBack / ModelUnits.PIXELS_PER_BLOCK;
            this.pitchPivotBack = pitchPivotBack / ModelUnits.PIXELS_PER_BLOCK;
            return this;
        }

        /**
         * Sets the health in points; 20 points are one row of hearts in the HUD.
         *
         * @param health maximum health points
         * @return this builder
         */
        public Builder maxHealth(float health) {
            this.maxHealth = health;
            return this;
        }

        /**
         * Adds the second seat on the {@code projectile_slot}: a player can sit there in place of the ammo and is
         * launched by the next shot. Without it only the gunner rides the weapon.
         *
         * @return this builder
         */
        public Builder ammoSeat() {
            this.ammoSeat = true;
            return this;
        }

        /**
         * Sets the hardness used when a survival player breaks the weapon by holding the attack key while nobody rides it;
         * 1.5 unless set.
         * Breaking takes as long as a wooden block of this hardness: 1.5 * hardness seconds by hand, faster with an axe.
         *
         * @param hardness block-like hardness
         * @return this builder
         */
        public Builder breakHardness(float hardness) {
            this.breakHardness = hardness;
            return this;
        }

        /**
         * Sets the bones turned by the aim. Without this call the {@code turret} bone turns with the turret yaw and the
         * {@code trough} bone tilts with the body pitch.
         *
         * @param yawBone   bone turned around Y by the turret yaw
         * @param pitchBone bone tilted around X by the body pitch, or null for a model that does not tilt
         * @return this builder
         */
        public Builder aimBones(String yawBone, @Nullable String pitchBone) {
            this.yawBone = yawBone;
            this.pitchBone = pitchBone;
            return this;
        }

        /**
         * Makes the weapon unarmed: it never reloads or fires, its gunner only rolls and turns it (the mantlet).
         * Without this call the weapon reloads and fires.
         *
         * @return this builder
         */
        public Builder unarmed() {
            this.armed = false;
            return this;
        }

        /**
         * Creates the properties from the values set so far.
         *
         * @return the immutable properties
         */
        public SiegeWeaponProperties build() {
            return new SiegeWeaponProperties(this.name, this.ammoTag, this.reloadTicks, this.fireTicks, this.launchTicks, this.minPitch, this.maxPitch,
                    this.yawSpeed, this.pitchSpeed, this.lobAngle, this.rollSpeed, this.wheelRadius, this.recoilDistance, this.recoilTicks, this.seatDistance, this.seatHeight, this.seatRight, this.cameraOffset, this.cameraFollowsPitch, this.yawPivotBack, this.pitchPivotHeight,
                    this.pitchPivotBack, this.ammoSlotForward, this.ammoSlotUp, this.maxHealth, this.ammoSeat, this.breakHardness,
                    this.yawBone, this.pitchBone, this.armed);
        }
    }
}
