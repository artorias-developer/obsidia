package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity of the lower half of a cage. It saves and syncs only the lock of the cage and whether it is locked
 * (both change on a click only, then the server sends them once to everyone who sees the cage); the lock goes into the
 * item when the cage drops and comes back when it is placed ({@code obsidia_torture:lock}). The door follows the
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

    private static final String LOCK_KEY = "lock";
    private static final String LOCKED_KEY = "locked";
    private static final float LOCK_SOUND_VOLUME = 1.0F;
    private static final float LOCK_SOUND_PITCH = 1.4F;

    private long doorMovedAt = Long.MIN_VALUE;
    private @Nullable Lock lock;
    private boolean locked;
    private boolean loaded;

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

    /**
     * Returns the lock of the cage.
     *
     * @return the lock, or {@code null} for a cage not bound to a key
     */
    public @Nullable Lock getLock() {
        return this.lock;
    }

    /**
     * Binds the cage to a lock, saves it and sends it to everyone who sees the cage. Called on the server.
     *
     * @param lock the new lock
     */
    public void setLock(Lock lock) {
        this.lock = lock;
        update();
    }

    /**
     * Tells whether the cage is locked; a locked cage cannot be opened.
     *
     * @return {@code true} if it is locked
     */
    public boolean isLocked() {
        return this.locked;
    }

    /**
     * Locks or unlocks the cage, saves it and sends it to everyone who sees the cage. Called on the server.
     *
     * @param locked whether it is locked
     */
    public void setLocked(boolean locked) {
        this.locked = locked;
        update();
    }

    /**
     * Marks the cage to be saved and sends its data to the clients that see it.
     */
    private void update() {
        setChanged();

        if (this.level != null)
            this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * Saves the lock and whether the cage is locked.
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
     * Reads the lock and whether the cage is locked, from the save or from the server. A client that already had the
     * data of this cage plays a click when it gets locked or unlocked, so the sound follows the synced state alone and
     * a cage that comes into view stays silent.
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
     * Sends the lock and whether the cage is locked with the chunk.
     *
     * @param registries registry access
     * @return the saved data of the cage
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    /**
     * Sends the lock and whether the cage is locked when they change.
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
     * Takes the lock from the placed item; a placed cage is unlocked.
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
     * @param tag saved data of the cage
     */
    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(LOCK_KEY);
    }
}
