package dev.artorias.obsidia.torture.command;

import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.block.GallowsBlock;
import dev.artorias.obsidia.torture.block.GuillotineBlade;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.block.IronMaidenBlock;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.BurningStakes;
import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Guillotines;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Prisons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Autopilot of the prisons placed by {@code /obsidia_torture live}, in the development environment only. A guillotine
 * drops its blade, a gallows has its stool kicked away, a burning stake is lit, an iron maiden shuts by itself; once
 * the dead prisoner is gone the guillotine winds its blade up, the gallows sets its stool up, the iron maiden opens,
 * the stake waits until its fire has gone out by itself, then a new mob of the same type goes in, shackled with the
 * same lock, and {@value #HOLD_TICKS} ticks later it starts again. Every step goes through the rules of a player's
 * click, credited to the player who ran the command, so the server, the clients and the drops work as in a real game.
 * The prisons are kept in memory only, so after a restart they stand still; checked once per server tick while prisons
 * are on autopilot, nothing otherwise.
 */
public final class PrisonAutopilot {
    private static final int HOLD_TICKS = 20;
    private static final List<Entry> ENTRIES = new ArrayList<>();

    /**
     * Prevents instantiation; the class only holds the static autopilot.
     */
    private PrisonAutopilot() {
    }

    /**
     * Puts a prison that executes its prisoner on autopilot; others (the cage, the pillory) are left alone.
     *
     * @param prison block entity of the prison, holding its prisoner
     * @param type   type of the prisoners it takes
     * @param lock   lock of their shackles and of the prison
     * @param captor player who ran the command, credited with every step
     */
    static void add(PrisonBlockEntity prison, EntityType<?> type, Lock lock, ServerPlayer captor) {
        if (prison.getLevel() instanceof ServerLevel level && executes(prison.getBlockState().getBlock()))
            ENTRIES.add(new Entry(level, prison.getBlockPos(), type, lock, captor, level.getGameTime() + HOLD_TICKS));
    }

    /**
     * Takes every prison of a level off autopilot.
     *
     * @param level the level
     * @return positions of the main parts of these prisons
     */
    static List<BlockPos> remove(ServerLevel level) {
        List<BlockPos> removed = new ArrayList<>();

        ENTRIES.removeIf(entry -> entry.level == level && removed.add(entry.main));
        return removed;
    }

    /**
     * Moves every prison on autopilot one step on. Called by the loader part at the end of every server tick, only in the
     * development environment, together with {@link EscapeAutopilot}; costs two checks while no prison is on autopilot.
     *
     * @param server the server
     */
    public static void tick(MinecraftServer server) {
        if (!ENTRIES.isEmpty())
            ENTRIES.removeIf(entry -> !step(server, entry));

        EscapeAutopilot.tick(server);
    }

    /**
     * Moves one prison on: executes its prisoner when the hold is over, notes when the prisoner is gone, gets the prison
     * ready and puts a new prisoner in. A prison whose chunk is not loaded waits.
     *
     * @param server the server
     * @param entry  the prison
     * @return {@code false} if it leaves the autopilot: its server stopped, it was broken or no new prisoner went in
     */
    private static boolean step(MinecraftServer server, Entry entry) {
        ServerLevel level = entry.level;

        if (level.getServer() != server)
            return false;

        if (!level.isLoaded(entry.main))
            return true;

        if (!(level.getBlockEntity(entry.main) instanceof PrisonBlockEntity prison) || !executes(prison.getBlockState().getBlock()))
            return false;

        switch (entry.phase) {
            case HOLD -> {
                if (level.getGameTime() >= entry.executeAt) {
                    execute(level, prison, entry.captor);
                    entry.phase = Phase.EXECUTING;
                }
            }
            case EXECUTING -> {
                if (Prisons.getSeats(level, entry.main).isEmpty())
                    entry.phase = Phase.RESETTING;
            }
            case RESETTING -> {
                if (!reset(level, prison, entry.captor))
                    return true;

                if (!(entry.type.create(level) instanceof Mob prisoner) || !PrisonTestCommand.imprison(entry.captor, prison, prisoner, entry.lock))
                    return false;

                entry.phase = Phase.HOLD;
                entry.executeAt = level.getGameTime() + HOLD_TICKS;
            }
        }

        return true;
    }

    /**
     * Tells whether a prison block executes its prisoner.
     *
     * @param block the block
     * @return {@code true} for the guillotine, the gallows, the burning stake and the iron maiden
     */
    private static boolean executes(Block block) {
        return block instanceof GuillotineBlock || block instanceof GallowsBlock || block instanceof BurningStakeBlock
                || block instanceof IronMaidenBlock;
    }

    /**
     * Starts the execution: drops the blade, kicks the stool away, lights the stake or closes the doors of the
     * iron maiden.
     *
     * @param level  level of the prison
     * @param prison block entity of the prison
     * @param captor player credited with it
     */
    private static void execute(ServerLevel level, PrisonBlockEntity prison, ServerPlayer captor) {
        Block block = prison.getBlockState().getBlock();
        BlockPos main = prison.getBlockPos();

        if (block instanceof GuillotineBlock) {
            Guillotines.useLever(level, main, captor);
        } else if (block instanceof GallowsBlock) {
            Gallows.useStool(level, main, captor);
        } else if (block instanceof BurningStakeBlock) {
            BurningStakes.light(level, main, captor);
        } else if (block instanceof IronMaidenBlock) {
            Prisons.setOpen(level, prison, captor, false);
        }
    }

    /**
     * Gets an empty prison ready for the next prisoner, asked every tick until it is: winds up the blade of a guillotine
     * once its drop has ended, sets up the stool of a gallows once it has stopped and waits until it stands, waits until
     * the fire of a burning stake has gone out, opens the doors of an iron maiden and waits until they stand.
     *
     * @param level  level of the prison
     * @param prison block entity of the prison
     * @param captor player credited with it
     * @return {@code true} if a new prisoner can go in
     */
    private static boolean reset(ServerLevel level, PrisonBlockEntity prison, ServerPlayer captor) {
        BlockState state = prison.getBlockState();
        BlockPos main = prison.getBlockPos();

        if (state.getBlock() instanceof GuillotineBlock) {
            GuillotineBlade blade = state.getValue(GuillotineBlock.BLADE);

            if (blade == GuillotineBlade.DOWN)
                Guillotines.useWinch(level, main);

            return blade == GuillotineBlade.UP;
        }

        if (state.getBlock() instanceof GallowsBlock) {
            if (state.getValue(GallowsBlock.KICKED)) {
                Gallows.useStool(level, main, captor);
                return false;
            }

            long moved = prison instanceof GallowsBlockEntity gallows ? gallows.getStoolMovedAt() : Long.MIN_VALUE;

            return moved == Long.MIN_VALUE || level.getGameTime() - moved >= GallowsBlockEntity.SET_TICKS;
        }

        if (state.getBlock() instanceof IronMaidenBlock) {
            Prisons.setOpen(level, prison, captor, true);
            return !prison.isMoving();
        }

        return !state.getValue(BurningStakeBlock.LIT);
    }

    /**
     * Step of a prison on autopilot.
     */
    private enum Phase {
        /**
         * Holding a living prisoner until the execution starts.
         */
        HOLD,
        /**
         * Executing; waits until the prisoner is gone.
         */
        EXECUTING,
        /**
         * Getting ready for the next prisoner.
         */
        RESETTING
    }

    /**
     * One prison on autopilot.
     */
    private static final class Entry {
        private final ServerLevel level;
        private final BlockPos main;
        private final EntityType<?> type;
        private final Lock lock;
        private final ServerPlayer captor;
        private Phase phase = Phase.HOLD;
        private long executeAt;

        /**
         * Creates the entry of a prison holding its first prisoner.
         *
         * @param level     level of the prison
         * @param main      position of its main part
         * @param type      type of its prisoners
         * @param lock      lock of their shackles and of the prison
         * @param captor    player credited with every step
         * @param executeAt game time when the first execution starts
         */
        private Entry(ServerLevel level, BlockPos main, EntityType<?> type, Lock lock, ServerPlayer captor, long executeAt) {
            this.level = level;
            this.main = main;
            this.type = type;
            this.lock = lock;
            this.captor = captor;
            this.executeAt = executeAt;
        }
    }
}
