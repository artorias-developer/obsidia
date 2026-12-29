package dev.artorias.obsidia.torture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.torture.block.entity.GuillotineBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Guillotines;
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
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Guillotine: a frame three blocks high with a blade between its posts, a neck board, a basket in front and a bench one
 * block long behind it, drawn by the block entity of its main part ({@link GuillotineBlockEntity}), the lowest block of
 * the frame. The four parts ({@link GuillotinePart}) are kept together like a door: placing the main one places the
 * others, removing any removes all, and only the main one drops the item (its loot table). The front, where the head of
 * the prisoner looks, faces the player who placed it ({@link #FACING}). The winch raises the blade, the lever drops it
 * ({@link #BLADE}, {@link Guillotines}); using any other part opens or closes the upper board ({@link #OPEN}). Every
 * client moves them and plays their sounds from the synced state alone. The shape is the frame, the bench, the basket,
 * the winch, the lever, the blade where it stands and the upper board while closed, built once per state. The guillotine
 * is a prison ({@link Prisons}): it can be bound to a key, locked, and given a led prisoner while the blade is up.
 */
public class GuillotineBlock extends HorizontalDirectionalBlock implements EntityBlock, PrisonBlock {
    /**
     * Codec of the block, built from its properties.
     */
    public static final MapCodec<GuillotineBlock> CODEC = simpleCodec(GuillotineBlock::new);
    /**
     * Which part of the guillotine the block is.
     */
    public static final EnumProperty<GuillotinePart> PART = EnumProperty.create("part", GuillotinePart.class);
    /**
     * Whether the upper board is open, the same in all parts.
     */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /**
     * Where the blade is, the same in all parts.
     */
    public static final EnumProperty<GuillotineBlade> BLADE = EnumProperty.create("blade", GuillotineBlade.class);

    private static final double FULL = 16.0;
    private static final double HALF_BLOCK = 8.0;
    private static final double MECHANISM_MARGIN = 0.5;
    private static final double CLICK_TOLERANCE = 1.0E-3;
    private static final double[][] FRAME = {
            {-10, 0, -8, -7, 3, 24},
            {7, 0, -8, 10, 3, 24},
            {-10, 3, 0, -7, 43, 5},
            {7, 3, 0, 10, 43, 5},
            {-11, 43, -0.5, 11, 47, 5.5},
            {-7, 3.5, 0.5, 7, 6, 2.5},
            {-7, 3.5, 2.75, 7, 9, 4.75},
            {-7, 9, 2.75, -2.5, 11, 4.75},
            {2.5, 9, 2.75, 7, 11, 4.75},
            {-5.25, 6.75, 4.75, 5.25, 9.25, 24},
            {-5, 0.5, 20, 5, 7, 22},
            {-4.5, 0, -8, 4.5, 6, -7},
            {-4.5, 0, -1, 4.5, 6, 0},
            {3.5, 0, -7, 4.5, 6, -1},
            {-4.5, 0, -7, -3.5, 6, -1},
            {-3.5, 0, -7, 3.5, 1, -1}
    };
    private static final double[] WINCH = {-10, 17.5, -5.5, -7, 22.5, 0};
    private static final double[] LEVER = {7.5, 15, -1.5, 9.5, 22.5, 0};
    private static final double[][] UPPER_BOARD = {
            {-7, 13, 2.75, 7, 19, 4.75},
            {-7, 11, 2.75, -2.5, 13, 4.75},
            {2.5, 11, 2.75, 7, 13, 4.75}
    };
    private static final double BOARD_RISE = 7.0;
    private static final double[] WINCH_ZONE = {-11, 16, -7, -6, 26, 0};
    private static final double[] LEVER_DOWN_ZONE = {7, 14, -3.5, 10, 23, 0};
    private static final double[] LEVER_UP_ZONE = {7, 19.5, -7.5, 10, 27, 0};
    private static final double[] BLADE_DOWN = {-7, 8.5, 0.5, 7, 19, 2.5};
    private static final double BLADE_RISE = 22.0;

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    /**
     * Creates the guillotine block and builds the shape of each of its states.
     *
     * @param properties block properties
     */
    public GuillotineBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, GuillotinePart.BASE)
                .setValue(OPEN, false)
                .setValue(BLADE, GuillotineBlade.DOWN));

        for (BlockState state : this.stateDefinition.getPossibleStates()) {
            this.shapes.put(state, buildShape(state));
        }
    }

    /**
     * Builds the shape of a state: the share of its block in the frame, the winch, the lever, and the blade and the
     * upper board where they stand, so a raised board can be clicked too.
     *
     * @param state state of the part
     * @return the shape of the state
     */
    private static VoxelShape buildShape(BlockState state) {
        VoxelShape shape = Shapes.or(cut(WINCH, state, 0.0), cut(LEVER, state, 0.0));

        for (double[] box : FRAME) {
            shape = Shapes.or(shape, cut(box, state, 0.0));
        }

        for (double[] box : UPPER_BOARD) {
            shape = Shapes.or(shape, cut(box, state, state.getValue(OPEN) ? BOARD_RISE : 0.0));
        }

        shape = Shapes.or(shape, cut(BLADE_DOWN, state, state.getValue(BLADE) == GuillotineBlade.DOWN ? 0.0 : BLADE_RISE));

        return shape.optimize();
    }

    /**
     * Turns a box of the whole guillotine to its facing and cuts out what lies in the block of one part.
     *
     * @param box   corners of the box in pixels around the middle of the floor of the main part, for a guillotine
     *              facing north, as in {@code guillotine.geo.json}, whose X AzureLib mirrors when it loads the model
     * @param state state of the part
     * @param lift  pixels the box is raised by
     * @return the box in the space of the block, empty if it does not reach it
     */
    private static VoxelShape cut(double[] box, BlockState state, double lift) {
        Direction front = state.getValue(FACING);
        Direction right = front.getClockWise();
        GuillotinePart part = state.getValue(PART);
        double below = part.getUp() * FULL - lift;
        double ahead = part.getBack() * FULL;
        double x0 = -box[0] * right.getStepX() - (box[2] - ahead) * front.getStepX() + HALF_BLOCK;
        double x1 = -box[3] * right.getStepX() - (box[5] - ahead) * front.getStepX() + HALF_BLOCK;
        double z0 = -box[0] * right.getStepZ() - (box[2] - ahead) * front.getStepZ() + HALF_BLOCK;
        double z1 = -box[3] * right.getStepZ() - (box[5] - ahead) * front.getStepZ() + HALF_BLOCK;
        double minX = Math.max(0.0, Math.min(x0, x1));
        double maxX = Math.min(FULL, Math.max(x0, x1));
        double minY = Math.max(0.0, box[1] - below);
        double maxY = Math.min(FULL, box[4] - below);
        double minZ = Math.max(0.0, Math.min(z0, z1));
        double maxZ = Math.min(FULL, Math.max(z0, z1));

        return minX < maxX && minY < maxY && minZ < maxZ ? Block.box(minX, minY, minZ, maxX, maxY, maxZ) : Shapes.empty();
    }

    /**
     * Returns the part that has to stand next to a part on one side, the four parts being joined in a chain: the main
     * part to the middle one above and the bench behind, the middle part to the top one.
     *
     * @param state     state of the part
     * @param direction side of the neighbour
     * @return the part, or {@code null} when no part belongs there
     */
    private static @Nullable GuillotinePart getNeighbour(BlockState state, Direction direction) {
        GuillotinePart part = state.getValue(PART);
        Direction front = state.getValue(FACING);
        int up = part.getUp() + direction.getStepY();
        int back = part.getBack() + (direction == front.getOpposite() ? 1 : direction == front ? -1 : 0);

        if (direction.getAxis() != Direction.Axis.Y && direction.getAxis() != front.getAxis())
            return null;

        for (GuillotinePart other : GuillotinePart.values()) {
            if (other != part && other.getUp() == up && other.getBack() == back)
                return other;
        }

        return null;
    }

    /**
     * Returns the position of a part of the guillotine.
     *
     * @param main  position of the main part
     * @param front side the front faces
     * @param part  the part
     * @return its position
     */
    private static BlockPos getPartPos(BlockPos main, Direction front, GuillotinePart part) {
        return main.above(part.getUp()).relative(front.getOpposite(), part.getBack());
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
     * Adds the facing, the part, the open state and the blade.
     *
     * @param builder builder of the block states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OPEN, BLADE);
    }

    /**
     * Returns the shape of the state, built in the constructor.
     *
     * @param state   state of the part
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return the parts of the guillotine in this block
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
     * Mobs never plan a path through the guillotine.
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
     * Places the part at the clicked block with the front facing the player: the main part where the frame and the
     * bench behind it fit, otherwise the bench with the frame in front of it.
     *
     * @param context placement context
     * @return the main part or the bench, or null when the guillotine does not fit
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Direction front = context.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, front);

        for (GuillotinePart clicked : new GuillotinePart[]{GuillotinePart.BASE, GuillotinePart.BENCH}) {
            BlockPos main = pos.relative(front, clicked.getBack());

            if (fits(context, main, front))
                return state.setValue(PART, clicked);
        }

        return null;
    }

    /**
     * Tells whether all parts of a guillotine can be placed.
     *
     * @param context placement context
     * @param main    position of the main part
     * @param front   side the front faces
     * @return {@code true} if every block can be replaced and lies within the world border and the build height
     */
    private static boolean fits(BlockPlaceContext context, BlockPos main, Direction front) {
        Level level = context.getLevel();

        if (main.getY() + GuillotinePart.TOP.getUp() >= level.getMaxBuildHeight())
            return false;

        for (GuillotinePart part : GuillotinePart.values()) {
            BlockPos pos = getPartPos(main, front, part);

            if (!level.getBlockState(pos).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(pos))
                return false;
        }

        return true;
    }

    /**
     * Places the three other parts around the one just placed. The lock of a bound item, which vanilla gives only to the
     * block just placed, goes to the main part when that is another one.
     *
     * @param level  level of the guillotine
     * @param pos    position of the part just placed
     * @param state  state of that part
     * @param placer unused
     * @param stack  the placed item
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        Direction front = state.getValue(FACING);
        BlockPos main = getMainPos(pos, state);

        for (GuillotinePart part : GuillotinePart.values()) {
            if (part != state.getValue(PART))
                level.setBlock(getPartPos(main, front, part), state.setValue(PART, part), Block.UPDATE_ALL);
        }

        if (!main.equals(pos) && level.getBlockEntity(main) instanceof GuillotineBlockEntity guillotine)
            guillotine.applyComponentsFromItemStack(stack);
    }

    /**
     * Keeps the four parts together like a door: each watches the parts it is joined to. When such a neighbour opens,
     * closes or moves the blade, this part does too, and when it is gone, this one turns into air, dropping the item if
     * it is the main part.
     *
     * @param state         state of this part
     * @param direction     direction of the changed neighbour
     * @param neighborState new state of the neighbour
     * @param level         level of the guillotine
     * @param pos           position of this part
     * @param neighborPos   position of the neighbour
     * @return the new state of this part
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        GuillotinePart expected = getNeighbour(state, direction);

        if (expected == null)
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);

        if (!neighborState.is(this) || neighborState.getValue(FACING) != state.getValue(FACING) || neighborState.getValue(PART) != expected)
            return Blocks.AIR.defaultBlockState();

        return state.setValue(OPEN, neighborState.getValue(OPEN)).setValue(BLADE, neighborState.getValue(BLADE));
    }

    /**
     * Gives a creative player breaking the main part the item, for which vanilla drops nothing. In every other case the
     * main part drops it by itself, with any tool: broken directly or through {@link #updateShape}.
     *
     * @param level  level of the guillotine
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
     * @param level    level of the guillotine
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
     * Handles a right click with something in the hand, or with nothing: the winch raises the blade and the lever drops
     * it ({@link Guillotines#useWinch}, {@link Guillotines#useLever}), whatever the hand holds; on any other part a
     * led prisoner is put in, the guillotine bound or locked ({@link Prisons#useItem}) before the board opens or closes.
     *
     * @param stack  item in the hand
     * @param state  state of the used part
     * @param level  level of the guillotine
     * @param pos    position of the used part
     * @param player player using the guillotine
     * @param hand   hand of the click
     * @param hit    where the click hit the block
     * @return the result of the click
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        BlockPos main = getMainPos(pos, state);

        if (isOnWinch(main, state, hit.getLocation()))
            return hand == InteractionHand.MAIN_HAND ? Guillotines.useWinch(level, main) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (isOnLever(main, state, hit.getLocation()))
            return hand == InteractionHand.MAIN_HAND ? Guillotines.useLever(level, main, player) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        return Prisons.useItem(stack, level, pos, player, hand);
    }

    /**
     * Returns where a click uses the winch: around the drum and the crank wherever it stops, larger than the model so
     * that it is easy to hit.
     *
     * @param main  position of the main part
     * @param state state of any part
     * @return the box in the level
     */
    public static AABB getWinchZone(BlockPos main, BlockState state) {
        return toZone(WINCH_ZONE, main, state.getValue(FACING));
    }

    /**
     * Returns where a click uses the lever: around it where it stands by the blade, hanging down or raised forward
     * while the blade is up, larger than the model so that it is easy to hit.
     *
     * @param main  position of the main part
     * @param state state of any part
     * @return the box in the level
     */
    public static AABB getLeverZone(BlockPos main, BlockState state) {
        return toZone(state.getValue(BLADE) == GuillotineBlade.UP ? LEVER_UP_ZONE : LEVER_DOWN_ZONE, main, state.getValue(FACING));
    }

    /**
     * Tells whether a click hits the winch.
     *
     * @param main  position of the main part
     * @param state state of any part
     * @param point the clicked point
     * @return {@code true} if it lies in {@link #getWinchZone} or on any of its faces
     */
    public static boolean isOnWinch(BlockPos main, BlockState state, Vec3 point) {
        return isIn(getWinchZone(main, state), point);
    }

    /**
     * Tells whether a click hits the lever.
     *
     * @param main  position of the main part
     * @param state state of any part
     * @param point the clicked point
     * @return {@code true} if it lies in {@link #getLeverZone} or on any of its faces
     */
    public static boolean isOnLever(BlockPos main, BlockState state, Vec3 point) {
        return isIn(getLeverZone(main, state), point);
    }

    /**
     * Tells whether a point lies in a box or on its faces. A ray ends exactly on a face, and {@link AABB#contains(Vec3)}
     * leaves out three of the six; the tolerance also covers the rounding of a point sent to the server.
     *
     * @param zone  the box
     * @param point the point
     * @return {@code true} if it does
     */
    private static boolean isIn(AABB zone, Vec3 point) {
        return zone.inflate(CLICK_TOLERANCE).contains(point);
    }

    /**
     * Turns a box of the model into the level, grown by {@link #MECHANISM_MARGIN} on each side.
     *
     * @param box   corners of the box in pixels around the middle of the floor of the main part, for a guillotine
     *              facing north, as in {@code guillotine.geo.json}, whose X AzureLib mirrors when it loads the model
     * @param main  position of the main part
     * @param front side the front faces
     * @return the box in the level
     */
    private static AABB toZone(double[] box, BlockPos main, Direction front) {
        Direction right = front.getClockWise();
        Vec3 bottom = Vec3.atBottomCenterOf(main);
        Vec3 low = bottom.add(-(box[0] * right.getStepX() + box[2] * front.getStepX()) / FULL, box[1] / FULL,
                -(box[0] * right.getStepZ() + box[2] * front.getStepZ()) / FULL);
        Vec3 high = bottom.add(-(box[3] * right.getStepX() + box[5] * front.getStepX()) / FULL, box[4] / FULL,
                -(box[3] * right.getStepZ() + box[5] * front.getStepZ()) / FULL);

        return new AABB(low, high).inflate(MECHANISM_MARGIN / FULL);
    }

    /**
     * Opens or closes the upper board, unless the guillotine is locked ({@link Prisons#toggle}); opening lets the
     * prisoner out.
     *
     * @param state  state of the used part
     * @param level  level of the guillotine
     * @param pos    position of the used part
     * @param player player using the guillotine
     * @param hit    unused
     * @return the result of the click
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult result = Prisons.toggle(level, pos, player);

        if (!level.isClientSide && !state.getValue(OPEN) && Prisons.isOpen(level, pos))
            Prisons.release(level, getMainPos(pos, state));

        return result;
    }

    /**
     * Ends the movement of the blade at its scheduled moment: a raised blade is held by the lever, a dropped one strikes
     * ({@link Guillotines#onBladeTick}).
     *
     * @param state  state of the main part
     * @param level  level of the guillotine
     * @param pos    position of the main part
     * @param random unused
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Guillotines.onBladeTick(level, pos, state);
    }

    /**
     * Returns how much of the guillotine a player breaks per tick, by the {@code guillotine.breakHardness} setting, or by
     * {@code guillotine.occupiedBreakHardness} while a prisoner is held in it ({@link Guillotines#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param level  unused
     * @param pos    position of the broken part
     * @return the progress per tick
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return Guillotines.getDestroyProgress(state, player, getMainPos(pos, state));
    }

    /**
     * Returns the position of the main part: the lowest block of the frame.
     *
     * @param pos   position of any part
     * @param state state of that part
     * @return the position of the main part
     */
    @Override
    public BlockPos getMainPos(BlockPos pos, BlockState state) {
        GuillotinePart part = state.getValue(PART);

        return pos.below(part.getUp()).relative(state.getValue(FACING), part.getBack());
    }

    /**
     * Returns the name of the message of a locked guillotine.
     *
     * @return {@code guillotine_locked}
     */
    @Override
    public String getLockedMessage() {
        return "guillotine_locked";
    }

    /**
     * Tells why the guillotine cannot take the prisoner ({@link Guillotines#getFailure}).
     *
     * @param prison   block entity of the guillotine
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    @Nullable
    @Override
    public String getFailure(PrisonBlockEntity prison, LivingEntity prisoner) {
        return Guillotines.getFailure(prisoner.level(), prison, prisoner);
    }

    /**
     * Lays the prisoner on the bench with its neck in the boards ({@link Guillotines#hold}).
     *
     * @param level    level of the guillotine
     * @param prison   block entity of the guillotine
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    @Override
    public void imprison(ServerLevel level, PrisonBlockEntity prison, Player captor, LivingEntity prisoner) {
        Guillotines.hold(level, prison, captor, prisoner);
    }

    /**
     * Creates the block entity of the main part; the others have none.
     *
     * @param pos   position of the block
     * @param state state of the block
     * @return a new guillotine block entity for the main part, otherwise null
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return getMainPos(pos, state).equals(pos) ? new GuillotineBlockEntity(pos, state) : null;
    }
}
