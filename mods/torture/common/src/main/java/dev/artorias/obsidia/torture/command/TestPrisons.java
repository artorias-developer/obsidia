package dev.artorias.obsidia.torture.command;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * What the test commands placed in a level and {@code /obsidia_torture clear} has to remove: the prisons, whoever is still
 * in them, and the locks of their keys. Saved with the level, so it is known after a restart too. Only used in the
 * development environment.
 */
final class TestPrisons extends SavedData {
    private static final String NAME = ObsidiaTorture.MOD_ID + "_test_prisons";
    private static final String PRISONS_KEY = "Prisons";
    private static final String LOCKS_KEY = "Locks";
    private static final Factory<TestPrisons> FACTORY = new Factory<>(TestPrisons::new, TestPrisons::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Set<BlockPos> prisons = new HashSet<>();
    private final Set<UUID> locks = new HashSet<>();

    /**
     * Creates the empty list of a level.
     */
    private TestPrisons() {
    }

    /**
     * Returns the list of a level.
     *
     * @param level the level
     * @return its list, empty if nothing was placed
     */
    static TestPrisons of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /**
     * Reads the list of a level.
     *
     * @param tag        saved data
     * @param registries unused
     * @return the list
     */
    private static TestPrisons load(CompoundTag tag, HolderLookup.Provider registries) {
        TestPrisons prisons = new TestPrisons();

        for (long pos : tag.getLongArray(PRISONS_KEY)) {
            prisons.prisons.add(BlockPos.of(pos));
        }

        for (Tag lock : tag.getList(LOCKS_KEY, Tag.TAG_INT_ARRAY)) {
            prisons.locks.add(NbtUtils.loadUUID(lock));
        }

        return prisons;
    }

    /**
     * Notes a placed prison and the lock of its key.
     *
     * @param main position of its main part
     * @param lock lock of the run of the command
     */
    void add(BlockPos main, Lock lock) {
        this.prisons.add(main.immutable());
        this.locks.add(lock.id());
        setDirty();
    }

    /**
     * Returns the placed prisons, some of which may be gone.
     *
     * @return positions of their main parts
     */
    Set<BlockPos> getPrisons() {
        return this.prisons;
    }

    /**
     * Tells whether an item belongs to a lock made by the test commands.
     *
     * @param stack the item
     * @return {@code true} for a key or shackles of a test prisoner
     */
    boolean isTestItem(ItemStack stack) {
        Lock lock = stack.get(ModDataComponents.LOCK);

        return lock != null && this.locks.contains(lock.id());
    }

    /**
     * Forgets everything once it is removed.
     */
    void forget() {
        this.prisons.clear();
        this.locks.clear();
        setDirty();
    }

    /**
     * Writes the list.
     *
     * @param tag        data to write to
     * @param registries unused
     * @return the same data
     */
    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag lockTags = new ListTag();

        this.locks.forEach(lock -> lockTags.add(NbtUtils.createUUID(lock)));
        tag.putLongArray(PRISONS_KEY, this.prisons.stream().mapToLong(BlockPos::asLong).toArray());
        tag.put(LOCKS_KEY, lockTags);
        return tag;
    }
}
