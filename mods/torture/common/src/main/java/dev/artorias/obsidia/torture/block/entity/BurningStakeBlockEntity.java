package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.entity.BurningStakeSeatEntity;
import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity of the main part of a burning stake. Besides what every prison keeps ({@link PrisonBlockEntity}, a stake
 * has no lock), it keeps how big its fire is: every side notes the game time when the stake is lit or put out and the
 * size of the fire at that moment ({@link #setBlockState}), so the fire grows to its full size just as it reaches the
 * prisoner (the ignite delay the server set when it was lit, {@link #setGrowTicks}) and dies down over {@value
 * #FADE_TICKS} ticks the same way on every client that sees the change, with nothing sent for it. Both are
 * saved and sent with the chunk, so a client that loads the stake later sees the same size. The server also saves,
 * never syncs, who lit it, to credit the death of the prisoner.
 */
public class BurningStakeBlockEntity extends PrisonBlockEntity {
    /**
     * Ticks the fire takes to die down from its full size.
     */
    public static final float FADE_TICKS = 40.0F;

    private static final String FIRE_CHANGED_AT_KEY = "fire_changed_at";
    private static final String FIRE_FROM_KEY = "fire_from";
    private static final String LIGHTER_KEY = "lighter";
    private static final String GROW_TICKS_KEY = "grow_ticks";
    private static final String BURNING_KEY = "burning";

    private static final int SOUND_TICKS = 35;
    private static final long BEAT_UNKNOWN = -2L;
    private static final int SOUND_PITCHES = 3;
    private static final float SOUND_PITCH = 0.75F;
    private static final float SOUND_PITCH_STEP = 0.1F;
    private static final float SOUND_VOLUME = 0.7F;
    private static final double SOUND_HEIGHT = 0.5;
    private static final double SOUND_RANGE = 24.0;

    private long fireChangedAt = Long.MIN_VALUE;
    private long soundBeat = BEAT_UNKNOWN;
    private float fireFrom;
    private int growTicks;
    private boolean burning;
    private @Nullable UUID lighter;
    private @Nullable BurningStakeSeatEntity seat;

    /**
     * Creates the block entity of a burning stake.
     *
     * @param pos   position of the main part
     * @param state state of the main part
     */
    public BurningStakeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BURNING_STAKE, pos, state);
    }

    /**
     * Takes the new state of the main part, see {@link PrisonBlockEntity#setBlockState}; when the stake is lit or put
     * out, it notes the game time and how big the fire was then, on every side.
     *
     * @param state new state of the main part
     */
    @Override
    public void setBlockState(BlockState state) {
        boolean wasLit = isLit();

        super.setBlockState(state);

        if (this.level == null || isLit() == wasLit)
            return;

        this.fireFrom = getFire(wasLit, 0.0F);
        this.fireChangedAt = this.level.getGameTime();
        this.soundBeat = -1L;
    }

    /**
     * Plays the crackle of the burning fire again and again, louder as it grows, at the same moments and pitches on every
     * client, told from the time it was lit; a client that loads the stake between two sounds waits for the next one. Called each client tick while the stake burns; costs a division until the
     * next sound is due, and only then looks for a player in earshot.
     */
    public void tickFireSound() {
        if (this.level == null)
            return;

        long since = this.level.getGameTime() - (this.fireChangedAt == Long.MIN_VALUE ? 0L : this.fireChangedAt);
        long beat = since / SOUND_TICKS;

        if (this.soundBeat == BEAT_UNKNOWN)
            this.soundBeat = since % SOUND_TICKS == 0L ? beat - 1L : beat;

        if (beat <= this.soundBeat)
            return;

        this.soundBeat = beat;

        Vec3 post = BurningStakeBlock.getPost(getBlockPos(), getBlockState().getValue(BurningStakeBlock.FACING));

        if (this.level.getNearestPlayer(post.x, post.y, post.z, SOUND_RANGE, null) != null)
            this.level.playLocalSound(post.x, post.y + SOUND_HEIGHT, post.z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                    SOUND_VOLUME + SOUND_VOLUME * getFire(0.0F), SOUND_PITCH + beat % SOUND_PITCHES * SOUND_PITCH_STEP, false);
    }

    /**
     * Tells whether the stake burns.
     *
     * @return {@code true} if its state is lit
     */
    public boolean isLit() {
        return getBlockState().getValue(BurningStakeBlock.LIT);
    }

    /**
     * Returns the size of the fire now, growing while the stake is lit and dying down after it was put out.
     *
     * @param partialTick fraction of the current tick
     * @return the size, 0 for no fire and 1 for the full one
     */
    public float getFire(float partialTick) {
        return getFire(isLit(), partialTick);
    }

    /**
     * Returns the size of the fire now, as if the stake were lit or not since the last change.
     *
     * @param lit         whether the stake burns
     * @param partialTick fraction of the current tick
     * @return the size, 0 to 1
     */
    private float getFire(boolean lit, float partialTick) {
        if (this.level == null || this.fireChangedAt == Long.MIN_VALUE)
            return lit ? 1.0F : 0.0F;

        float since = this.level.getGameTime() - this.fireChangedAt + partialTick;

        if (lit)
            return this.growTicks <= 0 ? 1.0F : Mth.clamp(this.fireFrom + (1.0F - this.fireFrom) * since / this.growTicks, 0.0F, 1.0F);

        return Mth.clamp(this.fireFrom - since / FADE_TICKS, 0.0F, 1.0F);
    }

    /**
     * Tells whether the fire hurts the prisoner now, as the server last noted ({@link #setBurning}): the stake burns, the
     * fire has reached the prisoner and nothing protects it. The same on every side.
     *
     * @return {@code true} while the prisoner burns
     */
    public boolean isBurning() {
        return this.burning && isLit();
    }

    /**
     * Notes on the server whether the fire hurts the prisoner; only a change is saved and sent to everyone who sees the
     * stake, since clients know neither the effects nor the game rules that protect somebody.
     *
     * @param burning whether the prisoner burns
     */
    public void setBurning(boolean burning) {
        if (this.burning == burning)
            return;

        this.burning = burning;
        update();
    }

    /**
     * Returns the game time when the stake was last lit or put out.
     *
     * @return the time, or {@link Long#MIN_VALUE} if this side never saw it
     */
    public long getFireChangedAt() {
        return this.fireChangedAt;
    }

    /**
     * Sets on the server, before the stake is lit, the ticks its fire takes to grow to the full size, the ticks until it
     * reaches the prisoner, so the fire is full just when the prisoner catches fire; saved and sent to every client with
     * the block. Marks the block to be saved.
     *
     * @param ticks the ticks, 0 for a fire that is full at once
     */
    public void setGrowTicks(int ticks) {
        this.growTicks = Math.max(0, ticks);
        setChanged();
    }

    /**
     * Notes on the server the player who lit the stake and marks the block to be saved.
     *
     * @param player id of the player, or {@code null} when nobody lit it
     */
    public void setLighter(@Nullable UUID player) {
        this.lighter = player;
        setChanged();
    }

    /**
     * Returns the player who last lit the stake. Server only.
     *
     * @return the id of the player, or {@code null}
     */
    public @Nullable UUID getLighter() {
        return this.lighter;
    }

    /**
     * Tells on a client whether a prisoner is tied to the stake now, as its seat last reported. Client only.
     *
     * @return {@code true} while the seat it last saw still carries somebody
     */
    public boolean isOccupied() {
        BurningStakeSeatEntity tied = this.seat;

        return tied != null && !tied.isRemoved() && tied.isVehicle();
    }

    /**
     * Notes on a client the seat whose prisoner is tied here, so the renderer knows it without searching.
     *
     * @param seat the seat
     */
    public void setSeat(BurningStakeSeatEntity seat) {
        this.seat = seat;
    }

    /**
     * The stake itself makes no sound; the prisoner tied to it or untied does ({@link #hasMoveSounds}).
     *
     * @param level unused
     * @param open  unused
     */
    @Override
    protected void playMoveSounds(Level level, boolean open) {
    }

    /**
     * Nothing moves with a sound, so the prisoner itself is heard.
     *
     * @return always {@code false}
     */
    @Override
    public boolean hasMoveSounds() {
        return false;
    }

    /**
     * Tying or untying the prisoner moves nothing.
     *
     * @param open unused
     * @return always 0
     */
    @Override
    protected int getMoveTicks(boolean open) {
        return 0;
    }

    /**
     * Saves the time and the size of the fire at its last change, the ticks it grows, whether the prisoner burns and
     * who lit it.
     *
     * @param tag        tag to write to
     * @param registries registry access
     */
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        if (this.fireChangedAt != Long.MIN_VALUE) {
            tag.putLong(FIRE_CHANGED_AT_KEY, this.fireChangedAt);
            tag.putFloat(FIRE_FROM_KEY, this.fireFrom);
        }

        tag.putInt(GROW_TICKS_KEY, this.growTicks);
        tag.putBoolean(BURNING_KEY, this.burning);

        if (this.lighter != null)
            tag.putUUID(LIGHTER_KEY, this.lighter);
    }

    /**
     * Reads the time and the size of the fire at its last change, the ticks it grows, whether the prisoner burns and,
     * from the save only, who lit it.
     *
     * @param tag        tag to read from
     * @param registries registry access
     */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.fireChangedAt = tag.contains(FIRE_CHANGED_AT_KEY) ? tag.getLong(FIRE_CHANGED_AT_KEY) : Long.MIN_VALUE;
        this.fireFrom = tag.getFloat(FIRE_FROM_KEY);
        this.growTicks = tag.getInt(GROW_TICKS_KEY);
        this.burning = tag.getBoolean(BURNING_KEY);
        this.lighter = tag.hasUUID(LIGHTER_KEY) ? tag.getUUID(LIGHTER_KEY) : null;
    }

    /**
     * Sends the time and the size of the fire, the ticks it grows and whether the prisoner burns with the chunk, but not who lit it.
     *
     * @param registries registry access
     * @return the synced data of the block
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);

        tag.remove(LIGHTER_KEY);
        return tag;
    }
}
