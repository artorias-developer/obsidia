package dev.artorias.obsidia.torture.block;

import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.entity.BurningStakeBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.BurningStakes;
import dev.artorias.obsidia.torture.capture.Prisons;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
 * Burning stake: a post in a pyre of brushwood, two blocks wide, two deep and three high, the post standing in the corner
 * the four columns share ({@link BurningStakeCorner}), drawn by the block entity of its main part
 * ({@link BurningStakeBlockEntity}), the lowest block of its front left column. The twelve parts are kept together like a
 * door: placing the main one places the others, removing any removes all, and only the main one drops the item (its loot
 * table). The front, where the prisoner looks, faces the player who placed it ({@link #FACING}). The stake is lit and put
 * out like a campfire ({@link #LIT}, {@link BurningStakes}); the lowest parts give light while it burns, and every client
 * draws the fire growing and dying down from the synced state. The shape is the pyre, the step and the post, built once
 * per state. The stake is a prison ({@link Prisons}) without a lock: a led prisoner is tied to the post on the step
 * ({@link #OPEN} is off while somebody is tied), and a click with an empty hand unties it.
 */
public class BurningStakeBlock extends HorizontalDirectionalBlock implements EntityBlock, PrisonBlock {
    /**
     * Codec of the block, built from its properties.
     */
    public static final MapCodec<BurningStakeBlock> CODEC = simpleCodec(BurningStakeBlock::new);
    /**
     * Number of blocks the stake takes above each other.
     */
    public static final int HEIGHT_BLOCKS = 3;
    /**
     * Column of the part.
     */
    public static final EnumProperty<BurningStakeCorner> CORNER = EnumProperty.create("corner", BurningStakeCorner.class);
    /**
     * Height of the part above the ground, in blocks.
     */
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 0, HEIGHT_BLOCKS - 1);
    /**
     * Whether nobody is tied to the post, the same in all parts.
     */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /**
     * Whether the stake burns, the same in all parts.
     */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /**
     * Height of the top of the step, where the feet of the prisoner stand, in blocks.
     */
    public static final double STEP_TOP = 8.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Light of the lowest parts while the stake burns.
     */
    public static final int LIGHT = 15;

    private static final double FULL = 16.0;
    private static final double HALF_BLOCK = 8.0;
    private static final double[][] BOXES = {
            {-12, 0, -12, 12, 6, 12},
            {-4, 6, -8, 4, 8, -2},
            {-6, 6, -2, 6, 12, 6},
            {-2, 0, -2, 2, 48, 2}
    };
    private static final double FIRE_REACH = 12.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double FIRE_HEIGHT = 1.0;
    private static final int SMOKE_COUNT = 2;
    private static final double SMOKE_SPREAD = 1.0;
    private static final double SMOKE_HEIGHT = 1.4;
    private static final double SMOKE_RISE = 0.05;
    private static final double POST_OFFSET = 0.5;

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    /**
     * Creates the burning stake block and builds the shape of each of its states.
     *
     * @param properties block properties
     */
    public BurningStakeBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CORNER, BurningStakeCorner.FRONT_LEFT)
                .setValue(HEIGHT, 0)
                .setValue(OPEN, true)
                .setValue(LIT, false));

        for (BlockState state : this.stateDefinition.getPossibleStates()) {
            this.shapes.put(state, buildShape(state));
        }
    }

    /**
     * Returns the light of a state: {@value #LIGHT} for the lowest parts of a burning stake, otherwise none.
     *
     * @param state the state
     * @return the light level
     */
    public static int getLight(BlockState state) {
        return state.getValue(LIT) && state.getValue(HEIGHT) == 0 ? LIGHT : 0;
    }

    /**
     * Builds the shape of a state: the share of its block in the pyre, the step, the brushwood around the post and the
     * post.
     *
     * @param state state of the part
     * @return the shape of the state
     */
    private static VoxelShape buildShape(BlockState state) {
        VoxelShape shape = Shapes.empty();

        for (double[] box : BOXES) {
            shape = Shapes.or(shape, cut(box, state));
        }

        return shape.optimize();
    }

    /**
     * Turns a box of the whole stake to its facing and cuts out what lies in the block of one part.
     *
     * @param box   corners of the box in pixels around the foot of the post, for a stake facing north: X towards the
     *              left columns, Z towards the back; the boxes are symmetric along X, so the mirrored X of
     *              {@code burning_stake.geo.json} does not matter
     * @param state state of the part
     * @return the box in the space of the block, empty if it does not reach it
     */
    private static VoxelShape cut(double[] box, BlockState state) {
        BurningStakeCorner corner = state.getValue(CORNER);
        Direction left = state.getValue(FACING).getClockWise();
        Direction back = state.getValue(FACING).getOpposite();
        double cornerX = corner.isLeft() ? 0.0 : -FULL;
        double cornerZ = corner.isFront() ? -FULL : 0.0;
        double below = state.getValue(HEIGHT) * FULL;
        double minX = Math.max(0.0, box[0] - cornerX);
        double maxX = Math.min(FULL, box[3] - cornerX);
        double minY = Math.max(0.0, box[1] - below);
        double maxY = Math.min(FULL, box[4] - below);
        double minZ = Math.max(0.0, box[2] - cornerZ);
        double maxZ = Math.min(FULL, box[5] - cornerZ);

        if (minX >= maxX || minY >= maxY || minZ >= maxZ)
            return Shapes.empty();

        double x0 = HALF_BLOCK + (minX - HALF_BLOCK) * left.getStepX() + (minZ - HALF_BLOCK) * back.getStepX();
        double x1 = HALF_BLOCK + (maxX - HALF_BLOCK) * left.getStepX() + (maxZ - HALF_BLOCK) * back.getStepX();
        double z0 = HALF_BLOCK + (minX - HALF_BLOCK) * left.getStepZ() + (minZ - HALF_BLOCK) * back.getStepZ();
        double z1 = HALF_BLOCK + (maxX - HALF_BLOCK) * left.getStepZ() + (maxZ - HALF_BLOCK) * back.getStepZ();

        return Block.box(Math.min(x0, x1), minY, Math.min(z0, z1), Math.max(x0, x1), maxY, Math.max(z0, z1));
    }

    /**
     * Returns the middle of the foot of the post, the corner the four columns share.
     *
     * @param main  position of the main part
     * @param front side the front faces
     * @return the point in the level
     */
    public static Vec3 getPost(BlockPos main, Direction front) {
        Direction left = front.getClockWise();

        return Vec3.atBottomCenterOf(main).subtract((left.getStepX() + front.getStepX()) * POST_OFFSET, 0.0, (left.getStepZ() + front.getStepZ()) * POST_OFFSET);
    }

    /**
     * Returns the position of a part of the stake.
     *
     * @param main   position of the main part
     * @param front  side the front faces
     * @param corner column of the part
     * @param height height of the part
     * @return its position
     */
    private static BlockPos getPartPos(BlockPos main, Direction front, BurningStakeCorner corner, int height) {
        BlockPos pos = corner.isLeft() ? main : main.relative(front.getCounterClockWise());

        return (corner.isFront() ? pos : pos.relative(front.getOpposite())).above(height);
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
     * Adds the facing, the column, the height, the free post and the fire.
     *
     * @param builder builder of the block states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CORNER, HEIGHT, OPEN, LIT);
    }

    /**
     * Returns the shape of the state, built in the constructor.
     *
     * @param state   state of the part
     * @param level   unused
     * @param pos     unused
     * @param context unused
     * @return the parts of the stake in this block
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
     * Mobs never plan a path through the stake.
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
     * Places the part at the clicked block with the front facing the player: the clicked block becomes the first column
     * (front left, front right, back left, back right) for which the whole stake fits.
     *
     * @param context placement context
     * @return the lowest block of a column, or null when the stake does not fit
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Direction front = context.getHorizontalDirection().getOpposite();

        for (BurningStakeCorner corner : BurningStakeCorner.values()) {
            BlockPos main = corner.isLeft() ? pos : pos.relative(front.getClockWise());

            if (!corner.isFront())
                main = main.relative(front);

            if (fits(context, main, front))
                return defaultBlockState().setValue(FACING, front).setValue(CORNER, corner);
        }

        return null;
    }

    /**
     * Tells whether all parts of a stake can be placed.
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

        for (BurningStakeCorner corner : BurningStakeCorner.values()) {
            for (int height = 0; height < HEIGHT_BLOCKS; height++) {
                BlockPos pos = getPartPos(main, front, corner, height);

                if (!level.getBlockState(pos).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(pos))
                    return false;
            }
        }

        return true;
    }

    /**
     * Places the eleven other parts around the one just placed.
     *
     * @param level  level of the stake
     * @param pos    position of the part just placed
     * @param state  state of that part
     * @param placer unused
     * @param stack  unused
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        Direction front = state.getValue(FACING);
        BlockPos main = getMainPos(pos, state);

        for (BurningStakeCorner corner : BurningStakeCorner.values()) {
            for (int height = 0; height < HEIGHT_BLOCKS; height++) {
                if (corner != state.getValue(CORNER) || height != state.getValue(HEIGHT))
                    level.setBlock(getPartPos(main, front, corner, height), state.setValue(CORNER, corner).setValue(HEIGHT, height), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Keeps the twelve parts together like a door: each watches the parts above and below it and beside it in the other
     * column of its row and the other row of its column. When such a neighbour is tied or untied, lit or put out, this
     * part follows, and when it is gone, this one turns into air, dropping the item if it is the main part.
     *
     * @param state         state of this part
     * @param direction     direction of the changed neighbour
     * @param neighborState new state of the neighbour
     * @param level         level of the stake
     * @param pos           position of this part
     * @param neighborPos   position of the neighbour
     * @return the new state of this part
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        Direction front = state.getValue(FACING);
        BurningStakeCorner corner = state.getValue(CORNER);
        int height = state.getValue(HEIGHT);
        BurningStakeCorner expectedCorner = corner;
        int expectedHeight = height;

        if (direction == (corner.isLeft() ? front.getCounterClockWise() : front.getClockWise())) {
            expectedCorner = BurningStakeCorner.of(corner.isFront(), !corner.isLeft());
        } else if (direction == (corner.isFront() ? front.getOpposite() : front)) {
            expectedCorner = BurningStakeCorner.of(!corner.isFront(), corner.isLeft());
        } else if (direction == Direction.UP && height < HEIGHT_BLOCKS - 1) {
            expectedHeight = height + 1;
        } else if (direction == Direction.DOWN && height > 0) {
            expectedHeight = height - 1;
        } else {
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        }

        if (!neighborState.is(this) || neighborState.getValue(FACING) != front || neighborState.getValue(CORNER) != expectedCorner
                || neighborState.getValue(HEIGHT) != expectedHeight)
            return Blocks.AIR.defaultBlockState();

        return state.setValue(OPEN, neighborState.getValue(OPEN)).setValue(LIT, neighborState.getValue(LIT));
    }

    /**
     * Gives a creative player breaking the main part the item, for which vanilla drops nothing. In every other case the
     * main part drops it by itself, with any tool: broken directly or through {@link #updateShape}.
     *
     * @param level  level of the stake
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
     * Unties the prisoner when the main part is gone.
     *
     * @param state    old state of the part
     * @param level    level of the stake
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
     * Handles a right click with something in the hand, or with nothing: a led prisoner is tied to the post
     * ({@link Prisons#useItem}), otherwise flint and steel or a fire charge lights the stake and a shovel or a water
     * bucket puts it out ({@link BurningStakes#useFireItem}).
     *
     * @param stack  item in the hand
     * @param state  state of the used part
     * @param level  level of the stake
     * @param pos    position of the used part
     * @param player player using the stake
     * @param hand   hand of the click
     * @param hit    unused
     * @return the result of the click
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult result = Prisons.useItem(stack, level, pos, player, hand);

        if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
            return result;

        return BurningStakes.useFireItem(stack, level, getMainPos(pos, state), player, hand);
    }

    /**
     * Unties the prisoner ({@link Prisons#toggle}); a free post does nothing.
     *
     * @param state  state of the used part
     * @param level  level of the stake
     * @param pos    position of the used part
     * @param player player using the stake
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
     * Lights the stake hit by a burning projectile ({@link BurningStakes#onProjectileHit}).
     *
     * @param level      level of the stake
     * @param state      state of the hit part
     * @param hit        where the projectile hit
     * @param projectile the projectile
     */
    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        BurningStakes.onProjectileHit(level, getMainPos(hit.getBlockPos(), state), projectile);
    }

    /**
     * Burns an entity inside the fire of a lit stake on the server ({@link BurningStakes#burnStanding}): one that
     * touches the pyre in a lowest part. Vanilla calls it for entities that move inside the block.
     *
     * @param state  state of the part
     * @param level  level of the stake
     * @param pos    position of the part
     * @param entity the entity
     */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !state.getValue(LIT) || state.getValue(HEIGHT) != 0)
            return;

        Vec3 post = getPost(getMainPos(pos, state), state.getValue(FACING));
        AABB fire = new AABB(post.x - FIRE_REACH, post.y, post.z - FIRE_REACH, post.x + FIRE_REACH, post.y + FIRE_HEIGHT, post.z + FIRE_REACH);

        if (entity.getBoundingBox().intersects(fire))
            BurningStakes.burnStanding(entity);
    }

    /**
     * Lets smoke rise from a burning stake, on the client only, from the main part.
     *
     * @param state  state of the part
     * @param level  level of the stake
     * @param pos    position of the part
     * @param random random source of the client
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || !getMainPos(pos, state).equals(pos))
            return;

        Vec3 post = getPost(pos, state.getValue(FACING));

        for (int i = 0; i < SMOKE_COUNT; i++) {
            level.addParticle(ParticleTypes.LARGE_SMOKE, post.x + (random.nextDouble() - 0.5) * SMOKE_SPREAD,
                    post.y + SMOKE_HEIGHT * random.nextDouble(), post.z + (random.nextDouble() - 0.5) * SMOKE_SPREAD, 0.0, SMOKE_RISE, 0.0);
        }
    }

    /**
     * Runs the scheduled burning of the tied prisoner ({@link BurningStakes#onTick}).
     *
     * @param state  state of the main part
     * @param level  level of the stake
     * @param pos    position of the main part
     * @param random unused
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BurningStakes.onTick(level, pos, state);
    }

    /**
     * Returns how much of the stake a player breaks per tick, by the {@code burningStake.breakHardness} setting, or by
     * {@code burningStake.occupiedBreakHardness} while a prisoner is tied to it ({@link BurningStakes#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param level  unused
     * @param pos    position of the broken part
     * @return the progress per tick
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return BurningStakes.getDestroyProgress(state, player, getMainPos(pos, state));
    }

    /**
     * Returns the position of the main part: the lowest block of the front left column.
     *
     * @param pos   position of any part
     * @param state state of that part
     * @return the position of the main part
     */
    @Override
    public BlockPos getMainPos(BlockPos pos, BlockState state) {
        BurningStakeCorner corner = state.getValue(CORNER);
        Direction front = state.getValue(FACING);
        BlockPos lower = pos.below(state.getValue(HEIGHT));

        if (!corner.isLeft())
            lower = lower.relative(front.getClockWise());

        return corner.isFront() ? lower : lower.relative(front);
    }

    /**
     * The stake has no lock.
     *
     * @return always {@code false}
     */
    @Override
    public boolean isLockable() {
        return false;
    }

    /**
     * Returns the name of the message of a locked block; never shown, the stake has no lock.
     *
     * @return {@code burning_stake_occupied}
     */
    @Override
    public String getLockedMessage() {
        return "burning_stake_occupied";
    }

    /**
     * Tells why the stake cannot take the prisoner ({@link BurningStakes#getFailure}).
     *
     * @param prison   block entity of the stake
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    @Nullable
    @Override
    public String getFailure(PrisonBlockEntity prison, LivingEntity prisoner) {
        return BurningStakes.getFailure(prisoner.level(), prison.getBlockPos(), prisoner);
    }

    /**
     * Ties the prisoner to the post ({@link BurningStakes#hold}).
     *
     * @param level    level of the stake
     * @param prison   block entity of the stake
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    @Override
    public void imprison(ServerLevel level, PrisonBlockEntity prison, Player captor, LivingEntity prisoner) {
        BurningStakes.hold(level, prison, captor, prisoner);
    }

    /**
     * Creates the block entity of the main part; the others have none.
     *
     * @param pos   position of the block
     * @param state state of the block
     * @return a new burning stake block entity for the main part, otherwise null
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return getMainPos(pos, state).equals(pos) ? new BurningStakeBlockEntity(pos, state) : null;
    }

    /**
     * Returns what plays the sound of the fire ({@link BurningStakeBlockEntity#tickFireSound}): only on a client and only
     * while the stake burns. Vanilla asks again whenever the state changes.
     *
     * @param level level of the stake
     * @param state state of the main part
     * @param type  type of the block entity
     * @param <T>   class of the block entity
     * @return the ticker, or {@code null}
     */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide || !state.getValue(LIT))
            return null;

        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof BurningStakeBlockEntity stake)
                stake.tickFireSound();
        };
    }
}
