package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.core.api.Easing;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.block.entity.BurningStakeBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Seat of a burning stake ({@link PrisonSeatEntity}): it stands in the main part and holds the prisoner on the step in
 * front of the post, its back against the post and its hands tied behind it.
 */
public class BurningStakeSeatEntity extends PrisonSeatEntity {
    private static final double FROM_POST = 4.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DISMOUNT_DISTANCE = 1.1;

    private static final float AGONY_TICKS = 15.0F;

    private float agony = -1.0F;
    private double agonyTime;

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
     * around the post ({@link #report}).
     *
     * @param passenger    the prisoner
     * @param moveFunction moves the prisoner
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);
        report();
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

    /**
     * Returns how far the agony of the prisoner has set in on this client: it eases in over {@code AGONY_TICKS} once the
     * fire hurts the prisoner ({@link BurningStakeBlockEntity#isBurning}, never for one protected from fire) and eases out the same way after the
     * fire was put out or the prisoner became protected, from wherever it was, so no pose jumps into another. The first call takes the state at once;
     * further calls in the same frame return the same value. Client only.
     *
     * @param partialTick fraction of the current tick
     * @return the share, 0 for none and 1 for the full agony
     */
    public float getAgony(float partialTick) {
        double time = level().getGameTime() + (double) partialTick;
        float target = getPrison() instanceof BurningStakeBlockEntity stake && stake.isBurning() ? 1.0F : 0.0F;

        this.agony = this.agony < 0.0F ? target
                : Mth.approach(this.agony, target, (float) Math.max(0.0, time - this.agonyTime) / AGONY_TICKS);
        this.agonyTime = time;
        return Easing.smooth(this.agony);
    }

    /**
     * Returns the settings of this block.
     *
     * @return the current settings
     */
    @Override
    public PrisonBreakConfig getSettings() {
        return TortureConfig.get().burningStake;
    }

    /**
     * The prisoner strains against a rope.
     *
     * @return the creak of leather, the closest to a rope pulled tight
     */
    @Override
    protected SoundEvent getStruggleSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER.value();
    }

    /**
     * Lets the prisoner untie itself only until the stake is lit.
     *
     * @param prison block entity of the block
     * @return {@code true} if it can
     */
    @Override
    public boolean canEscape(PrisonBlockEntity prison) {
        return !prison.getBlockState().getValue(BurningStakeBlock.LIT);
    }

    /**
     * The prisoner burns while the stake is lit.
     *
     * @param state state of the main part
     * @return {@code true} if it does
     */
    @Override
    protected boolean isExecuting(BlockState state) {
        return state.getValue(BurningStakeBlock.LIT);
    }
}
