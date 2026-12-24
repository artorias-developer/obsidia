package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible vehicle in the main part of a prison block (a cage, a pillory, a guillotine, a gallows, a burning stake) that its prisoner rides, so vanilla
 * holds the prisoner in place, tells every client and saves it: a mob with the chunk, a player with their own data, so
 * leaving the game does not free them. It faces like its block, places the rider where the block holds it and keeps its
 * body turned to the front. It exists only while somebody rides it; the server does nothing for it per tick but a look at
 * its passengers. The rules around it are in {@link Prisons}.
 */
public abstract class PrisonSeatEntity extends Entity {
    private static final float STRENGTH_TICKS = 10.0F;

    private float strength = -1.0F;
    private double strengthTime;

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
     * Tells whether the block can hold a prisoner in its present state, beyond being closed ({@link Prisons#isValid}).
     *
     * @param prison block entity of the block
     * @return {@code true} by default
     */
    public boolean canHold(PrisonBlockEntity prison) {
        return true;
    }

    /**
     * Tells whether the prisoner may get off by itself (sneaking) while the block is not locked and it wears no
     * shackles.
     *
     * @return {@code true} by default
     */
    public boolean canLeaveAlone() {
        return true;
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
     * Returns where the feet of the prisoner go.
     *
     * @param passenger the prisoner
     * @return the position
     */
    protected abstract Vec3 getRiderPosition(Entity passenger);

    /**
     * Checks once after the seat appears or is loaded that its block still holds the prisoner, and removes a seat nobody
     * rides any more ({@link Prisons#onLeft}). Vanilla's entity tick (fire, water, portals) is left out, and clients do
     * nothing.
     */
    @Override
    public void tick() {
        if (level().isClientSide)
            return;

        if (this.tickCount <= 1 && !Prisons.isValid(this))
            ejectPassengers();

        if (getPassengers().isEmpty()) {
            discard();
            Prisons.onLeft(this);
        }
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
     * Pistons leave the seat where its block stands.
     *
     * @return always {@link PushReaction#IGNORE}
     */
    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /**
     * The seat has no synced data of its own.
     */
    @Override
    protected void defineSynchedData() {
    }

    /**
     * The seat saves nothing but its place and rotation, which vanilla reads.
     *
     * @param tag unused
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    /**
     * The seat saves nothing but its place and rotation, which vanilla writes.
     *
     * @param tag unused
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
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
