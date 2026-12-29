package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * Attempts of the prisoner on one seat of a prison block to get out alone, on the server. A player holds the sneak key for
 * {@link PrisonBreakConfig#escapeTime} seconds. Letting go of the key, being hurt or a block that no longer lets it out
 * ends the attempt, after which it has to wait {@link PrisonBreakConfig#escapeCooldown} seconds; nothing else happens to
 * it. A locked block lets nobody out. Shackles stay on and do not matter. Clients see a running attempt from the synced
 * data of the seat ({@link PrisonSeatEntity#isStruggling}).
 *
 * <p>A mob tries once, with a chance, when it is put on the seat ({@link #roll}): as soon as the block has closed, for the same
 * time and under the same conditions, then never again until it is put in anew.
 * Once out it runs away ({@link RunAwayGoal}).
 */
public final class Escape {
    private static final int PERCENT = 100;
    private static final String MOB_TAG = "MobEscape";
    private static final String NEXT_TAG = "NextEscape";
    private static final String MESSAGE = "message." + ObsidiaTorture.MOD_ID + ".escape_";

    private boolean held = true;
    private int hurtTime;
    private long nextAt;
    private boolean mobTries;

    /**
     * Creates the state of a seat nobody has tried to leave yet. A sneak key already held has to be pressed again.
     */
    public Escape() {
    }

    /**
     * Tells the clients when the next attempt can start, for the hint on the screen ({@link #canTry}): when the seat is
     * filled or loaded, when an attempt fails and when a player tries. Vanilla sends it only if it changed.
     *
     * @param seat the seat
     */
    void sync(PrisonSeatEntity seat) {
        seat.setEscapeAt(seat.getSettings().escapeTime > 0.0F ? this.nextAt : Long.MAX_VALUE);
    }

    /**
     * Tells whether the hint names the sneak key as the way out: it gets the prisoner out now or already does, or the block
     * is locked, where the key answers that it is. Told from synced state, the same on every side.
     *
     * @param seat the seat
     * @return {@code true} during an attempt, while one can start and while the block is locked, never where getting out
     *         alone is switched off
     */
    public static boolean canTry(PrisonSeatEntity seat) {
        if (seat.isStruggling())
            return true;

        PrisonBlockEntity prison = seat.getPrison();

        if (prison != null && prison.isLocked())
            return seat.getEscapeAt() != Long.MAX_VALUE;

        return seat.level().getGameTime() >= seat.getEscapeAt() && canGetOut(seat);
    }

    /**
     * Starts, continues or ends an attempt. Costs two field reads per tick of a player on a seat while it does not press
     * the key, and a look at the block while it tries.
     *
     * @param seat   the seat
     * @param player the player on it
     */
    public void tick(PrisonSeatEntity seat, Player player) {
        boolean sneaking = player.isShiftKeyDown();
        boolean pressed = sneaking && !this.held;
        boolean hurt = player.hurtTime > this.hurtTime;

        this.held = sneaking;
        this.hurtTime = player.hurtTime;

        if (seat.isStruggling()) {
            if (!sneaking || hurt || !canGetOut(seat))
                fail(seat, player);
            else if (seat.isStruggleOver())
                player.stopRiding();
        } else if (pressed) {
            start(seat, player);
        }
    }

    /**
     * Decides whether a mob just put on a seat will try to get out.
     *
     * @param seat the seat
     */
    public void roll(PrisonSeatEntity seat) {
        PrisonBreakConfig settings = seat.getSettings();

        setMobTries(settings.mobEscape && seat.level().random.nextInt(PERCENT) < settings.mobEscapeChance);
    }

    /**
     * Lets the mob on the seat try to get out, or keeps it from trying.
     *
     * @param tries whether it tries, once
     */
    public void setMobTries(boolean tries) {
        this.mobTries = tries;
    }

    /**
     * Starts, continues or ends the attempt of a mob. Costs one field read per tick of a mob that does not try.
     *
     * @param seat the seat
     * @param mob  the mob on it
     */
    public void tickMob(PrisonSeatEntity seat, Mob mob) {
        if (!this.mobTries)
            return;

        PrisonBlockEntity prison = seat.getPrison();
        boolean hurt = mob.hurtTime > this.hurtTime;

        this.hurtTime = mob.hurtTime;

        if (seat.isStruggling()) {
            if (hurt || !canGetOut(seat)) {
                this.mobTries = false;
                seat.setStruggle(0);
            } else if (seat.isStruggleOver()) {
                this.mobTries = false;
                mob.stopRiding();
                RunAwayGoal.start(mob, seat.position(), seat.getDirection());
            }
        } else if (seat.getSettings().escapeTime <= 0.0F || prison == null || prison.isLocked() || !seat.canEscape(prison)) {
            this.mobTries = false;
        } else if (!prison.isMoving()) {
            struggle(seat);
        }
    }

    /**
     * Starts an attempt of the configured length.
     *
     * @param seat the seat
     */
    private static void struggle(PrisonSeatEntity seat) {
        seat.setStruggle(Math.max(1, Math.round(seat.getSettings().escapeTime * SharedConstants.TICKS_PER_SECOND)));
    }

    /**
     * Starts an attempt, or tells the player why it cannot: the block is locked or the last attempt was too short ago.
     *
     * @param seat   the seat
     * @param player the player on it
     */
    private void start(PrisonSeatEntity seat, Player player) {
        long wait = this.nextAt - seat.level().getGameTime();
        String locked = Prisons.getLockedMessage(seat);

        sync(seat);

        if (seat.getSettings().escapeTime <= 0.0F)
            return;

        if (locked != null) {
            Shackles.fail(player, locked);
        } else if (canGetOut(seat)) {
            if (wait > 0L)
                showWait(player, wait);
            else
                struggle(seat);
        }
    }

    /**
     * Ends an attempt without success and starts the wait for the next one.
     *
     * @param seat   the seat
     * @param player the player on it
     */
    private void fail(PrisonSeatEntity seat, Player player) {
        long wait = getCooldown(seat);

        seat.setStruggle(0);
        this.nextAt = seat.level().getGameTime() + wait;
        sync(seat);

        if (wait > 0L && canGetOut(seat))
            showWait(player, wait);
    }

    /**
     * Tells a player how long it has to wait for the next attempt.
     *
     * @param player the player
     * @param ticks  the wait in ticks
     */
    private static void showWait(Player player, long ticks) {
        long seconds = (ticks + SharedConstants.TICKS_PER_SECOND - 1) / SharedConstants.TICKS_PER_SECOND;

        player.displayClientMessage(Component.translatable(MESSAGE + "wait", seconds).withStyle(ChatFormatting.RED), true);
    }

    /**
     * Tells whether the block lets a prisoner get out alone now.
     *
     * @param seat the seat
     * @return {@code true} if it is not locked, does not move and the seat allows it
     */
    private static boolean canGetOut(PrisonSeatEntity seat) {
        PrisonBlockEntity prison = seat.getPrison();

        return prison != null && !prison.isLocked() && !prison.isMoving() && seat.canEscape(prison);
    }

    /**
     * Returns the wait after a failed attempt.
     *
     * @param seat the seat
     * @return the wait in ticks
     */
    private static long getCooldown(PrisonSeatEntity seat) {
        return Math.round(seat.getSettings().escapeCooldown * SharedConstants.TICKS_PER_SECOND);
    }

    /**
     * Saves the wait with the seat, so leaving the game does not shorten it; an attempt running then counts as failed.
     * A mob that has not finished its attempt starts it again.
     *
     * @param seat the seat
     * @param tag  data of the seat
     */
    public void save(PrisonSeatEntity seat, CompoundTag tag) {
        if (this.mobTries) {
            tag.putBoolean(MOB_TAG, true);
            return;
        }

        long next = seat.isStruggling() ? seat.level().getGameTime() + getCooldown(seat) : this.nextAt;

        if (next > seat.level().getGameTime())
            tag.putLong(NEXT_TAG, next);
    }

    /**
     * Reads the wait back.
     *
     * @param seat the seat
     * @param tag  data of the seat
     */
    public void load(PrisonSeatEntity seat, CompoundTag tag) {
        this.nextAt = tag.getLong(NEXT_TAG);
        this.mobTries = tag.getBoolean(MOB_TAG);
        sync(seat);
    }
}
