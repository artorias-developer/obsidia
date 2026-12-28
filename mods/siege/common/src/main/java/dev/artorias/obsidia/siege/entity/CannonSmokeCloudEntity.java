package dev.artorias.obsidia.siege.entity;

import dev.artorias.obsidia.siege.particle.SmokeCloudParticleOptions;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cloud of dense smoke left by a cannon smoke shell
 * ({@link dev.artorias.obsidia.siege.entity.projectile.CannonSmokeShellEntity}): a ball of smoke of a set radius around
 * the burst point that lasts as long as set when it is created
 * ({@link dev.artorias.obsidia.siege.config.CannonConfig#smokeSeconds}). Every living entity whose eyes are inside it is blinded while it
 * stays there and briefly after it leaves.
 * <p>
 * The server keeps only the radius, the duration and the game time the cloud ends at, all synced once when the cloud comes into a
 * player's range, and looks for entities in the cloud every {@link #BLIND_INTERVAL} ticks. Each client draws the smoke
 * itself from these values: a burst billowing out from the centre when the cloud is new, or the whole cloud filling
 * in place within a few ticks for a player who comes into range later, then a steady stream of puffs that keeps it
 * dense. No puff lives past the end, so the whole cloud shrinks away at the end. The cloud never moves, so it
 * sends no movement packets.
 */
public class CannonSmokeCloudEntity extends Entity {
    /**
     * Duration of a cloud saved without one, in ticks (30 seconds, the duration before it became a setting).
     */
    public static final int DEFAULT_DURATION_TICKS = 30 * SharedConstants.TICKS_PER_SECOND;
    /**
     * How often the server looks for entities in the cloud, in ticks.
     */
    public static final int BLIND_INTERVAL = 10;
    /**
     * Length of the blindness given on every check, in ticks: longer than {@link #BLIND_INTERVAL}, so it never runs out
     * while the entity stays in the cloud, with at least the 20 ticks vanilla blindness needs for its full fog.
     */
    public static final int BLIND_TICKS = 30;
    /**
     * Number of smoke puffs alive at a time per cubic block of the cloud.
     */
    public static final double PUFF_DENSITY = 0.175;
    /**
     * Fewest smoke puffs alive at a time, for the smallest clouds.
     */
    public static final int MIN_PUFFS = 8;
    /**
     * Narrowest smoke puff at full size, in blocks.
     */
    public static final float PUFF_MIN_SIZE = 3.0F;
    /**
     * Widest smoke puff at full size, in blocks.
     */
    public static final float PUFF_MAX_SIZE = 4.8F;
    /**
     * Shortest life of a smoke puff, in ticks.
     */
    public static final int PUFF_MIN_LIFE = 120;
    /**
     * Longest life of a smoke puff, in ticks.
     */
    public static final int PUFF_MAX_LIFE = 200;
    /**
     * Shortest life of a puff added before the end of the cloud, in ticks: long enough to grow and shrink; later no
     * puffs are added.
     */
    public static final int PUFF_LAST_LIFE = 40;
    /**
     * Share of its speed a smoke puff keeps every tick; a puff of the first burst flies from the centre to its place in
     * the cloud and stops there.
     */
    public static final float PUFF_FRICTION = 0.8F;

    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(CannonSmokeCloudEntity.class,
            EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DURATION = SynchedEntityData.defineId(CannonSmokeCloudEntity.class,
            EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_END_TIME = SynchedEntityData.defineId(CannonSmokeCloudEntity.class,
            EntityDataSerializers.LONG);
    private static final String RADIUS_TAG = "Radius";
    private static final String DURATION_TAG = "Duration";
    private static final String TICKS_LEFT_TAG = "TicksLeft";
    private static final int FRESH_TICKS = 10;
    private static final int START_TICKS = 5;
    private static final int PLACE_ATTEMPTS = 4;
    private static final double BURST_START_SPREAD = 0.3;
    private static final double AVERAGE_PUFF_LIFE = (PUFF_MIN_LIFE + PUFF_MAX_LIFE) / 2.0;
    private static final float POP_SOUND_VOLUME = 2.0F;
    private static final float POP_SOUND_PITCH = 0.6F;
    private static final float HISS_SOUND_VOLUME = 2.0F;
    private static final float HISS_SOUND_PITCH = 0.5F;

    private boolean smokeStarted;
    private int startPuffsLeft;
    private int startPuffsPerTick;
    private boolean startBurst;
    private double puffsPerTick;
    private double puffBudget;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the cloud
     * @param level level the cloud exists in
     */
    public CannonSmokeCloudEntity(EntityType<? extends CannonSmokeCloudEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /**
     * Creates a cloud centred on the given point that ends the given number of ticks from now. Runs on the server.
     *
     * @param type     entity type of the cloud
     * @param level    level the cloud is created in
     * @param center   centre of the cloud
     * @param radius   radius of the cloud, in blocks
     * @param duration how long the cloud lasts, in ticks
     */
    public CannonSmokeCloudEntity(EntityType<? extends CannonSmokeCloudEntity> type, Level level, Vec3 center, float radius, int duration) {
        this(type, level);
        setPos(center);
        this.entityData.set(DATA_RADIUS, radius);
        this.entityData.set(DATA_DURATION, duration);
        this.entityData.set(DATA_END_TIME, level.getGameTime() + duration);
    }

    /**
     * Defines the synced radius, duration and end time.
     *
     * @param builder builder of the synced data
     */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_RADIUS, 1.0F);
        builder.define(DATA_DURATION, DEFAULT_DURATION_TICKS);
        builder.define(DATA_END_TIME, 0L);
    }

    /**
     * Radius of the cloud.
     *
     * @return radius in blocks
     */
    public float getRadius() {
        return this.entityData.get(DATA_RADIUS);
    }

    /**
     * How long the cloud lasts in all.
     *
     * @return duration in ticks
     */
    public int getDuration() {
        return this.entityData.get(DATA_DURATION);
    }

    /**
     * Game time the cloud ends at.
     *
     * @return game time in ticks
     */
    public long getEndTime() {
        return this.entityData.get(DATA_END_TIME);
    }

    /**
     * On the server removes the cloud when it ends and blinds the entities in it every {@link #BLIND_INTERVAL} ticks;
     * on a client draws the smoke ({@link #tickSmoke}). Nothing else of a vanilla entity tick is needed by a cloud that
     * never moves.
     */
    @Override
    public void tick() {
        long now = level().getGameTime();

        if (level().isClientSide) {
            tickSmoke(now);
            return;
        }

        if (now >= getEndTime()) {
            discard();
            return;
        }

        if (this.tickCount % BLIND_INTERVAL == 0)
            blindEntities();
    }

    /**
     * Blinds for {@link #BLIND_TICKS} every living entity, except spectators, whose eyes are inside the cloud. One query
     * of the entities in the box around the cloud. The blindness shows no particles.
     */
    private void blindEntities() {
        float radius = getRadius();
        double radiusSqr = radius * radius;
        Vec3 center = position();
        AABB box = new AABB(center, center).inflate(radius);

        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class, box, EntitySelector.NO_SPECTATORS)) {
            if (entity.isAlive() && entity.getEyePosition().distanceToSqr(center) <= radiusSqr)
                entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS, 0, false, false, true));
        }
    }

    /**
     * Draws the smoke on a client. On the first tick the number of puffs follows from the volume and
     * {@link #PUFF_DENSITY}: about 90 at radius 5 and 375 at radius 8. They are added over the first
     * {@link #START_TICKS} ticks instead of all in one frame, so a large cloud causes no frame spike. A new cloud (at
     * most {@link #FRESH_TICKS} old) bursts out of its centre with a pop and a hiss; a cloud seen for the first time
     * later fills in place, without the sounds. Then puffs keep appearing at random places of the cloud, as many as die
     * on average, until {@link #PUFF_LAST_LIFE} ticks before the end; no puff lives past the end.
     *
     * @param now current game time
     */
    private void tickSmoke(long now) {
        long left = getEndTime() - now;

        if (left < PUFF_LAST_LIFE)
            return;

        float radius = getRadius();

        if (!this.smokeStarted)
            startSmoke(radius, left);

        if (this.startPuffsLeft > 0) {
            int count = Math.min(this.startPuffsLeft, this.startPuffsPerTick);

            this.startPuffsLeft -= count;

            for (int i = 0; i < count; i++) {
                addPuff(radius, left, this.startBurst);
            }

            return;
        }

        this.puffBudget += this.puffsPerTick;

        while (this.puffBudget >= 1.0) {
            this.puffBudget--;
            addPuff(radius, left, false);
        }
    }

    /**
     * Starts the smoke on the first client tick: counts the puffs of the whole cloud, spreads them over
     * {@link #START_TICKS} ticks, sets the steady rate that replaces dying puffs and, for a new cloud, plays the pop and
     * the hiss.
     *
     * @param radius radius of the cloud
     * @param left   ticks the cloud has left
     */
    private void startSmoke(float radius, long left) {
        int puffs = Math.max(MIN_PUFFS, Mth.ceil(4.0 / 3.0 * Math.PI * radius * radius * radius * PUFF_DENSITY));

        this.smokeStarted = true;
        this.puffsPerTick = puffs / AVERAGE_PUFF_LIFE;
        this.startPuffsLeft = puffs;
        this.startPuffsPerTick = Mth.ceil((float) puffs / START_TICKS);
        this.startBurst = left >= getDuration() - FRESH_TICKS;

        if (!this.startBurst)
            return;

        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, POP_SOUND_VOLUME,
                POP_SOUND_PITCH, false);
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, HISS_SOUND_VOLUME,
                HISS_SOUND_PITCH, false);
    }

    /**
     * Adds one smoke puff with a random size between {@link #PUFF_MIN_SIZE} and {@link #PUFF_MAX_SIZE} and a random life, cut to the ticks the cloud
     * has left, at a random place inside the cloud that is not inside a full block, if one is found within
     * {@link #PLACE_ATTEMPTS} tries. A burst puff starts near the centre and flies there, slowed by
     * {@link #PUFF_FRICTION} so it stops at that place; walls on the way stop it earlier.
     *
     * @param radius radius of the cloud
     * @param left   ticks the cloud has left
     * @param burst  whether the puff flies out from the centre instead of appearing in place
     */
    private void addPuff(float radius, long left, boolean burst) {
        Vec3 place = findPuffPlace(radius);

        if (place == null)
            return;

        float size = PUFF_MIN_SIZE + this.random.nextFloat() * (PUFF_MAX_SIZE - PUFF_MIN_SIZE);
        int lifetime = (int) Math.min(left, PUFF_MIN_LIFE + this.random.nextInt(PUFF_MAX_LIFE - PUFF_MIN_LIFE + 1));
        SmokeCloudParticleOptions options = new SmokeCloudParticleOptions(size, lifetime);

        if (!burst) {
            level().addParticle(options, place.x, place.y, place.z, 0.0, 0.0, 0.0);
            return;
        }

        double startX = getX() + (this.random.nextDouble() * 2.0 - 1.0) * BURST_START_SPREAD;
        double startY = getY() + (this.random.nextDouble() * 2.0 - 1.0) * BURST_START_SPREAD;
        double startZ = getZ() + (this.random.nextDouble() * 2.0 - 1.0) * BURST_START_SPREAD;
        double speed = 1.0 - PUFF_FRICTION;

        level().addParticle(options, startX, startY, startZ, (place.x - startX) * speed, (place.y - startY) * speed,
                (place.z - startZ) * speed);
    }

    /**
     * Picks a random point inside the cloud that does not lie in a block with a full collision shape.
     *
     * @param radius radius of the cloud
     * @return the point, or null if none was found within {@link #PLACE_ATTEMPTS} tries
     */
    @Nullable
    private Vec3 findPuffPlace(float radius) {
        for (int attempt = 0; attempt < PLACE_ATTEMPTS; attempt++) {
            double dx = this.random.nextDouble() * 2.0 - 1.0;
            double dy = this.random.nextDouble() * 2.0 - 1.0;
            double dz = this.random.nextDouble() * 2.0 - 1.0;

            if (dx * dx + dy * dy + dz * dz > 1.0)
                continue;

            Vec3 place = new Vec3(getX() + dx * radius, getY() + dy * radius, getZ() + dz * radius);
            BlockPos pos = BlockPos.containing(place);

            if (!level().getBlockState(pos).isCollisionShapeFullBlock(level(), pos))
                return place;
        }

        return null;
    }

    /**
     * The cloud cannot be damaged.
     *
     * @param source source of the damage
     * @param amount amount of damage
     * @return always {@code false}
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    /**
     * Pistons do not move the cloud.
     *
     * @return {@link PushReaction#IGNORE}
     */
    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /**
     * Reads the radius (the default for a cloud saved without one), the duration ({@link #DEFAULT_DURATION_TICKS} for a
     * cloud saved without one) and the ticks the cloud had left when saved, so it ends as many ticks after loading.
     *
     * @param tag saved data of the cloud
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains(RADIUS_TAG))
            this.entityData.set(DATA_RADIUS, tag.getFloat(RADIUS_TAG));

        this.entityData.set(DATA_DURATION, tag.contains(DURATION_TAG) ? tag.getInt(DURATION_TAG) : DEFAULT_DURATION_TICKS);
        this.entityData.set(DATA_END_TIME, level().getGameTime() + Math.max(0, tag.getInt(TICKS_LEFT_TAG)));
    }

    /**
     * Saves the radius, the duration and the ticks the cloud has left.
     *
     * @param tag saved data of the cloud
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat(RADIUS_TAG, getRadius());
        tag.putInt(DURATION_TAG, getDuration());
        tag.putInt(TICKS_LEFT_TAG, (int) Math.max(0L, getEndTime() - level().getGameTime()));
    }
}
