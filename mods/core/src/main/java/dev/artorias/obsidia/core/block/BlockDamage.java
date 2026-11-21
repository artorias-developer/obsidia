package dev.artorias.obsidia.core.block;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Damage blocks of one level have taken from repeated hits, such as the strikes of a battering ram: every hit block
 * remembers how often it was hit and shows vanilla breaking cracks growing with each hit, until the hit that breaks it.
 * Kept on the server only, in memory, while the server runs; each level has its own, see {@link #of}.
 * <p>
 * Clients drop cracks that were not updated for 400 ticks and never get the cracks of blocks hit before they came
 * close, so the cracks of every damaged block are sent again every {@link #RESEND_INTERVAL} ticks to the players near
 * it (vanilla's 32 blocks). A block that changed meanwhile (broken, replaced, its state changed) loses its damage and
 * its cracks then; blocks in chunks that are not loaded are skipped and kept. A level without damaged blocks costs one
 * check per tick.
 */
public final class BlockDamage {
    /**
     * Number of crack stages vanilla draws on a block being broken.
     */
    public static final int CRACK_STAGES = 10;
    /**
     * How often the cracks of every damaged block are sent again, in ticks; below the 400 ticks after which clients
     * drop cracks that were not updated.
     */
    public static final int RESEND_INTERVAL = 300;

    private static final int NO_CRACKS = -1;

    private final ServerLevel level;
    private final Long2ObjectOpenHashMap<Entry> entries = new Long2ObjectOpenHashMap<>();

    /**
     * Creates the empty damage of a level. Called once per level by the level itself; everything else gets it with
     * {@link #of}.
     *
     * @param level level whose blocks are damaged
     */
    public BlockDamage(ServerLevel level) {
        this.level = level;
    }

    /**
     * Returns the block damage of a level.
     *
     * @param level server level
     * @return the damage of that level's blocks, created on first use
     */
    public static BlockDamage of(ServerLevel level) {
        return ((BlockDamageHolder) level).obsidia$getBlockDamage();
    }

    /**
     * Hooks the resending of cracks into the end of every level tick, see {@link #tick()}. Called once by the core
     * initializer.
     */
    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(level -> of(level).tick());
    }

    /**
     * Counts one hit on a block and shows its cracks to the players near it. A block hit for the first time, or whose
     * state changed since its last hit, starts from zero. When the hits reach the given number the damage is
     * forgotten and the cracks removed, and the caller breaks the block. The crack stage grows evenly with the hits:
     * {@code hits * 10 / hitsToBreak}, at most the last stage.
     *
     * @param pos         position of the block; kept by the crack packets, so it must not be changed afterwards
     * @param state       current state of the block
     * @param hitsToBreak number of hits that break a block, at least 1
     * @return whether this hit breaks the block
     */
    public boolean hit(BlockPos pos, BlockState state, int hitsToBreak) {
        long key = pos.asLong();
        Entry entry = this.entries.get(key);

        if (entry == null || entry.state != state) {
            entry = new Entry(state, crackId(key));
            this.entries.put(key, entry);
        }

        entry.hits++;

        if (entry.hits >= hitsToBreak) {
            this.entries.remove(key);
            this.level.destroyBlockProgress(entry.crackId, pos, NO_CRACKS);
            return true;
        }

        entry.stage = Math.min(entry.hits * CRACK_STAGES / hitsToBreak, CRACK_STAGES - 1);
        this.level.destroyBlockProgress(entry.crackId, pos, entry.stage);
        return false;
    }

    /**
     * Every {@link #RESEND_INTERVAL} ticks sends the cracks of every damaged block in a loaded chunk again, so clients
     * keep them and players who came close since see them, and forgets blocks that changed since their last hit,
     * removing their cracks. Does nothing while no block is damaged. Every packet gets its own immutable position: a
     * packet keeps the position it is given and is encoded later, or never on a local connection, so a reused mutable
     * position would send every crack to the last block.
     */
    private void tick() {
        if (this.entries.isEmpty() || this.level.getGameTime() % RESEND_INTERVAL != 0)
            return;

        ObjectIterator<Long2ObjectMap.Entry<Entry>> iterator = this.entries.long2ObjectEntrySet().fastIterator();

        while (iterator.hasNext()) {
            Long2ObjectMap.Entry<Entry> mapEntry = iterator.next();
            Entry entry = mapEntry.getValue();
            long key = mapEntry.getLongKey();

            if (this.level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(BlockPos.getX(key)),
                    SectionPos.blockToSectionCoord(BlockPos.getZ(key))) == null)
                continue;

            BlockPos pos = BlockPos.of(key);

            if (this.level.getBlockState(pos) != entry.state) {
                iterator.remove();
                this.level.destroyBlockProgress(entry.crackId, pos, NO_CRACKS);
                continue;
            }

            this.level.destroyBlockProgress(entry.crackId, pos, entry.stage);
        }
    }

    /**
     * Derives the id the cracks of a block are sent under. Clients keep one crack per id, so every block needs its own;
     * the ids are negative, so they never match an entity id, which vanilla uses for the cracks of players breaking
     * blocks.
     *
     * @param key packed block position
     * @return a negative id derived from the position
     */
    private static int crackId(long key) {
        return -1 - (Long.hashCode(key) & Integer.MAX_VALUE);
    }

    /**
     * Damage of one block.
     */
    private static final class Entry {
        private final BlockState state;
        private final int crackId;
        private int hits;
        private int stage;

        /**
         * Creates the damage of a block not hit yet.
         *
         * @param state   state of the block when it was first hit
         * @param crackId id its cracks are sent under, see {@link #crackId}
         */
        private Entry(BlockState state, int crackId) {
            this.state = state;
            this.crackId = crackId;
        }
    }
}
