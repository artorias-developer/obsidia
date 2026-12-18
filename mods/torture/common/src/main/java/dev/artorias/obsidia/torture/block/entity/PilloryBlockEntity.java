package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of the main part of a pillory: its lock and the movement of its upper board, counted by clients (see
 * {@link PrisonBlockEntity}).
 */
public class PilloryBlockEntity extends PrisonBlockEntity {
    /**
     * Length of the opening animation, in ticks.
     */
    public static final int OPEN_TICKS = 21;
    /**
     * Length of the closing animation, in ticks.
     */
    public static final int CLOSE_TICKS = 19;

    private static final int LIFT_TICK = 4;
    private static final int BOARD_HIT_TICK = 10;
    private static final int HASP_HIT_TICK = 17;
    private static final float HASP_VOLUME = 0.5F;
    private static final float HASP_PITCH = 1.6F;
    private static final float BOARD_VOLUME = 1.0F;
    private static final float BOARD_PITCH = 0.8F;

    /**
     * Creates the block entity of a pillory.
     *
     * @param pos   position of the main part
     * @param state state of the main part
     */
    public PilloryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PILLORY, pos, state);
    }

    /**
     * Plays the sounds at their moments of the animations: opening, the iron hasp flips up and the board is lifted;
     * closing, the board hits the lower one and the hasp claps shut.
     *
     * @param level level of the pillory
     * @param open  whether the board opens
     */
    @Override
    protected void playMoveSounds(Level level, boolean open) {
        if (open) {
            playLater(SoundEvents.IRON_TRAPDOOR_OPEN, HASP_VOLUME, HASP_PITCH, 0);
            playLater(SoundEvents.WOODEN_TRAPDOOR_OPEN, BOARD_VOLUME, BOARD_PITCH, LIFT_TICK);
        } else {
            playLater(SoundEvents.WOODEN_TRAPDOOR_CLOSE, BOARD_VOLUME, BOARD_PITCH, BOARD_HIT_TICK);
            playLater(SoundEvents.IRON_TRAPDOOR_CLOSE, HASP_VOLUME, HASP_PITCH, HASP_HIT_TICK);
        }
    }

    /**
     * Returns the length of the opening or closing animation of the board.
     *
     * @param open whether it opens
     * @return {@link #OPEN_TICKS} or {@link #CLOSE_TICKS}
     */
    @Override
    protected int getMoveTicks(boolean open) {
        return open ? OPEN_TICKS : CLOSE_TICKS;
    }
}
