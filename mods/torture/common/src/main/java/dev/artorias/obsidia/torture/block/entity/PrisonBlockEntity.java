package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity of the main part of a block that holds a prisoner ({@code PrisonBlock}). It saves and syncs only the
 * lock and whether it is locked (both change on a click only, then the server sends them once to everyone who sees the
 * block); the lock goes into the item when the block drops and comes back when it is placed
 * ({@code obsidia_torture:lock}). The moving part follows the {@code open} state of the block: every side notes the game
 * time when that state changes ({@link #setBlockState}) and a client plays the sounds then, so it moves and sounds the
 * same on every client that sees the change, while a client that loads the block later shows it where it stands. No
 * click interrupts the movement ({@link #isMoving}).
 */
public abstract class PrisonBlockEntity extends BlockEntity {
    /**
     * Answer of {@link #getMovedTicks} when this client has not seen the block open or close.
     */
    public static final float NEVER_MOVED = Float.MAX_VALUE;

    private static final String LOCK_KEY = "lock";
    private static final String LOCKED_KEY = "locked";
    private static final float LOCK_SOUND_VOLUME = 1.0F;
    private static final float LOCK_SOUND_PITCH = 1.4F;

    private static DelayedSound delayedSound = (pos, sound, volume, pitch, ticks) -> {
    };

    private long movedAt = Long.MIN_VALUE;
    private @Nullable Lock lock;
    private boolean locked;
    private boolean loaded;
    private @Nullable PrisonSeatEntity reported;

    /**
     * Creates the block entity.
     *
     * @param type  type of the block entity
     * @param pos   position of the main part
     * @param state state of the main part
     */
    protected PrisonBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * Sets what plays a sound some ticks later. Called by the client initializer, because common code cannot reference
     * the client's sound manager; on a dedicated server nothing is set.
     *
     * @param player plays the sounds on the client
     */
    public static void setDelayedSound(DelayedSound player) {
        delayedSound = player;
    }

    /**
     * Plays a sound of the block on the client now or some ticks later.
     *
     * @param sound  the sound
     * @param volume its volume
     * @param pitch  its pitch
     * @param ticks  ticks to wait, 0 for now
     */
    protected void playLater(SoundEvent sound, float volume, float pitch, int ticks) {
        delayedSound.play(getBlockPos(), sound, volume, pitch, ticks);
    }

    /**
     * Takes the new state of the main part. Vanilla calls it on both sides whenever the block changes; when it was
     * opened or closed, it notes the game time for the movement, and a client plays the sounds. Vanilla marks the
     * method deprecated only to keep other code from calling it; overriding it is the one place a client learns of the
     * change without an extra packet.
     *
     * @param state new state of the main part
     */
    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        boolean wasOpen = isOpen();

        super.setBlockState(state);

        if (this.level == null || isOpen() == wasOpen)
            return;

        this.movedAt = this.level.getGameTime();

        if (this.level.isClientSide)
            playMoveSounds(this.level, isOpen());
    }

    /**
     * Returns how long the moving part takes to open or close.
     *
     * @param open whether it opens
     * @return the time in ticks, 0 for a block whose part does not move
     */
    protected abstract int getMoveTicks(boolean open);

    /**
     * Tells whether the moving part is still opening or closing, so clicks that would open, close or lock the block
     * wait. Each side counts from the change it saw, a client a little later than the server, so a click the client
     * allows is never refused by the server for this.
     *
     * @return {@code true} while the movement lasts
     */
    public boolean isMoving() {
        return this.level != null && this.movedAt != Long.MIN_VALUE && this.level.getGameTime() - this.movedAt < getMoveTicks(isOpen());
    }

    /**
     * Plays the sounds of opening or closing on a client, with fixed pitches so that they sound the same for everyone.
     *
     * @param level level of the block
     * @param open  whether it opens
     */
    protected abstract void playMoveSounds(Level level, boolean open);

    /**
     * Tells whether the block sounds when it opens or closes, so putting a prisoner in or taking it out needs no sound of
     * its own then.
     *
     * @return {@code true} by default
     */
    public boolean hasMoveSounds() {
        return true;
    }

    /**
     * Tells whether the block is open.
     *
     * @return {@code true} if its state is open
     */
    public boolean isOpen() {
        return getBlockState().getValue(BlockStateProperties.OPEN);
    }

    /**
     * Tells on a client whether a prisoner is held here now, as its seat last reported ({@link #setSeat}). Client only, and
     * only for blocks whose seats report.
     *
     * @return {@code true} while the seat it last saw still carries somebody
     */
    public boolean isOccupied() {
        PrisonSeatEntity held = this.reported;

        return held != null && !held.isRemoved() && held.isVehicle();
    }

    /**
     * Returns the seat that last reported to a client ({@link #setSeat}), which may be gone or empty by now.
     *
     * @return the seat, or {@code null}
     */
    public @Nullable PrisonSeatEntity getSeat() {
        return this.reported;
    }

    /**
     * Notes on a client the seat whose prisoner is held here, so the renderer knows it without searching.
     *
     * @param seat the seat
     */
    public void setSeat(PrisonSeatEntity seat) {
        this.reported = seat;
    }

    /**
     * Returns how long ago this side saw the block open or close.
     *
     * @param partialTick fraction of the current tick
     * @return the time in ticks, or {@link #NEVER_MOVED}
     */
    public float getMovedTicks(float partialTick) {
        return this.level == null || this.movedAt == Long.MIN_VALUE ? NEVER_MOVED : this.level.getGameTime() - this.movedAt + partialTick;
    }

    /**
     * Returns the lock of the block.
     *
     * @return the lock, or {@code null} for a block not bound to a key
     */
    public @Nullable Lock getLock() {
        return this.lock;
    }

    /**
     * Binds the block to a lock, saves it and sends it to everyone who sees the block. Called on the server.
     *
     * @param lock the new lock
     */
    public void setLock(Lock lock) {
        this.lock = lock;
        update();
    }

    /**
     * Tells whether the block is locked; a locked block cannot be opened.
     *
     * @return {@code true} if it is locked
     */
    public boolean isLocked() {
        return this.locked;
    }

    /**
     * Locks or unlocks the block, saves it and sends it to everyone who sees the block. Called on the server.
     *
     * @param locked whether it is locked
     */
    public void setLocked(boolean locked) {
        this.locked = locked;
        update();
    }

    /**
     * Marks the block to be saved and sends its data to the clients that see it.
     */
    protected void update() {
        setChanged();

        if (this.level != null)
            this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * Saves the lock and whether the block is locked.
     *
     * @param tag        tag to write to
     * @param registries registry access
     */
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        if (this.lock != null)
            Lock.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this.lock)
                    .ifSuccess(encoded -> tag.put(LOCK_KEY, encoded));

        if (this.locked)
            tag.putBoolean(LOCKED_KEY, true);
    }

    /**
     * Reads the lock and whether the block is locked, from the save or from the server. A client that already had the
     * data of this block plays a click when it gets locked or unlocked, so the sound follows the synced state alone and
     * a block that comes into view stays silent.
     *
     * @param tag        tag to read from
     * @param registries registry access
     */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        boolean wasLocked = this.locked;

        this.lock = tag.contains(LOCK_KEY)
                ? Lock.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(LOCK_KEY)).result().orElse(null)
                : null;
        this.locked = this.lock != null && tag.getBoolean(LOCKED_KEY);

        if (this.loaded && this.level != null && this.level.isClientSide && this.locked != wasLocked)
            this.level.playLocalSound(getBlockPos(), this.locked ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN,
                    SoundSource.BLOCKS, LOCK_SOUND_VOLUME, LOCK_SOUND_PITCH, false);

        this.loaded = true;
    }

    /**
     * Sends the lock and whether the block is locked with the chunk.
     *
     * @param registries registry access
     * @return the saved data of the block
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    /**
     * Sends the lock and whether the block is locked when they change.
     *
     * @return the block entity data packet
     */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Gives the lock to the dropped item.
     *
     * @param components components of the item
     */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);

        if (this.lock != null)
            components.set(ModDataComponents.LOCK, this.lock);
    }

    /**
     * Takes the lock from the placed item; a placed block is unlocked.
     *
     * @param input components of the item
     */
    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        this.lock = input.get(ModDataComponents.LOCK);
    }

    /**
     * Leaves the lock out of the saved data copied into an item, which carries it as a component.
     *
     * @param tag saved data of the block
     */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(LOCK_KEY);
    }

    /**
     * Plays a sound of a block on the client after a delay.
     */
    @FunctionalInterface
    public interface DelayedSound {
        /**
         * Plays the sound.
         *
         * @param pos    position of the block
         * @param sound  the sound
         * @param volume its volume
         * @param pitch  its pitch
         * @param ticks  ticks to wait, 0 for now
         */
        void play(BlockPos pos, SoundEvent sound, float volume, float pitch, int ticks);
    }
}
