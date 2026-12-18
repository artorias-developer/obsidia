package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of the lower part of a cage: its lock and the swing of its door, counted by clients (see
 * {@link PrisonBlockEntity}).
 */
public class CageBlockEntity extends PrisonBlockEntity {
    /**
     * Time the door takes to swing open or closed, in ticks.
     */
    public static final int DOOR_TICKS = 10;

    private static final float DOOR_SOUND_VOLUME = 1.0F;
    private static final float DOOR_SOUND_PITCH = 1.0F;

    /**
     * Creates the block entity of a cage.
     *
     * @param pos   position of the lower part
     * @param state state of the lower part
     */
    public CageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CAGE, pos, state);
    }

    /**
     * Plays the iron door sound.
     *
     * @param level level of the cage
     * @param open  whether the door opens
     */
    @Override
    protected void playMoveSounds(Level level, boolean open) {
        level.playLocalSound(getBlockPos(), open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS,
                DOOR_SOUND_VOLUME, DOOR_SOUND_PITCH, false);
    }

    /**
     * Returns how far the door is open on this client: it moves over {@link #DOOR_TICKS} from the moment the client saw
     * it opened or closed and stands at the end otherwise.
     *
     * @param partialTick fraction of the current tick
     * @return 0 for a closed door, 1 for an open one
     */
    public float getDoorOpening(float partialTick) {
        float moved = Mth.clamp(getMovedTicks(partialTick) / DOOR_TICKS, 0.0F, 1.0F);

        return isOpen() ? moved : 1.0F - moved;
    }

    /**
     * The door swings over {@link #DOOR_TICKS} both ways.
     *
     * @param open unused
     * @return {@link #DOOR_TICKS}
     */
    @Override
    protected int getMoveTicks(boolean open) {
        return DOOR_TICKS;
    }
}
