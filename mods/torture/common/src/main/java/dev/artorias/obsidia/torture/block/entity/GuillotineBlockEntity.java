package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.block.GuillotineBlade;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity of the main part of a guillotine: its lock, the movement of its upper board (see
 * {@link PrisonBlockEntity}) and of its blade, both counted by clients. A client notes the game time when the blade starts
 * to rise or falls ({@link #setBlockState}) and plays its sounds then; the end of the rise changes nothing for it, so the
 * blade goes on rising smoothly. A client that loads the guillotine meanwhile gets that time from the server
 * ({@link #getUpdateTag}) and joins in. The server only keeps, for the few ticks of the fall, who pulled the lever, never
 * saved or synced.
 */
public class GuillotineBlockEntity extends PrisonBlockEntity {
    /**
     * Length of the opening animation of the board, in ticks.
     */
    public static final int OPEN_TICKS = 12;
    /**
     * Length of the closing animation of the board, in ticks.
     */
    public static final int CLOSE_TICKS = 11;
    /**
     * Length of the raising animation of the blade, in ticks; the lever holds it after that.
     */
    public static final int RAISE_TICKS = 58;
    /**
     * Ticks from pulling the lever until the blade hits.
     */
    public static final int HIT_TICKS = 8;
    /**
     * Length of the dropping animation of the blade, in ticks.
     */
    public static final int DROP_TICKS = 14;

    private static final String BLADE_MOVED_AT_KEY = "blade_moved_at";
    private static final int BOARD_HIT_TICK = 6;
    private static final int BOARD_BOUNCE_TICK = 9;
    private static final int CRANK_INTERVAL = 6;
    private static final int LEVER_SET_TICK = 50;
    private static final int FALL_TICK = 2;
    private static final int BOUNCE_TICK = 11;
    private static final float BOARD_VOLUME = 1.0F;
    private static final float BOARD_PITCH = 0.8F;
    private static final float BOUNCE_VOLUME = 0.4F;
    private static final float CRANK_VOLUME = 0.6F;
    private static final float CRANK_PITCH = 0.6F;
    private static final float LEVER_VOLUME = 0.5F;
    private static final float LEVER_PITCH = 0.6F;
    private static final float FALL_VOLUME = 0.8F;
    private static final float FALL_PITCH = 0.6F;
    private static final float HIT_VOLUME = 0.8F;
    private static final float HIT_PITCH = 1.2F;

    private long bladeMovedAt = Long.MIN_VALUE;
    private @Nullable UUID executioner;

    /**
     * Creates the block entity of a guillotine.
     *
     * @param pos   position of the main part
     * @param state state of the main part
     */
    public GuillotineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GUILLOTINE, pos, state);
    }

    /**
     * Takes the new state of the main part, see {@link PrisonBlockEntity#setBlockState}; when the blade starts to rise
     * or falls, it also notes the game time for that movement, and a client plays its sounds.
     *
     * @param state new state of the main part
     */
    @Override
    public void setBlockState(BlockState state) {
        GuillotineBlade was = getBlade();

        super.setBlockState(state);

        GuillotineBlade blade = getBlade();

        if (this.level == null || blade == was || blade == GuillotineBlade.UP)
            return;

        this.bladeMovedAt = this.level.getGameTime();

        if (this.level.isClientSide)
            playBladeSounds(blade, 0);
    }

    /**
     * Sends with the chunk, besides the lock, the game time the blade started to rise or fall, only while it does. It is
     * not saved.
     *
     * @param registries registry access
     * @return the synced data of the block
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);

        if (isBladeRising() || isBladeDropping())
            tag.putLong(BLADE_MOVED_AT_KEY, this.bladeMovedAt);

        return tag;
    }

    /**
     * Reads the lock and, on a client that has not seen the blade start to move, when it did; the sounds still to come are
     * played then. A client that saw the start keeps its own time, so the blade does not jump.
     *
     * @param tag        tag to read from
     * @param registries registry access
     */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        if (this.level == null || !this.level.isClientSide || this.bladeMovedAt != Long.MIN_VALUE || !tag.contains(BLADE_MOVED_AT_KEY))
            return;

        this.bladeMovedAt = tag.getLong(BLADE_MOVED_AT_KEY);
        playBladeSounds(getBlade(), (int) getBladeMovedTicks(0.0F));
    }

    /**
     * Tells whether the blade is being wound up.
     *
     * @return {@code true} while the raising animation lasts
     */
    private boolean isBladeRising() {
        return getBlade() == GuillotineBlade.RAISING && this.level != null && this.bladeMovedAt != Long.MIN_VALUE
                && this.level.getGameTime() - this.bladeMovedAt < RAISE_TICKS;
    }

    /**
     * Tells whether the blade is still falling, so the winch waits for the end of the drop.
     *
     * @return {@code true} while the dropping animation lasts
     */
    public boolean isBladeDropping() {
        return getBlade() == GuillotineBlade.DOWN && this.level != null && this.bladeMovedAt != Long.MIN_VALUE
                && this.level.getGameTime() - this.bladeMovedAt < DROP_TICKS;
    }

    /**
     * Returns where the blade is.
     *
     * @return the state of the blade
     */
    public GuillotineBlade getBlade() {
        return getBlockState().getValue(GuillotineBlock.BLADE);
    }

    /**
     * Returns how long ago the blade started to rise or fall, as this side saw it or the server told it.
     *
     * @param partialTick fraction of the current tick
     * @return the time in ticks, or {@link #NEVER_MOVED}
     */
    public float getBladeMovedTicks(float partialTick) {
        return this.level == null || this.bladeMovedAt == Long.MIN_VALUE ? NEVER_MOVED
                : Math.max(0.0F, this.level.getGameTime() - this.bladeMovedAt + partialTick);
    }

    /**
     * Returns the player who pulled the lever of the falling blade. Server only.
     *
     * @return the id of the player, or {@code null}
     */
    public @Nullable UUID getExecutioner() {
        return this.executioner;
    }

    /**
     * Notes the player who pulled the lever, until the blade hits. Server only, never saved.
     *
     * @param executioner the id of the player, or {@code null}
     */
    public void setExecutioner(@Nullable UUID executioner) {
        this.executioner = executioner;
    }

    /**
     * Plays the sounds of the board at their moments of the animations: opening, the board is lifted; closing, it hits
     * the lower one and bounces.
     *
     * @param level level of the guillotine
     * @param open  whether the board opens
     */
    @Override
    protected void playMoveSounds(Level level, boolean open) {
        if (open) {
            playLater(SoundEvents.WOODEN_TRAPDOOR_OPEN, BOARD_VOLUME, BOARD_PITCH, 0);
        } else {
            playLater(SoundEvents.WOODEN_TRAPDOOR_CLOSE, BOARD_VOLUME, BOARD_PITCH, BOARD_HIT_TICK);
            playLater(SoundEvents.WOODEN_TRAPDOOR_CLOSE, BOUNCE_VOLUME, BOARD_PITCH, BOARD_BOUNCE_TICK);
        }
    }

    /**
     * Plays the sounds of the blade at their moments of the animations: rising, the winch creaks every half turn and
     * the lever is set at the end; falling, the lever is pulled, the blade slides down, hits the stop beam and bounces.
     *
     * @param blade the new state of the blade
     * @param moved ticks since the movement started; the sounds before are left out
     */
    private void playBladeSounds(GuillotineBlade blade, int moved) {
        if (blade == GuillotineBlade.RAISING) {
            for (int tick = 0; tick < LEVER_SET_TICK; tick += CRANK_INTERVAL) {
                playBladeSound(SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), CRANK_VOLUME, CRANK_PITCH, tick, moved);
            }

            playBladeSound(SoundEvents.LEVER_CLICK, LEVER_VOLUME, LEVER_PITCH, LEVER_SET_TICK, moved);
            return;
        }

        playBladeSound(SoundEvents.LEVER_CLICK, LEVER_VOLUME, LEVER_PITCH, 0, moved);
        playBladeSound(SoundEvents.PLAYER_ATTACK_SWEEP, FALL_VOLUME, FALL_PITCH, FALL_TICK, moved);
        playBladeSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, HIT_VOLUME, HIT_PITCH, HIT_TICKS, moved);
        playBladeSound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, BOUNCE_VOLUME, BOARD_PITCH, BOUNCE_TICK, moved);
    }

    /**
     * Plays a sound of the blade at its moment of the movement, unless that has passed.
     *
     * @param sound  the sound
     * @param volume its volume
     * @param pitch  its pitch
     * @param tick   tick of the movement it belongs to
     * @param moved  ticks since the movement started
     */
    private void playBladeSound(SoundEvent sound, float volume, float pitch, int tick, int moved) {
        if (tick >= moved)
            playLater(sound, volume, pitch, tick - moved);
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
