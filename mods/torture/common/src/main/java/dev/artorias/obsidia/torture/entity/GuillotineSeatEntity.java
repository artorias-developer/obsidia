package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.GuillotineBlade;
import dev.artorias.obsidia.torture.block.entity.GuillotineBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Guillotines;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Seat of a guillotine ({@link PrisonSeatEntity}): it stands in the main part and holds the prisoner lying face down on
 * the bench with its neck in the boards. The entity is placed so that its eyes are in the middle of the head, in front
 * of the boards, where the head can be clicked and whipped and a player looks out of it; clients draw the body lying
 * from the neck ({@link #getNeck}).
 */
public class GuillotineSeatEntity extends PrisonSeatEntity {
    /**
     * How far behind the middle of the main part the neck lies, in pixels.
     */
    public static final float NECK_BEHIND_PIXELS = 1.5F;
    /**
     * Height of the neck over the bottom of the main part, in pixels.
     */
    public static final float NECK_HEIGHT_PIXELS = 11.0F;

    private static final double NECK_HEIGHT = NECK_HEIGHT_PIXELS / ModelUnits.PIXELS_PER_BLOCK;
    private static final double NECK_BEHIND = NECK_BEHIND_PIXELS / ModelUnits.PIXELS_PER_BLOCK;
    private static final double HEAD_AHEAD = 2.5 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double BENCH_TOP = 9.25 / ModelUnits.PIXELS_PER_BLOCK;

    /**
     * Creates a seat, also used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    public GuillotineSeatEntity(EntityType<? extends GuillotineSeatEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates the seat of a guillotine.
     *
     * @param level  level of the guillotine
     * @param main   position of its main part
     * @param facing side the front of the guillotine faces
     */
    public GuillotineSeatEntity(Level level, BlockPos main, Direction facing) {
        super(ModEntities.GUILLOTINE_SEAT, level, main, facing);
    }

    /**
     * Returns the point where the neck of the prisoner lies: in the middle of the neck hole, under the blade.
     *
     * @return the point in the level
     */
    public Vec3 getNeck() {
        return position().add(getFront().scale(-NECK_BEHIND)).add(0.0, NECK_HEIGHT, 0.0);
    }

    /**
     * Holds a prisoner only while the blade is up, so the head never lies where the blade stands.
     *
     * @param prison block entity of the guillotine
     * @return {@code true} if the blade is up
     */
    @Override
    public boolean canHold(PrisonBlockEntity prison) {
        return prison instanceof GuillotineBlockEntity guillotine && guillotine.getBlade() == GuillotineBlade.UP;
    }

    /**
     * Lets a falling blade strike at once ({@link Guillotines#strikeNow}).
     *
     * @param level level of the seat
     */
    @Override
    public void finishExecution(ServerLevel level) {
        Guillotines.strikeNow(level, blockPosition());
    }

    /**
     * Places the prisoner so that its eyes are in the middle of the head in front of the boards.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    protected Vec3 getRiderPosition(Entity passenger) {
        return position().add(getFront().scale(HEAD_AHEAD)).add(0.0, NECK_HEIGHT - passenger.getEyeHeight(), 0.0);
    }

    /**
     * Places the prisoner and lays its hitbox down along the bench, as it is drawn ({@code GuillotinePose}): from the
     * front of the head, half the width of the entity ahead of its eyes, back over its height, as wide and as thick as
     * the entity is wide around the eyes. So the body can be hit and clicked where it lies, and nothing reaches into the
     * floor. Both sides do it each tick after placing it; any other move of the prisoner gives it vanilla's box until
     * then, and getting off gives it back for good. The seat takes the same box, so others stand on the body
     * ({@link #canBeCollidedWith}). On a client it also tells the guillotine whose seat this is ({@link #report}), so its renderer hides the
     * straps lying on the empty bench. Only the prisoner of a guillotine pays for it.
     *
     * @param passenger    the prisoner
     * @param moveFunction moves the prisoner
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);

        double half = passenger.getBbWidth() / 2.0;
        Vec3 eyes = new Vec3(passenger.getX(), passenger.getEyeY(), passenger.getZ());
        Vec3 front = getFront();
        Vec3 side = getRight().scale(half);
        Vec3 corner = eyes.add(front.scale(half)).add(side).subtract(0.0, half, 0.0);
        Vec3 opposite = eyes.add(front.scale(half - passenger.getBbHeight())).subtract(side).add(0.0, half, 0.0);

        AABB box = new AABB(corner, opposite);

        passenger.setBoundingBox(box);
        setBoundingBox(box);
        report();
    }

    /**
     * Makes the body lying on the bench solid, as a boat is, so others stand on it instead of being pushed off by it;
     * the seat has the hitbox of the body ({@link #positionRider}), and vanilla leaves the prisoner out of collisions
     * with its own seat.
     *
     * @return {@code true} while somebody rides the seat
     */
    @Override
    public boolean canBeCollidedWith() {
        return isVehicle();
    }

    /**
     * Lets the prisoner off beside the bench, on the right or the left, or behind it when both are taken, otherwise on
     * the bench.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 bench = position().subtract(getFront());

        for (Vec3 place : new Vec3[]{bench.add(getRight()), bench.subtract(getRight()), bench.subtract(getFront())}) {
            if (fits(passenger, place))
                return place;
        }

        return bench.add(0.0, BENCH_TOP, 0.0);
    }

    /**
     * Returns where the drops of a prisoner lie: in the basket, with its head ({@link Guillotines#getBasket}).
     *
     * @return the point in the level
     */
    @Override
    public Vec3 getDropPoint() {
        return Guillotines.getBasket(blockPosition(), getDirection());
    }

    /**
     * Returns the settings of this block.
     *
     * @return the current settings
     */
    @Override
    public PrisonBreakConfig getSettings() {
        return TortureConfig.get().guillotine;
    }
}
