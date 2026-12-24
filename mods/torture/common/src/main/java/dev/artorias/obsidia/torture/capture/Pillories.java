package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.PilloryBlock;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.PillorySeatEntity;
import dev.artorias.obsidia.torture.network.s2c.BreakHardness;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the pillory as a prison on top of the shared ones ({@link Prisons}): the prisoner is held in the boards by
 * riding an invisible seat ({@link PillorySeatEntity}). Its hands are held too, so it uses, hits and breaks nothing and
 * picks no lock, and it gets out by itself (sneaking) only while the pillory is not locked and it wears no shackles;
 * anyone else lets it out by opening an unlocked pillory, leading the prisoner away or breaking the block. Who is held is told on every
 * side from what it rides, so nothing more is stored or synced.
 */
public final class Pillories {
    /**
     * Height of a closed pillory, in blocks.
     */
    public static final double HEIGHT = 26.0 / ModelUnits.PIXELS_PER_BLOCK;

    private static volatile @Nullable BreakHardness serverBreakHardness;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Pillories() {
    }

    /**
     * Tells whether an entity is held by a pillory. Costs a field read and a type check.
     *
     * @param entity the entity
     * @return {@code true} if it is in the boards of one
     */
    public static boolean isHeld(Entity entity) {
        return entity.getVehicle() instanceof PillorySeatEntity;
    }

    /**
     * Tells why an unlocked pillory cannot take a prisoner: someone else is in it, or the prisoner is a baby, too small
     * to reach the boards.
     *
     * @param level    level of the pillory
     * @param main     position of its main part
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    public static @Nullable String getFailure(Level level, BlockPos main, LivingEntity prisoner) {
        if (prisoner.isBaby())
            return "pillory_too_small";

        return Prisons.getSeats(level, main).isEmpty() ? null : "pillory_occupied";
    }

    /**
     * Puts a led prisoner into the boards on the server: creates the seat, moves the prisoner onto it, looking to the
     * front, and closes the upper board, which every client then moves and sounds from the synced state.
     *
     * @param level    level of the pillory
     * @param pillory  block entity of the pillory
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    public static void hold(ServerLevel level, PrisonBlockEntity pillory, Player captor, LivingEntity prisoner) {
        Prisons.seat(level, pillory, captor, prisoner,
                new PillorySeatEntity(level, pillory.getBlockPos(), pillory.getBlockState().getValue(PilloryBlock.FACING)));
    }

    /**
     * Returns how much of a pillory a player breaks per tick: nothing for a held one, whose hands are bound, otherwise
     * vanilla's formula with the hardness of the {@code pillory.breakHardness} setting, or of
     * {@code pillory.occupiedBreakHardness} while a prisoner is held in it ({@link Prisons#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param main   position of the main part
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player, BlockPos main) {
        if (Prisons.isHeld(player))
            return 0.0F;

        return Prisons.getDestroyProgress(state, player, serverBreakHardness, TortureConfig.get().pillory,
                Prisons.isOccupied(player.level(), main));
    }

    /**
     * Keeps the hardness a remote server sent, or forgets it when the client plays on its own server.
     *
     * @param hardness the server's hardnesses, or {@code null} to use the own settings
     */
    static void setServerBreakHardness(@Nullable BreakHardness hardness) {
        serverBreakHardness = hardness;
    }
}
