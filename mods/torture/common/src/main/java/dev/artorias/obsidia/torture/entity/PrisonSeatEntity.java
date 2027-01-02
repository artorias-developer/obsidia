package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.core.api.EasedSeat;
import dev.artorias.obsidia.core.api.Easing;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Escape;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible vehicle in the main part of a prison block (a cage, a pillory, a guillotine, a gallows, a burning stake,
 * an iron maiden) that its prisoner rides, so vanilla holds the prisoner in place, tells every client and saves it: a mob with the chunk, a player with their own data, so
 * leaving the game does not free them. It faces like its block, places the rider where the block holds it and keeps its
 * body turned to the front. It exists only while somebody rides it; the server does nothing for it per tick but a look at
 * its passengers and at the sneak key of a player ({@link Escape}). The rules around it are in {@link Prisons}.
 */
public abstract class PrisonSeatEntity extends Entity implements EasedSeat {
    /**
     * Length of one heave of a prisoner getting out alone, in ticks; its moves and sounds repeat with it.
     */
    public static final int HEAVE_TICKS = 40;
    /**
     * Pitch of the sound of a prisoner put on a seat.
     */
    public static final float SIT_PITCH = 0.9F;

    private static final EntityDataAccessor<Long> STRUGGLE_START = SynchedEntityData.defineId(PrisonSeatEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> STRUGGLE_TICKS = SynchedEntityData.defineId(PrisonSeatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ESCAPABLE = SynchedEntityData.defineId(PrisonSeatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final float GET_OFF_PITCH = 1.1F;
    private static final float STRENGTH_TICKS = 10.0F;
    private static final float STRUGGLE_EASE_TICKS = 6.0F;
    private static final int PULL_TICK = 3;
    private static final int JERK_TICK = 15;
    private static final float STRUGGLE_VOLUME = 0.6F;
    private static final float STRUGGLE_PITCH = 0.75F;
    private static final float STRUGGLE_PITCH_STEP = 0.1F;
    private static final long STRUGGLE_PITCHES = 3L;

    private static final String EXECUTION_START_TAG = "ExecutionStart";
    private static final String EXECUTION_HEALTH_TAG = "ExecutionHealth";

    private final Escape escape = new Escape();
    private long executionStart = Long.MIN_VALUE;
    private float executionHealth;
    private boolean prisonerDied;
    private float struggle;
    private double struggleTime;
    private float strength = -1.0F;
    private double strengthTime;
    private @Nullable PrisonBlockEntity reportedTo;

    /**
     * Creates a seat, also used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    protected PrisonSeatEntity(EntityType<? extends PrisonSeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = false;
        setNoGravity(true);
        setInvulnerable(true);
    }

    /**
     * Creates the seat of a prison block in the middle of the floor of its main part.
     *
     * @param type   type of the seat
     * @param level  level of the block
     * @param main   position of its main part
     * @param facing side the front of the block faces
     */
    protected PrisonSeatEntity(EntityType<? extends PrisonSeatEntity> type, Level level, BlockPos main, Direction facing) {
        this(type, level);

        Vec3 floor = Vec3.atBottomCenterOf(main);

        moveTo(floor.x, floor.y, floor.z, facing.toYRot(), 0.0F);
    }

    /**
     * Returns the block entity of the prison the seat stands in.
     *
     * @return the block entity, or {@code null} if the block is gone
     */
    public @Nullable PrisonBlockEntity getPrison() {
        return level().getBlockEntity(blockPosition()) instanceof PrisonBlockEntity prison ? prison : null;
    }

    /**
     * Tells whether the seat also holds its prisoner while the block is open.
     *
     * @return {@code false} by default
     */
    public boolean holdsWhileOpen() {
        return false;
    }

    /**
     * Tells whether a living prisoner is heard getting off the seat ({@link #removePassenger}).
     *
     * @param prison   block entity of the block
     * @param prisoner the prisoner
     * @return by default whether the block opens without a sound of its own
     */
    protected boolean isHeardGettingOff(PrisonBlockEntity prison, LivingEntity prisoner) {
        return !prison.hasMoveSounds();
    }

    /**
     * Tells whether the block can hold a prisoner in its present state, beyond being closed ({@link Prisons#isValid}).
     *
     * @param prison block entity of the block
     * @return {@code true} by default
     */
    public boolean canHold(PrisonBlockEntity prison) {
        return true;
    }

    /**
     * Tells whether a player can get out by itself ({@link Escape}) in the present state of the block, beyond being
     * unlocked.
     *
     * @param prison block entity of the block
     * @return by default whether the block can hold a prisoner now
     */
    public boolean canEscape(PrisonBlockEntity prison) {
        return canHold(prison);
    }

    /**
     * Strikes at once when the prisoner leaves the game during an execution that ends at a scheduled moment
     * ({@link Prisons#onLeave}). Runs on the server.
     *
     * @param level level of the seat
     */
    public void finishExecution(ServerLevel level) {
    }

    /**
     * Tells whether the block kills its prisoner little by little now, by ticks that stop while nobody is held. They start
     * again when a player who left the game comes back on its seat.
     *
     * @param state state of the main part
     * @return {@code false} by default
     */
    protected boolean isExecuting(BlockState state) {
        return false;
    }

    /**
     * Returns the health the damage of a slow execution is a share of: what the prisoner had at its first hit, or more if
     * it was healed above that since, so a weakened prisoner dies as slowly as a healthy one. Another execution starts
     * anew. Called on the server before every hit.
     *
     * @param prisoner the prisoner
     * @param start    game time the execution started at, which tells it from an earlier one
     * @return the health in health points
     */
    public float getExecutionHealth(LivingEntity prisoner, long start) {
        this.executionHealth = this.executionStart == start ? Math.max(this.executionHealth, prisoner.getHealth()) : prisoner.getHealth();
        this.executionStart = start;
        return this.executionHealth;
    }

    /**
     * Returns the settings of the block of the seat, read on the server.
     *
     * @return the current settings
     */
    public abstract PrisonBreakConfig getSettings();

    /**
     * Returns the sound clients play again and again while the prisoner tries to get out.
     *
     * @return wood by default
     */
    protected SoundEvent getStruggleSound() {
        return SoundEvents.WOOD_HIT;
    }

    /**
     * Tells whether the prisoner's hands are bound, so it uses, hits and breaks nothing ({@link Prisons#isHeld}).
     *
     * @return {@code true} by default
     */
    public boolean bindsHands() {
        return true;
    }

    /**
     * Tells whether the prisoner's body is kept facing the front of the block and its head turned within
     * {@link Leading#MAX_HEAD_TURN} of it; otherwise it turns freely.
     *
     * @return {@code true} by default
     */
    protected boolean limitsTurn() {
        return true;
    }

    /**
     * Tells whether rain falling on the block wets the prisoner, whose feet and head vanilla finds under the block or
     * inside it.
     *
     * @return {@code true} by default
     */
    public boolean letsRainIn() {
        return true;
    }

    /**
     * Returns the point where everything a prisoner dying here drops lies ({@link Prisons#dropInPlace}).
     *
     * @return the point in the level, or {@code null} for vanilla's drops, by default
     */
    public @Nullable Vec3 getDropPoint() {
        return null;
    }

    /**
     * Returns where the feet of the prisoner go.
     *
     * @param passenger the prisoner
     * @return the position
     */
    protected abstract Vec3 getRiderPosition(Entity passenger);

    /**
     * Checks once after the seat appears or is loaded that its block still holds the prisoner ({@link #settle}), and
     * removes a seat nobody rides any more ({@link Prisons#onLeft}), once a block still closing has shut; a player on it may try to get out ({@link Escape}). Vanilla's entity tick
     * (fire, water, portals) is left out, and clients only play the sounds of such an attempt.
     */
    @Override
    public void tick() {
        if (level().isClientSide) {
            if (isStruggling())
                playStruggle();

            return;
        }

        if (getFirstPassenger() instanceof Player player)
            this.escape.tick(this, player);
        else if (getFirstPassenger() instanceof Mob mob)
            this.escape.tickMob(this, mob);

        if (this.tickCount <= 1)
            settle();

        if (getPassengers().isEmpty() && !isClosing()) {
            discard();
            Prisons.onLeft(this, this.prisonerDied);
        }
    }

    /**
     * Tells whether the block still closes: it does not open again in the middle of that.
     *
     * @return {@code true} while it moves shut
     */
    private boolean isClosing() {
        PrisonBlockEntity prison = getPrison();

        return prison != null && !prison.isOpen() && prison.isMoving();
    }

    /**
     * Lets the prisoner of a seat that just appeared or was loaded go if its block does not hold it any more
     * ({@link Prisons#isValid}), otherwise goes on with an execution its absence has stopped ({@link #isExecuting}). A tick
     * already scheduled stays the only one.
     */
    private void settle() {
        if (!Prisons.isValid(this)) {
            ejectPassengers();
            return;
        }

        BlockState state = level().getBlockState(blockPosition());

        if (isExecuting(state))
            level().scheduleTick(blockPosition(), state.getBlock(), 1);
    }

    /**
     * Tells the block on a client whose seat this is, so its renderer finds the prisoner without searching. The block is
     * looked up only when it is new or has forgotten the seat.
     */
    protected void report() {
        if (!level().isClientSide || this.reportedTo != null && !this.reportedTo.isRemoved() && this.reportedTo.getSeat() == this)
            return;

        this.reportedTo = getPrison();

        if (this.reportedTo != null)
            this.reportedTo.setSeat(this);
    }

    /**
     * Places the prisoner where the block holds it and turns it to the front unless the seat lets it turn
     * ({@link #limitsTurn}). Called on every side each tick.
     *
     * @param passenger    the prisoner
     * @param moveFunction moves the prisoner
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        Vec3 place = getRiderPosition(passenger);

        moveFunction.accept(passenger, place.x, place.y, place.z);

        if (limitsTurn())
            limitTurn(passenger);
    }

    /**
     * Limits the view of the own player as it turns, so it never shows more than the server lets it keep.
     *
     * @param passenger the prisoner
     */
    @Override
    public void onPassengerTurned(Entity passenger) {
        if (limitsTurn())
            limitTurn(passenger);
    }

    /**
     * Keeps the body of the prisoner facing the front and its head within {@link Leading#MAX_HEAD_TURN} of it.
     *
     * @param passenger the prisoner
     */
    private void limitTurn(Entity passenger) {
        float yaw = getYRot();

        passenger.setYBodyRot(yaw);

        if (!(passenger instanceof Player)) {
            passenger.setYRot(yaw);
            passenger.setYHeadRot(yaw + Leading.limitHeadTurn(passenger.getYHeadRot() - yaw));
            return;
        }

        float turn = Mth.wrapDegrees(passenger.getYRot() - yaw);
        float change = Leading.limitHeadTurn(turn) - turn;

        passenger.yRotO += change;
        passenger.setYRot(passenger.getYRot() + change);
        passenger.setYHeadRot(passenger.getYRot());
    }

    /**
     * Tells whether the standing prisoner touches no block at a place.
     *
     * @param passenger the prisoner
     * @param position  position of its feet
     * @return {@code true} if it fits there
     */
    protected boolean fits(LivingEntity passenger, Vec3 position) {
        AABB box = passenger.getDimensions(Pose.STANDING).makeBoundingBox(position);

        for (VoxelShape shape : level().getBlockCollisions(passenger, box)) {
            if (!shape.isEmpty())
                return false;
        }

        return true;
    }

    /**
     * Returns the way the block faces.
     *
     * @return the horizontal unit vector
     */
    protected Vec3 getFront() {
        return Vec3.atLowerCornerOf(getDirection().getNormal());
    }

    /**
     * Returns the side to the right of the front.
     *
     * @return the horizontal unit vector
     */
    protected Vec3 getRight() {
        return Vec3.atLowerCornerOf(getDirection().getClockWise().getNormal());
    }

    /**
     * A seat holds one prisoner.
     *
     * @param passenger unused
     * @return {@code true} while nobody rides it
     */
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    /**
     * Seats the prisoner and tells a player at once, so its view is eased to the seat ({@link EasedSeat#announce}).
     *
     * @param passenger the prisoner
     */
    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);

        if (passenger instanceof ServerPlayer player)
            EasedSeat.announce(this, player);
    }

    /**
     * The view of a new prisoner is eased to the place the block holds it in.
     *
     * @param passenger the prisoner
     * @return always {@code true}
     */
    @Override
    public boolean easesView(Entity passenger) {
        return true;
    }

    /**
     * Notes whether the prisoner died and lets everyone near hear a living one get off on the server ({@link #isHeardGettingOff}).
     * Silent when the block is gone, the seat is unloaded or the prisoner died or left the game.
     *
     * @param passenger the prisoner
     */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        this.prisonerDied = passenger instanceof LivingEntity rider && rider.isDeadOrDying();

        if (level().isClientSide || isRemoved() || passenger.isRemoved() || !(passenger instanceof LivingEntity prisoner) || !prisoner.isAlive()
                || prisoner instanceof ServerPlayer player && player.hasDisconnected())
            return;

        PrisonBlockEntity prison = getPrison();

        if (prison != null && isHeardGettingOff(prison, prisoner))
            Shackles.playAt(prisoner, SoundEvents.ARMOR_EQUIP_LEATHER, GET_OFF_PITCH);
    }

