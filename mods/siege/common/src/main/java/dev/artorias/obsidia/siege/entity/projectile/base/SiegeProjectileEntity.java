package dev.artorias.obsidia.siege.entity.projectile.base;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Base of every projectile fired by a siege weapon: arrow physics ({@link AbstractArrow}) with the exact velocity
 * synced to clients however fast it flies, client positions that are not pulled back to older server positions, a
 * saved exact velocity, and the tail offset that puts it exactly on the weapon's ammo slot. Like a vanilla arrow it
 * passes through the weapon it was fired from and its riders only until it has left them; after that it hits them
 * like anything else.
 */
public abstract class SiegeProjectileEntity extends AbstractArrow {
    /**
     * Gravity of a vanilla arrow, in blocks per tick squared.
     */
    public static final double ARROW_GRAVITY = 0.05;
    /**
     * Largest velocity component vanilla motion packets can carry, in blocks per tick; faster components are clamped.
     */
    public static final double PACKET_VELOCITY_LIMIT = 3.9;
    /**
     * How many ticks of flight a server position may lag behind the client before the client accepts it anyway, and how
     * many ticks after sticking into a block such positions are still skipped, see {@link #lerpTo}.
     */
    public static final int MAX_LAG_TICKS = 10;
    /**
     * Minimal cosine of the angle between the flight direction and the way from a lagging server position to the
     * client position for that server position to count as lying on the client's trajectory, see {@link #lerpTo}.
     */
    public static final double ON_TRAJECTORY_COS = 0.999;
    /**
     * Distance between the client and server positions below which the server position is ignored in flight,
     * in blocks; the direction of such a short gap is too imprecise to compare.
     */
    public static final double NEGLIGIBLE_GAP = 0.1;
    /**
     * Save data key of the exact velocity, see {@link #readAdditionalSaveData}.
     */
    public static final String VELOCITY_TAG = "BoltVelocity";
    /**
     * Save data key of the pickup item, the same as the arrows of later versions use.
     */
    public static final String ITEM_TAG = "item";
    /**
     * Hitbox size the render distance is computed from, in blocks: a vanilla arrow's, so every siege projectile is
     * drawn as far as a vanilla arrow whatever its hitbox, see {@link #shouldRenderAtSqrDistance}.
     */
    public static final double RENDER_SIZE = 0.5;

    private static final double VELOCITY_EPSILON = 1.0E-3;
    private static final double ARROW_RENDER_SCALE = 10.0;
    private static final double RENDER_DISTANCE_PER_SIZE = 64.0;
    private static final EntityDataAccessor<Vector3f> DATA_VELOCITY =
            SynchedEntityData.defineId(SiegeProjectileEntity.class, EntityDataSerializers.VECTOR3);

    private boolean serverMotionCurrent = true;
    private ItemStack pickupItem;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the projectile
     * @param level level the projectile exists in
     */
    protected SiegeProjectileEntity(EntityType<? extends SiegeProjectileEntity> type, Level level) {
        super(type, level);
        this.pickupItem = getDefaultPickupItem();
    }

    /**
     * Creates a projectile made from one item of the given ammo, which is also its pickup item. The weapon sets its base
     * damage when launching it; how a hit uses it is described at {@link #isModAmmo()}.
     *
     * @param type  entity type of the projectile
     * @param level level the projectile is created in
     * @param ammo  ammo stack the projectile is made from; one item of it is copied
     */
    protected SiegeProjectileEntity(EntityType<? extends SiegeProjectileEntity> type, Level level, ItemStack ammo) {
        super(type, 0, 0, 0, level);
        this.pickupItem = ammo.copyWithCount(1);

        if (ammo.hasCustomHoverName())
            setCustomName(ammo.getHoverName());
    }

    /**
     * Returns the item picked up when no ammo stack is known, such as a projectile loaded without one.
     *
     * @return a new stack of the projectile's ammo item
     */
    protected abstract ItemStack getDefaultPickupItem();

    /**
     * Returns the ammo stack the projectile was made from, without copying it.
     *
     * @return the pickup item, not to be modified
     */
    protected ItemStack getPickupItemStackOrigin() {
        return this.pickupItem;
    }

    /**
     * Returns a copy of the ammo stack the projectile was made from, given to the player who picks it up.
     *
     * @return the pickup item
     */
    @Override
    protected ItemStack getPickupItem() {
        return this.pickupItem.copy();
    }

