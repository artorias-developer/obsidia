package dev.artorias.obsidia.furniture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.furniture.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
     * Returns the codec of the block.
     *
     * @return the codec
     */
    @Override
    protected MapCodec<? extends BenchBlock> codec() {
        return simpleCodec(BenchBlock::new);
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
     * Sits the player down, whatever item is held.
     *
     * @param stack  the held item
     * @param state  state of the block
     * @param level  level of the block
     * @param pos    its position
     * @param player the player
     * @param hand   the clicking hand
     * @param hit    the clicked point
     * @return success, or a pass to the item if the player cannot sit down
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                              BlockHitResult hit) {
        return !stack.isEmpty() && trySit(state, level, pos, player)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /**
     * Sits the player down with an empty hand.
     *
     * @param state  state of the block
     * @param level  level of the block
     * @param pos    its position
     * @param player the player
     * @param hit    the clicked point
     * @return success, or a pass if the player cannot sit down
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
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
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock()))
            SeatEntity.removeAt(level, pos);

        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