    /**
     * Pistons leave the seat where its block stands.
     *
     * @return always {@link PushReaction#IGNORE}
     */
    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /**
     * Plays the sound of the attempt to get out twice per heave, as the prisoner starts to pull and in the middle of it, at
     * the same moments and pitches on every client, told from its start.
     */
    private void playStruggle() {
        long ticks = level().getGameTime() - this.entityData.get(STRUGGLE_START);

        long heave = ticks % HEAVE_TICKS;

        if (heave == PULL_TICK || heave == JERK_TICK)
            level().playLocalSound(getX(), getY() + 1.0, getZ(), getStruggleSound(), SoundSource.BLOCKS, STRUGGLE_VOLUME,
                    STRUGGLE_PITCH + ticks / HEAVE_TICKS % STRUGGLE_PITCHES * STRUGGLE_PITCH_STEP
                            + (heave == JERK_TICK ? STRUGGLE_PITCH_STEP : 0.0F), false);
    }

    /**
     * Returns the attempts of the prisoner to get out alone. Only used on the server.
     *
     * @return the attempts of this seat
     */
    public Escape getEscape() {
        return this.escape;
    }

    /**
     * Starts or ends an attempt of the prisoner to get out, sent to every client. Called on the server.
     *
     * @param ticks length of the attempt, 0 to end the running one
     */
    public void setStruggle(int ticks) {
        if (ticks > 0)
            this.entityData.set(STRUGGLE_START, level().getGameTime());

        this.entityData.set(STRUGGLE_TICKS, ticks);
    }

