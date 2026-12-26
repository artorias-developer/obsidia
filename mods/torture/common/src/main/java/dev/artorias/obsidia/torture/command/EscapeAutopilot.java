package dev.artorias.obsidia.torture.command;

import dev.artorias.obsidia.torture.block.PrisonBlock;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Autopilot of the prisons placed by {@code /obsidia_torture escape}, in the development environment only: the prisoner
 * gets out alone, stands free for {@value #FREE_TICKS} ticks and is put back in, over and over. A test player
 * ({@link TestPlayers}) holds the sneak key like a real one, a mob is told to try, whatever the chance in the settings;
 * all rules of an escape apply to both. Kept in memory only and moved
 * by {@link PrisonAutopilot#tick}.
 */
final class EscapeAutopilot {
    private static final int HOLD_TICKS = 40;
    private static final int FREE_TICKS = 100;
    private static final List<Entry> ENTRIES = new ArrayList<>();

    /**
     * Prevents instantiation; the class only holds the static autopilot.
     */
    private EscapeAutopilot() {
    }

    /**
     * Lets the prisoner of a prison escape again and again.
     *
     * @param prison   block entity of the prison, holding the prisoner
     * @param prisoner the prisoner
     * @param captor   player who ran the command, who puts it back in
     */
    static void add(PrisonBlockEntity prison, LivingEntity prisoner, ServerPlayer captor) {
        if (prison.getLevel() instanceof ServerLevel level)
            ENTRIES.add(new Entry(level, prison.getBlockPos(), prisoner, captor));
    }

    /**
     * Takes every prison of a level off this autopilot.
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
     * Moves every prison one step on; costs one check while there is none.
     *
     * @param server the server
     */
    static void tick(MinecraftServer server) {
        if (!ENTRIES.isEmpty())
            ENTRIES.removeIf(entry -> !step(server, entry));
    }

    /**
     * Moves one prisoner on: lets it try to get out once it has been held long enough, notes when it is free and puts it
     * back in after a while. A prison whose chunk is not loaded waits.
     *
     * @param server the server
     * @param entry  the prison
     * @return {@code false} if it leaves the autopilot: its server stopped, it was broken or the prisoner is gone
     */
    private static boolean step(MinecraftServer server, Entry entry) {
        ServerLevel level = entry.level;
        LivingEntity prisoner = entry.prisoner;

        if (level.getServer() != server || prisoner.isRemoved() || prisoner.isDeadOrDying())
            return false;

        if (!level.isLoaded(entry.main))
            return true;

        if (!(level.getBlockEntity(entry.main) instanceof PrisonBlockEntity prison) || !(prison.getBlockState().getBlock() instanceof PrisonBlock block))
            return false;

        if (prisoner instanceof ServerPlayer player)
            player.doTick();

        if (prisoner.getVehicle() instanceof PrisonSeatEntity seat) {
            if (seat.tickCount >= HOLD_TICKS)
                escape(seat, prisoner);

            return true;
        }

        if (!entry.free) {
            entry.free = true;
            entry.backAt = level.getGameTime() + FREE_TICKS;
            prisoner.setShiftKeyDown(false);
        } else if (level.getGameTime() >= entry.backAt && !prison.isMoving()) {
            block.imprison(level, prison, entry.captor, prisoner);
            keepIn(prisoner);
            entry.free = false;
        }

        return true;
    }

    /**
     * Starts or continues the escape of a prisoner. A test player presses the key anew until an attempt runs, also after a
     * failed one, then holds it.
     *
     * @param seat     its seat
     * @param prisoner the prisoner
     */
    private static void escape(PrisonSeatEntity seat, LivingEntity prisoner) {
        if (prisoner instanceof ServerPlayer)
            prisoner.setShiftKeyDown(seat.isStruggling() || !prisoner.isShiftKeyDown());
        else
            seat.getEscape().setMobTries(true);
    }

    /**
     * Keeps a mob just put into a test prison from getting out by chance, so the test commands decide when it does.
     *
     * @param prisoner the prisoner
     */
    static void keepIn(LivingEntity prisoner) {
        if (prisoner.getVehicle() instanceof PrisonSeatEntity seat)
            seat.getEscape().setMobTries(false);
    }

    /**
     * One prison on this autopilot.
     */
    private static final class Entry {
        private final ServerLevel level;
        private final BlockPos main;
        private final LivingEntity prisoner;
        private final ServerPlayer captor;
        private boolean free;
        private long backAt;

        /**
         * Creates the entry of a prison holding its prisoner.
         *
         * @param level    level of the prison
         * @param main     position of its main part
         * @param prisoner the prisoner
         * @param captor   player who puts it back in
         */
        private Entry(ServerLevel level, BlockPos main, LivingEntity prisoner, ServerPlayer captor) {
            this.level = level;
            this.main = main;
            this.prisoner = prisoner;
            this.captor = captor;
        }
    }
}
