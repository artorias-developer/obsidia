package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.ObsidiaNetworking;
import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.network.s2c.LockpickResultPayload;
import dev.artorias.obsidia.torture.registry.ModItems;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Picking a lock with a lockpick: a shackled player picks their own shackles, a searcher those of a prisoner (both also by clicking them in the inventory, {@link WornShackles}), any player picks a locked prison block
 * (a cage, also from inside, a pillory or a guillotine) in reach. The minigame runs on the picker's screen, but only the server knows the right angle of the pick, chosen at
 * random for each attempt to pick: the client sends a turn at an angle, the server answers how far the lock turns there
 * (fully close to the right angle, less and less farther away, both by the {@link LockDifficulty} of the lock), and the
 * client's release of the turn is judged by the server's clock: a full turn held for {@link #TURN_TICKS} opens the lock,
 * a stuck one wears the pick for as long as it is forced. The wear adds up over all turns and breaks the pick at
 * {@link #STRAIN_TICKS}; the next one is taken from anywhere in the inventory and the right angle stays. Packets flow
 * only during picking, one per press and release; nothing runs per tick. Everyone near sees the picker's arm swing at each turn and hears the pick go in, the turn, the
 * broken pick and the opened lock. Sessions live in memory only and end on success, the last broken pick, closing the
 * screen, leaving the game, or when the lock or the picker is no longer valid.
 */
public final class Lockpicking {
    /**
     * Range of the pick's angle, in degrees: 0 points right, 180 left.
     */
    public static final float MAX_ANGLE = 180.0F;
    /**
     * Ticks the lock takes to turn all the way.
     */
    public static final int TURN_TICKS = 10;
    /**
     * Ticks a pick can force a stuck lock before it breaks, all turns together.
     */
    public static final int STRAIN_TICKS = 30;
    /**
     * Ticks of network delay the server forgives when judging a release.
     */
    public static final int MARGIN_TICKS = 2;

    private static final int MILLIS_PER_TICK = 50;
    private static final double REACH_MARGIN = 1.0;
    private static final double WEARER_REACH_MARGIN = 4.0;
    private static final int START_SOUND_TICKS = 10;
    private static final int TURN_SOUND_TICKS = 4;
    private static final int MIN_WEAR = 1;
    private static final float START_VOLUME = 0.5F;
    private static final float START_PITCH = 1.7F;
    private static final float TURN_VOLUME = 0.6F;
    private static final float TURN_PITCH = 1.6F;
    private static final float BREAK_VOLUME = 0.8F;
    private static final float BREAK_PITCH = 1.4F;
    private static final float OPEN_VOLUME = 1.0F;
    private static final float OPEN_PITCH = 1.2F;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Long> STARTED_AT = new HashMap<>();
    private static final Map<UUID, Long> TURNED_AT = new HashMap<>();
    private static Runnable screen = () -> {
    };

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Lockpicking() {
    }

    /**
     * Sets what opens the lockpicking screen. Called by the client initializer, because common code cannot reference
     * client screens; on a dedicated server nothing is set.
     *
     * @param opener opens the screen on the client
     */
    public static void setScreen(Runnable opener) {
        screen = opener;
    }

    /**
     * Starts picking on both sides: the client opens the screen, the server starts a session with a new right angle.
     *
     * @param player the picker
     * @param hand   hand holding the lockpick
     * @param lock   position of the clicked part of the picked prison block, or {@code null} for the picker's shackles
     */
    public static void start(Player player, InteractionHand hand, @Nullable BlockPos lock) {
        if (player.level().isClientSide) {
            screen.run();
            return;
        }

        PrisonBlockEntity prison = lock == null ? null : Prisons.getPrison(player.level(), lock);
        Lock picked = prison == null ? Shackles.getLock(player) : prison.getLock();

        SESSIONS.put(player.getUUID(), new Session(hand, player.level().dimension(), lock, lock == null ? player : null, getDifficulty(picked),
                player.getRandom().nextFloat() * MAX_ANGLE));
        playStart(player);
    }

    /**
     * Starts picking worn shackles clicked on a prisoner or in an inventory, which it closes. Runs on the
     * server, which has the client open the screen.
     *
     * @param player the picker, carrying a lockpick
     * @param hand   hand holding the lockpick, or {@code null} to take lockpicks from the whole inventory
     * @param wearer the shackled entity, may be the picker
     */
    static void startOnShackles(ServerPlayer player, @Nullable InteractionHand hand, LivingEntity wearer) {
        if (hand == null)
            player.closeContainer();

        SESSIONS.put(player.getUUID(), new Session(hand, player.level().dimension(), null, wearer, getDifficulty(Shackles.getLock(wearer)),
                player.getRandom().nextFloat() * MAX_ANGLE));
        send(player, LockpickResultPayload.Result.STARTED, 0.0F);
        playStart(player);
    }

    /**
     * Lets everyone near hear the pick go in, at most once per {@code START_SOUND_TICKS} for each picker, so a changed
     * client that starts again and again cannot flood them.
     *
     * @param player the picker
     */
    private static void playStart(Player player) {
        if (isDue(STARTED_AT, player, START_SOUND_TICKS))
            playSound(player, SoundEvents.LEVER_CLICK, START_VOLUME, START_PITCH);
    }

    /**
     * Tells whether an effect others notice may play again for a picker, and notes the time if so, so repeated packets do
     * not multiply it.
     *
     * @param playedAt game time the effect last played, by picker
     * @param player   the picker
     * @param ticks    least ticks between two effects
     * @return {@code true} if it may play now
     */
    private static boolean isDue(Map<UUID, Long> playedAt, Player player, int ticks) {
        long now = player.level().getGameTime();
        Long last = playedAt.get(player.getUUID());

        if (last != null && now - last < ticks)
            return false;

        playedAt.put(player.getUUID(), now);
        return true;
    }

    /**
     * Returns how far the lock turns with the pick at an angle.
     *
     * @param angle the pick's angle
     * @param right the right angle
     * @param difficulty difficulty of the lock
     * @return 1 for a full turn down to 0
     */
    public static float getReach(float angle, float right, LockDifficulty difficulty) {
        float distance = Math.abs(angle - right);

        return Mth.clamp(1.0F - (distance - difficulty.getTolerance()) / difficulty.getFalloff(), 0.0F, 1.0F);
    }

    /**
     * Returns the difficulty of a lock.
     *
     * @param lock the lock, or {@code null} for shackles worn without one
     * @return the difficulty, medium without a lock
     */
    private static LockDifficulty getDifficulty(@Nullable Lock lock) {
        return lock == null ? LockDifficulty.MEDIUM : lock.difficulty();
    }

    /**
     * Starts a turn of the lock at an angle and answers how far it turns. Ignored while a turn is held.
     *
     * @param player the picker
     * @param angle  the pick's angle
     */
    public static void onTurn(ServerPlayer player, float angle) {
        Session session = getValidSession(player);

        if (session == null || session.turnStart >= 0 || !Float.isFinite(angle))
            return;

        session.turnStart = player.level().getGameTime();
        session.reach = getReach(Mth.clamp(angle, 0.0F, MAX_ANGLE), session.right, session.difficulty);
        send(player, LockpickResultPayload.Result.REACH, session.reach);

        if (!isDue(TURNED_AT, player, TURN_SOUND_TICKS))
            return;

        player.swing(session.hand == null ? InteractionHand.MAIN_HAND : session.hand, true);
        playSound(player, SoundEvents.CHAIN_STEP, TURN_VOLUME, TURN_PITCH);
    }

    /**
     * Ends a turn and judges it by the time held: a full turn held long enough opens the lock, a stuck one wears the
     * pick and breaks it once worn out, anything else lets the lock spring back. The wear leaves out the player's
     * latency, because the lock starts to turn on their screen only when the reach arrives, but every turn of a lock that
     * stops short wears it by at least {@code MIN_WEAR}, so angles cannot be tried for free.
     *
     * @param player the picker
     */
    public static void onRelease(ServerPlayer player) {
        Session session = getValidSession(player);

        if (session == null || session.turnStart < 0)
            return;

        long held = player.level().getGameTime() - session.turnStart;

        session.turnStart = -1;

        if (session.reach < 1.0F) {
            long latency = player.latency / MILLIS_PER_TICK;

            session.wear += (int) Mth.clamp(held - latency - Mth.ceil(session.reach * TURN_TICKS), MIN_WEAR, STRAIN_TICKS);
        }

        if (session.reach >= 1.0F && held >= TURN_TICKS - MARGIN_TICKS) {
            open(player, session);
        } else if (session.wear >= STRAIN_TICKS - MARGIN_TICKS) {
            breakPick(player, session);
        } else {
            send(player, LockpickResultPayload.Result.RESET, session.wear);
        }
    }

    /**
     * Ends the session when the picker closes the screen.
     *
     * @param player the picker
     */
    public static void onClose(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
    }

    /**
     * Ends the session of a leaving player. Called by the torture mixin at the head of {@code PlayerList.remove}.
     *
     * @param player the leaving player
     */
    public static void onLeave(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
        STARTED_AT.remove(player.getUUID());
        TURNED_AT.remove(player.getUUID());
    }

    /**
     * Returns the picker's session if the lock can still be picked: the picker is alive, not held by a pillory or a
     * guillotine and has a lockpick ({@link #getPick}), and the shackles are still worn, within reach of a picker who is not
     * shackled if they are not their own, or the picker is still in the dimension of the
     * prison block, which is still locked and in reach. Otherwise ends it and closes the screen.
     *
     * @param player the picker
     * @return the session, or {@code null}
     */
    private static @Nullable Session getValidSession(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());

        if (session == null) {
            send(player, LockpickResultPayload.Result.CLOSED, 0.0F);
            return null;
        }

        boolean valid = player.isAlive() && !Prisons.isHeld(player) && !getPick(player, session).isEmpty();

        if (valid && session.wearer != null) {
            valid = canPick(player, session.wearer);
        } else if (valid && session.lock != null && player.level().dimension() == session.dimension) {
            PrisonBlockEntity prison = Prisons.getPrison(player.level(), session.lock);

            valid = prison != null && prison.isLocked() && PlayerReach.canReachBlock(player, session.lock, REACH_MARGIN);
        } else {
            valid = false;
        }

        if (valid)
            return session;

        SESSIONS.remove(player.getUUID());
        send(player, LockpickResultPayload.Result.CLOSED, 0.0F);
        return null;
    }

    /**
     * Tells whether a player can still pick the shackles of an entity.
     *
     * @param player the picker
     * @param wearer the shackled entity
     * @return {@code true} for the own shackles, or those of an entity in reach while the picker wears none
     */
    private static boolean canPick(ServerPlayer player, LivingEntity wearer) {
        if (!Shackles.isShackled(wearer))
            return false;

        return wearer == player || wearer.isAlive() && wearer.level() == player.level() && !Shackles.isShackled(player)
                && PlayerReach.canReachEntity(player, wearer, WEARER_REACH_MARGIN);
    }

    /**
     * Returns the lockpicks in use: those in the session's hand, or the first ones in the inventory if the picking started
     * there.
     *
     * @param player  the picker
     * @param session the session
     * @return the stack, or empty if there are none
     */
    private static ItemStack getPick(ServerPlayer player, Session session) {
        if (session.hand != null) {
            ItemStack held = player.getItemInHand(session.hand);

            return held.is(ModItems.LOCKPICK) ? held : ItemStack.EMPTY;
        }

        Inventory inventory = player.getInventory();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(ModItems.LOCKPICK))
                return inventory.getItem(slot);
        }

        return ItemStack.EMPTY;
    }

    /**
     * Opens the picked lock: the shackles come off and go to the picker still bound, or the prison block is unlocked. The lock of
     * the shackles clicks for everyone near; a prison block does it by itself when it is unlocked.
     *
     * @param player  the picker
     * @param session the session
     */
    private static void open(ServerPlayer player, Session session) {
        SESSIONS.remove(player.getUUID());

        if (session.wearer != null) {
            Shackles.releaseTo(player, session.wearer);
            playSound(player, SoundEvents.IRON_TRAPDOOR_OPEN, OPEN_VOLUME, OPEN_PITCH);
        } else if (session.lock != null) {
            PrisonBlockEntity prison = Prisons.getPrison(player.level(), session.lock);

            if (prison != null)
                prison.setLocked(false);
        }

        send(player, LockpickResultPayload.Result.OPENED, 1.0F);
    }

    /**
     * Breaks the pick in use; picking goes on with the next one in that stack, or with another stack of the inventory, which
     * moves to the session's hand, if it has one.
     *
     * @param player  the picker
     * @param session the session
     */
    private static void breakPick(ServerPlayer player, Session session) {
        ItemStack stack = getPick(player, session);

        stack.shrink(1);
        session.wear = 0;
        playSound(player, SoundEvents.ITEM_BREAK, BREAK_VOLUME, BREAK_PITCH);

        if (!getPick(player, session).isEmpty() || session.hand != null && refillHand(player, session.hand)) {
            send(player, LockpickResultPayload.Result.BROKE, 0.0F);
        } else {
            SESSIONS.remove(player.getUUID());
            send(player, LockpickResultPayload.Result.BROKE_LAST, 0.0F);
        }
    }

    /**
     * Moves the first stack of lockpicks in the inventory to an emptied hand.
     *
     * @param player the picker
     * @param hand   the empty hand
     * @return {@code false} if no lockpicks are left
     */
    private static boolean refillHand(ServerPlayer player, InteractionHand hand) {
        Inventory inventory = player.getInventory();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(ModItems.LOCKPICK)) {
                player.setItemInHand(hand, inventory.removeItemNoUpdate(slot));
                return true;
            }
        }

        return false;
    }

    /**
     * Sends a result to the picker.
     *
     * @param player the picker
     * @param result the result
     * @param value  how far the lock turns for {@link LockpickResultPayload.Result#REACH}, the pick's wear for
     *               {@link LockpickResultPayload.Result#RESET}
     */
    private static void send(ServerPlayer player, LockpickResultPayload.Result result, float value) {
        ObsidiaNetworking.sendToPlayer(player, new LockpickResultPayload(result, value));
    }

    /**
     * Plays a picking sound at the picker for everyone near, the picker included.
     *
     * @param player the picker
     * @param sound  the sound
     * @param volume its volume
     * @param pitch  its pitch
     */
    private static void playSound(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /**
     * Picking of one player.
     */
    private static final class Session {
        private final @Nullable InteractionHand hand;
        private final ResourceKey<Level> dimension;
        private final @Nullable BlockPos lock;
        private final @Nullable LivingEntity wearer;
        private final LockDifficulty difficulty;
        private final float right;
        private long turnStart = -1;
        private float reach;
        private int wear;

        /**
         * Creates a session.
         *
         * @param hand      hand holding the lockpick, or {@code null} to take lockpicks from the inventory
         * @param dimension dimension the picking started in, where the picked prison block stands
         * @param lock      position of the clicked part of the picked prison block, or {@code null} for shackles
         * @param wearer    wearer of the picked shackles, or {@code null} for a prison block
         * @param difficulty difficulty of the lock
         * @param right     the right angle of the pick
         */
        private Session(@Nullable InteractionHand hand, ResourceKey<Level> dimension, @Nullable BlockPos lock,
                        @Nullable LivingEntity wearer, LockDifficulty difficulty, float right) {
            this.hand = hand;
            this.dimension = dimension;
            this.lock = lock;
            this.wearer = wearer;
            this.difficulty = difficulty;
            this.right = right;
        }
    }
}
