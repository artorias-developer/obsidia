package dev.artorias.obsidia.furniture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.furniture.entity.SeatEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stool, chair or armchair a player sits down in with a right click. It is drawn by a block model as a part of the chunk, so it costs nothing per frame.
 */
public class SeatBlock extends HorizontalDirectionalBlock implements Seat {
    private static final double ARM_WIDTH = 4.0;
    private static final double BACK_DEPTH = 4.0;
    private static final double SIZE = 16.0;

    private final SeatType type;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    /**
     * Creates the block.
     *
     * @param properties block properties
     * @param type       which seat it is
     */
    public SeatBlock(Properties properties, SeatType type) {
        super(properties);
        this.type = type;

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            this.shapes.put(facing, createShape(type, facing));
        }

        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /**
     * Joins the seat, the back and the arms if there are any.
     *
     * @param type   the seat
     * @param facing side its front faces
     * @return its outline and collision
     */
    private static VoxelShape createShape(SeatType type, Direction facing) {
        double inset = type.getInset();
        VoxelShape seat = Block.box(inset, 0.0, inset, SIZE - inset, type.getSeatHeight(), SIZE - inset);

        if (type.getBackHeight() <= type.getSeatHeight())
            return seat;

        VoxelShape back = createSide(facing.getOpposite(), inset, BACK_DEPTH, type.getBackHeight());

        if (type.getArmHeight() <= type.getSeatHeight())
            return Shapes.or(seat, back).optimize();

        VoxelShape left = createSide(facing.getCounterClockWise(), inset, ARM_WIDTH, type.getArmHeight());
        VoxelShape right = createSide(facing.getClockWise(), inset, ARM_WIDTH, type.getArmHeight());

        return Shapes.or(seat, back, left, right).optimize();
    }

    /**
     * Creates a wall along a side of the seat.
     *
     * @param side   the side
     * @param inset  distance of the seat from the sides of the block
     * @param depth  thickness of the wall
     * @param height height of the wall
     * @return the wall
     */
    private static VoxelShape createSide(Direction side, double inset, double depth, double height) {
        double far = SIZE - inset;

        return switch (side) {
            case NORTH -> Block.box(inset, 0.0, inset, far, height, inset + depth);
            case SOUTH -> Block.box(inset, 0.0, far - depth, far, height, far);
            case WEST -> Block.box(inset, 0.0, inset, inset + depth, height, far);
            default -> Block.box(far - depth, 0.0, inset, far, height, far);
        };
    }

    /**
     * Returns which seat it is.
     *
     * @return the type
     */
    public SeatType getType() {
        return this.type;
    }

    /**
     * Returns the codec of the block.
     *
     * @return codec that gives other properties to the same seat
     */
    @Override
    protected MapCodec<? extends SeatBlock> codec() {
        return simpleCodec(properties -> new SeatBlock(properties, this.type));
    }

    /**
     * Returns the height of the seat.
     *
     * @return the height in model pixels
     */
    @Override
    public double getSeatHeight() {
        return this.type.getSeatHeight();
    }

    /**
     * Tells whether the seat has a back.
     *
     * @return {@code true} for chairs, {@code false} for stools
     */
    @Override
    public boolean hasBack() {
        return this.type.getBackHeight() > this.type.getSeatHeight();
    }

    /**
     * Returns the side a player who sits down looks to.
     *
     * @param state  state of the block
     * @param player the player
     * @return the front of a chair; on a stool the side the player looks to
     */
    @Override
    public Direction getSittingSide(BlockState state, Player player) {
        return hasBack() ? state.getValue(FACING) : player.getDirection();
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
     * Turns the front to the player.
     *
     * @param context the placement
     * @return the state
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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

    /**
     * Returns the shape for the facing.
     *
     * @param state   state of the block
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return its outline and collision
     */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state.getValue(FACING));
    }

    /**
     * Makes mobs go around the seat.
     *
     * @param state unused
     * @param type  unused
     * @return always {@code false}
     */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /**
     * Adds the facing to the state.
     *
     * @param builder builder of the states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
