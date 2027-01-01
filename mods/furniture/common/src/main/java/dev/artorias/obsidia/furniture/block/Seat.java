package dev.artorias.obsidia.furniture.block;

import dev.artorias.obsidia.furniture.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block a player sits down on with a right click. Each block of a wide piece seats one player.
 */
public interface Seat {
    /**
     * Returns the height of the seat.
     *
     * @return the height in model pixels
     */
    double getSeatHeight();

    /**
     * Tells whether the seat has a back, which the player can not get off over.
     *
     * @return {@code true} with a back
     */
    boolean hasBack();

    /**
     * Returns the side a player who sits down looks to.
     *
     * @param state  state of the block
     * @param player the player
     * @return the side
     */
    Direction getSittingSide(BlockState state, Player player);

    /**
     * Tells whether a click sits the player down. Used by the click on both sides and by the hint of the client.
     *
     * @param level  level of the block
     * @param pos    its position
     * @param player the player
     * @return {@code true} if the seat is free and the player neither sneaks nor rides
     */
    static boolean canSit(Level level, BlockPos pos, Player player) {
        return !player.isSecondaryUseActive() && !player.isPassenger() && SeatEntity.isFree(level, pos);
    }

    /**
     * Sits the player down if possible. Only the server does it, the client just learns whether the click is used.
     *
     * @param state  state of the block
     * @param level  level of the block
     * @param pos    its position
     * @param player the player
     * @return {@code true} if the player sits down
     */
    default boolean trySit(BlockState state, Level level, BlockPos pos, Player player) {
        if (!canSit(level, pos, player))
            return false;

        if (level instanceof ServerLevel serverLevel)
            SeatEntity.sit(serverLevel, pos, getSittingSide(state, player), getSeatHeight(), player);

        return true;
    }
}
