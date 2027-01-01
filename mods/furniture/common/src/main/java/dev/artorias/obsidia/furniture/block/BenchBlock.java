package dev.artorias.obsidia.furniture.block;

import dev.artorias.obsidia.furniture.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bench of two blocks beside each other for two players. It has no back, so a player sits to the side they look to.
 */
public class BenchBlock extends WideBlock implements Seat {
    private static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);
    private static final double HEIGHT = 9.0;

    /**
     * Creates the block.
     *
     * @param properties block properties
     */
    public BenchBlock(Properties properties) {
        super(properties, 2, 1, new AABB(0.0, 0.0, 2.0, 32.0, HEIGHT, 14.0));
    }

    /**
     * Returns the property with the number of the part.
     *
     * @return the property
     */
    @Override
    protected IntegerProperty getPartProperty() {
        return PART;
    }

    /**
     * Returns the height of the seat.
     *
     * @return the height in model pixels
     */
    @Override
    public double getSeatHeight() {
        return HEIGHT;
    }

    /**
     * Tells that there is no back.
     *
     * @return always {@code false}
     */
    @Override
    public boolean hasBack() {
        return false;
    }

    /**
     * Returns the long side the player looks to, so that a player who clicks the bench across a table's side faces the table.
     *
     * @param state  state of the block
     * @param player the player
     * @return the side, the front if the player looks along the bench
     */
    @Override
    public Direction getSittingSide(BlockState state, Player player) {
        Direction facing = state.getValue(FACING);

        return player.getDirection() == facing.getOpposite() ? facing.getOpposite() : facing;
    }

    /**
     * Sits the player down, with an item in the hand too.
     *
     * @param state  state of the block
     * @param level  level of the block
     * @param pos    its position
     * @param player the player
     * @param hand   the clicking hand
     * @param hit    where the player clicked
     * @return success if the player sits down
     */
    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return trySit(state, level, pos, player) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    /**
     * Lets a sitting player go when the block is gone.
     *
     * @param state         old state
     * @param level         level of the block
     * @param pos           its position
     * @param newState      new state
     * @param movedByPiston whether a piston moved it
     */
    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock()))
            SeatEntity.removeAt(level, pos);

        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
