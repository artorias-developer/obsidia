package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.LockedPassengers;
import dev.artorias.obsidia.core.api.ObsidiaNetworking;
import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.PrisonBlock;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.network.c2s.BindPrisonPayload;
import dev.artorias.obsidia.torture.network.s2c.BreakHardness;
import dev.artorias.obsidia.torture.network.s2c.PrisonHardnessPayload;
import dev.artorias.obsidia.torture.registry.ModItems;
import dev.artorias.obsidia.torture.registry.ModTags;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Rules shared by the blocks that hold a prisoner ({@link PrisonBlock}: the cage, see {@link Cages}, the pillory,
 * see {@link Pillories}, the guillotine, see {@link Guillotines}, the gallows, see {@link Gallows}, and the burning stake, see
 * {@link BurningStakes}): a captor leading a prisoner the block can hold
 * ({@link PrisonBlock#getPrisoners}: {@link ModTags#IMPRISONABLE}, for the cage {@link ModTags#CAGEABLE}) puts it in with a right click, its shackles staying on, an empty key binds an
 * unbound block with a lock, the key of its lock locks and unlocks it, a locked one does not open, and players break it
 * with the hardness of the settings for an empty or an occupied block, which every client gets from the server once
 * when joining. Every block holds its prisoner on an invisible seat ({@link PrisonSeatEntity}): in the pillory, the
 * guillotine, the gallows and the burning stake its hands are bound, so it uses, hits and breaks nothing, and it gets out by itself
 * (sneaking) only while the block is not locked, it wears no shackles and the seat lets it (never on the gallows, the
 * burning stake or in the cage). Who is held
 * is told on every side from what it rides, so nothing more is stored or synced.
 */
public final class Prisons {
    /**
     * Hardness of a prison that the settings do not let players break, like the one of bedrock in vanilla.
     */
    public static final float UNBREAKABLE = -1.0F;

    private static final int CORRECT_TOOL_DIVISOR = 30;
    private static final int WRONG_TOOL_DIVISOR = 100;
    private static final List<Class<? extends Item>> THROWN_ITEMS = List.of(EnderpearlItem.class, SnowballItem.class, EggItem.class,
            ThrowablePotionItem.class, ExperienceBottleItem.class, FireChargeItem.class, FireworkRocketItem.class);

    private static Runnable clickEnder = () -> {
    };

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Prisons() {
    }

    /**
     * Locks prisoners on seats of prison blocks. Called once by the common initializer.
     */
    public static void init() {
        LockedPassengers.register(Prisons::isLockedIn);
    }

    /**
     * Tells whether an entity is held on the seat of a prison block that binds its hands (all but the cage). Costs a
     * field read, a type check and a call.
     *
     * @param entity the entity
     * @return {@code true} if it rides such a seat
     */
    public static boolean isHeld(Entity entity) {
        return entity.getVehicle() instanceof PrisonSeatEntity seat && seat.bindsHands();
    }

    /**
     * Tells whether an entity cannot choose, move or drop its own items, since a pillory or a burning stake holds its hands
     * themselves ({@link PrisonSeatEntity#tiesHands}). What it already has in the hands stays there, so a totem in them
     * still works. The same in creative mode. Told from synced state on every side.
     *
     * @param entity the player or mob
     * @return {@code true} if its items are out of its reach
     */
    public static boolean isTied(Entity entity) {
        return entity.getVehicle() instanceof PrisonSeatEntity seat && seat.tiesHands();
    }

    /**
     * Tells whether a passenger is on a seat vanilla's sneaking must not let it off: every seat of a prison block, which
     * it leaves alone only by an attempt that takes time ({@link Escape}).
     *
     * @param passenger the passenger, unused
     * @param vehicle   the entity it rides
     * @return {@code true} on such a seat
     */
    private static boolean isLockedIn(Entity passenger, Entity vehicle) {
        return vehicle instanceof PrisonSeatEntity;
    }

    /**
     * Tells whether a vehicle is the seat of a locked prison block, so nobody can take its prisoner out without the key.
     *
     * @param vehicle the vehicle of a prisoner, or {@code null}
     * @return the name of the message of the locked block, or {@code null} if it is no such seat
     */
    public static @Nullable String getLockedMessage(@Nullable Entity vehicle) {
        if (!(vehicle instanceof PrisonSeatEntity seat))
            return null;

        PrisonBlockEntity prison = seat.getPrison();

        if (prison != null && prison.isLocked() && prison.getBlockState().getBlock() instanceof PrisonBlock block)
            return block.getLockedMessage();

        return null;
    }

    /**
     * Tells whether a player may not hit, break or place anything: it sits in a prison block, the cage included. The same
     * in creative mode. Told from synced state on every side.
     *
     * @param player the player
     * @return {@code true} if it does none of it
     */
    public static boolean isConfined(Player player) {
        return player.getVehicle() instanceof PrisonSeatEntity && !player.isSpectator();
    }

    /**
     * Refuses to let a player in a prison block start breaking a block, on both sides ({@link #isConfined}). Called by
     * the loader part from the attack event.
     *
     * @param player the player
     * @return failure for such a player, otherwise passed
     */
    public static InteractionResult onBlockAttacked(Player player) {
        return isConfined(player) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    /**
     * Refuses a right click of a player held on a seat on a block, on both sides. Called by the loader
     * part from the interaction events.
     *
     * @param player the clicking player
     * @return failure for a held player, otherwise passed
     */
    public static InteractionResult onHandsUsed(Player player) {
        return isHeld(player) && !player.isSpectator() ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    /**
     * Tells whether an entity can neither eat nor drink: its hands are tied ({@link #isTied}) or it hangs on a gallows,
     * the noose closing its throat; on the stool it still can. Told from synced state on every side; an entity on no seat
     * costs two field reads and type checks.
     *
     * @param entity the player or mob
     * @return {@code true} if it cannot get anything down
     */
    public static boolean cannotSwallow(Entity entity) {
        return isTied(entity) || Gallows.isHanged(entity);
    }

    /**
     * Refuses the use of an item by a player held on a seat, on both sides, except eating and drinking where it can
     * ({@link #cannotSwallow}) and throwing where its hands are free ({@link #isTied}). In a
     * cage only shooting and buckets are refused. Called by the loader part from the item
     * event.
     *
     * @param player the player
     * @param hand   hand with the item
     * @return failure for a refused use, otherwise passed
     */
    public static InteractionResult onItemUsed(Player player, InteractionHand hand) {
        if (!isConfined(player))
            return InteractionResult.PASS;

        ItemStack stack = player.getItemInHand(hand);
        UseAnim use = stack.getUseAnimation();

        if (!isHeld(player))
            return isShotOrPoured(stack, use) ? InteractionResult.FAIL : InteractionResult.PASS;

        boolean allowed = isThrown(stack, use) ? !isTied(player) : (use == UseAnim.EAT || use == UseAnim.DRINK) && !cannotSwallow(player);

        return allowed ? InteractionResult.PASS : InteractionResult.FAIL;
    }

    /**
     * Tells whether an item is a bow, a crossbow, a trident or the like, or a bucket for fluids. Milk is none.
     *
     * @param stack the item
     * @param use   its use animation
     * @return {@code true} if a prisoner in a cage may not use it
     */
    private static boolean isShotOrPoured(ItemStack stack, UseAnim use) {
        return use == UseAnim.BOW || use == UseAnim.CROSSBOW || use == UseAnim.SPEAR
                || stack.getItem() instanceof ProjectileWeaponItem || stack.getItem() instanceof BucketItem;
    }

    /**
     * Tells whether an item is thrown by a single click, like a pearl, a splash potion or a snowball. Tridents, which are
     * aimed first, are not. Splash potions have the use animation of drinking, so this is asked before it.
     *
     * @param stack the item
     * @param use   its use animation
     * @return {@code true} if it is thrown at once
     */
    private static boolean isThrown(ItemStack stack, UseAnim use) {
        return THROWN_ITEMS.stream().anyMatch(type -> type.isInstance(stack.getItem()));
    }

    /**
     * Returns the seats in a prison block, at most one except for a moment after a player who left in it comes back.
     *
     * @param level level of the block
     * @param main  position of its main part
     * @return the seats
     */
    public static List<PrisonSeatEntity> getSeats(Level level, BlockPos main) {
        return level.getEntitiesOfClass(PrisonSeatEntity.class, new AABB(main));
    }

    /**
     * Puts a led prisoner onto a new seat on the server, looking to the front, and closes the block, which every client
     * then moves and sounds from the synced state.
     *
     * @param level    level of the block
     * @param prison   block entity of the block
     * @param captor   the captor
     * @param prisoner the led prisoner
     * @param seat     the seat, not in the level yet
     */
    public static void seat(ServerLevel level, PrisonBlockEntity prison, Player captor, LivingEntity prisoner, PrisonSeatEntity seat) {
        if (putOnSeat(level, prisoner, seat))
            setOpen(level, prison, captor, false);
    }

    /**
     * Adds a new seat to the level on the server and puts a prisoner on it, looking to the front.
     *
     * @param level    level of the block
     * @param prisoner the prisoner
     * @param seat     the seat, not in the level yet
     * @return {@code true} if the seat could be added
     */
    public static boolean putOnSeat(ServerLevel level, LivingEntity prisoner, PrisonSeatEntity seat) {
        if (!level.addFreshEntity(seat))
            return false;

        prisoner.stopUsingItem();
        prisoner.setYRot(seat.getYRot());
        prisoner.setXRot(0.0F);
        prisoner.setYHeadRot(seat.getYRot());
        prisoner.startRiding(seat, true);

        if (prisoner instanceof Player player)
            Escape.showHint(seat, player);
        else
            seat.getEscape().roll(seat);

        return true;
    }

    /**
     * Lets the prisoner of a prison block with a seat out on the server and removes its seat.
     *
     * @param level level of the block
     * @param main  position of its main part
     */
    public static void release(Level level, BlockPos main) {
        for (PrisonSeatEntity seat : getSeats(level, main)) {
            seat.ejectPassengers();
            seat.discard();
        }
    }

    /**
     * Tells whether a seat that just appeared or was loaded still belongs to a closed block that can hold its prisoner
     * and holds nobody else. A player who left the game on a seat comes back with it, while the block may be gone, open
     * or taken.
     *
     * @param seat the seat
     * @return {@code true} if its prisoner stays
     */
    public static boolean isValid(PrisonSeatEntity seat) {
        PrisonBlockEntity prison = seat.getPrison();

        return prison != null && !prison.isOpen() && seat.canHold(prison) && getSeats(seat.level(), prison.getBlockPos()).size() == 1;
    }

    /**
     * Opens the block whose prisoner has left its seat by itself or with a captor, unless it is locked (the prisoner
     * died or was teleported away) or holds somebody else. Runs on the server once per prisoner.
     *
     * @param seat the removed seat
     */
    public static void onLeft(PrisonSeatEntity seat) {
        PrisonBlockEntity prison = seat.getPrison();

        if (prison != null && !prison.isLocked() && getSeats(seat.level(), prison.getBlockPos()).isEmpty())
            setOpen(seat.level(), prison, null, true);
    }

    /**
     * Returns the block entity of the prison block at a position.
     *
     * @param level level of the block
     * @param pos   position of any part
     * @return the block entity of its main part, or {@code null} if there is no such block
     */
    public static @Nullable PrisonBlockEntity getPrison(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof PrisonBlock block))
            return null;

        return level.getBlockEntity(block.getMainPos(pos, state)) instanceof PrisonBlockEntity prison ? prison : null;
    }

    /**
     * Sets what ends a click that puts a prisoner in or takes a sack off, so that a button still held down
     * does not click again (on the gallows that would kick the stool away, and what came off into the hand would go back on). Called by the client initializer; on a dedicated server nothing is
     * set.
     *
     * @param ender releases the use key on the client
     */
    public static void setClickEnder(Runnable ender) {
        clickEnder = ender;
    }

    /**
     * Ends the running click on the client, so that a button still held down does not click again.
     */
    static void endClick() {
        clickEnder.run();
    }

    /**
     * Handles a captor's click that puts the led prisoner into the block at a position, with its shackles on. Both sides
     * decide the same from synced state; the server puts the prisoner in and swings the captor's arm for everyone, or tells
     * the captor why it cannot, the client only ends the click ({@link #setClickEnder}).
     *
     * @param captor   the captor
     * @param pos      position of any part of the block
     * @param prisoner the led prisoner
     * @return passed if there is no such block or the prisoner is not one the block takes, failure
     * if the block cannot take it now, otherwise consumed
     */
    public static InteractionResult onPrisonClick(Player captor, BlockPos pos, LivingEntity prisoner) {
        InteractionResult check = check(captor, pos, prisoner);

        if (check != InteractionResult.SUCCESS)
            return check;

        if (!(captor.level() instanceof ServerLevel level)) {
            endClick();
            return InteractionResult.CONSUME;
        }

        PrisonBlockEntity prison = getPrison(level, pos);

        if (prison != null && prison.getBlockState().getBlock() instanceof PrisonBlock block) {
            block.imprison(level, prison, captor, prisoner);
            captor.swing(InteractionHand.MAIN_HAND, true);
        }

        return InteractionResult.CONSUME;
    }

    /**
     * Tells whether the led prisoner can go into the block at a position now, telling the captor why not on the server.
     *
     * @param captor   the captor
     * @param pos      position of any part of the block
     * @param prisoner the led prisoner
     * @return passed if there is no such block or the prisoner is not one the block takes, consumed without anything
     * while the block still opens or closes ({@link PrisonBlockEntity#isMoving}), failure if the block cannot take it
     * now, otherwise success
     */
    public static InteractionResult check(Player captor, BlockPos pos, LivingEntity prisoner) {
        PrisonBlockEntity prison = getPrison(captor.level(), pos);

        if (prison == null || !(prison.getBlockState().getBlock() instanceof PrisonBlock block) || !prisoner.getType().is(block.getPrisoners()))
            return InteractionResult.PASS;

        if (prison.isMoving())
            return InteractionResult.CONSUME;

        String failure = prison.isLocked() ? block.getLockedMessage() : block.getFailure(prison, prisoner);

        if (failure != null)
            return captor.level().isClientSide ? InteractionResult.FAIL : Shackles.fail(captor, failure);

        return InteractionResult.SUCCESS;
    }

    /**
     * Returns the prison block a captor's click on the prisoner they lead points at behind the prisoner: the block of
     * the captor's view within block reach, if it is one. One block ray per click on the own prisoner.
     *
     * @param captor the captor
     * @return position of the block, or {@code null}
     */
    public static @Nullable BlockPos findPrisonBehind(Player captor) {
        if (captor.pick(PlayerReach.getBlockReach(captor), 1.0F, false) instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK && getPrison(captor.level(), hit.getBlockPos()) != null)
            return hit.getBlockPos();

        return null;
    }

    /**
     * Handles a right click on a prison block with something in the hand, or with nothing, before it opens or closes. A
     * captor leading a prisoner puts it in ({@link #onPrisonClick}); a lockpick starts picking a locked block
     * for any player, the one inside a cage too ({@link Lockpicking}); on a block with a lock
     * ({@link PrisonBlock#isLockable}) an empty key starts binding an unbound block (the client opens the screen for the
     * name and the server waits for it); the key of its lock locks or unlocks it, closing an open one; any other bound
     * key, and an empty one on a locked block, fails with a message. Both sides decide the same from synced state;
     * only the server changes it, and vanilla swings the arm for everyone on success.
     *
     * @param stack  item in the hand
     * @param level  level of the block
     * @param pos    position of the used part
     * @param player player using the block
     * @param hand   hand of the click
     * @return the result of the click, passed when it is about nothing of this and the main hand goes on to opening
     */
    public static InteractionResult useItem(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        PrisonBlockEntity prison = getPrison(level, pos);

        if (prison == null || hand != InteractionHand.MAIN_HAND || !(prison.getBlockState().getBlock() instanceof PrisonBlock block))
            return InteractionResult.PASS;

        LivingEntity prisoner = Leading.getPrisoner(player);

        if (prisoner != null) {
            InteractionResult result = onPrisonClick(player, pos, prisoner);

            if (result == InteractionResult.FAIL)
                return InteractionResult.FAIL;

            if (result != InteractionResult.PASS)
                return InteractionResult.CONSUME;
        }

        if (stack.is(ModItems.LOCKPICK) && prison.isLocked()) {
            Lockpicking.start(player, hand, pos);
            return InteractionResult.CONSUME;
        }

        return stack.is(ModItems.KEY) && block.isLockable() ? useKey(stack, level, pos, prison, player) : InteractionResult.PASS;
    }

    /**
     * Handles a right click with a key, see {@link #useItem}.
     *
     * @param stack  the key
     * @param level  level of the block
     * @param pos    position of the used part
     * @param prison block entity of the block
     * @param player player using the key
     * @return the result of the click
     */
    private static InteractionResult useKey(ItemStack stack, Level level, BlockPos pos, PrisonBlockEntity prison, Player player) {
        Lock key = Lock.of(stack);
        Lock lock = prison.getLock();

        if (key == null && lock == null) {
            if (level.isClientSide)
                KeyItem.openLockNameScreen(name -> new BindPrisonPayload(pos, name));

            return InteractionResult.CONSUME;
        }

        if (key == null && !prison.isLocked())
            return InteractionResult.PASS;

        if (prison.isMoving())
            return InteractionResult.CONSUME;

        if (key == null || lock == null || !key.id().equals(lock.id())) {
            if (!level.isClientSide)
                Shackles.fail(player, "wrong_key");

            return InteractionResult.FAIL;
        }

        if (!prison.isLocked() && prison.isOpen() && !canClose(level, prison))
            return InteractionResult.CONSUME;

        if (!level.isClientSide) {
            if (!prison.isLocked())
                setOpen(level, prison, player, false);

            prison.setLocked(!prison.isLocked());
            showLock(prison, player);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Tells a player in green on the action bar whether its key has just locked or unlocked a block. The names of the
     * messages are the id of the block with {@code _locked} or {@code _unlocked}.
     *
     * @param prison block entity of the block
     * @param player the player
     */
    private static void showLock(PrisonBlockEntity prison, Player player) {
        String block = BuiltInRegistries.BLOCK.getKey(prison.getBlockState().getBlock()).getPath();
        String message = "message." + ObsidiaTorture.MOD_ID + "." + block + (prison.isLocked() ? "_locked" : "_unlocked");

        player.displayClientMessage(Component.translatable(message).withStyle(ChatFormatting.GREEN), true);
    }

    /**
     * Opens or closes a prison block for a player who used it, unless it is locked. Only the server changes the state;
     * the other parts follow through the block's {@code updateShape}, and every client moves it and plays its sounds when
     * the synced state changes ({@link PrisonBlockEntity}), so the server sends nothing else.
     *
     * @param level  level of the block
     * @param pos    position of the used part
     * @param player player using the block
     * @return success, so the player's arm swings, consumed without anything while it still opens or closes
     *         ({@link PrisonBlockEntity#isMoving}) or cannot close now ({@link PrisonBlock#canClose}), or failure for a locked block, with a message from the server
     */
    public static InteractionResult toggle(Level level, BlockPos pos, Player player) {
        PrisonBlockEntity prison = getPrison(level, pos);

        if (prison == null)
            return InteractionResult.PASS;

        if (prison.isMoving() || prison.isOpen() && !canClose(level, prison))
            return InteractionResult.CONSUME;

        if (prison.isLocked()) {
            if (!level.isClientSide && prison.getBlockState().getBlock() instanceof PrisonBlock block)
                Shackles.fail(player, block.getLockedMessage());

            return InteractionResult.FAIL;
        }

        if (!level.isClientSide)
            setOpen(level, prison, player, !prison.isOpen());

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Opens or closes a prison block on the server if it is not so already; after closing, the block may hold whoever
     * is still inside ({@link PrisonBlock#onClosed}).
     *
     * @param level  level of the block
     * @param prison block entity of the block
     * @param player player who did it, or {@code null}
     * @param open   whether to open it
     */
    public static void setOpen(Level level, PrisonBlockEntity prison, @Nullable Player player, boolean open) {
        if (prison.isOpen() == open)
            return;

        BlockPos main = prison.getBlockPos();

        level.setBlock(main, prison.getBlockState().setValue(BlockStateProperties.OPEN, open), Block.UPDATE_ALL);
        level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, main);

        if (!open && level instanceof ServerLevel server && prison.getBlockState().getBlock() instanceof PrisonBlock block)
            block.onClosed(server, prison);
    }

    /**
     * Tells whether a block can close now ({@link PrisonBlock#canClose}).
     *
     * @param level  level of the block
     * @param prison block entity of the block
     * @return {@code true} if it can
     */
    private static boolean canClose(Level level, PrisonBlockEntity prison) {
        return !(prison.getBlockState().getBlock() instanceof PrisonBlock block) || block.canClose(level, prison);
    }

    /**
     * Tells whether someone is held in a prison block with seats: one of its seats has a passenger. One entity search,
     * made only while a player breaks the block.
     *
     * @param level level of the block
     * @param main  position of its main part
     * @return {@code true} if a prisoner is held in it
     */
    static boolean isOccupied(Level level, BlockPos main) {
        for (PrisonSeatEntity seat : getSeats(level, main)) {
            if (seat.isVehicle())
                return true;
        }

        return false;
    }

    /**
     * Returns how much of a block a player breaks per tick: vanilla's formula with the hardness of the setting for an
     * empty or an occupied block, nothing for an {@link #UNBREAKABLE} one and a whole block for hardness 0; vanilla does not ask for creative players. A
     * client uses the hardness its server sent, so its prediction matches the server.
     *
     * @param state          state of the broken part
     * @param player         the player
     * @param serverHardness hardnesses a remote server sent, or {@code null}
     * @param config         breaking settings of the block in the own settings
     * @param occupied       whether someone is held in the block
     * @return the progress per tick, 1 for a whole block
     */
    static float getDestroyProgress(BlockState state, Player player, @Nullable BreakHardness serverHardness, PrisonBreakConfig config,
            boolean occupied) {
        float used = player.level().isClientSide && serverHardness != null ? serverHardness.get(occupied) : config.getHardness(occupied);

        if (used == UNBREAKABLE)
            return 0.0F;

        if (used == 0.0F)
            return 1.0F;

        return player.getDestroySpeed(state) / used / (player.hasCorrectToolForDrops(state) ? CORRECT_TOOL_DIVISOR : WRONG_TOOL_DIVISOR);
    }

    /**
     * Keeps the hardnesses a remote server sent. Called by the client.
     *
     * @param payload the server's hardnesses
     */
    public static void setServerHardness(PrisonHardnessPayload payload) {
        Cages.setServerBreakHardness(payload.cage());
        Pillories.setServerBreakHardness(payload.pillory());
        Guillotines.setServerBreakHardness(payload.guillotine());
        Gallows.setServerBreakHardness(payload.gallows());
        BurningStakes.setServerBreakHardness(payload.burningStake());
    }

    /**
     * Forgets the hardnesses of a remote server played on before, so a client playing on its own server breaks the
     * prison blocks with the shared settings. Called by the client.
     */
    public static void clearServerHardness() {
        Cages.setServerBreakHardness(null);
        Pillories.setServerBreakHardness(null);
        Guillotines.setServerBreakHardness(null);
        Gallows.setServerBreakHardness(null);
        BurningStakes.setServerBreakHardness(null);
    }

    /**
     * Sends the hardnesses to a player who joins. Called by the loader part once per join; one small packet.
     *
     * @param player the joining player
     */
    public static void onJoin(ServerPlayer player) {
        TortureConfig config = TortureConfig.get();

        ObsidiaNetworking.sendToPlayer(player, new PrisonHardnessPayload(config.cage.getHardness(), config.pillory.getHardness(),
                config.guillotine.getHardness(), config.gallows.getHardness(), config.burningStake.getHardness()));
    }
}
