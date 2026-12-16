package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Pillories;
import dev.artorias.obsidia.torture.registry.ModEntities;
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

/**
 * Invisible vehicle in the main part of a pillory that its prisoner rides, so vanilla holds the prisoner in place,
 * tells every client and saves it: a mob with the chunk, a player with their own data, so leaving the game does not
 * free them. It faces like the pillory, places the rider in the boards and keeps its body turned to the front. It exists only
 * while somebody rides it; the server does nothing for it per tick but a look at its passengers.
 */
public class PillorySeatEntity extends Entity {
    private static final double SIDE = 0.5;
    private static final double FORWARD = 2.0 / 16.0;
    private static final double DISMOUNT_DISTANCE = 0.85;

    /**
     * Creates a seat, also used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    public PillorySeatEntity(EntityType<? extends PillorySeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = false;
        setNoGravity(true);
        setInvulnerable(true);
    }

    /**
     * Creates the seat of a pillory.
     *
     * @param level  level of the pillory
     * @param main   middle of the floor of its main part
     * @param facing side the front of the pillory faces
     */
    public PillorySeatEntity(Level level, Vec3 main, Direction facing) {
        this(ModEntities.PILLORY_SEAT, level);
        moveTo(main.x, main.y, main.z, facing.toYRot(), 0.0F);
    }

    /**
     * Checks once after the seat appears or is loaded that its pillory still stands and holds nobody else, and removes
     * a seat nobody rides any more, opening an unlocked pillory its prisoner left. Vanilla's entity tick (fire, water,
     * portals) is left out, and clients do nothing.
     */
    @Override
    public void tick() {
        if (level().isClientSide)
            return;

        if (this.tickCount <= 1 && !Pillories.isValid(this))
            ejectPassengers();

        if (getPassengers().isEmpty()) {
            discard();
            Pillories.onLeft(this);
        }
    }

    /**
     * Places the prisoner in the middle of the boards, a little in front of them, where the neck hole leaves the view
     * free, and turns it to the front. Called on every side each tick.
     *
     * @param passenger    the prisoner
     * @param moveFunction moves the prisoner
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        Vec3 place = getMiddle().add(getFront().scale(FORWARD));

        moveFunction.accept(passenger, place.x, place.y, place.z);
        limitTurn(passenger);
    }

    /**
     * Limits the view of the own player as it turns, so it never shows more than the server lets it keep.
     *
     * @param passenger the prisoner
     */
    @Override
    public void onPassengerTurned(Entity passenger) {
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
     * Lets the prisoner off behind the boards, where its body was, or in front of them when something is in the way,
     * otherwise on top of the pillory.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 step = getFront().scale(DISMOUNT_DISTANCE);
        Vec3 behind = getMiddle().subtract(step);
        Vec3 ahead = getMiddle().add(step);

        if (fits(passenger, behind))
            return behind;

        return fits(passenger, ahead) ? ahead : getMiddle().add(0.0, Pillories.HEIGHT, 0.0);
    }

    /**
     * Tells whether the standing prisoner touches no block at a place.
     *
     * @param passenger the prisoner
     * @param position  position of its feet
     * @return {@code true} if it fits there
     */
    private boolean fits(LivingEntity passenger, Vec3 position) {
        AABB box = passenger.getDimensions(Pose.STANDING).makeBoundingBox(position);

        for (VoxelShape shape : level().getBlockCollisions(passenger, box)) {
            if (!shape.isEmpty())
                return false;
        }

        return true;
    }

    /**
     * Returns the middle of the floor of the pillory, between its two columns.
     *
     * @return the middle
     */
    private Vec3 getMiddle() {
        Vec3 front = getFront();

        return position().add(-front.z * SIDE, 0.0, front.x * SIDE);
    }

    /**
     * Returns the way the pillory faces.
     *
     * @return the horizontal unit vector
     */
    private Vec3 getFront() {
        return Vec3.atLowerCornerOf(getDirection().getNormal());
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
     * Pistons leave the seat where its pillory stands.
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
}