    /**
     * Sets whether the settings let the prisoner get out alone, sent to every client when it changes. Called on the server.
     *
     * @param escapable {@code true} if they do
     */
    public void setEscapable(boolean escapable) {
        this.entityData.set(ESCAPABLE, escapable);
    }

    /**
     * Tells whether the settings let the prisoner get out alone, on every side.
     *
     * @return {@code true} if they do
     */
    public boolean isEscapable() {
        return this.entityData.get(ESCAPABLE);
    }

    /**
     * Returns the time since the last attempt started, going on after its end, so the moves ease out without a jump.
     *
     * @param partialTick fraction of the current tick
     * @return the time in ticks, never negative
     */
    public float getStruggleTicks(float partialTick) {
        return Math.max(0.0F, level().getGameTime() - this.entityData.get(STRUGGLE_START) + partialTick);
    }

    /**
     * Tells whether the prisoner is trying to get out, on every side.
     *
     * @return {@code true} during an attempt
     */
    public boolean isStruggling() {
        return this.entityData.get(STRUGGLE_TICKS) > 0;
    }

    /**
     * Tells whether the running attempt has lasted long enough.
     *
     * @return {@code true} once its time is over
     */
    public boolean isStruggleOver() {
        return getStruggleProgress(0.0F) >= 1.0F;
    }

