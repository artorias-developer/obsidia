package dev.artorias.obsidia.torture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Prisons;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Gallows: a beam on a post, two blocks wide and four high, with a noose hanging from the middle of the beam over a
 * stool, drawn by the block entity of its main part ({@link GallowsBlockEntity}), the lowest block of its left column
 * (as seen from the front). The eight parts are kept together like a door: placing the main one places the others,
 * removing any removes all, and only the main one drops the item (its loot table). The front, where the prisoner looks,
 * faces the player who placed it ({@link #FACING}). Gallows of the same facing standing side by side on the same level
 * join: a single one has its post on the left, in a row only the ends have a post ({@link #JOINED_LEFT},
 * {@link #JOINED_RIGHT}). A right click on the stool kicks it away or sets it up again ({@link #KICKED},
 * {@link Gallows}); every client moves it and plays its sounds from the synced state. The shape is the beam, the posts
 * shown and the standing stool, built once per state. The gallows is a prison ({@link Prisons}) without a lock: a led
 * prisoner is put on the stool with its neck in the noose ({@link #OPEN} is off while somebody hangs there), and a click
 * anywhere else takes it out.
 */
public class GallowsBlock extends HorizontalDirectionalBlock implements EntityBlock, PrisonBlock {
    /**
     * Codec of the block, built from its properties.
     */
    public static final MapCodec<GallowsBlock> CODEC = simpleCodec(GallowsBlock::new);
    /**
     * Number of blocks the gallows takes above each other.
     */
    public static final int HEIGHT_BLOCKS = 4;
    /**
     * Column of the part.
     */
    public static final EnumProperty<GallowsColumn> COLUMN = EnumProperty.create("column", GallowsColumn.class);
    /**
     * Height of the part above the ground, in blocks.
     */
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 0, HEIGHT_BLOCKS - 1);
    /**
     * Whether the noose is free, the same in all parts; off while somebody hangs in it.
     */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /**
     * Whether the stool is kicked away, the same in all parts.
     */
    public static final BooleanProperty KICKED = BooleanProperty.create("kicked");
    /**
     * Whether another gallows stands left of this one, the same in all parts.
     */
    public static final BooleanProperty JOINED_LEFT = BooleanProperty.create("joined_left");
    /**
     * Whether another gallows stands right of this one, the same in all parts.
     */
    public static final BooleanProperty JOINED_RIGHT = BooleanProperty.create("joined_right");

    private static final double FULL = 16.0;
    private static final double HALF_BLOCK = 8.0;
    private static final double CLICK_MARGIN = 0.5;
    private static final double[] BEAM = {-16, 60, -2, 16, 64, 2};
    private static final double[][] LEFT_POST = {
            {-16, 0, -8, -12, 3, 8},
            {-16, 3, -2, -12, 60, 2}
    };
    private static final double[][] RIGHT_POST = {
            {12, 0, -8, 16, 3, 8},
            {12, 3, -2, 16, 60, 2}
    };
    private static final double[][] STOOL = {
            {-4.5, 7, -3.5, 4.5, 9, 3.5},
            {-4.25, 0, 1.25, -2.25, 7, 3.25},
            {-4.25, 0, -3.25, -2.25, 7, -1.25},
            {2.25, 0, 1.25, 4.25, 7, 3.25},
            {2.25, 0, -3.25, 4.25, 7, -1.25}
    };
    private static final double[] STANDING_STOOL = {-4.5, 0, -3.5, 4.5, 9, 3.5};
    private static final double[] FALLEN_STOOL = {-4.5, 0, -20.5, 4.5, 7, -11.5};
    private static final double FRONT_FACE = -8.0;

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    /**
     * Creates the gallows block and builds the shape of each of its states.
     *
     * @param properties block properties
     */
    public GallowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(COLUMN, GallowsColumn.LEFT)
                .setValue(HEIGHT, 0)
                .setValue(OPEN, true)
                .setValue(KICKED, false)
                .setValue(JOINED_LEFT, false)
                .setValue(JOINED_RIGHT, false));

        for (BlockState state : this.stateDefinition.getPossibleStates()) {
            this.shapes.put(state, buildShape(state));
        }
    }

    /**
     * Tells whether the gallows shows the post of its left column: it has no neighbour on the left.
     *
     * @param state state of any part
     * @return {@code true} if the left post stands
     */
    public static boolean hasLeftPost(BlockState state) {
        return !state.getValue(JOINED_LEFT);
    }

    /**
     * Tells whether the gallows shows the post of its right column: it ends a row, with a neighbour on the left and none
     * on the right. A single gallows has its post on the left only.
     *
     * @param state state of any part
     * @return {@code true} if the right post stands
     */
    public static boolean hasRightPost(BlockState state) {
        return state.getValue(JOINED_LEFT) && !state.getValue(JOINED_RIGHT);
    }

    /**
     * Builds the shape of a state: the share of its block in the beam, the posts shown and the standing stool.
     *
     * @param state state of the part
     * @return the shape of the state
     */
    private static VoxelShape buildShape(BlockState state) {
        VoxelShape shape = cut(BEAM, state);

        if (hasLeftPost(state)) {
            for (double[] box : LEFT_POST) {
                shape = Shapes.or(shape, cut(box, state));
            }
        }

        if (hasRightPost(state)) {
            for (double[] box : RIGHT_POST) {
                shape = Shapes.or(shape, cut(box, state));
            }
        }

        if (!state.getValue(KICKED)) {
            for (double[] box : STOOL) {
                shape = Shapes.or(shape, cut(box, state));
            }
        }

        return shape.optimize();
    }

    /**
     * Turns a box of the whole gallows to its facing and cuts out what lies in the block of one part.
     *
     * @param box   corners of the box in pixels around the middle of the floor between the two columns, for gallows
     *              facing north, as in {@code gallows.geo.json}, whose X AzureLib mirrors when it loads the model
     * @param state state of the part
     * @return the box in the space of the block, empty if it does not reach it
     */
    private static VoxelShape cut(double[] box, BlockState state) {
        Direction front = state.getValue(FACING);
        Direction right = front.getClockWise();
        double side = state.getValue(COLUMN) == GallowsColumn.LEFT ? HALF_BLOCK : -HALF_BLOCK;
        double below = state.getValue(HEIGHT) * FULL;
        double x0 = (-box[0] - side) * right.getStepX() - box[2] * front.getStepX() + HALF_BLOCK;
        double x1 = (-box[3] - side) * right.getStepX() - box[5] * front.getStepX() + HALF_BLOCK;
        double z0 = (-box[0] - side) * right.getStepZ() - box[2] * front.getStepZ() + HALF_BLOCK;
        double z1 = (-box[3] - side) * right.getStepZ() - box[5] * front.getStepZ() + HALF_BLOCK;
        double minX = Math.max(0.0, Math.min(x0, x1));
        double maxX = Math.min(FULL, Math.max(x0, x1));
        double minY = Math.max(0.0, box[1] - below);
        double maxY = Math.min(FULL, box[4] - below);
        double minZ = Math.max(0.0, Math.min(z0, z1));
        double maxZ = Math.min(FULL, Math.max(z0, z1));

        return minX < maxX && minY < maxY && minZ < maxZ ? Block.box(minX, minY, minZ, maxX, maxY, maxZ) : Shapes.empty();
    }

    /**
     * Returns the point in the middle of the floor between the two columns, where the prisoner stands.
     *
     * @param main  position of the main part
     * @param front side the front faces
     * @return the point in the level
     */
    public static Vec3 getMiddle(BlockPos main, Direction front) {
        Direction right = front.getClockWise();

        return Vec3.atBottomCenterOf(main).subtract(right.getStepX() * 0.5, 0.0, right.getStepZ() * 0.5);
    }

    /**
     * Returns the position of a part of the gallows.
     *
     * @param main   position of the main part
     * @param front  side the front faces
     * @param column column of the part
     * @param height height of the part
     * @return its position
     */
    private static BlockPos getPartPos(BlockPos main, Direction front, GallowsColumn column, int height) {
        BlockPos lower = column == GallowsColumn.LEFT ? main : main.relative(front.getCounterClockWise());

        return lower.above(height);
    }

    /**
     * Returns the side of a part on which the other column stands.
     *
     * @param state state of the part
     * @return the direction to the other column
     */
    private static Direction getDirectionToOther(BlockState state) {
        Direction left = state.getValue(FACING).getClockWise();

        return state.getValue(COLUMN) == GallowsColumn.LEFT ? left.getOpposite() : left;
    }

    /**
     * Tells whether the lowest block of a column of other gallows, facing the same way, stands at a position.
     *
     * @param level  level of the gallows
     * @param pos    the position
     * @param front  side the front of these gallows faces
     * @param column the column that has to stand there
     * @return {@code true} if it does, so the gallows join
     */
    private boolean isJoinable(BlockGetter level, BlockPos pos, Direction front, GallowsColumn column) {
        return isJoinable(level.getBlockState(pos), front, column);
    }

    /**
     * Tells whether a state is the lowest block of a column of gallows facing a way.
     *
     * @param state  the state
     * @param front  side the front faces
     * @param column the column
     * @return {@code true} if it is
     */
    private boolean isJoinable(BlockState state, Direction front, GallowsColumn column) {
        return state.is(this) && state.getValue(FACING) == front && state.getValue(HEIGHT) == 0 && state.getValue(COLUMN) == column;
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
     * Adds the facing, the column, the height, the free noose, the stool and the joins.
     *
     * @param builder builder of the block states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLUMN, HEIGHT, OPEN, KICKED, JOINED_LEFT, JOINED_RIGHT);
    }

    /**
     * Returns the shape of the state, built in the constructor.
     *
     * @param state   state of the part
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return the parts of the gallows in this block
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
     * Mobs never plan a path through the gallows.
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
     * beside it, otherwise the right column with the left one on the other side; it joins the gallows already standing
     * beside it.
     *
     * @param context placement context
     * @return the lowest block of a column, or null when the gallows does not fit
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Direction front = context.getHorizontalDirection().getOpposite();
        Direction left = front.getClockWise();

        for (GallowsColumn column : GallowsColumn.values()) {
            BlockPos main = column == GallowsColumn.LEFT ? pos : pos.relative(left);

            if (fits(context, main, front))
                return defaultBlockState()
                        .setValue(FACING, front)
                        .setValue(COLUMN, column)
                        .setValue(JOINED_LEFT, isJoinable(context.getLevel(), main.relative(left), front, GallowsColumn.RIGHT))
                        .setValue(JOINED_RIGHT, isJoinable(context.getLevel(), getPartPos(main, front, GallowsColumn.RIGHT, 0).relative(left.getOpposite()),
                                front, GallowsColumn.LEFT));
        }

        return null;
    }

    /**
     * Tells whether all parts of a gallows can be placed.
     *
     * @param context placement context
     * @param main    position of the main part
     * @param front   side the front faces
     * @return {@code true} if every block can be replaced and lies within the world border and the build height
     */
    private static boolean fits(BlockPlaceContext context, BlockPos main, Direction front) {
        Level level = context.getLevel();

        if (main.getY() + HEIGHT_BLOCKS - 1 >= level.getMaxBuildHeight())
            return false;

        for (GallowsColumn column : GallowsColumn.values()) {
            for (int height = 0; height < HEIGHT_BLOCKS; height++) {
                BlockPos pos = getPartPos(main, front, column, height);

                if (!level.getBlockState(pos).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(pos))
                    return false;
            }
        }

        return true;
    }

    /**
     * Places the seven other parts around the one just placed, with its joins.
     *
     * @param level  level of the gallows
     * @param pos    position of the part just placed
     * @param state  state of that part
     * @param placer unused
     * @param stack  unused
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        Direction front = state.getValue(FACING);
        BlockPos main = getMainPos(pos, state);

        for (GallowsColumn column : GallowsColumn.values()) {
            for (int height = 0; height < HEIGHT_BLOCKS; height++) {
                if (column != state.getValue(COLUMN) || height != state.getValue(HEIGHT))
                    level.setBlock(getPartPos(main, front, column, height), state.setValue(COLUMN, column).setValue(HEIGHT, height), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Keeps the eight parts together like a door: each watches the parts above, below and beside it in the other column.
     * When such a neighbour changes the noose, the stool or the joins, this part does too, and when it is gone, this one
     * turns into air, dropping the item if it is the main part. The lowest block of each column also watches the
     * gallows beside it on its outer side and joins it.
     *
     * @param state         state of this part
     * @param direction     direction of the changed neighbour
     * @param neighborState new state of the neighbour
     * @param level         level of the gallows
     * @param pos           position of this part
     * @param neighborPos   position of the neighbour
     * @return the new state of this part
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        Direction front = state.getValue(FACING);
        GallowsColumn column = state.getValue(COLUMN);
        int height = state.getValue(HEIGHT);
        Direction toOther = getDirectionToOther(state);
        GallowsColumn expectedColumn = column;
        int expectedHeight = height;

        if (direction == toOther) {
            expectedColumn = column.getOpposite();
        } else if (direction == Direction.UP && height < HEIGHT_BLOCKS - 1) {
            expectedHeight = height + 1;
        } else if (direction == Direction.DOWN && height > 0) {
            expectedHeight = height - 1;
        } else if (direction == toOther.getOpposite() && height == 0) {
            BooleanProperty joined = column == GallowsColumn.LEFT ? JOINED_LEFT : JOINED_RIGHT;

            return state.setValue(joined, isJoinable(neighborState, front, column.getOpposite()));
        } else {
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        }

        if (!neighborState.is(this) || neighborState.getValue(FACING) != front || neighborState.getValue(COLUMN) != expectedColumn
                || neighborState.getValue(HEIGHT) != expectedHeight)
            return Blocks.AIR.defaultBlockState();

        return state.setValue(OPEN, neighborState.getValue(OPEN))
                .setValue(KICKED, neighborState.getValue(KICKED))
                .setValue(JOINED_LEFT, neighborState.getValue(JOINED_LEFT))
                .setValue(JOINED_RIGHT, neighborState.getValue(JOINED_RIGHT));
    }

    /**
     * Gives a creative player breaking the main part the item, for which vanilla drops nothing. In every other case the
     * main part drops it by itself, with any tool: broken directly or through {@link #updateShape}.
     *
     * @param level  level of the gallows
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
     * @param level    level of the gallows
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
     * Handles a right click with something in the hand, or with nothing: the stool, standing or fallen, is kicked away
     * or set up ({@link Gallows#useStool}), whatever the hand holds, unless the player leads a prisoner; otherwise a led
     * prisoner is put in ({@link Prisons#useItem}) before the prisoner is taken out.
     *
     * @param stack  item in the hand
     * @param state  state of the used part
     * @param level  level of the gallows
     * @param pos    position of the used part
     * @param player player using the gallows
     * @param hand   hand of the click
     * @param hit    where the click hit the block
     * @return the result of the click
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        BlockPos main = getMainPos(pos, state);

        if (Leading.getPrisoner(player) == null && isOnStool(main, state, hit.getLocation()))
            return hand == InteractionHand.MAIN_HAND ? Gallows.useStool(level, main, player) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        return Prisons.useItem(stack, level, pos, player, hand);
    }

    /**
     * Tells whether a click hits the stool: the standing one, or the fallen one lying in the block in front, which a
     * client finds itself and sends as a click on the front of the gallows (the clicked point moved onto it).
     *
     * @param main  position of the main part
     * @param state state of any part
     * @param point the clicked point in the level
     * @return {@code true} if it lies on the stool
     */
    private static boolean isOnStool(BlockPos main, BlockState state, Vec3 point) {
        if (!state.getValue(KICKED))
            return isIn(STANDING_STOOL, main, state, point);

        double[] reaching = FALLEN_STOOL.clone();

        reaching[5] = FRONT_FACE;
        return isIn(reaching, main, state, point);
    }

    /**
     * Tells whether a point lies in a box of the model, a little enlarged so clicks on its surface count.
     *
     * @param box   corners of the box in pixels around the middle of the floor between the two columns, for gallows
     *              facing north, as in {@code gallows.geo.json}, whose X AzureLib mirrors when it loads the model
     * @param main  position of the main part
     * @param state state of any part
     * @param point the point in the level
     * @return {@code true} if it lies in the box
     */
    private static boolean isIn(double[] box, BlockPos main, BlockState state, Vec3 point) {
        Direction front = state.getValue(FACING);
        Direction right = front.getClockWise();
        Vec3 offset = point.subtract(getMiddle(main, front)).scale(FULL);
        double x = -(offset.x * right.getStepX() + offset.z * right.getStepZ());
        double z = -(offset.x * front.getStepX() + offset.z * front.getStepZ());

        return x >= box[0] - CLICK_MARGIN && x <= box[3] + CLICK_MARGIN
                && offset.y >= box[1] - CLICK_MARGIN && offset.y <= box[4] + CLICK_MARGIN
                && z >= box[2] - CLICK_MARGIN && z <= box[5] + CLICK_MARGIN;
    }

    /**
     * Returns the box of the fallen stool in the level, which lies in the block in front of the gallows, outside of its
     * shape, so a client looks for it on a click.
     *
     * @param main  position of the main part
     * @param front side the front faces
     * @return the box
     */
    public static AABB getFallenStool(BlockPos main, Direction front) {
        Direction right = front.getClockWise();
        Vec3 middle = getMiddle(main, front);
        Vec3 a = toLevel(middle, front, right, FALLEN_STOOL[0], FALLEN_STOOL[1], FALLEN_STOOL[2]);
        Vec3 b = toLevel(middle, front, right, FALLEN_STOOL[3], FALLEN_STOOL[4], FALLEN_STOOL[5]);

        return new AABB(a, b);
    }

    /**
     * Turns a point of the model into the level.
     *
     * @param middle middle of the floor between the two columns
     * @param front  side the front faces
     * @param right  side clockwise from the front
     * @param x      X of the point in {@code gallows.geo.json}, in pixels
     * @param y      Y of the point, in pixels
     * @param z      Z of the point, in pixels
     * @return the point in the level
     */
    private static Vec3 toLevel(Vec3 middle, Direction front, Direction right, double x, double y, double z) {
        double along = -x / FULL;
        double ahead = -z / FULL;

        return middle.add(right.getStepX() * along + front.getStepX() * ahead, y / FULL, right.getStepZ() * along + front.getStepZ() * ahead);
    }

    /**
     * Takes the prisoner out of the noose ({@link Prisons#toggle}); a free noose does nothing.
     *
     * @param state  state of the used part
     * @param level  level of the gallows
     * @param pos    position of the used part
     * @param player player using the gallows
     * @param hit    unused
     * @return the result of the click
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(OPEN))
            return InteractionResult.PASS;

        InteractionResult result = Prisons.toggle(level, pos, player);

        if (!level.isClientSide && result.consumesAction())
            Prisons.release(level, getMainPos(pos, state));

        return result;
    }

    /**
     * Runs the scheduled choking of the hanged prisoner ({@link Gallows#onTick}).
     *
     * @param state  state of the main part
     * @param level  level of the gallows
     * @param pos    position of the main part
     * @param random unused
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Gallows.onTick(level, pos, state);
    }

    /**
     * Returns how much of the gallows a player breaks per tick, by the {@code gallows.breakHardness} setting, or by
     * {@code gallows.occupiedBreakHardness} while a prisoner is held in it ({@link Gallows#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param level  unused
     * @param pos    position of the broken part
     * @return the progress per tick
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return Gallows.getDestroyProgress(state, player, getMainPos(pos, state));
    }

    /**
     * Returns the position of the main part: the lowest block of the left column.
     *
     * @param pos   position of any part
     * @param state state of that part
     * @return the position of the main part
     */
    @Override
    public BlockPos getMainPos(BlockPos pos, BlockState state) {
        BlockPos lower = pos.below(state.getValue(HEIGHT));

        return state.getValue(COLUMN) == GallowsColumn.LEFT ? lower : lower.relative(state.getValue(FACING).getClockWise());
    }

    /**
     * The gallows has no lock.
     *
     * @return always {@code false}
     */
    @Override
    public boolean isLockable() {
        return false;
    }

    /**
     * Returns the name of the message of a locked block; never shown, the gallows has no lock.
     *
     * @return {@code gallows_occupied}
     */
    @Override
    public String getLockedMessage() {
        return "gallows_occupied";
    }

    /**
     * Tells why the gallows cannot take the prisoner ({@link Gallows#getFailure}).
     *
     * @param prison   block entity of the gallows
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    @Nullable
    @Override
    public String getFailure(PrisonBlockEntity prison, LivingEntity prisoner) {
        return Gallows.getFailure(prisoner.level(), prison, prisoner);
    }

    /**
     * Puts the prisoner on the stool with its neck in the noose ({@link Gallows#hold}).
     *
     * @param level    level of the gallows
     * @param prison   block entity of the gallows
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    @Override
    public void imprison(ServerLevel level, PrisonBlockEntity prison, Player captor, LivingEntity prisoner) {
        Gallows.hold(level, prison, captor, prisoner);
    }

    /**
     * Nobody picks a lock: the gallows has none.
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
     * @return a new gallows block entity for the main part, otherwise null
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return getMainPos(pos, state).equals(pos) ? new GallowsBlockEntity(pos, state) : null;
    }
}
