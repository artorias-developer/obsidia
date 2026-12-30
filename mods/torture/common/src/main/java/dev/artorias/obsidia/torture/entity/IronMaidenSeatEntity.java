package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.torture.block.entity.IronMaidenBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.IronMaidens;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Seat of an iron maiden ({@link PrisonSeatEntity}): it stands in the lowest part and holds the prisoner standing in the
 * middle of the floor, between the open doors until somebody shuts them on it.
 */
public class IronMaidenSeatEntity extends PrisonSeatEntity {
    private static final double DISMOUNT_DISTANCE = 1.1;
    private static final String SHUT_KEY = "ShutAt";

    private long shutAt;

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
        return position().add(0.0, IronMaidens.FLOOR - IronMaidens.getSink(passenger), 0.0);
    }

    /**
     * Places the prisoner and, on a client, tells the iron maiden whose seat this is, so its renderer hides the straps
     * hanging on the wall ({@link #report}).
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
     * The prisoner is held between the open doors; closing them kills it.
     *
     * @return always {@code true}
     */
    @Override
    public boolean holdsWhileOpen() {
        return true;
    }

    /**
     * Notes on the server that the doors shut on this prisoner.
     *
     * @param time game time of the closing, the same as the iron maiden notes ({@link IronMaidenBlockEntity#setShutAt})
     */
    public void setShutAt(long time) {
        this.shutAt = time;
    }

    /**
     * Holds a prisoner between open doors, and behind shut ones only if they shut on it: a player who left the game before
     * and comes back is let out, one that survived the spikes stays.
     *
     * @param prison block entity of the iron maiden
     * @return {@code true} if it stays
     */
    @Override
    public boolean canHold(PrisonBlockEntity prison) {
        return prison.isOpen() || prison instanceof IronMaidenBlockEntity maiden && maiden.getShutAt() == this.shutAt;
    }

    /**
     * Lets shutting doors kill at once ({@link IronMaidens#killNow}).
     *
     * @param level level of the seat
     */
    @Override
    public void finishExecution(ServerLevel level) {
        IronMaidens.killNow(level, blockPosition());
    }

    /**
     * Reads when the doors shut on the prisoner, besides what every seat keeps.
     *
     * @param tag data of the seat
     */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.shutAt = tag.getLong(SHUT_KEY);
    }

    /**
     * Saves when the doors shut on the prisoner, besides what every seat keeps.
     *
     * @param tag data of the seat
     */
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong(SHUT_KEY, this.shutAt);
    }

    /**
     * The prisoner is heard stepping out of open doors, whose own sound is long over, but not when its shackles were just
     * taken off, which is heard instead.
     *
     * @param prison   block entity of the iron maiden
     * @param prisoner the prisoner
     * @return {@code true} if the doors are open and it wears shackles
     */
    @Override
    protected boolean isHeardGettingOff(PrisonBlockEntity prison, LivingEntity prisoner) {
        return prison.isOpen() && Shackles.isShackled(prisoner);
    }

    /**
     * Lets only a living prisoner get out alone.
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
     * The prisoner strains against the iron around it.
     *
     * @return the sound of iron
     */
    @Override
    protected SoundEvent getStruggleSound() {
        return SoundEvents.METAL_HIT;
    }
}
