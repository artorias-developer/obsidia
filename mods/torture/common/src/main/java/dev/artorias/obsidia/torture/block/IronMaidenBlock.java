package dev.artorias.obsidia.torture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.torture.block.entity.IronMaidenBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.IronMaidens;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Iron maiden: a hollow iron figure with two doors full of spikes, three blocks high ({@link #PART}), drawn by the block
 * entity of its lowest part ({@link IronMaidenBlockEntity}). The parts are kept together like a door: placing the lowest
 * one places the others, removing any removes all, and only the lowest one drops the item (its loot table). The doors face
 * the player who placed it ({@link #FACING}); using it opens or closes them ({@link #OPEN}), every client then moves them
 * and plays their sounds from the synced state alone. It is a prison ({@link Prisons}, {@link IronMaidens}): it can be
 * bound to a key, locked, and given a led prisoner, who stands between the open doors until closing them kills it. The shape is the base, the
 * walls, the front one only while the doors are closed, the shoulders and the head, built once per state; it is hollow, so
 * the drops of the prisoner lie inside. The open doors stand outside of the block, where no shape of the block is found, so
 * a client looks for them on a click ({@code IronMaidenDoorAim}).
 */
public class IronMaidenBlock extends HorizontalDirectionalBlock implements EntityBlock, PrisonBlock {
    /**
     * Codec of the block, built from its properties.
     */
    public static final MapCodec<IronMaidenBlock> CODEC = simpleCodec(IronMaidenBlock::new);
    /**
     * Number of blocks the iron maiden takes above each other.
     */
    public static final int HEIGHT = 3;
    /**
     * Which block of the column the block is, 0 for the lowest one, which holds the block entity.
     */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, HEIGHT - 1);
    /**
     * Whether the doors are open, the same in all parts.
     */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final double FULL = 16.0;
    private static final double[] BASE = {0, 0, 0, 16, 5, 16};
    private static final double[] SHOULDERS = {0.5, 36, 1.5, 15.5, 39, 14.5};
    private static final double[] HEAD = {3, 39, 3, 13, 48, 13};
    private static final double WALL = 2.0;
    private static final double WALL_BOTTOM = 5.0;
    private static final double WALL_TOP = 36.0;

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    /**
     * Creates the iron maiden block and builds the shape of each of its states.
     *
     * @param properties block properties
     */
    public IronMaidenBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, 0)
                .setValue(OPEN, false));

        for (BlockState state : this.stateDefinition.getPossibleStates()) {
            this.shapes.put(state, buildShape(state));
        }
    }

    /**
     * Builds the shape of a state: the share of its block in the base, the shoulders, the head and the walls 2 pixels
     * thick around the edges, the front one left out while the doors are open.
     *
     * @param state state of the part
     * @return the shape of the state
     */
    private static VoxelShape buildShape(BlockState state) {
        int part = state.getValue(PART);
        VoxelShape shape = Shapes.or(cut(BASE, part), cut(SHOULDERS, part), cut(HEAD, part));

        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side != state.getValue(FACING) || !state.getValue(OPEN))
                shape = Shapes.or(shape, cut(getWall(side), part));
        }

        return shape.optimize();
    }

    /**
     * Returns the wall of one side.
     *
     * @param side side of the block the wall stands on
     * @return corners of the box along that side in pixels, measured from the lowest block
     */
    private static double[] getWall(Direction side) {
        return switch (side) {
            case NORTH -> new double[]{0, WALL_BOTTOM, 0, FULL, WALL_TOP, WALL};
            case SOUTH -> new double[]{0, WALL_BOTTOM, FULL - WALL, FULL, WALL_TOP, FULL};
            case WEST -> new double[]{0, WALL_BOTTOM, 0, WALL, WALL_TOP, FULL};
            default -> new double[]{FULL - WALL, WALL_BOTTOM, 0, FULL, WALL_TOP, FULL};
        };
    }

    /**
     * Cuts out of a box what lies in one block of the column.
     *
     * @param box  corners of the box in pixels, measured from the lowest block
     * @param part the block, counted from the lowest one
     * @return the box in the space of the block, empty if it does not reach it
     */
    private static VoxelShape cut(double[] box, int part) {
        double bottom = Math.max(0.0, box[1] - part * FULL);
        double top = Math.min(FULL, box[4] - part * FULL);

        return bottom < top ? Block.box(box[0], bottom, box[2], box[3], top, box[5]) : Shapes.empty();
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
     * Adds the facing, the part and the open state.
     *
     * @param builder builder of the block states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OPEN);
    }

    /**
     * Returns the shape of the state, built in the constructor.
     *
     * @param state   state of the part
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return what of the iron maiden is in this block
     */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state);
    }

    /**
     * All parts are drawn by the block entity of the lowest one, not by a block model.
     *
     * @param state unused
     * @return always {@link RenderShape#ENTITYBLOCK_ANIMATED}
     */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    /**
     * Mobs never plan a path through the iron maiden.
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
     * Places the lowest part with the doors facing the player, when the two blocks above can be replaced by the others.
     *
     * @param context placement context
     * @return the lowest part, or null when the iron maiden does not fit
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();

        if (pos.getY() > level.getMaxBuildHeight() - HEIGHT)
            return null;

        for (int part = 1; part < HEIGHT; part++) {
            if (!level.getBlockState(pos.above(part)).canBeReplaced(context))
                return null;
        }

        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /**
     * Places the other parts above the lowest one just placed.
     *
     * @param level  level of the iron maiden
     * @param pos    position of the lowest part
     * @param state  state of the lowest part
     * @param placer unused
     * @param stack  unused
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        for (int part = 1; part < HEIGHT; part++) {
            level.setBlock(pos.above(part), state.setValue(PART, part), Block.UPDATE_ALL);
        }
    }

    /**
     * Keeps the parts together like a door: when the part above or below changes, this one takes its facing and open
     * state, and when it is gone, this one turns into air, dropping the item if it is the lowest part.
     *
     * @param state         state of this part
     * @param direction     direction of the changed neighbour
     * @param neighborState new state of the neighbour
     * @param level         level of the iron maiden
     * @param pos           position of this part
     * @param neighborPos   position of the neighbour
     * @return the new state of this part
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        int part = state.getValue(PART);
        int neighbour = part + direction.getStepY();

        if (neighbour == part || neighbour < 0 || neighbour >= HEIGHT)
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);

        if (neighborState.is(this) && neighborState.getValue(PART) == neighbour)
            return neighborState.setValue(PART, part);

        return Blocks.AIR.defaultBlockState();
    }

    /**
     * Gives a creative player breaking the lowest part the item, for which vanilla drops nothing. In every other case the
     * lowest part drops it by itself, with any tool: broken directly or through {@link #updateShape}.
     *
     * @param level  level of the iron maiden
     * @param pos    position of the broken part
     * @param state  state of the broken part
     * @param player player breaking it
     * @return the state passed on to vanilla
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(PART) == 0)
            dropResources(state, level, pos, level.getBlockEntity(pos));

        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Lets the prisoner out when the lowest part is gone.
     *
     * @param state    old state of the part
     * @param level    level of the iron maiden
     * @param pos      position of the part
     * @param newState new state at the position
     * @param moved    whether a piston moved it
     */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && !newState.is(this) && state.getValue(PART) == 0)
            Prisons.release(level, pos);

        super.onRemove(state, level, pos, newState, moved);
    }

    /**
     * Handles a right click with something in the hand, or with nothing, before the doors: putting a led prisoner in,
     * binding, locking and picking the lock ({@link Prisons#useItem}).
     *
     * @param stack  item in the hand
     * @param state  unused
     * @param level  level of the iron maiden
     * @param pos    position of the used part
     * @param player player using the iron maiden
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
     * Opens or closes the doors, unless the iron maiden is locked ({@link Prisons#toggle}); the other parts follow through
     * {@link #updateShape}. Closing them on a prisoner kills it ({@link #onClosed}). One that survived gets out once the doors have swung open ({@link #tick});
     * a click that opens nothing schedules nothing, or the tick would find closed doors and kill it.
     *
     * @param state  state of the used part
     * @param level  level of the iron maiden
     * @param pos    position of the used part
     * @param player player using the iron maiden
     * @param hit    unused
     * @return the result of the click
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult result = Prisons.toggle(level, pos, player);

        if (!level.isClientSide && !state.getValue(OPEN) && Prisons.isOpen(level, pos)
                && !Prisons.getSeats(level, getMainPos(pos, state)).isEmpty())
            level.scheduleTick(getMainPos(pos, state), this, IronMaidenBlockEntity.OPEN_TICKS);

        return result;
    }

    /**
     * Ends a movement of the doors at its scheduled moment ({@link IronMaidens#onDoorTick}).
     *
     * @param state  state of the lowest part
     * @param level  level of the iron maiden
     * @param pos    position of the lowest part
     * @param random unused
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        IronMaidens.onDoorTick(level, pos, state);
    }

    /**
     * Tells whether the doors can close without closing through somebody ({@link IronMaidens#isEmpty}).
     *
     * @param level  level of the iron maiden
     * @param prison block entity of the iron maiden
     * @return {@code true} if nobody stands inside
     */
    @Override
    public boolean canClose(Level level, PrisonBlockEntity prison) {
        return IronMaidens.isEmpty(level, prison.getBlockPos(), null);
    }

    /**
     * A click with a led prisoner on closed doors opens them, the next one puts the prisoner in.
     *
     * @param prison block entity of the iron maiden
     * @return {@code true} while the doors are closed
     */
    @Override
    public boolean mustOpenFirst(PrisonBlockEntity prison) {
        return !prison.isOpen();
    }

    /**
     * Returns the position of the lowest part, which holds the block entity.
     *
     * @param pos   position of any part
     * @param state state of that part
     * @return the position of the lowest part
     */
    @Override
    public BlockPos getMainPos(BlockPos pos, BlockState state) {
        return pos.below(state.getValue(PART));
    }

    /**
     * Returns the name of the message of a locked iron maiden.
     *
     * @return {@code iron_maiden_locked}
     */
    @Override
    public String getLockedMessage() {
        return "iron_maiden_locked";
    }

    /**
     * Tells why the iron maiden cannot take the prisoner ({@link IronMaidens#getFailure}).
     *
     * @param prison   block entity of the iron maiden
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    @Nullable
    @Override
    public String getFailure(PrisonBlockEntity prison, LivingEntity prisoner) {
        return IronMaidens.getFailure(prisoner.level(), prison.getBlockPos(), prisoner);
    }

    /**
     * Puts the prisoner between the open doors ({@link IronMaidens#hold}).
     *
     * @param level    level of the iron maiden
     * @param prison   block entity of the iron maiden
     * @param captor   unused
     * @param prisoner the led prisoner
     */
    @Override
    public void imprison(ServerLevel level, PrisonBlockEntity prison, Player captor, LivingEntity prisoner) {
        IronMaidens.hold(level, prison, prisoner);
    }

    /**
     * Kills whoever is held inside once the doors are shut ({@link IronMaidens#onClosed}).
     *
     * @param level  level of the iron maiden
     * @param prison block entity of the iron maiden
     * @param player player who closed the doors, or {@code null}
     */
    @Override
    public void onClosed(ServerLevel level, PrisonBlockEntity prison, @Nullable Player player) {
        IronMaidens.onClosed(level, prison, player);
    }

    /**
     * Returns how much of the iron maiden a player breaks per tick, by the {@code ironMaiden.breakHardness} setting, or by
     * {@code ironMaiden.occupiedBreakHardness} while a prisoner is held in it ({@link IronMaidens#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param level  unused
     * @param pos    position of the broken part
     * @return the progress per tick
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return IronMaidens.getDestroyProgress(state, player, getMainPos(pos, state));
    }

    /**
     * Creates the block entity of the lowest part; the others have none.
     *
     * @param pos   position of the block
     * @param state state of the block
     * @return a new iron maiden block entity for the lowest part, otherwise null
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new IronMaidenBlockEntity(pos, state) : null;
    }
}
