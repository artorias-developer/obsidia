package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Seat of a cage ({@link PrisonSeatEntity}): it stands in the lower part and keeps the prisoner standing in the middle
 * of the floor, drawn standing ({@code LivingEntityRendererMixin}). The prisoner cannot walk, only turn freely; its hands stay free, so a player can pick the lock from
 * inside. It never gets off by itself: opening the door lets it out.
 */
public class CageSeatEntity extends PrisonSeatEntity {
    /**
     * Creates a seat, also used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    public CageSeatEntity(EntityType<? extends CageSeatEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates the seat of a cage.
     *
     * @param level  level of the cage
     * @param lower  position of its lower part
     * @param facing side the door of the cage faces
     */
    public CageSeatEntity(Level level, BlockPos lower, Direction facing) {
        super(ModEntities.CAGE_SEAT, level, lower, facing);
    }

    /**
     * The prisoner of a cage keeps its hands free.
     *
     * @return always {@code false}
     */
    @Override
    public boolean bindsHands() {
        return false;
    }

    /**
     * The prisoner of a cage turns freely.
     *
     * @return always {@code false}
     */
    @Override
    protected boolean limitsTurn() {
        return false;
    }

    /**
     * The roof of the cage keeps the rain off its prisoner.
     *
     * @return always {@code false}
     */
    @Override
    public boolean letsRainIn() {
        return false;
    }

    /**
     * Also lets a mob stand on the floor while it thinks, which comes after the tick of its seat. Vanilla holds a passenger
     * for falling: a slime would not turn, and a jump of a mob that tries to walk would never end, which keeps its body stuck.
     */
    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide && getFirstPassenger() instanceof Mob mob)
            mob.setOnGround(true);
    }

    /**
     * Places the prisoner in the middle of the floor of the cage.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    protected Vec3 getRiderPosition(Entity passenger) {
        return getFloor();
    }

    /**
     * Lets the prisoner off where it stood, in the middle of the floor.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return getFloor();
    }

    /**
     * Returns the middle of the floor of the cage.
     *
     * @return the middle
     */
    private Vec3 getFloor() {
        return position().add(0.0, Cages.FLOOR, 0.0);
    }

    /**
     * Returns the settings of this block.
     *
     * @return the current settings
     */
    @Override
    public PrisonBreakConfig getSettings() {
        return TortureConfig.get().cage;
    }

    /**
     * The prisoner shakes the bars.
     *
     * @return the sound of iron
     */
    @Override
    protected SoundEvent getStruggleSound() {
        return SoundEvents.CHAIN_HIT;
    }
}
