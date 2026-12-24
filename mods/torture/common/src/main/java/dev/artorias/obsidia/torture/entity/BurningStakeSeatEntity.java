package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.block.entity.BurningStakeBlockEntity;
import dev.artorias.obsidia.torture.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Seat of a burning stake ({@link PrisonSeatEntity}): it stands in the main part and holds the prisoner on the step in
 * front of the post, its back against the post and its hands tied behind it. It never gets off by itself.
 */
public class BurningStakeSeatEntity extends PrisonSeatEntity {
    private static final double FROM_POST = 4.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DISMOUNT_DISTANCE = 1.1;

    /**
     * Creates a seat, also used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    public BurningStakeSeatEntity(EntityType<? extends BurningStakeSeatEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates the seat of a burning stake.
     *
     * @param level  level of the stake
     * @param main   position of its main part
     * @param facing side the front of the stake faces
     */
    public BurningStakeSeatEntity(Level level, BlockPos main, Direction facing) {
        super(ModEntities.BURNING_STAKE_SEAT, level, main, facing);
    }

    /**
     * Never lets the prisoner off by itself: its hands are tied behind the post.
     *
     * @return always {@code false}
     */
    @Override
    public boolean canLeaveAlone() {
        return false;
    }

    /**
     * Places the prisoner on the step, its back against the front of the post, facing the front.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    protected Vec3 getRiderPosition(Entity passenger) {
        return getPost().add(getFront().scale(FROM_POST)).add(0.0, BurningStakeBlock.STEP_TOP, 0.0);
    }

    /**
     * Places the prisoner and, on a client, tells the stake whose seat this is, so its renderer hides the rope wound
     * around the post. Costs a block entity lookup per tick on a client while somebody is tied.
     *
     * @param passenger    the prisoner
     * @param moveFunction moves the prisoner
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);

        if (level().isClientSide && getPrison() instanceof BurningStakeBlockEntity stake)
            stake.setSeat(this);
    }

    /**
     * Lets the prisoner off on the ground in front of the pyre, else behind it, otherwise on the step.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 post = getPost();
        Vec3 step = getFront().scale(DISMOUNT_DISTANCE);

        for (Vec3 place : new Vec3[]{post.add(step), post.subtract(step)}) {
            if (fits(passenger, place))
                return place;
        }

        return getRiderPosition(passenger);
    }

    /**
     * Returns the middle of the foot of the post, the corner the four columns of the stake share.
     *
     * @return the point in the level
     */
    private Vec3 getPost() {
        return BurningStakeBlock.getPost(blockPosition(), getDirection());
    }
}
