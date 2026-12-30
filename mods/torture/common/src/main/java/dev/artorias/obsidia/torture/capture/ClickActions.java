package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.block.GallowsBlock;
import dev.artorias.obsidia.torture.block.GuillotineBlade;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.block.PrisonBlock;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.block.entity.GuillotineBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Names what a right click of a player would do to a prisoner or a prison block now, for the hints on the screen.
 * Follows the order of the rules of the clicks themselves ({@link Shackles#onUseEntity}, {@link Prisons#useItem}) and
 * changes nothing; told from synced state, so on a client. A click known to fail or to do nothing has no name; the limit
 * of health for shackling is known only to the server and is left out.
 */
public final class ClickActions {
    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private ClickActions() {
    }

    /**
     * Returns the name of what a right click does.
     *
     * @param player the player
     * @param hit    what the click hits, or {@code null}
     * @return the name, the last part of the translation key of its hint, or {@code null} if it does nothing of this mod
     */
    public static @Nullable String find(Player player, @Nullable HitResult hit) {
        if (hit == null || Prisons.isHeld(player))
            return null;

        if (hit.getType() == HitResult.Type.MISS)
            return KeyItem.canBind(player) ? "bind_key" : letsGoInAir(player) ? "let_go" : null;

        if (hit instanceof EntityHitResult entity)
            return Shackles.isShackled(player) ? null : findOnEntity(player, entity.getEntity(), entity.getLocation());

        return hit instanceof BlockHitResult block ? findOnBlock(player, block.getBlockPos(), block.getLocation()) : null;
    }

    /**
     * Tells whether a click at nothing lets go of the led prisoner, which it does when no item takes it. Only items known
     * to do nothing in the air count.
     *
     * @param player the player
     * @return {@code true} if it does
     */
    private static boolean letsGoInAir(Player player) {
        return Leading.getPrisoner(player) != null && !KeyItem.canBind(player)
                && isIdleInAir(player.getMainHandItem()) && isIdleInAir(player.getOffhandItem());
    }

    /**
     * Tells whether a click on a block that is no prison block lets go of the led prisoner, which it does when neither the
     * block nor an item takes it. What a block does with a click is known only once it is clicked, so only full blocks
     * without a menu or a block entity count.
     *
     * @param player the player
     * @param level  level of the block
     * @param pos    position of the block
     * @return {@code true} if it does
     */
    private static boolean letsGoOnBlock(Player player, Level level, BlockPos pos) {
        if (Leading.getPrisoner(player) == null || KeyItem.canBind(player) || !isIdle(player.getMainHandItem()) || !isIdle(player.getOffhandItem()))
            return false;

        BlockState state = level.getBlockState(pos);

        return !state.hasBlockEntity() && state.isCollisionShapeFullBlock(level, pos) && state.getMenuProvider(level, pos) == null;
    }

    /**
     * Tells whether a click on a block that is no prison block binds the key and the shackles in the hands
     * ({@link KeyItem#canBind}), which it does when the block does not take it. Blocks known to take clicks do not count:
     * those with a menu or a block entity, doors, gates, buttons and levers.
     *
     * @param player the player
     * @param level  level of the block
     * @param pos    position of the block
     * @return {@code true} if it does
     */
    private static boolean bindsOnBlock(Player player, Level level, BlockPos pos) {
        if (!KeyItem.canBind(player))
            return false;

        BlockState state = level.getBlockState(pos);

        return !state.hasBlockEntity() && !state.is(BlockTags.DOORS) && !state.is(BlockTags.TRAPDOORS) && !state.is(BlockTags.FENCE_GATES)
                && !state.is(BlockTags.BUTTONS) && !state.is(Blocks.LEVER) && state.getMenuProvider(level, pos) == null;
    }

    /**
     * Tells whether a hand does nothing with a click on an ordinary block: it is empty or holds something for locks.
     *
     * @param stack item in the hand
     * @return {@code true} if it leaves the click alone
     */
    private static boolean isIdle(ItemStack stack) {
        return stack.isEmpty() || Shackles.isKeyOrRing(stack) || stack.is(ModItems.LOCKPICK);
    }

    /**
     * Tells whether a hand does nothing with a click at nothing: also with a block that is no food, or a tool or sword.
     *
     * @param stack item in the hand
     * @return {@code true} if it leaves the click alone
     */
    private static boolean isIdleInAir(ItemStack stack) {
        return isIdle(stack) || (stack.getItem() instanceof BlockItem || stack.getItem() instanceof TieredItem) && !stack.has(DataComponents.FOOD);
    }

    /**
     * Returns the name of what a right click on an entity does.
     *
     * @param player the player, not shackled
     * @param entity the entity
     * @param point  where it is hit
     * @return the name, or {@code null}
     */
    private static @Nullable String findOnEntity(Player player, Entity entity, Vec3 point) {
        ItemStack stack = player.getMainHandItem();
        LivingEntity led = Leading.getPrisoner(player);

        if (led != null && entity != led && Seats.isSeatClick(player, entity, stack))
            return Seats.isSeatFree(entity, led) ? "seat" : null;

        if (!(entity instanceof LivingEntity target))
            return null;

        if (stack.is(ModItems.SACK) && Sacks.canWear(target))
            return "put_sack_on";

        if (stack.is(ModItems.SACK) && Sacks.isSacked(target) || Sacks.isTakenOff(player, target, point))
            return "take_sack_off";

        if (Shackles.isBindingClick(player, target))
            return "bind_key";

        if (!Shackles.isShackled(target))
            return stack.is(ModItems.SHACKLES) && stack.has(ModDataComponents.LOCK) && Shackles.canWear(target) ? "shackle" : null;

        if (target == led)
            return findOnLed(player, target);

        if (Shackles.isKeyOrRing(stack)) {
            Lock lock = Shackles.getLock(target);

            return lock != null && Shackles.isKey(stack, lock) ? "unshackle" : null;
        }

        if (stack.is(ModItems.LOCKPICK))
            return "pick_lock";

        boolean leads = !(target.getVehicle() instanceof Player) && Prisons.getLockedMessage(target.getVehicle()) == null
                && !player.isPassenger() && !player.isVehicle();

        return leads ? "lead" : null;
    }

    /**
     * Returns the name of what a right click on the prisoner the player leads does: into the prison block behind it, or
     * letting go.
     *
     * @param player   the captor
     * @param prisoner the led prisoner
     * @return the name, or {@code null} if the block cannot take it now
     */
    private static @Nullable String findOnLed(Player player, LivingEntity prisoner) {
        BlockPos prison = Prisons.findPrisonBehind(player);
        InteractionResult check = prison == null ? InteractionResult.PASS : Prisons.check(player, prison, prisoner);

        if (check == InteractionResult.PASS)
            return "let_go";

        return check == InteractionResult.SUCCESS ? nameImprisoning(Prisons.getPrison(player.level(), prison)) : null;
    }

    /**
     * Returns the name of what a click with a led prisoner does to a block that can take it.
     *
     * @param prison block entity of the block
     * @return opening it first ({@link PrisonBlock#mustOpenFirst}) or putting the prisoner in
     */
    private static String nameImprisoning(@Nullable PrisonBlockEntity prison) {
        return prison != null && prison.getBlockState().getBlock() instanceof PrisonBlock block && block.mustOpenFirst(prison) ? "open" : "imprison";
    }

    /**
     * Returns the name of what a right click on a block does.
     *
     * @param player the player
     * @param pos    position of the block
     * @param point  where it is hit
     * @return the name, or {@code null}; at a block that is no prison block only binding the shackles in the hands or letting go
     *         of a led prisoner
     */
    private static @Nullable String findOnBlock(Player player, BlockPos pos, Vec3 point) {
        Level level = player.level();
        PrisonBlockEntity prison = Prisons.getPrison(level, pos);
        ItemStack stack = player.getMainHandItem();

        if (prison == null)
            return bindsOnBlock(player, level, pos) ? "bind_key" : letsGoOnBlock(player, level, pos) ? "let_go" : null;

        if (!(prison.getBlockState().getBlock() instanceof PrisonBlock block)
                || player.isSecondaryUseActive() && !(stack.isEmpty() && player.getOffhandItem().isEmpty()))
            return null;

        BlockPos main = prison.getBlockPos();
        BlockState state = level.getBlockState(pos);
        LivingEntity led = Leading.getPrisoner(player);

        if (prison instanceof GuillotineBlockEntity guillotine) {
            GuillotineBlade blade = prison.getBlockState().getValue(GuillotineBlock.BLADE);

            if (GuillotineBlock.isOnWinch(main, state, point))
                return blade == GuillotineBlade.DOWN && !guillotine.isBladeDropping() ? "raise_blade" : null;

            if (GuillotineBlock.isOnLever(main, state, point))
                return blade == GuillotineBlade.UP ? "drop_blade" : null;
        }

        if (prison instanceof GallowsBlockEntity gallows && led == null && GallowsBlock.isOnStool(main, state, point)) {
            if (!Gallows.hasStoolStopped(level, gallows))
                return null;

            return prison.getBlockState().getValue(GallowsBlock.KICKED) ? "set_stool" : "kick_stool";
        }

        if (led != null) {
            InteractionResult check = Prisons.check(player, main, led);

            if (check != InteractionResult.PASS)
                return check == InteractionResult.SUCCESS ? nameImprisoning(prison) : null;
        }

        if (stack.is(ModItems.LOCKPICK) && block.isLockable())
            return prison.isLocked() ? "pick_lock" : null;

        if (Shackles.isKeyOrRing(stack) && block.isLockable()
                && (Shackles.isBound(stack) || KeyItem.isKey(stack) && prison.getLock() == null || prison.isLocked()))
            return findWithKey(level, prison, stack);

        if (prison.getBlockState().getBlock() instanceof BurningStakeBlock && isFireItem(stack))
            return findWithFireItem(prison.getBlockState().getValue(BurningStakeBlock.LIT), stack);

        return findWithoutItem(player, level, prison, block);
    }

    /**
     * Returns the name of what a key or a key ring does to a block with a lock.
     *
     * @param level  level of the block
     * @param prison block entity of the block
     * @param stack  the key or the key ring
     * @return the name, or {@code null} for a wrong key or while the block moves or cannot close
     */
    private static @Nullable String findWithKey(Level level, PrisonBlockEntity prison, ItemStack stack) {
        Lock lock = prison.getLock();

        if (lock == null)
            return Shackles.isBound(stack) ? null : "bind_key";

        if (prison.isMoving() || !Shackles.isKey(stack, lock))
            return null;

        if (prison.isLocked())
            return "unlock";

        return prison.isOpen() && !Prisons.canClose(level, prison) ? null : "lock";
    }

    /**
     * Tells whether an item lights a burning stake or puts it out ({@link BurningStakes#useFireItem}).
     *
     * @param stack the item
     * @return {@code true} if it does either
     */
    private static boolean isFireItem(ItemStack stack) {
        return isLighter(stack) || stack.is(ItemTags.SHOVELS) || stack.is(Items.WATER_BUCKET);
    }

    /**
     * Tells whether an item lights a burning stake.
     *
     * @param stack the item
     * @return {@code true} if it does
     */
    private static boolean isLighter(ItemStack stack) {
        return stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE);
    }

    /**
     * Returns the name of what a fire item does to a burning stake.
     *
     * @param lit   whether the stake burns
     * @param stack the fire item
     * @return the name, or {@code null} for a lighter on a burning stake or the opposite
     */
    private static @Nullable String findWithFireItem(boolean lit, ItemStack stack) {
        if (isLighter(stack) == lit)
            return null;

        return lit ? "put_out" : "light";
    }

    /**
     * Returns the name of what a click does that is about no item: opening, closing or untying ({@link Prisons#toggle}).
     *
     * @param player the player
     * @param level  level of the block
     * @param prison block entity of the block
     * @param block  the block
     * @return the name, or {@code null} for a locked or moving block, a free post or noose and the own cage of a prisoner
     */
    private static @Nullable String findWithoutItem(Player player, Level level, PrisonBlockEntity prison, PrisonBlock block) {
        if (prison.isLocked() || prison.isMoving() || prison.isOpen() && !Prisons.canClose(level, prison)
                || Cages.isCaged(player) && player.getVehicle().blockPosition().equals(prison.getBlockPos()))
            return null;

        if (block.isLockable())
            return prison.isOpen() ? "close" : "open";

        return prison.isOpen() ? null : "untie";
    }
}