    /**
     * Returns the gravity the projectile falls with in flight, applied by the vanilla arrow tick in place of its
     * own gravity (see the siege {@code AbstractArrowMixin}).
     *
     * @return the gravity in blocks per tick squared, {@link #ARROW_GRAVITY} like a vanilla arrow
     */
    protected double getDefaultGravity() {
        return ARROW_GRAVITY;
    }

    /**
     * Returns the gravity the projectile falls with this tick.
     *
     * @return {@link #getDefaultGravity()}, or 0 without gravity
     */
    public double getGravity() {
        return isNoGravity() ? 0.0 : getDefaultGravity();
    }

    /**
     * Returns the distance from the projectile's origin back to the tail of its model, in blocks. Used to place the
     * tail exactly on the weapon's ammo slot, both while loaded and when launched.
     *
     * @return the tail offset in blocks
     */
    public abstract double getTailOffset();

    /**
     * Returns how far the bottom of the hitbox lies below the entity position, in blocks. A vanilla entity's hitbox
     * stands on its position; projectiles whose model is centred on the position lower it so it covers the model.
     *
     * @return the drop of the hitbox in blocks, 0 like a vanilla arrow
     */
    protected double getHitboxDrop() {
        return 0.0;
    }

    /**
     * Builds the hitbox of the entity type's size around the position, lowered by {@link #getHitboxDrop()}.
     *
     * @return the hitbox at the current position
     */
    @Override
    protected AABB makeBoundingBox() {
        double halfWidth = getBbWidth() / 2.0;
        double bottom = getY() - getHitboxDrop();
        return new AABB(getX() - halfWidth, bottom, getZ() - halfWidth, getX() + halfWidth, bottom + getBbHeight(), getZ() + halfWidth);
    }

