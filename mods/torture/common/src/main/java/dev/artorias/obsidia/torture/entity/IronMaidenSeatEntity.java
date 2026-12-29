package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.IronMaidens;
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
import net.minecraft.world.phys.Vec3;

/**
 * Seat of an iron maiden ({@link PrisonSeatEntity}): it stands in the lowest part and holds the prisoner standing in the
 * middle of the floor while the doors shut on it.
 */
public class IronMaidenSeatEntity extends PrisonSeatEntity {
    private static final double DISMOUNT_DISTANCE = 1.1;

    /**
     * Creates a seat, also used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    public IronMaidenSeatEntity(EntityType<? extends IronMaidenSeatEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates the seat of an iron maiden.
     *
     * @param level  level of the iron maiden
     * @param lowest position of its lowest part
     * @param facing side the doors face
     */
    public IronMaidenSeatEntity(Level level, BlockPos lowest, Direction facing) {
        super(ModEntities.IRON_MAIDEN_SEAT, level, lowest, facing);
    }

    /**
     * Places the prisoner in the middle of the floor. One taller than the inside (a wither skeleton) stands lower, its feet
     * in the thick base, so its head does not look out of the head of the iron maiden.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    protected Vec3 getRiderPosition(Entity passenger) {
        double sink = Mth.clamp(passenger.getBbHeight() - IronMaidens.INNER_HEIGHT, 0.0, IronMaidens.FLOOR);

        return position().add(0.0, IronMaidens.FLOOR - sink, 0.0);
    }

    /**
     * Lets the prisoner off in front of the doors, or on the floor if something stands there.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 front = position().add(getFront().scale(DISMOUNT_DISTANCE));

        return fits(passenger, front) ? front : getDropPoint();
    }

    /**
     * Returns where the drops of a prisoner lie: in the middle of the floor.
     *
     * @return the point in the level
     */
    @Override
    public Vec3 getDropPoint() {
        return position().add(0.0, IronMaidens.FLOOR, 0.0);
    }

    /**
     * Lets only a living prisoner, one that survived the spikes, get out alone.
     *
     * @param prison block entity of the iron maiden
     * @return {@code true} if it is alive
     */
    @Override
    public boolean canEscape(PrisonBlockEntity prison) {
        return getFirstPassenger() instanceof LivingEntity prisoner && prisoner.isAlive();
    }

    /**
     * The head of the iron maiden keeps the rain off its prisoner.
     *
     * @return always {@code false}
     */
    @Override
    public boolean letsRainIn() {
        return false;
    }

    /**
     * Returns the settings of this block.
     *
     * @return the current settings
     */
    @Override
    public PrisonBreakConfig getSettings() {
        return TortureConfig.get().ironMaiden;
    }

    /**
     * The prisoner pushes against the doors.
     *
     * @return the sound of iron
     */
    @Override
    protected SoundEvent getStruggleSound() {
        return SoundEvents.METAL_HIT;
    }
}
