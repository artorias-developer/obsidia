package dev.artorias.obsidia.furniture.block;

import dev.artorias.obsidia.furniture.block.entity.ClothBlockEntity;
import dev.artorias.obsidia.furniture.item.TableClothItem;
import dev.artorias.obsidia.furniture.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Table that can wear a cloth. A click with a cloth lays it and gives the old one back, one with a dye dyes it, an empty hand takes it
 * off. The kind and the pattern are a state of all parts, the colour is kept by the {@link ClothBlockEntity} of each part, which a bare
 * table does not have. Where tables of one size stand end to end the cloth goes on instead of hanging down.
 */
public abstract class ClothedTableBlock extends WideBlock implements EntityBlock {
    private static final BooleanProperty JOINED = BooleanProperty.create("joined");

    /**
     * Creates the block.
     *
     * @param properties block properties
     * @param width      blocks from side to side
     * @param depth      blocks from the front to the back
     * @param boxes      shape of the whole table in model pixels with the front to the north, from its north-west corner
     */
    protected ClothedTableBlock(Properties properties, int width, int depth, AABB... boxes) {
        super(properties, width, depth, boxes);
        registerDefaultState(defaultBlockState().setValue(TableCover.PROPERTY, TableCover.NONE).setValue(JOINED, false));
    }

