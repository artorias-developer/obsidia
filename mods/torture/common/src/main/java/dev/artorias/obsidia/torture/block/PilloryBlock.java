package dev.artorias.obsidia.torture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.torture.block.entity.PilloryBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Pillories;
import dev.artorias.obsidia.torture.capture.Prisons;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Pillory: two boards between two posts that hold the neck and the wrists of a prisoner, two blocks wide and two
 * high, drawn by the block entity of its main part ({@link PilloryBlockEntity}), the lower block of its left column.
 * The four parts are kept together like a door: placing the main one places the others, removing any removes all, and
 * only the main one drops the item (its loot table). The front, where the head of the prisoner looks, faces the player
 * who placed it ({@link #FACING}); using it opens or closes the upper board ({@link #OPEN}), every client then moves it
 * and plays its sounds from the synced state alone. The shape is the feet, the posts, the beam and the boards, the upper
 * one only while closed, built once per state. The pillory is a prison ({@link Prisons}, {@link Pillories}): it can be
 * bound to a key, locked, and given a led prisoner, whom opening or breaking it lets out.
 */
public class PilloryBlock extends HorizontalDirectionalBlock implements EntityBlock, PrisonBlock {
    /**
     * Codec of the block, built from its properties.
     */
    public static final MapCodec<PilloryBlock> CODEC = simpleCodec(PilloryBlock::new);
    /**
     * Lower or upper part.
     */
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    /**
     * Left or right column.
     */
    public static final EnumProperty<PillorySide> SIDE = EnumProperty.create("side", PillorySide.class);
    /**
     * Whether the upper board is open, the same in all parts.
     */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final double FULL = 16.0;
    private static final double HALF_BLOCK = 8.0;
    private static final double[][] FRAME = {
            {-13.75, 0, -8, -9.75, 3, 8},
            {9.75, 0, -8, 13.75, 3, 8},
            {-9.75, 0.5, -1, 9.75, 2.5, 1},
            {-13.5, 3, -1.75, -10, 20, 1.75},
            {10, 3, -1.75, 13.5, 20, 1.75},
            {-10, 14, -1, 10, 20, 1}
    };
    private static final double[] UPPER_BOARD = {-13.5, 20, -1.75, 13.5, 26.5, 1.75};

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    /**
     * Creates the pillory block and builds the shape of each of its states.
     *
     * @param properties block properties
     */
    public PilloryBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(SIDE, PillorySide.LEFT)
                .setValue(OPEN, false));

        for (BlockState state : this.stateDefinition.getPossibleStates()) {
            this.shapes.put(state, buildShape(state));
        }
    }

    /**
     * Builds the shape of a state: the share of its block in the frame and, while closed, in the upper board.
     *
     * @param state state of the part
     * @return the shape of the state
     */
    private static VoxelShape buildShape(BlockState state) {
        VoxelShape shape = Shapes.empty();

        for (double[] box : FRAME) {
            shape = Shapes.or(shape, cut(box, state));
        }

        if (!state.getValue(OPEN))
            shape = Shapes.or(shape, cut(UPPER_BOARD, state));

        return shape.optimize();
    }

    /**
     * Turns a box of the whole pillory to its facing and cuts out what lies in the block of one part.
     *
     * @param box   corners of the box in pixels around the middle of the pillory's floor, for a pillory facing north
     * @param state state of the part
     * @return the box in the space of the block, empty if it does not reach it
     */
    private static VoxelShape cut(double[] box, BlockState state) {
        Direction front = state.getValue(FACING);
        Direction right = front.getClockWise();
        double side = state.getValue(SIDE) == PillorySide.LEFT ? HALF_BLOCK : -HALF_BLOCK;
        double below = state.getValue(HALF) == DoubleBlockHalf.LOWER ? 0.0 : FULL;
        double x0 = (box[0] + side) * right.getStepX() - box[2] * front.getStepX() + HALF_BLOCK;
        double x1 = (box[3] + side) * right.getStepX() - box[5] * front.getStepX() + HALF_BLOCK;
        double z0 = (box[0] + side) * right.getStepZ() - box[2] * front.getStepZ() + HALF_BLOCK;
        double z1 = (box[3] + side) * right.getStepZ() - box[5] * front.getStepZ() + HALF_BLOCK;
        double minX = Math.max(0.0, Math.min(x0, x1));
        double maxX = Math.min(FULL, Math.max(x0, x1));
        double minY = Math.max(0.0, box[1] - below);
        double maxY = Math.min(FULL, box[4] - below);
        double minZ = Math.max(0.0, Math.min(z0, z1));
        double maxZ = Math.min(FULL, Math.max(z0, z1));

        return minX < maxX && minY < maxY && minZ < maxZ ? Block.box(minX, minY, minZ, maxX, maxY, maxZ) : Shapes.empty();
    }

    /**
     * Returns the side of a part on which its neighbour in the other column stands.
     *
     * @param state state of the part
     * @return the direction to the other column
     */
    private static Direction getDirectionToOther(BlockState state) {
        Direction right = state.getValue(FACING).getClockWise();

        return state.getValue(SIDE) == PillorySide.LEFT ? right : right.getOpposite();
    }

    /**
     * Returns the codec of the block.
     *
     * @return {@link #CODEC}
     */
    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    /**
     * Adds the facing, the half, the column and the open state.
     *
     * @param builder builder of the block states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, SIDE, OPEN);
    }

    /**
     * Returns the shape of the state, built in the constructor.
     *
     * @param state   state of the part
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return the frame and the boards in this block
     */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state);
    }

    /**
     * All parts are drawn by the block entity of the main one, not by a block model.
     *
     * @param state unused
     * @return always {@link RenderShape#ENTITYBLOCK_ANIMATED}
     */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    /**
     * Mobs never plan a path through the pillory.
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
     * Places the part at the clicked block with the front facing the player: the left column where the right one fits
     * beside it, otherwise the right column with the left one on the other side.
     *
     * @param context placement context
     * @return the lower block of a column, or null when the pillory does not fit
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());

        if (pos.getY() >= context.getLevel().getMaxBuildHeight() - 1 || !isFree(context, pos.above()))
            return null;

        for (PillorySide side : PillorySide.values()) {
            BlockState part = state.setValue(SIDE, side);
            BlockPos other = pos.relative(getDirectionToOther(part));

            if (isFree(context, other) && isFree(context, other.above()))
                return part;
        }

        return null;
    }

    /**
     * Tells whether a part can be placed at a position.
     *
     * @param context placement context
     * @param pos     position of the part
     * @return {@code true} if the block there can be replaced and lies within the world border
     */
    private static boolean isFree(BlockPlaceContext context, BlockPos pos) {
        Level level = context.getLevel();

        return level.getBlockState(pos).canBeReplaced(context) && level.getWorldBorder().isWithinBounds(pos);
    }

    /**
     * Places the three other parts beside and above the one just placed. The lock of a bound item, which vanilla gives
     * only to the block just placed, goes to the main part when that is another one.
     *
     * @param level  level of the pillory
     * @param pos    position of the part just placed
     * @param state  state of that part
     * @param placer unused
     * @param stack  the placed item
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        BlockPos other = pos.relative(getDirectionToOther(state));
        BlockState otherState = state.setValue(SIDE, state.getValue(SIDE).getOpposite());

        level.setBlock(other, otherState, Block.UPDATE_ALL);
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        level.setBlock(other.above(), otherState.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);

        if (state.getValue(SIDE) != PillorySide.LEFT && level.getBlockEntity(other) instanceof PilloryBlockEntity pillory)
            pillory.applyComponentsFromItemStack(stack);
    }

    /**
     * Keeps the four parts together like a door: each watches the one above or below it and the one beside it. When such
     * a neighbour opens or closes, this part does too, and when it is gone, this one turns into air, dropping the item if
     * it is the main part.
     *
     * @param state         state of this part
     * @param direction     direction of the changed neighbour
     * @param neighborState new state of the neighbour
     * @param level         level of the pillory
     * @param pos           position of this part
     * @param neighborPos   position of the neighbour
     * @return the new state of this part
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        boolean vertical = direction == (state.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN);

        if (!vertical && direction != getDirectionToOther(state))
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);

        if (!neighborState.is(this) || neighborState.getValue(FACING) != state.getValue(FACING)
                || (neighborState.getValue(HALF) != state.getValue(HALF)) != vertical
                || (neighborState.getValue(SIDE) != state.getValue(SIDE)) == vertical)
            return Blocks.AIR.defaultBlockState();

        return state.setValue(OPEN, neighborState.getValue(OPEN));
    }

    /**
     * Gives a creative player breaking the main part the item, for which vanilla drops nothing. In every other case the
     * main part drops it by itself, with any tool: broken directly or through {@link #updateShape}.
     *
     * @param level  level of the pillory
     * @param pos    position of the broken part
     * @param state  state of the broken part
     * @param player player breaking it
     * @return the state passed on to vanilla
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && getMainPos(pos, state).equals(pos))
            dropResources(state, level, pos, level.getBlockEntity(pos));

        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Lets the prisoner out when the main part is gone.
     *
     * @param state    old state of the part
     * @param level    level of the pillory
     * @param pos      position of the part
     * @param newState new state at the position
     * @param moved    whether a piston moved it
     */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && !newState.is(this) && getMainPos(pos, state).equals(pos))
            Prisons.release(level, pos);

        super.onRemove(state, level, pos, newState, moved);
    }

    /**
     * Handles a right click with something in the hand, or with nothing, before the board: putting a led prisoner in,
     * binding and locking ({@link Prisons#useItem}).
     *
     * @param stack  item in the hand
     * @param state  unused
     * @param level  level of the pillory
     * @param pos    position of the used part
     * @param player player using the pillory
     * @param hand   hand of the click
     * @param hit    unused
     * @return the result of the click
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return Prisons.useItem(stack, level, pos, player, hand);
    }

    /**
     * Opens or closes the upper board, unless the pillory is locked ({@link Prisons#toggle}); opening lets the prisoner
     * out.
     *
     * @param state  state of the used part
     * @param level  level of the pillory
     * @param pos    position of the used part
     * @param player player using the pillory
     * @param hit    unused
     * @return the result of the click
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult result = Prisons.toggle(level, pos, player);

        if (!level.isClientSide && result.consumesAction() && !state.getValue(OPEN))
            Prisons.release(level, getMainPos(pos, state));

        return result;
    }

    /**
     * Returns how much of the pillory a player breaks per tick, by the {@code pillory.breakHardness} setting, or by
     * {@code pillory.occupiedBreakHardness} while a prisoner is held in it ({@link Pillories#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param level  unused
     * @param pos    position of the broken part
     * @return the progress per tick
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return Pillories.getDestroyProgress(state, player, getMainPos(pos, state));
    }

    /**
     * Returns the position of the main part: the lower block of the left column.
     *
     * @param pos   position of any part
     * @param state state of that part
     * @return the position of the main part
     */
    @Override
    public BlockPos getMainPos(BlockPos pos, BlockState state) {
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;

        return state.getValue(SIDE) == PillorySide.LEFT ? lower : lower.relative(getDirectionToOther(state));
    }

    /**
     * Returns the name of the message of a locked pillory.
     *
     * @return {@code pillory_locked}
     */
    @Override
    public String getLockedMessage() {
        return "pillory_locked";
    }

    /**
     * Tells why the pillory cannot take the prisoner ({@link Pillories#getFailure}).
     *
     * @param prison   block entity of the pillory
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    @Nullable
    @Override
    public String getFailure(PrisonBlockEntity prison, LivingEntity prisoner) {
        return Pillories.getFailure(prisoner.level(), prison.getBlockPos(), prisoner);
    }

    /**
     * Puts the prisoner into the boards ({@link Pillories#hold}).
     *
     * @param level    level of the pillory
     * @param prison   block entity of the pillory
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    @Override
    public void imprison(ServerLevel level, PrisonBlockEntity prison, Player captor, LivingEntity prisoner) {
        Pillories.hold(level, prison, captor, prisoner);
    }

    /**
     * Nobody picks the lock: the hands of the prisoner are held by the boards.
     *
     * @param player unused
     * @param main   unused
     * @return always {@code false}
     */
    @Override
    public boolean canPick(Player player, BlockPos main) {
        return false;
    }

    /**
     * Creates the block entity of the main part; the others have none.
     *
     * @param pos   position of the block
     * @param state state of the block
     * @return a new pillory block entity for the main part, otherwise null
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return getMainPos(pos, state).equals(pos) ? new PilloryBlockEntity(pos, state) : null;
    }
}
