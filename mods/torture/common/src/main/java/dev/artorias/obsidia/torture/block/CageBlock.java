package dev.artorias.obsidia.torture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.registry.ModTags;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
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
 * Cage: a functional block taking three blocks of a column ({@link #PART}) and a little more than two and a half of them
 * with its shape, iron bars on a wooden base with a door in the front, drawn by the block entity of its lower part
 * ({@link CageBlockEntity}). The parts are kept together like a door: placing the lower one places the others, removing
 * any removes all, and only the lower one drops the item (its loot table). Under a vertical chain the cage hangs
 * ({@link #HANGING}): the top part draws the end of the chain down to the eye on the roof with an ordinary block model;
 * without the chain the cage stays where it is, like any block. The door faces the player who placed the cage ({@link #FACING}); using the cage opens or closes it
 * ({@link #OPEN}), every client then swings the door and plays its sound from the synced state alone. The shape is the
 * base, the roof, the end of the chain and the four walls, the front wall only while the door is closed, so an entity
 * inside is held by the walls; it is the same for the outline and the collision and is built once per state. The open door stands outside of
 * the block, where no shape of the block is found, so a client looks for it on a click ({@link #getOpenDoor}). The cage is also a prison
 * ({@link Prisons}, {@link Cages}): it can be bound to a key, locked, and given a led prisoner; a locked door does not open.
 */
public class CageBlock extends HorizontalDirectionalBlock implements EntityBlock, PrisonBlock {
    /**
     * Codec of the block, built from its properties.
     */
    public static final MapCodec<CageBlock> CODEC = simpleCodec(CageBlock::new);
    /**
     * Part of the cage this block is: the lower one holds the block entity, the others only the shape.
     */
    public static final EnumProperty<CagePart> PART = EnumProperty.create("part", CagePart.class);
    /**
     * Whether a chain holds the cage from above; only ever set in the top part.
     */
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    /**
     * Number of blocks the cage takes above each other.
     */
    public static final int HEIGHT = CagePart.values().length;
    /**
     * Whether the door is open, the same in all parts.
     */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final double FULL = 16.0;
    private static final double FLOOR = 2.0;
    private static final double WALL = 2.0;
    private static final double TOP_WALL_TOP = 8.5;
    private static final double ROOF_TOP = 10.5;
    private static final double CHAIN_MIN = 6.5;
    private static final double CHAIN_MAX = 9.5;
    private static final double DOOR_NEAR = 7.75 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DOOR_FAR = 19.65 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DOOR_INNER = 4.5 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DOOR_OUTER = 6.25 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DOOR_BOTTOM = 2.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DOOR_TOP = 40.5 / ModelUnits.PIXELS_PER_BLOCK;

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    /**
     * Creates the cage block and builds the shape of each of its states.
     *
     * @param properties block properties
     */
    public CageBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, CagePart.LOWER)
                .setValue(OPEN, false)
                .setValue(HANGING, false));

        for (BlockState state : this.stateDefinition.getPossibleStates()) {
            this.shapes.put(state, buildShape(state));
        }
    }

    /**
     * Builds the shape of a state: the base (lower part) or the roof (top part, at the height of the model's) with the end of
     * the chain of a hanging cage, and the walls 2 pixels thick around the edges, the front wall left out while the door
     * is open.
     *
     * @param state state of the cage
     * @return the shape of the state
     */
    private static VoxelShape buildShape(BlockState state) {
        CagePart part = state.getValue(PART);
        double wallTop = part == CagePart.TOP ? TOP_WALL_TOP : FULL;
        VoxelShape shape = switch (part) {
            case LOWER -> Block.box(0, 0, 0, FULL, FLOOR, FULL);
            case MIDDLE -> Shapes.empty();
            case TOP -> Block.box(0, TOP_WALL_TOP, 0, FULL, ROOF_TOP, FULL);
        };

        if (part == CagePart.TOP && state.getValue(HANGING))
            shape = Shapes.or(shape, Block.box(CHAIN_MIN, ROOF_TOP, CHAIN_MIN, CHAIN_MAX, FULL, CHAIN_MAX));

        Direction front = state.getValue(FACING);

        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side != front || !state.getValue(OPEN))
                shape = Shapes.or(shape, wall(side, wallTop));
        }

        return shape.optimize();
    }

    /**
     * Returns the wall of one side of the cage.
     *
     * @param side    side of the block the wall stands on
     * @param wallTop height of the top of the wall in pixels
     * @return a box 2 pixels thick along that side, from the bottom of the block to wallTop
     */
    private static VoxelShape wall(Direction side, double wallTop) {
        return switch (side) {
            case NORTH -> Block.box(0, 0, 0, FULL, wallTop, WALL);
            case SOUTH -> Block.box(0, 0, FULL - WALL, FULL, wallTop, FULL);
            case WEST -> Block.box(0, 0, 0, WALL, wallTop, FULL);
            default -> Block.box(FULL - WALL, 0, 0, FULL, wallTop, FULL);
        };
    }

    /**
     * Returns where the door of an open cage stands: turned 90 degrees out of the front around its hinges, which are on
     * the side clockwise from the front, as the model is drawn. It lies in front of the block and is only clicked,
     * nothing collides with it.
     *
     * @param lower  position of the lower part
     * @param facing side the front of the cage faces
     * @return the box of the open door in the world
     */
    public static AABB getOpenDoor(BlockPos lower, Direction facing) {
        Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 hinge = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        Vec3 floor = Vec3.atBottomCenterOf(lower);

        return new AABB(floor.add(front.scale(DOOR_NEAR)).add(hinge.scale(DOOR_INNER)).add(0.0, DOOR_BOTTOM, 0.0),
                floor.add(front.scale(DOOR_FAR)).add(hinge.scale(DOOR_OUTER)).add(0.0, DOOR_TOP, 0.0));
    }

    /**
     * Tells whether a block is a chain a cage can hang on: any vertical one, also of another mod.
     *
     * @param state state of the block
     * @return {@code true} for a vertical chain
     */
    public static boolean isChain(BlockState state) {
        return state.getBlock() instanceof ChainBlock && state.getValue(ChainBlock.AXIS) == Direction.Axis.Y;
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
     * Adds the facing, the part, the open and the hanging state.
     *
     * @param builder builder of the block states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OPEN, HANGING);
    }

    /**
     * Returns the shape of the state, built in the constructor.
     *
     * @param state   state of the cage
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return the base or roof, the end of the chain and the walls
     */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state);
    }

    /**
     * The cage is drawn by the block entity of the lower part; only the end of the chain of a hanging one is a block
     * model, built into the chunk like the chain above it.
     *
     * @param state state of the cage
     * @return {@link RenderShape#MODEL} for the top part of a hanging cage, otherwise
     * {@link RenderShape#ENTITYBLOCK_ANIMATED}
     */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(HANGING) ? RenderShape.MODEL : RenderShape.ENTITYBLOCK_ANIMATED;
    }

    /**
     * Mobs never plan a path through the cage.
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
     * Places the lower part with the door facing the player, when the two blocks above can be replaced by the others.
     *
     * @param context placement context
     * @return the lower part, or null when the cage does not fit
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();

        if (pos.getY() > level.getMaxBuildHeight() - HEIGHT)
            return null;

        for (int i = 1; i < HEIGHT; i++) {
            if (!level.getBlockState(pos.above(i)).canBeReplaced(context))
                return null;
        }

        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /**
     * Places the other parts above the lower one just placed, hanging on the chain above them if there is one.
     *
     * @param level  level of the cage
     * @param pos    position of the lower part
     * @param state  state of the lower part
     * @param placer unused
     * @param stack  unused
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        BlockPos top = pos.above(2);

        level.setBlock(pos.above(), state.setValue(PART, CagePart.MIDDLE), Block.UPDATE_ALL);
        level.setBlock(top, state.setValue(PART, CagePart.TOP).setValue(HANGING, isChain(level.getBlockState(top.above()))), Block.UPDATE_ALL);
    }

    /**
     * Keeps the parts together like a door: when the part above or below changes, this one takes its facing and open
     * state, and when it is gone, this one turns into air, dropping the item if it is the lower part. The top part hangs
     * on a chain as long as there is one above it.
     *
     * @param state         state of this part
     * @param direction     direction of the changed neighbour
     * @param neighborState new state of the neighbour
     * @param level         level of the cage
     * @param pos           position of this part
     * @param neighborPos   position of the neighbour
     * @return the new state of this part
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        CagePart part = state.getValue(PART);

        if (part == CagePart.TOP && direction == Direction.UP)
            return state.setValue(HANGING, isChain(neighborState));

        CagePart neighbour = direction.getAxis().isVertical() ? part.getNeighbour(direction == Direction.UP) : null;

        if (neighbour == null)
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);

        if (neighborState.is(this) && neighborState.getValue(PART) == neighbour)
            return neighborState.setValue(PART, part).setValue(HANGING, state.getValue(HANGING));

        return Blocks.AIR.defaultBlockState();
    }

    /**
     * Gives a creative player breaking the lower part the item, for which vanilla drops nothing. In every other case the
     * lower part drops it by itself, with any tool: broken directly or through {@link #updateShape}.
     *
     * @param level  level of the cage
     * @param pos    position of the broken part
     * @param state  state of the broken part
     * @param player player breaking it
     * @return the state passed on to vanilla
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(PART) == CagePart.LOWER)
            dropResources(state, level, pos, level.getBlockEntity(pos));

        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Handles a right click with something in the hand, or with nothing, before the door: putting a led prisoner in,
     * binding, locking and picking the lock ({@link Prisons#useItem}).
     *
     * @param stack  item in the hand
     * @param state  unused
     * @param level  level of the cage
     * @param pos    position of the used part
     * @param player player using the cage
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
     * Lets the prisoner out when the lower part is gone.
     *
     * @param state    old state of the part
     * @param level    level of the cage
     * @param pos      position of the part
     * @param newState new state at the position
     * @param moved    whether a piston moved it
     */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && !newState.is(this) && state.getValue(PART) == CagePart.LOWER)
            Prisons.release(level, pos);

        super.onRemove(state, level, pos, newState, moved);
    }

    /**
     * Opens or closes the door, unless the cage is locked ({@link Prisons#toggle}); the other parts follow through
     * {@link #updateShape}. Opening lets the prisoner out once the door has swung open ({@link #tick}), so it never
     * walks through the door still swinging. The prisoner itself cannot reach the bolt so quickly: its click passes, it
     * gets out by an attempt ({@code Escape}).
     *
     * @param state  state of the used part
     * @param level  level of the cage
     * @param pos    position of the used part
     * @param player player using the cage
     * @param hit    unused
     * @return the result of the click
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (Cages.isCaged(player) && player.getVehicle().blockPosition().equals(getMainPos(pos, state)))
            return InteractionResult.PASS;

        InteractionResult result = Prisons.toggle(level, pos, player);

        if (!level.isClientSide && result.consumesAction() && !state.getValue(OPEN))
            level.scheduleTick(getMainPos(pos, state), this, CageBlockEntity.DOOR_TICKS);

        return result;
    }

    /**
     * Lets the prisoner out at the end of the opening of the door, if the door is still open.
     *
     * @param state  state of the lower part
     * @param level  level of the cage
     * @param pos    position of the lower part
     * @param random unused
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPEN))
            Prisons.release(level, pos);
    }

    /**
     * Tells whether the door can close without closing through somebody ({@link Cages#canClose}).
     *
     * @param level  level of the cage
     * @param prison block entity of the cage
     * @return {@code true} if it can
     */
    @Override
    public boolean canClose(Level level, PrisonBlockEntity prison) {
        return Cages.canClose(level, prison.getBlockPos());
    }

    /**
     * Puts whoever still stands in the cage back onto its seat ({@link Cages#onClosed}).
     *
     * @param level  level of the cage
     * @param prison block entity of the cage
     * @param player unused
     */
    @Override
    public void onClosed(ServerLevel level, PrisonBlockEntity prison, @Nullable Player player) {
        Cages.onClosed(level, prison);
    }

    /**
     * Returns the position of the lower part, which holds the block entity.
     *
     * @param pos   position of any part
     * @param state state of that part
     * @return the position of the lower part
     */
    @Override
    public BlockPos getMainPos(BlockPos pos, BlockState state) {
        return Cages.getLowerPos(pos, state);
    }

    /**
     * Returns the name of the message of a locked cage.
     *
     * @return {@code cage_locked}
     */
    @Override
    public String getLockedMessage() {
        return "cage_locked";
    }

    /**
     * Returns the entities a cage can hold.
     *
     * @return {@link ModTags#CAGEABLE}
     */
    @Override
    public TagKey<EntityType<?>> getPrisoners() {
        return ModTags.CAGEABLE;
    }

    /**
     * Tells whether someone else is inside ({@link Cages#getFailure}).
     *
     * @param prison   block entity of the cage
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    @Nullable
    @Override
    public String getFailure(PrisonBlockEntity prison, LivingEntity prisoner) {
        return Cages.getFailure(prisoner.level(), prison.getBlockPos(), prisoner);
    }

    /**
     * Puts the prisoner inside ({@link Cages#cage}).
     *
     * @param level    level of the cage
     * @param prison   block entity of the cage
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    @Override
    public void imprison(ServerLevel level, PrisonBlockEntity prison, Player captor, LivingEntity prisoner) {
        Cages.cage(level, prison, captor, prisoner);
    }

    /**
     * Returns how much of the cage a player breaks per tick: nothing from inside, otherwise the hardness of the
     * {@code cage.breakHardness} setting, or of {@code cage.occupiedBreakHardness} while someone is inside
     * ({@link Cages#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param level  unused
     * @param pos    position of the broken part
     * @return the progress per tick
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return Cages.getDestroyProgress(state, player, pos);
    }

    /**
     * Creates the block entity of the lower part; the others have none.
     *
     * @param pos   position of the block
     * @param state state of the block
     * @return a new cage block entity for the lower part, otherwise null
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == CagePart.LOWER ? new CageBlockEntity(pos, state) : null;
    }
}