    /**
     * Returns how far the running attempt is.
     *
     * @param partialTick fraction of the current tick
     * @return the share, 0 to 1, 0 without an attempt
     */
    public float getStruggleProgress(float partialTick) {
        int ticks = this.entityData.get(STRUGGLE_TICKS);

        return ticks <= 0 ? 0.0F : Mth.clamp((level().getGameTime() - this.entityData.get(STRUGGLE_START) + partialTick) / ticks, 0.0F, 1.0F);
    }

    /**
     * Returns how strongly the prisoner is drawn struggling: it eases in and out around an attempt, so no pose jumps.
     * Further calls in the same frame return the same value. Client only.
     *
     * @param partialTick fraction of the current tick
     * @return the share, 0 to 1
     */
    public float getStruggle(float partialTick) {
        boolean struggling = isStruggling();

        if (!struggling && this.struggle == 0.0F)
            return 0.0F;

        double time = level().getGameTime() + (double) partialTick;
        double passed = this.struggle == 0.0F ? Math.min(1.0, time - this.struggleTime) : time - this.struggleTime;

        this.struggle = Mth.approach(this.struggle, struggling ? 1.0F : 0.0F, (float) Math.max(0.0, passed) / STRUGGLE_EASE_TICKS);
        this.struggleTime = time;
        return Easing.smooth(this.struggle);
    }

