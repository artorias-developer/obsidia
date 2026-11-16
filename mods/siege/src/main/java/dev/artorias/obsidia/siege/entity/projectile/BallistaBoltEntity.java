package dev.artorias.obsidia.siege.entity.projectile;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Projectile fired by a ballista, made from one arrow of any vanilla kind. The arrow is returned on pickup,
 * a tipped arrow applies its potion effects on hit and a spectral arrow makes the target glow.
 * It falls 4 times slower than an arrow ({@link #GRAVITY}).
 */
public class BallistaBoltEntity extends AbstractArrow implements SiegeProjectile {
    /**
     * Gravity of a vanilla arrow, in blocks per tick squared.
     */
    public static final double ARROW_GRAVITY = 0.05;
    /**
     * Gravity of the bolt: 4 times weaker than an arrow's.
     */
    public static final double GRAVITY = ARROW_GRAVITY / 4.0;
    /**
     * Distance from the origin back to the tail of the vanilla arrow model, in blocks.
     */
    public static final double TAIL_OFFSET = 0.675;
    /**
     * Duration of the glowing effect applied by a spectral bolt, in ticks.
     */
    public static final int SPECTRAL_GLOW_TICKS = 200;
    /**
     * How often a tipped bolt stuck in a block spawns its potion particles, in ticks, like a vanilla tipped arrow.
     */
    public static final int STUCK_PARTICLE_INTERVAL = 5;
    /**
     * Number of potion particles a tipped bolt spawns at a time, like a vanilla tipped arrow.
     */
    public static final int POTION_PARTICLES = 2;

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

    private static final EntityDataAccessor<ItemStack> DATA_AMMO =
            SynchedEntityData.defineId(BallistaBoltEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Vector3f> DATA_VELOCITY =
            SynchedEntityData.defineId(BallistaBoltEntity.class, EntityDataSerializers.VECTOR3);

    private boolean serverMotionCurrent = true;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the bolt
     * @param level level the bolt exists in
     */
    public BallistaBoltEntity(EntityType<? extends BallistaBoltEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a bolt made from one item of the given ammo, which is also its pickup item and is synced to clients.
     * The ballista sets its base damage when launching it, and like any arrow the final damage scales with the
     * current speed.
     *
     * @param type  entity type of the bolt
     * @param level level the bolt is created in
     * @param ammo  ammo stack the bolt is made from; one item of it is copied
     */
    public BallistaBoltEntity(EntityType<? extends BallistaBoltEntity> type, Level level, ItemStack ammo) {
        super(type, 0, 0, 0, level, ammo.copyWithCount(1), null);
        this.entityData.set(DATA_AMMO, ammo.copyWithCount(1));
    }

    /**
     * Adds the ammo item to the synced data, so the client knows which arrow to draw, and the exact velocity,
     * see {@link #syncVelocity()}.
     *
     * @param builder synced data builder the entries are added to
     */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AMMO, ItemStack.EMPTY);
        builder.define(DATA_VELOCITY, new Vector3f());
    }

    /**
     * Returns the ammo item of this bolt.
     *
     * @return the item this bolt was made from, synced to the client
     */
    public ItemStack getAmmo() {
        return this.entityData.get(DATA_AMMO);
    }

    /**
     * Saves the velocity under {@link #VELOCITY_TAG} in addition to the vanilla data, see {@link #readAdditionalSaveData}.
     *
     * @param tag entity data being saved
     */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);

        Vec3 motion = getDeltaMovement();

        tag.put(VELOCITY_TAG, newDoubleList(motion.x, motion.y, motion.z));
    }

    /**
     * Restores the synced ammo from the pickup item saved by {@link AbstractArrow} and the velocity saved under
     * {@link #VELOCITY_TAG}, then syncs it, see {@link #syncVelocity()}. Vanilla loading zeroes every saved velocity
     * component above 10 blocks per tick, which turns a fast bolt aside; a stuck bolt keeps the leftover of its last move
     * as velocity, and clients derive its rotation from it. Synced data is not saved, and without the sync a loaded bolt
     * whose velocity exceeds {@link #PACKET_VELOCITY_LIMIT} would get zero velocity on clients, see {@link #lerpMotion}.
     *
     * @param tag saved entity data
     */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_AMMO, getPickupItemStackOrigin().copy());

        ListTag velocity = tag.getList(VELOCITY_TAG, Tag.TAG_DOUBLE);

        if (velocity.size() == 3)
            setDeltaMovement(velocity.getDouble(0), velocity.getDouble(1), velocity.getDouble(2));

        syncVelocity();
    }

    /**
     * Returns the potion carried by the ammo item.
     *
     * @return the potion carried by a tipped arrow, or empty contents for other arrows
     */
    public PotionContents getPotionContents() {
        return getAmmo().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    }

    /**
     * Shoots the bolt like an arrow and syncs the exact launch velocity, see {@link #syncVelocity()}.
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
     * {@link #PACKET_VELOCITY_LIMIT}, which turns a faster bolt sideways on clients; the synced value is exact.
     * The server calls it at launch and then once per update interval of the entity type, the same moments vanilla
     * sends motion, so clients that start tracking the bolt in flight get a recent value; in flight only while the
     * velocity is too fast for motion packets (see {@link #exceedsPacketLimit}), since slower motion arrives exact.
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
        double limit = PACKET_VELOCITY_LIMIT - 1.0E-3;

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
     * is as old as that position, and setting it on the bolt that is already further would lift its trajectory.
     * Vanilla is still called in that case: on spawn it also turns the bolt along its velocity and sets the previous
     * rotation, otherwise the first frames would turn the bolt from yaw and pitch 0 and its tail would stick out sideways.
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
     * behind the client, in flight or during the first {@link #MAX_LAG_TICKS} ticks after sticking into a block. The server sends positions before it moves its entities and the packet arrives
     * later still, so its position is older than the client's own simulation; a vanilla arrow is snapped back to it,
     * which at the bolt's speed shows as a jerk right after launch and once per update interval. Such a position is
     * skipped together with the velocity sent after it; a position off the trajectory or lagging more than
     * {@link #MAX_LAG_TICKS} ticks of flight is applied, and so is the velocity after it. A fast bolt often sticks on
     * its first tick, before the packet with the launch position arrives; applying it would pull the stuck bolt back
     * into the air in front of the weapon, where it starts falling and turns, and the next packet would stick it back
     * at a wrong angle. Later in the block every server position is applied.
     * The received rotation is never applied: packets round yaw and pitch down to 1/256 of a turn, which turns the bolt
     * up to 1.4 degrees left and down; the client keeps the rotation it derives from the exact velocity like the server.
     *
     * @param x     x of the received position
     * @param y     y of the received position
     * @param z     z of the received position
     * @param yRot  received yaw, unused
     * @param xRot  received pitch, unused
     * @param steps interpolation steps requested by the packet, unused by arrows
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        boolean checkLag = !this.inGround || this.inGroundTime < MAX_LAG_TICKS;

        this.serverMotionCurrent = !checkLag || !isBehindOnTrajectory(new Vec3(x, y, z));

        if (this.serverMotionCurrent)
            super.lerpTo(x, y, z, getYRot(), getXRot(), steps);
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

        if (speed < 1.0E-3 || length > speed * MAX_LAG_TICKS)
            return false;

        return gap.dot(motion) / (length * speed) >= ON_TRAJECTORY_COS;
    }

    /**
     * Spawns potion-colored particles on the client while a tipped bolt flies, like a vanilla tipped arrow.
     * On the server re-syncs the velocity once per update interval while flying faster than motion packets allow,
     * see {@link #syncVelocity()}.
     */
    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide && !this.inGround && this.tickCount % getType().updateInterval() == 0) {
            Vec3 motion = getDeltaMovement();

            if (exceedsPacketLimit(motion.x, motion.y, motion.z))
                syncVelocity();
        }

        if (!level().isClientSide || this.inGround && this.inGroundTime % STUCK_PARTICLE_INTERVAL != 0)
            return;

        PotionContents potion = getPotionContents();

        if (!potion.hasEffects())
            return;

        int color = potion.getColor();

        for (int i = 0; i < POTION_PARTICLES; i++) {
            level().addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, color),
                    getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0.0, 0.0, 0.0);
        }
    }

    /**
     * Applies the effects of the ammo after a hit: potion effects of a tipped arrow (base potion at 1/8 duration,
     * like vanilla arrows, custom effects as is) and glowing from a spectral arrow.
     *
     * @param target living entity that was hit
     */
    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);

        Entity source = getEffectSource();
        PotionContents potion = getPotionContents();

        potion.potion().ifPresent(holder -> {
            for (MobEffectInstance effect : holder.value().getEffects()) {
                target.addEffect(new MobEffectInstance(effect.getEffect(), Math.max(effect.mapDuration(duration -> duration / 8), 1),
                        effect.getAmplifier(), effect.isAmbient(), effect.isVisible()), source);
            }
        });

        for (MobEffectInstance effect : potion.customEffects()) {
            target.addEffect(effect, source);
        }

        if (getAmmo().is(Items.SPECTRAL_ARROW))
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, SPECTRAL_GLOW_TICKS, 0), source);
    }

    /**
     * Falls 4 times slower than an arrow.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * The arrow model spans from 0.675 blocks behind its origin to 0.225 in front of it.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * Never hits the weapon it was fired from or anything riding it.
     *
     * @param target entity the bolt is about to hit
     * @return whether the bolt may hit the entity
     */
    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();

        if (owner != null && (target == owner.getVehicle() || owner.isPassengerOfSameVehicle(target)))
            return false;

        return super.canHitEntity(target);
    }

    /**
     * Fallback pickup item when the bolt was created without ammo.
     *
     * @return a single vanilla arrow
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}
