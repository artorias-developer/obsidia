package dev.artorias.obsidia.furniture.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Furniture of several blocks, placed and broken as one. Its front faces the player who places it. The parts are numbered row by row from
 * the front, each row from the right as the player sees it; part 0 is the only one that drops the item (its loot table). It is drawn by
 * block models as a part of the chunk, so it costs nothing per frame.
 */
public abstract class WideBlock extends HorizontalDirectionalBlock {
    private static final double SIZE = 16.0;

    private final int width;
    private final int depth;
    private final VoxelShape[] shapes;

    /**
     * Creates the block.
     *
     * @param properties block properties
     * @param width      blocks from side to side
     * @param depth      blocks from the front to the back
     * @param boxes      shape of the whole piece in model pixels with the front to the north, from its north-west corner
     */
    protected WideBlock(Properties properties, int width, int depth, AABB... boxes) {
        super(properties);
        this.width = width;
        this.depth = depth;
        this.shapes = createShapes(boxes);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(getPartProperty(), 0));
    }

    /**
     * Returns the property with the number of the part. Called before the fields of the block are set.
     *
     * @return the property
     */
    protected abstract IntegerProperty getPartProperty();

    /**
     * Cuts the shape of every part for every facing out of the whole piece.
     *
     * @param boxes shape of the whole piece
     * @return the shapes in the order of {@link #getShapeIndex}
     */
    private VoxelShape[] createShapes(AABB... boxes) {
        int parts = this.width * this.depth;
        VoxelShape[] result = new VoxelShape[parts * 4];

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int part = 0; part < parts; part++) {
                AABB block = new AABB(0.0, 0.0, 0.0, SIZE, SIZE, SIZE).move(part % this.width * SIZE, 0.0, part / this.width * SIZE);
                VoxelShape shape = Shapes.empty();

                for (AABB box : boxes) {
                    if (box.intersects(block))
                        shape = Shapes.or(shape, turn(box.intersect(block).move(-block.minX, 0.0, -block.minZ), facing));
                }

                result[getShapeIndex(facing, part)] = shape.optimize();
            }
        }

        return result;
    }

    /**
     * Turns a box of a block from the north to a facing.
     *
     * @param box    the box in model pixels
     * @param facing the facing
     * @return its shape
     */
    private static VoxelShape turn(AABB box, Direction facing) {
        return switch (facing) {
            case EAST -> Block.box(SIZE - box.maxZ, box.minY, box.minX, SIZE - box.minZ, box.maxY, box.maxX);
            case SOUTH -> Block.box(SIZE - box.maxX, box.minY, SIZE - box.maxZ, SIZE - box.minX, box.maxY, SIZE - box.minZ);
            case WEST -> Block.box(box.minZ, box.minY, SIZE - box.maxX, box.maxZ, box.maxY, SIZE - box.minX);
            default -> Block.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        };
    }

    /**
     * Returns the place of a shape in the array.
     *
     * @param facing facing of the piece
     * @param part   number of the part
     * @return the index
     */
    private int getShapeIndex(Direction facing, int part) {
        return facing.get2DDataValue() * this.width * this.depth + part;
    }

    /**
     * Returns how many blocks the piece is wide.
     *
     * @return blocks from side to side
     */
    public int getWidth() {
        return this.width;
    }

    /**
     * Returns how many blocks the piece is deep.
     *
     * @return blocks from the front to the back
     */
    public int getDepth() {
        return this.depth;
    }

    /**
     * Returns the positions of all parts.
     *
     * @param state state of any part
     * @param pos   its position
     * @return the positions in the order of the numbers
     */
    public List<BlockPos> getParts(BlockState state, BlockPos pos) {
        Direction across = state.getValue(FACING).getClockWise();
        Direction along = state.getValue(FACING).getOpposite();
        int part = state.getValue(getPartProperty());
        BlockPos main = pos.relative(across, -(part % this.width)).relative(along, -(part / this.width));
        List<BlockPos> parts = new ArrayList<>(this.width * this.depth);

        for (int row = 0; row < this.depth; row++) {
            for (int column = 0; column < this.width; column++) {
                parts.add(main.relative(across, column).relative(along, row));
            }
        }

        return parts;
    }

    /**
     * Returns the number of the part beside another one.
     *
     * @param state     state of the part
     * @param direction side of the neighbour
     * @return its number, or -1 if the piece ends there
     */
    private int getNeighborPart(BlockState state, Direction direction) {
        if (direction.getAxis().isVertical())
            return -1;

        Direction facing = state.getValue(FACING);
        int part = state.getValue(getPartProperty());
        int column = part % this.width + (direction == facing.getClockWise() ? 1 : direction == facing.getCounterClockWise() ? -1 : 0);
        int row = part / this.width + (direction == facing.getOpposite() ? 1 : direction == facing ? -1 : 0);

        return column < 0 || column >= this.width || row < 0 || row >= this.depth ? -1 : row * this.width + column;
    }

    /**
     * Tells whether a state is a certain part of the same piece.
     *
     * @param state state of a part
     * @param other the other state
     * @param part  number the other one has to have
     * @return {@code true} if they belong together
     */
    private boolean isPart(BlockState state, BlockState other, int part) {
        return other.is(this) && other.getValue(FACING) == state.getValue(FACING) && other.getValue(getPartProperty()) == part;
    }

    /**
     * Turns the front to the player and picks the clicked part so that the whole piece fits: it goes on to the right of the player as far
     * as there is room.
     *
     * @param context the placement
     * @return state of the clicked part, or {@code null} if the piece does not fit
     */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());

        for (int column = this.width - 1; column >= 0; column--) {
            BlockState placed = state.setValue(getPartProperty(), column);

            if (hasRoom(context, placed))
                return connect(placed, context.getLevel(), context.getClickedPos());
        }

        return null;
    }

    /**
     * Tells whether all parts fit.
     *
     * @param context the placement
     * @param state   state of the clicked part
     * @return {@code true} if all their blocks can be replaced
     */
    private boolean hasRoom(BlockPlaceContext context, BlockState state) {
        Level level = context.getLevel();

        for (BlockPos part : getParts(state, context.getClickedPos())) {
            if (!level.getBlockState(part).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(part))
                return false;
        }

        return true;
    }

    /**
     * Fits a part that is being placed to the blocks around it. Nothing by default.
     *
     * @param state state of the part
     * @param level level of the block
     * @param pos   position of the part
     * @return the state to place
     */
    protected BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        return state;
    }

    /**
     * Places the other parts.
     *
     * @param level  level of the block
     * @param pos    position of the placed part
     * @param state  its state
     * @param placer who placed it, if known
     * @param stack  the placed item
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (level.isClientSide)
            return;

        List<BlockPos> parts = getParts(state, pos);

        for (int part = 0; part < parts.size(); part++) {
            if (part != state.getValue(getPartProperty()))
                level.setBlock(parts.get(part), connect(state.setValue(getPartProperty(), part), level, parts.get(part)), Block.UPDATE_ALL);
        }
    }

    /**
     * Removes a part when one beside it is gone.
     *
     * @param state         state of the part
     * @param direction     side of the changed neighbour
     * @param neighborState its new state
     * @param level         level of the block
     * @param pos           its position
     * @param neighborPos   position of the neighbour
     * @return the same state, or air if the part cannot stay
     */
    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        int part = getNeighborPart(state, direction);

        if (part >= 0 && !isPart(state, neighborState, part))
            return Blocks.AIR.defaultBlockState();

        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /**
     * Removes the main part without a drop before a player in creative mode breaks another one, as vanilla does for beds.
     *
     * @param level  level of the block
     * @param pos    position of the broken part
     * @param state  its state
     * @param player the player
     */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(getPartProperty()) != 0) {
            BlockPos main = getParts(state, pos).get(0);
            BlockState mainState = level.getBlockState(main);

            if (isPart(state, mainState, 0)) {
                level.setBlock(main, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, main, Block.getId(mainState));
            }
        }

        super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Mirrors a part of a structure, whose right and left side change places.
     *
     * @param state  state of the part
     * @param mirror the mirroring
     * @return the mirrored state
     */
    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE)
            return state;

        int part = state.getValue(getPartProperty());
        int column = part % this.width;

        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(getPartProperty(), part - column + this.width - 1 - column);
    }

    /**
     * Returns the shape of a part.
     *
     * @param state   state of the block
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return its outline and collision
     */
    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes[getShapeIndex(state.getValue(FACING), state.getValue(getPartProperty()))];
    }

    /**
     * Makes mobs go around the piece.
     *
     * @param state unused
     * @param level level of the block
     * @param pos   its position
     * @param type  unused
     * @return always {@code false}
     */
    @Override
    @SuppressWarnings("deprecation")
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    /**
     * Adds the facing and the number of the part to the state.
     *
     * @param builder builder of the states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, getPartProperty());
    }
}
