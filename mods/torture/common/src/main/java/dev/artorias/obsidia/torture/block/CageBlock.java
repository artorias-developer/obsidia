package dev.artorias.obsidia.torture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Lockpicking;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.network.c2s.BindCagePayload;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import dev.artorias.obsidia.torture.registry.ModItems;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Ground cage: a functional block two blocks tall, iron bars on a wooden base with a door in the front, drawn by the
 * block entity of its lower half ({@link CageBlockEntity}). The two halves are kept together like a door: placing
 * the lower half places the upper one, removing either removes the other, and only the lower half drops the item
 * (its loot table). The door faces the player who placed the cage ({@link #FACING}); using the cage opens or closes it
 * ({@link #OPEN}), every client then swings the door and plays its sound from the synced state alone. The shape is the
 * base, the roof and the four walls, the front wall only while the door is closed, so an entity inside is held by the
 * walls; it is the same for the outline and the collision and is built once per state. The open door stands outside of
 * the block, where no shape of the block is found, so a client looks for it on a click ({@link #getOpenDoor}). The cage is also a prison
 * ({@link Cages}): it can be bound to a key, locked, and given a led prisoner; a locked door does not open.
 */
public class CageBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /**
     * Codec of the block, built from its properties.
     */
    public static final MapCodec<CageBlock> CODEC = simpleCodec(CageBlock::new);
    /**
     * Half of the cage this block is: the lower one holds the block entity, the upper one only the shape.
     */
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    /**
     * Whether the door is open, the same in both halves.
     */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final double FULL = 16.0;
    private static final double FLOOR = 2.0;
    private static final double WALL = 2.0;
    private static final double UPPER_WALL_TOP = 18.0;
    private static final double ROOF_TOP = 20.0;
    private static final double DOOR_NEAR = 7.75 / 16.0;
    private static final double DOOR_FAR = 19.65 / 16.0;
    private static final double DOOR_INNER = 4.5 / 16.0;
    private static final double DOOR_OUTER = 6.25 / 16.0;
    private static final double DOOR_BOTTOM = 2.0 / 16.0;
    private static final double DOOR_TOP = 34.0 / 16.0;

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
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(OPEN, false));

        for (BlockState state : this.stateDefinition.getPossibleStates()) {
            this.shapes.put(state, buildShape(state));
        }
    }

    /**
     * Builds the shape of a state: the base (lower half) or the roof (upper half, reaching 4 pixels above the block
     * like the roof of the model) and the walls 2 pixels thick around the edges, the front wall left out while the
     * door is open.
     *
     * @param state state of the cage
     * @return the shape of the state
     */
    private static VoxelShape buildShape(BlockState state) {
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;
        double wallTop = lower ? FULL : UPPER_WALL_TOP;
        VoxelShape shape = lower ? Block.box(0, 0, 0, FULL, FLOOR, FULL) : Block.box(0, UPPER_WALL_TOP, 0, FULL, ROOF_TOP, FULL);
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
     * @param lower  position of the lower half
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
     * Returns the codec of the block.
     *
     * @return {@link #CODEC}
     */
    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    /**
     * Adds the facing, the half and the open state.
     *
     * @param builder builder of the block states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, OPEN);
    }

    /**
     * Returns the shape of the state, built in the constructor.
     *
     * @param state   state of the cage
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return the base or roof and the walls
     */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state);
    }

    /**
     * Both halves are drawn by the block entity of the lower one, not by a block model.
     *
     * @param state unused
     * @return always {@link RenderShape#ENTITYBLOCK_ANIMATED}
     */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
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
     * Places the lower half with the door facing the player, when the block above can be replaced by the upper half.
     *
     * @param context placement context
     * @return the lower half, or null when the cage does not fit
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();

        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context))
            return null;

        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /**
     * Places the upper half above the lower one just placed.
     *
     * @param level  level of the cage
     * @param pos    position of the lower half
     * @param state  state of the lower half
     * @param placer unused
     * @param stack  unused
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    /**
     * Keeps the two halves together like a door: when the other half changes, this one takes its facing and open
     * state, and when it is gone, this one turns into air, dropping the item if it is the lower half.
     *
     * @param state         state of this half
     * @param direction     direction of the changed neighbour
     * @param neighborState new state of the neighbour
     * @param level         level of the cage
     * @param pos           position of this half
     * @param neighborPos   position of the neighbour
     * @return the new state of this half
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);

        if (direction != (half == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN))
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);

        if (neighborState.is(this) && neighborState.getValue(HALF) != half)
            return neighborState.setValue(HALF, half);

        return Blocks.AIR.defaultBlockState();
    }

    /**
     * Breaking the upper half removes the lower one without a drop when the player gets no drop: in creative mode or
     * without the right tool. Otherwise the lower half breaks through {@link #updateShape} and drops the item.
     *
     * @param level  level of the cage
     * @param pos    position of the broken half
     * @param state  state of the broken half
     * @param player player breaking it
     * @return the state passed on to vanilla
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(HALF) == DoubleBlockHalf.UPPER
                && (player.isCreative() || !player.hasCorrectToolForDrops(state))) {
            BlockPos below = pos.below();
            BlockState lower = level.getBlockState(below);

            if (lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, below, Block.getId(lower));
            }
        }

        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Handles a right click with something in the hand, or with nothing, before the door. A captor leading a prisoner
     * starts caging it ({@link Cages#onCageClick}: the client asks whether to take the shackles off); an empty key starts binding an unbound cage (the client opens the screen for
     * the name and the server waits for it); a lockpick from inside a locked cage starts picking its door
     * ({@link Lockpicking}); the key of the cage's lock locks or unlocks it, closing an open door; any
     * other bound key fails with a message. Anything else goes on to the door. Both sides decide the same from synced state; only the server changes it,
     * and vanilla swings the arm for everyone on success.
     *
     * @param stack  item in the hand
     * @param state  state of the used half
     * @param level  level of the cage
     * @param pos    position of the used half
     * @param player player using the cage
     * @param hand   hand of the click
     * @param hit    unused
     * @return the result of the click
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        BlockPos lower = Cages.getLowerPos(pos, state);
        CageBlockEntity cage = level.getBlockEntity(lower) instanceof CageBlockEntity entity ? entity : null;

        if (cage == null || hand != InteractionHand.MAIN_HAND)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        LivingEntity prisoner = Leading.getPrisoner(player);

        if (prisoner != null) {
            InteractionResult caged = Cages.onCageClick(player, pos, prisoner);

            if (caged == InteractionResult.FAIL)
                return ItemInteractionResult.FAIL;

            if (caged != InteractionResult.PASS)
                return ItemInteractionResult.CONSUME;
        }

        if (stack.is(ModItems.LOCKPICK) && cage.isLocked() && Cages.isInside(player, lower)) {
            Lockpicking.start(player, hand, lower);
            return ItemInteractionResult.CONSUME;
        }

        if (!stack.is(ModItems.KEY))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        Lock key = stack.get(ModDataComponents.LOCK);
        Lock lock = cage.getLock();

        if (key == null && lock == null) {
            if (level.isClientSide)
                KeyItem.openLockNameScreen(name -> new BindCagePayload(pos, name));

            return ItemInteractionResult.CONSUME;
        }

        if (key == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (lock == null || !key.id().equals(lock.id())) {
            if (!level.isClientSide)
                Shackles.fail(player, "wrong_key");

            return ItemInteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            BlockState lowerState = level.getBlockState(lower);

            if (!cage.isLocked() && lowerState.getValue(OPEN)) {
                level.setBlock(lower, lowerState.setValue(OPEN, false), Block.UPDATE_ALL);
                level.gameEvent(player, GameEvent.BLOCK_CLOSE, lower);
            }

            cage.setLocked(!cage.isLocked());
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Opens or closes the door, unless the cage is locked. Only the server changes the state; the other half follows through
     * {@link #updateShape}, and every client swings the door and plays its sound when the synced state changes (see
     * {@link CageBlockEntity}), so the server sends nothing else.
     *
     * @param state  state of the used half
     * @param level  level of the cage
     * @param pos    position of the used half
     * @param player player using the cage
     * @param hit    unused
     * @return success, so the player's arm swings, or failure for a locked cage, with a message from the server
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        CageBlockEntity cage = Cages.getCage(level, pos);

        if (cage != null && cage.isLocked()) {
            if (!level.isClientSide)
                Shackles.fail(player, "cage_locked");

            return InteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            BlockState toggled = state.cycle(OPEN);

            level.setBlock(pos, toggled, Block.UPDATE_ALL);
            level.gameEvent(player, toggled.getValue(OPEN) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Returns how much of the cage a player breaks per tick: nothing from inside, otherwise the hardness of the
     * {@code cage.breakHardness} setting ({@link Cages#getDestroyProgress}).
     *
     * @param state  state of the broken half
     * @param player the player
     * @param level  unused
     * @param pos    position of the broken half
     * @return the progress per tick
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return Cages.getDestroyProgress(state, player, pos);
    }

    /**
     * Creates the block entity of the lower half; the upper half has none.
     *
     * @param pos   position of the block
     * @param state state of the block
     * @return a new cage block entity for the lower half, otherwise null
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new CageBlockEntity(pos, state) : null;
    }
}