    /**
     * Tells what a click with an item does with the cloth of a table. Asked on both sides, by the hint too.
     *
     * @param level  level of the table
     * @param pos    position of any part
     * @param player the player
     * @param stack  the held item
     * @return the action, or {@code null} if nothing happens
     */
    public static @Nullable ClothAction getAction(BlockGetter level, BlockPos pos, Player player, ItemStack stack) {
        BlockState state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof ClothedTableBlock) || !player.mayBuild())
            return null;

        TableCover cover = state.getValue(TableCover.PROPERTY);

        if (stack.getItem() instanceof TableClothItem cloth)
            return cloth.getCover() == cover && TableClothItem.getColor(stack) == getColor(level, pos) ? null : ClothAction.COVER;

        if (cover == TableCover.NONE)
            return null;

        if (stack.isEmpty())
            return ClothAction.UNCOVER;

        return stack.getItem() instanceof DyeItem dye && dye.getDyeColor() != getColor(level, pos) ? ClothAction.DYE : null;
    }

    /**
     * Returns the colour of the cloth on a part.
     *
     * @param level level of the table
     * @param pos   position of the part
     * @return the colour, white if there is none
     */
    private static DyeColor getColor(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ClothBlockEntity cloth ? cloth.getColor() : DyeColor.WHITE;
    }

    /**
     * Lays the held cloth or dyes the one on the table.
     *
     * @param stack  the held item
     * @param state  state of the clicked part
     * @param level  level of the table
     * @param pos    position of the clicked part
     * @param player the player
     * @param hand   the hand with the item
     * @param hit    the clicked place, unused
     * @return whether the click was used
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ClothAction action = getAction(level, pos, player, stack);

        if (action == ClothAction.COVER && stack.getItem() instanceof TableClothItem cloth) {
            if (!level.isClientSide) {
                ItemStack old = getCloth(state, level, pos);

                cover(state, level, pos, cloth.getCover(), TableClothItem.getColor(stack));
                stack.consume(1, player);
                giveBack(player, old);
            }

            finish(level, pos, player, SoundEvents.WOOL_PLACE);
        } else if (action == ClothAction.DYE && stack.getItem() instanceof DyeItem dye) {
            if (!level.isClientSide) {
                cover(state, level, pos, state.getValue(TableCover.PROPERTY), dye.getDyeColor());
                stack.consume(1, player);
            }

            finish(level, pos, player, SoundEvents.DYE_USE);
        } else {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Takes the cloth off with an empty hand.
     *
     * @param state  state of the clicked part
     * @param level  level of the table
     * @param pos    position of the clicked part
     * @param player the player
     * @param hit    the clicked place, unused
     * @return whether the click was used
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (getAction(level, pos, player, player.getMainHandItem()) != ClothAction.UNCOVER)
            return super.useWithoutItem(state, level, pos, player, hit);

        if (!level.isClientSide) {
            ItemStack old = getCloth(state, level, pos);

            cover(state, level, pos, TableCover.NONE, DyeColor.WHITE);
            giveBack(player, old);
        }

        finish(level, pos, player, SoundEvents.WOOL_BREAK);

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Changes the cloth of all parts on the server.
     *
     * @param state state of any part
     * @param level level of the table
     * @param pos   position of that part
     * @param cover the new cloth, or none
     * @param color its colour
     */
    public void cover(BlockState state, Level level, BlockPos pos, TableCover cover, DyeColor color) {
        for (BlockPos part : getParts(state, pos)) {
            BlockState old = level.getBlockState(part);

            if (!old.is(this))
                continue;

            level.setBlock(part, old.setValue(TableCover.PROPERTY, cover), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);

            if (cover == TableCover.NONE)
                level.removeBlockEntity(part);
            else if (level.getBlockEntity(part) instanceof ClothBlockEntity cloth)
                cloth.setColor(color);
        }
    }

    /**
     * Creates the item of the cloth on a table.
     *
     * @param state state of a part
     * @param level level of the table
     * @param pos   position of the part
     * @return the cloth, empty on a bare table
     */
    private static ItemStack getCloth(BlockState state, Level level, BlockPos pos) {
        TableClothItem cloth = ModItems.CLOTHS.get(state.getValue(TableCover.PROPERTY));

        return cloth == null ? ItemStack.EMPTY : cloth.create(getColor(level, pos));
    }

    /**
     * Gives a cloth to a player, in creative mode only if they do not have the same one.
     *
     * @param player the player
     * @param cloth  the cloth, may be empty
     */
    private static void giveBack(Player player, ItemStack cloth) {
        if (!cloth.isEmpty() && !(player.hasInfiniteMaterials() && player.getInventory().contains(cloth)))
            player.getInventory().placeItemBackInInventory(cloth);
    }

    /**
     * Plays the sound of an action, for the own player at once, and tells the sculk sensors.
     *
     * @param level  level of the table
     * @param pos    position of the clicked part
     * @param player the player
     * @param sound  the sound
     */
    private static void finish(Level level, BlockPos pos, Player player, SoundEvent sound) {
        level.playSound(player, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
    }

    /**
     * Returns the side at which the table ends beside a part.
     *
     * @param state state of the part
     * @return the side, or {@code null} for a part in the middle
     */
    private @Nullable Direction getEnd(BlockState state) {
        int column = state.getValue(getPartProperty()) % getWidth();
        Direction across = state.getValue(FACING).getClockWise();

        return column == 0 ? across.getOpposite() : column == getWidth() - 1 ? across : null;
    }

    /**
     * Returns the row of a part, counted from the north or the west whatever side is the front.
     *
     * @param state state of the part
     * @return the row
     */
    private int getWorldRow(BlockState state) {
        int row = state.getValue(getPartProperty()) / getWidth();
        Direction facing = state.getValue(FACING);

        return facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? row : getDepth() - 1 - row;
    }

    /**
     * Sets whether a table of the same size goes on beside a part.
     *
     * @param state state of the part
     * @param level level of the table
     * @param pos   position of the part
     * @return the state with the joint
     */
    @Override
    protected BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        Direction end = getEnd(state);

        return state.setValue(JOINED, end != null && continues(state, end, level.getBlockState(pos.relative(end))));
    }

    /**
     * Tells whether a neighbour is the end of a table of the same size in line with this one.
     *
     * @param state state of the part
     * @param end   side of the neighbour
     * @param other state of the neighbour
     * @return {@code true} if the cloth goes on
     */
    private boolean continues(BlockState state, Direction end, BlockState other) {
        return other.getBlock() instanceof ClothedTableBlock table && table.getWidth() == getWidth() && table.getDepth() == getDepth()
                && table.getEnd(other) == end.getOpposite() && table.getWorldRow(other) == getWorldRow(state);
    }

    /**
     * Joins or parts the cloth when a table beside it appears or is gone.
     *
     * @param state         state of the part
     * @param direction     side of the changed neighbour
     * @param neighborState its new state
     * @param level         level of the block
     * @param pos           its position
     * @param neighborPos   position of the neighbour
     * @return the new state, or air if the part cannot stay
     */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == getEnd(state))
            return state.setValue(JOINED, continues(state, direction, neighborState));

        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /**
     * Creates the colour of a covered part.
     *
     * @param pos   position of the part
     * @param state its state
     * @return the block entity, or {@code null} for a bare table
     */
    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(TableCover.PROPERTY) == TableCover.NONE ? null : new ClothBlockEntity(pos, state);
    }

    /**
     * Adds the cloth and the joint to the state.
     *
     * @param builder builder of the states
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TableCover.PROPERTY, JOINED);
    }
}
