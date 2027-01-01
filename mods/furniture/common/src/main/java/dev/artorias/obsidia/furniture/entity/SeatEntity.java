package dev.artorias.obsidia.furniture.entity;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.furniture.block.Seat;
import dev.artorias.obsidia.furniture.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Invisible vehicle a sitting player rides, so vanilla holds the player, tells every client and saves the seat with the player. It is
 * there only while somebody sits and never moves.
 */
public class SeatEntity extends Entity {
    private static final float MAX_TURN = 105.0F;
    private static final double RIDING_OFFSET = -0.25;

    /**
     * Creates a seat. Used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    /**
     * Tells whether nobody sits on a block. Works on both sides.
     *
     * @param level level of the block
     * @param pos   its position
     * @return {@code true} if it has no seat
     */
    public static boolean isFree(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty();
    }

    /**
     * Sits a player down on a block. Runs on the server.
     *
     * @param level  level of the block
     * @param pos    its position
     * @param facing side its front faces
     * @param height height of the seat in model pixels
     * @param player the player
     */
    public static void sit(ServerLevel level, BlockPos pos, Direction facing, double height, Player player) {
        SeatEntity seat = new SeatEntity(ModEntities.SEAT, level);
        Vec3 floor = Vec3.atBottomCenterOf(pos);

        seat.moveTo(floor.x, floor.y + height / ModelUnits.PIXELS_PER_BLOCK, floor.z, facing.toYRot(), 0.0F);

        if (level.addFreshEntity(seat) && !player.startRiding(seat))
            seat.discard();
    }

    /**
     * Removes the seat of a block that is gone. Runs on the server.
     *
     * @param level level of the block
     * @param pos   its position
     */
    public static void removeAt(Level level, BlockPos pos) {
        level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).forEach(Entity::discard);
    }

    /**
     * Checks once on the server, after the seat appears or is loaded, that somebody sits on it and its block still stands; the block may
     * be broken while a player who left the game on it is away. Vanilla's entity tick is left out.
     */
    @Override
    public void tick() {
        if (level().isClientSide || this.tickCount > 1)
            return;

        if (getPassengers().isEmpty() || !(level().getBlockState(blockPosition()).getBlock() instanceof Seat))
            discard();
    }

    /**
     * Removes the seat when its player stands up.
     *
     * @param passenger the player
     */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);

        if (!level().isClientSide && !isRemoved())
            discard();
    }

    /**
     * Returns the height of the passenger over the seat. With the offset of a player it is 0.6 blocks below the seat, as on later versions.
     *
     * @return the height in blocks
     */
    @Override
    public double getPassengersRidingOffset() {
        return RIDING_OFFSET;
    }

    /**
     * Places the player and keeps the body turned to the front.
     *
     * @param passenger    the player
     * @param moveFunction moves the player
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);
        limitTurn(passenger);
    }

    /**
     * Limits the view of the own player as it turns.
     *
     * @param passenger the player
     */
    @Override
    public void onPassengerTurned(Entity passenger) {
        limitTurn(passenger);
    }

    /**
     * Keeps the body turned to the front and the view within {@code MAX_TURN} of it, as in a boat.
     *
     * @param passenger the player
     */
    private void limitTurn(Entity passenger) {
        float turn = Mth.wrapDegrees(passenger.getYRot() - getYRot());
        float change = Mth.clamp(turn, -MAX_TURN, MAX_TURN) - turn;

        passenger.setYBodyRot(getYRot());
        passenger.yRotO += change;
        passenger.setYRot(passenger.getYRot() + change);
        passenger.setYHeadRot(passenger.getYRot());
    }

    /**
     * Lets the player off in front of the seat, else beside or behind it, else on top of it. Without a back the way behind comes before the sides.
     *
     * @param passenger the player
     * @return the position of the feet
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Direction front = getDirection();

        boolean back = level().getBlockState(blockPosition()).getBlock() instanceof Seat seat && seat.hasBack();
        Direction[] sides = back ? new Direction[]{front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}
                : new Direction[]{front, front.getOpposite(), front.getClockWise(), front.getCounterClockWise()};

        for (Direction side : sides) {
            Vec3 place = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), blockPosition().relative(side), false);

            if (place != null)
                return place;
        }

        return super.getDismountLocationForPassenger(passenger);
    }

    /**
     * Keeps pistons from moving the seat away from its block.
     *
     * @return always {@link PushReaction#IGNORE}
     */
    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /**
     * Defines no synced data, the position and the turn of the seat are all clients need.
     */
    @Override
    protected void defineSynchedData() {
    }

    /**
     * Reads nothing, the seat has no data of its own.
     *
     * @param tag unused
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    /**
     * Writes nothing, the seat has no data of its own.
     *
     * @param tag unused
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