    /**
     * Uses vanilla's arrow rule with the fixed {@link #RENDER_SIZE} instead of the hitbox size, so a small hitbox
     * does not shorten the distance the projectile is drawn from: the size times {@code ARROW_RENDER_SCALE} times
     * {@code RENDER_DISTANCE_PER_SIZE} blocks, scaled by the entity distance setting.
     *
     * @param distance squared distance from the camera to the projectile
     * @return whether the projectile is close enough to be drawn
     */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = RENDER_SIZE * ARROW_RENDER_SCALE * RENDER_DISTANCE_PER_SIZE * getViewScale();
        return distance < range * range;
    }

    /**
     * Tells whether the projectile is made from the mod's own ammo. A direct hit of every siege projectile deals exactly
     * its base damage, whatever its speed; that of a projectile made from the mod's own ammo is also a damage type
     * shields do not block, see {@link dev.artorias.obsidia.siege.registry.ModDamageTypes#SIEGE_PROJECTILE}, while
     * others are blocked like a vanilla arrow.
     *
     * @return whether the projectile is made from the mod's own ammo
     */
    public boolean isModAmmo() {
        return true;
    }

    /**
     * Tells whether the projectile can come back as an item: picked up from the ground or dropped when it stops.
     * Projectiles that explode, shatter or vanish on their first hit return {@code false}, so vanilla never drops their
     * ammo when a target refuses the hit and the projectile stops dead, which would give the ammo back besides its
     * effect.
     *
     * @return {@code false} unless a subclass can be picked up
     */
    protected boolean canBePickedUp() {
        return false;
    }

    /**
     * Tells whether a hit on a living entity leaves an arrow stuck in it, as vanilla arrows do.
     *
     * @return {@code false} unless a subclass is an arrow that sticks
     */
    protected boolean leavesStuckArrow() {
        return false;
    }

    /**
     * Tells whether whoever fired the projectile may break a block: a player only where they may build (adventure
     * mode and spawn protection forbid it, like for the battering ram), any other owner or none always.
     *
     * @param owner whoever fired the projectile, or {@code null}
     * @param pos   position of the block
     * @return whether the projectile may break the block
     */
    protected boolean mayBreak(@Nullable Entity owner, BlockPos pos) {
        return !(owner instanceof Player player) || player.mayBuild() && level().mayInteract(player, pos);
    }

    /**
     * Sets the owner like vanilla, which lets players pick up the projectiles they shot, and forbids picking up a
     * projectile that cannot be picked up ({@link #canBePickedUp()}).
     *
     * @param owner the new owner, or null
     */
    @Override
    public void setOwner(@Nullable Entity owner) {
        super.setOwner(owner);

        if (!canBePickedUp())
            this.pickup = Pickup.DISALLOWED;
    }

    /**
     * Hits an entity like vanilla and, unless the projectile {@link #leavesStuckArrow()}, takes back the arrow vanilla
     * sticks into every living entity a projectile hits, so balls, boulders and pots leave nothing in their targets.
     *
     * @param result the entity hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        int arrows = target instanceof LivingEntity living ? living.getArrowCount() : 0;

        super.onHitEntity(result);

        if (!level().isClientSide && !leavesStuckArrow() && target instanceof LivingEntity living && living.getArrowCount() != arrows)
            living.setArrowCount(arrows);
    }

    /**
     * Adds the exact velocity to the synced data, see {@link #syncVelocity()}.
     */
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_VELOCITY, new Vector3f());
    }

    /**
     * Saves the velocity under {@link #VELOCITY_TAG} and the pickup item under {@link #ITEM_TAG} in addition to the
     * vanilla data, see {@link #readAdditionalSaveData}.
     *
     * @param tag entity data being saved
     */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put(ITEM_TAG, this.pickupItem.save(new CompoundTag()));
        saveVelocity(tag);
    }

    /**
     * Saves the exact velocity under {@link #VELOCITY_TAG}.
     *
     * @param tag entity data to write into
     */
    protected final void saveVelocity(CompoundTag tag) {
        Vec3 motion = getDeltaMovement();

        tag.put(VELOCITY_TAG, newDoubleList(motion.x, motion.y, motion.z));
    }

    /**
     * Restores the velocity saved under {@link #VELOCITY_TAG}, then syncs it, see {@link #syncVelocity()}. Vanilla
     * loading zeroes every saved velocity component above 10 blocks per tick, which turns a fast projectile aside; a
     * stuck projectile keeps the leftover of its last move as velocity, and clients derive its rotation from it. Synced
     * data is not saved, and without the sync a loaded projectile whose velocity exceeds {@link #PACKET_VELOCITY_LIMIT}
     * would get zero velocity on clients, see {@link #lerpMotion}. Also restores the pickup item saved under
     * {@link #ITEM_TAG}, the default one without it.
     *
     * @param tag saved entity data
     */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.pickupItem = tag.contains(ITEM_TAG, Tag.TAG_COMPOUND) ? ItemStack.of(tag.getCompound(ITEM_TAG))
                : getDefaultPickupItem();

        ListTag velocity = tag.getList(VELOCITY_TAG, Tag.TAG_DOUBLE);

        if (velocity.size() == 3)
            setDeltaMovement(velocity.getDouble(0), velocity.getDouble(1), velocity.getDouble(2));

        syncVelocity();
    }

    /**
     * Shoots the projectile like an arrow and syncs the exact launch velocity, see {@link #syncVelocity()}.
     *
     * @param x          x component of the direction
     * @param y          y component of the direction
     * @param z          z component of the direction
     * @param velocity   speed in blocks per tick
     * @param inaccuracy random spread of the direction
     */
    @Override
    public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
        super.shoot(x, y, z, velocity, inaccuracy);
        syncVelocity();
    }

    /**
     * Copies the current velocity into synced data. Vanilla motion packets clamp every component to
     * {@link #PACKET_VELOCITY_LIMIT}, which turns a faster projectile sideways on clients; the synced value is exact.
     * The server calls it at launch and then once per update interval of the entity type, the same moments vanilla
     * sends motion, so clients that start tracking the projectile in flight get a recent value; in flight only while
     * the velocity is too fast for motion packets (see {@link #exceedsPacketLimit}), since slower motion arrives exact.
     */
    private void syncVelocity() {
        Vec3 motion = getDeltaMovement();

        this.entityData.set(DATA_VELOCITY, new Vector3f((float) motion.x, (float) motion.y, (float) motion.z));
    }

    /**
     * Checks whether a velocity reaches the clamp of vanilla motion packets on any axis.
     *
     * @param x x component of the velocity
     * @param y y component of the velocity
     * @param z z component of the velocity
     * @return whether any component reaches {@link #PACKET_VELOCITY_LIMIT}, so a motion packet would not carry it exactly
     */
    private static boolean exceedsPacketLimit(double x, double y, double z) {
        double limit = PACKET_VELOCITY_LIMIT - VELOCITY_EPSILON;

        return Math.abs(x) >= limit || Math.abs(y) >= limit || Math.abs(z) >= limit;
    }

    /**
     * Applies the exact synced velocity on the client, unless the position sent with it was skipped as lagging behind
     * the client, see {@link #lerpTo}.
     *
     * @param key synced data entry that changed
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        if (DATA_VELOCITY.equals(key) && level().isClientSide && !this.inGround && this.serverMotionCurrent) {
            Vector3f velocity = this.entityData.get(DATA_VELOCITY);

            setDeltaMovement(velocity.x(), velocity.y(), velocity.z());
        }
    }

    /**
     * Applies a motion packet as for any arrow, except that a packet whose components were clamped to
     * {@link #PACKET_VELOCITY_LIMIT} is replaced by the current velocity, which is the exact one from synced data.
     * A packet following a position skipped as lagging behind the client (see {@link #lerpTo}) is ignored: its velocity
     * is as old as that position, and setting it on the projectile that is already further would lift its trajectory.
     * Vanilla is still called in that case: on spawn it also turns the projectile along its velocity and sets the
     * previous rotation, otherwise the first frames would turn it from yaw and pitch 0 and its tail would stick out
     * sideways.
     *
     * @param x x component of the received velocity
     * @param y y component of the received velocity
     * @param z z component of the received velocity
     */
    @Override
    public void lerpMotion(double x, double y, double z) {
        if (!this.serverMotionCurrent)
            return;

        if (exceedsPacketLimit(x, y, z)) {
            Vec3 motion = getDeltaMovement();

            super.lerpMotion(motion.x, motion.y, motion.z);
            return;
        }

        super.lerpMotion(x, y, z);
    }

    /**
     * Applies a position packet as for any arrow, except when the server position lies on the client's trajectory
     * behind the client, in flight or during the first {@link #MAX_LAG_TICKS} ticks after sticking into a block. The
     * server sends positions before it moves its entities and the packet arrives later still, so its position is older
     * than the client's own simulation; a vanilla arrow is snapped back to it, which at the speed of siege projectiles
     * shows as a jerk right after launch and once per update interval. Such a position is skipped together with the
     * velocity sent after it; a position off the trajectory or lagging more than {@link #MAX_LAG_TICKS} ticks of flight
     * is applied, and so is the velocity after it. A fast projectile often sticks on its first tick, before the packet
     * with the launch position arrives; applying it would pull the stuck projectile back into the air in front of the
     * weapon, where it starts falling and turns, and the next packet would stick it back at a wrong angle. Later in the
     * block every server position is applied.
     * The received rotation is never applied: packets round yaw and pitch down to 1/256 of a turn, which turns the
     * projectile up to 1.4 degrees left and down; the client keeps the rotation it derives from the exact velocity like
     * the server.
     *
     * @param x        x of the received position
     * @param y        y of the received position
     * @param z        z of the received position
     * @param yRot     received yaw, unused
     * @param xRot     received pitch, unused
     * @param steps    interpolation steps requested by the packet, unused by arrows
     * @param teleport whether the packet is a teleport, unused by arrows
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        boolean checkLag = !this.inGround || this.inGroundTime < MAX_LAG_TICKS;

        this.serverMotionCurrent = !checkLag || !isBehindOnTrajectory(new Vec3(x, y, z));

        if (this.serverMotionCurrent)
            super.lerpTo(x, y, z, getYRot(), getXRot(), steps, teleport);
    }

    /**
     * Checks whether a server position lies behind the client position on the current flight path.
     *
     * @param serverPos position received from the server
     * @return whether the gap is negligible or points along the velocity and is at most {@link #MAX_LAG_TICKS} ticks
     * of flight long
     */
    private boolean isBehindOnTrajectory(Vec3 serverPos) {
        Vec3 gap = position().subtract(serverPos);
        double length = gap.length();

        if (length < NEGLIGIBLE_GAP)
            return true;

        Vec3 motion = getDeltaMovement();
        double speed = motion.length();

        if (speed < VELOCITY_EPSILON || length > speed * MAX_LAG_TICKS)
            return false;

        return gap.dot(motion) / (length * speed) >= ON_TRAJECTORY_COS;
    }

    /**
     * Ticks like an arrow; on the server re-syncs the velocity once per update interval while flying faster than
     * motion packets allow, see {@link #syncVelocity()}.
     */
    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide && !this.inGround && this.tickCount % getType().updateInterval() == 0) {
            Vec3 motion = getDeltaMovement();

            if (exceedsPacketLimit(motion.x, motion.y, motion.z))
                syncVelocity();
        }
    }
}
