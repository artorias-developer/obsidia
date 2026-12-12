package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of the lower half of a cage. It holds nothing that is saved or synced: the door follows the
 * {@link CageBlock#OPEN} state of the block. A client notes the game time when that state changes
 * ({@link #setBlockState}) and plays the door sound then, so the door swings ({@link #getDoorOpening}) and sounds the
 * same on every client that sees the change, while a client that loads the cage later shows the door where it stands.
 * The server does nothing for the door.
 */
public class CageBlockEntity extends BlockEntity {
    /**
     * Time the door takes to swing open or closed, in ticks.
     */
    public static final int DOOR_TICKS = 10;

    private static final float DOOR_SOUND_VOLUME = 1.0F;
    private static final float DOOR_SOUND_PITCH = 1.0F;

    private long doorMovedAt = Long.MIN_VALUE;

    /**
     * Creates the block entity of a cage.
     *
     * @param pos   position of the lower half
     * @param state state of the lower half
     */
    public CageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CAGE, pos, state);
    }

    /**
     * Takes the new state of the lower half. Vanilla calls it on both sides whenever the block changes; on a client,
     * when the door was opened or closed, it notes the game time for the swing and plays the iron door sound, with a
     * fixed pitch so that it sounds the same for everyone. Vanilla marks the method deprecated only to keep other code
     * from calling it; overriding it is the one place a client learns of the change without an extra packet.
     *
     * @param state new state of the lower half
     */
    @Override
    public void setBlockState(BlockState state) {
        boolean wasOpen = getBlockState().getValue(CageBlock.OPEN);
        boolean open = state.getValue(CageBlock.OPEN);

        super.setBlockState(state);

        if (this.level == null || !this.level.isClientSide || open == wasOpen)
            return;

        this.doorMovedAt = this.level.getGameTime();
        this.level.playLocalSound(getBlockPos(), open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.BLOCKS, DOOR_SOUND_VOLUME, DOOR_SOUND_PITCH, false);
    }

    /**
     * Returns how far the door is open on this client: it moves over {@link #DOOR_TICKS} from the moment the client saw
     * it opened or closed and stands at the end otherwise.
     *
     * @param partialTick fraction of the current tick
     * @return 0 for a closed door, 1 for an open one
     */
    public float getDoorOpening(float partialTick) {
        boolean open = getBlockState().getValue(CageBlock.OPEN);

        if (this.level == null || this.doorMovedAt == Long.MIN_VALUE)
            return open ? 1.0F : 0.0F;

        float moved = Mth.clamp((this.level.getGameTime() - this.doorMovedAt + partialTick) / DOOR_TICKS, 0.0F, 1.0F);

        return open ? moved : 1.0F - moved;
    }
}