    /**
     * Syncs the running attempt to get out, when it started and how long it lasts, and when the next one can start.
     */
    @Override
    protected void defineSynchedData() {
        this.entityData.define(STRUGGLE_START, 0L);
        this.entityData.define(STRUGGLE_TICKS, 0);
        this.entityData.define(ESCAPABLE, false);
    }

    /**
     * Reads the wait for the next attempt to get out and the health a running execution goes by; vanilla reads the place and rotation.
     *
     * @param tag data of the seat
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.escape.load(this, tag);

        if (tag.contains(EXECUTION_START_TAG)) {
            this.executionStart = tag.getLong(EXECUTION_START_TAG);
            this.executionHealth = tag.getFloat(EXECUTION_HEALTH_TAG);
        }
    }

    /**
     * Saves the wait for the next attempt to get out and the health a running execution goes by; vanilla writes the place and rotation.
     *
     * @param tag data of the seat
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        this.escape.save(this, tag);

        if (this.executionHealth > 0.0F) {
            tag.putLong(EXECUTION_START_TAG, this.executionStart);
            tag.putFloat(EXECUTION_HEALTH_TAG, this.executionHealth);
        }
    }

    /**
     * Returns the strength of the prisoner on this client: one less the cube of the share of its health lost, so it
     * stays strong for long and weakens near the end (0.875 at half health, 0.49 at a fifth), 0 once it is dying,
     * followed smoothly over about half a second, so its struggle does not jump at every hit. The first call
     * takes the share at once; further calls in the same frame return the same value. Client only.
     *
     * @param prisoner    the prisoner
     * @param partialTick fraction of the current tick
     * @return the strength, 0 to 1
     */
    public float getStrength(LivingEntity prisoner, float partialTick) {
        double time = level().getGameTime() + (double) partialTick;
        float lost = 1.0F - Mth.clamp(prisoner.getHealth() / prisoner.getMaxHealth(), 0.0F, 1.0F);
        float target = prisoner.isDeadOrDying() ? 0.0F : 1.0F - lost * lost * lost;

        if (this.strength < 0.0F || time < this.strengthTime) {
            this.strength = target;
        } else if (time > this.strengthTime) {
            this.strength += (target - this.strength) * (1.0F - (float) Math.exp(-(time - this.strengthTime) / STRENGTH_TICKS));
        }

        this.strengthTime = time;
        return this.strength;
    }
}
