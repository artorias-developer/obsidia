package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity of the lowest part of an iron maiden: its lock and the movement of its doors, counted by clients (see
 * {@link PrisonBlockEntity}). The server also keeps, for the few ticks until the doors shut on a prisoner, who closed them,
 * never saved or synced, and saves when they last closed, which tells whom they shut on.
 */
public class IronMaidenBlockEntity extends PrisonBlockEntity {
    /**
     * Length of the opening animation, in ticks.
     */
    public static final int OPEN_TICKS = 30;
    /**
     * Length of the closing animation, in ticks.
     */
    public static final int CLOSE_TICKS = 21;
    /**
     * Ticks from the start of the closing until the second door shuts, when the spikes are all the way in.
     */
    public static final int HIT_TICKS = 17;

    private static final int SECOND_OPEN_TICK = 4;
    private static final int FIRST_HIT_TICK = 12;
    private static final float DOOR_VOLUME = 1.0F;
    private static final float OPEN_PITCH = 0.6F;
    private static final float SECOND_OPEN_PITCH = 0.7F;
    private static final float CREAK_VOLUME = 0.5F;
    private static final float CREAK_PITCH = 0.5F;
    private static final float FIRST_HIT_PITCH = 0.7F;
    private static final float HIT_PITCH = 0.55F;

    private static final String SHUT_KEY = "shut_at";

    private @Nullable UUID executioner;
    private long shutAt;

    /**
     * Creates the block entity of an iron maiden.
     *
     * @param pos   position of the lowest part
     * @param state state of the lowest part
     */
    public IronMaidenBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.IRON_MAIDEN, pos, state);
    }

    /**
     * Returns the player who closed the doors on the prisoner, until the doors shut. Server only.
     *
     * @return the id of the player, or {@code null}
     */
    public @Nullable UUID getExecutioner() {
        return this.executioner;
    }

    /**
     * Notes the player who closed the doors on the prisoner, until the doors shut. Server only, never saved.
     *
     * @param executioner the id of the player, or {@code null}
     */
    public void setExecutioner(@Nullable UUID executioner) {
        this.executioner = executioner;
    }

    /**
     * Returns when the doors last closed. Server only.
     *
     * @return the game time, 0 if they never did
     */
    public long getShutAt() {
        return this.shutAt;
    }

    /**
     * Notes when the doors close. Server only.
     *
     * @param time the game time
     */
    public void setShutAt(long time) {
        this.shutAt = time;
        setChanged();
    }

    /**
     * Saves when the doors last closed, besides the lock.
     *
     * @param tag        tag to write to
     * @param registries registry access
     */
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        if (this.shutAt != 0L)
            tag.putLong(SHUT_KEY, this.shutAt);
    }

    /**
     * Reads when the doors last closed, besides the lock.
     *
     * @param tag        tag to read from
     * @param registries registry access
     */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.shutAt = tag.getLong(SHUT_KEY);
    }

    /**
     * Plays the sounds at their moments of the animations: opening, one door creaks open after the other; closing, both
     * creak and shut one after the other.
     *
     * @param level level of the iron maiden
     * @param open  whether the doors open
     */
    @Override
    protected void playMoveSounds(Level level, boolean open) {
        if (open) {
            playLater(SoundEvents.IRON_DOOR_OPEN, DOOR_VOLUME, OPEN_PITCH, 0);
            playLater(SoundEvents.IRON_DOOR_OPEN, DOOR_VOLUME, SECOND_OPEN_PITCH, SECOND_OPEN_TICK);
        } else {
            playLater(SoundEvents.IRON_DOOR_OPEN, CREAK_VOLUME, CREAK_PITCH, 0);
            playLater(SoundEvents.IRON_DOOR_CLOSE, DOOR_VOLUME, FIRST_HIT_PITCH, FIRST_HIT_TICK);
            playLater(SoundEvents.IRON_DOOR_CLOSE, DOOR_VOLUME, HIT_PITCH, HIT_TICKS);
        }
    }

    /**
     * Returns the length of the opening or closing animation of the doors.
     *
     * @param open whether they open
     * @return {@link #OPEN_TICKS} or {@link #CLOSE_TICKS}
     */
    @Override
    protected int getMoveTicks(boolean open) {
        return open ? OPEN_TICKS : CLOSE_TICKS;
    }
}
