package dev.artorias.obsidia.torture.block.entity;

import dev.artorias.obsidia.torture.block.GallowsBlock;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Block entity of the main part of a gallows. Besides what every prison keeps ({@link PrisonBlockEntity}, a gallows has
 * no lock), it saves and syncs the game times when the stool was last kicked away and set up again, sent once per click
 * to everyone who sees the gallows: every client plays the fall of the stool and the swing of the hanged body from them,
 * so a player who comes into view or joins mid-way sees the same moment as everybody else. The time the hanged prisoner
 * died is saved and synced the same way, once per death, so the swing dies down with the dying body. A client that sees the stool
 * move notes its own time at once and plays the sounds, the synced time arriving with the next packet. The server also
 * saves, never syncs, who kicked the stool, to credit the death.
 */
public class GallowsBlockEntity extends PrisonBlockEntity {
    /**
     * Length of the kicking animation of the stool, in ticks.
     */
    public static final float KICK_TICKS = 12.5F;
    /**
     * Length of the animation that sets the stool up again, in ticks.
     */
    public static final float SET_TICKS = 13.0F;

    private static final String KICKED_AT_KEY = "kicked_at";
    private static final String SET_BACK_AT_KEY = "set_back_at";
    private static final String KICKER_KEY = "kicker";
    private static final String DIED_AT_KEY = "died_at";
    private static final float DEATH_FADE_TICKS = 20.0F;
    private static final float ONSET_TICKS = 12.0F;
    private static final float SWING_AMPLITUDE = 7.0F * Mth.DEG_TO_RAD;
    private static final float SWING_PERIOD_SECONDS = 3.0F;
    private static final float SWING_DECAY_SECONDS = 5.0F;
    private static final float SWAY_AMPLITUDE = 3.5F * Mth.DEG_TO_RAD;
    private static final float SWAY_PERIOD_SECONDS = 3.4F;
    private static final float SWAY_PHASE = 1.2F;
    private static final float TWIST_AMPLITUDE = 8.0F * Mth.DEG_TO_RAD;
    private static final float TWIST_PERIOD_SECONDS = 4.7F;
    private static final float TWIST_PHASE = 0.5F;
    private static final float SLOW_DECAY_SECONDS = 9.0F;
    private static final float SWING_END_TICKS = 1200.0F;
    private static final float WEAKEST_SWING = 0.3F;
    private static final float STRUGGLE_SWING = 5.0F * Mth.DEG_TO_RAD;
    private static final float STRUGGLE_SWING_HERTZ = 0.9F;
    private static final float STRUGGLE_TWIST = 8.0F * Mth.DEG_TO_RAD;
    private static final float STRUGGLE_TWIST_HERTZ = 0.55F;
    private static final float STRUGGLE_SWAY = 3.0F * Mth.DEG_TO_RAD;
    private static final float STRUGGLE_SWAY_HERTZ = 0.7F;
    private static final float PHASE_TWIST = 0.7F;
    private static final float PHASE_SWAY = 1.3F;
    private static final float BURST_PERIOD_SECONDS = 3.1F;
    private static final float BURST_BEAT_SECONDS = 1.7F;
    private static final float BURST_MIDDLE = 0.5F;
    private static final float BURST_PERIOD_SHARE = 0.3F;
    private static final float BURST_BEAT_SHARE = 0.2F;
    private static final float BURST_FLOOR = 0.25F;
    private static final float GOLDEN_RATIO = 0.618034F;
    private static final int ROPE_TICK = 1;
    private static final int LAND_TICK = 8;
    private static final int BOUNCE_TICK = 11;
    private static final int[] CREAK_TICKS = {15, 45, 75};
    private static final float[] CREAK_VOLUMES = {0.5F, 0.35F, 0.25F};
    private static final int STAND_TICK = 13;
    private static final float KICK_VOLUME = 1.0F;
    private static final float KICK_PITCH = 0.8F;
    private static final float ROPE_VOLUME = 0.8F;
    private static final float ROPE_PITCH = 0.6F;
    private static final float LAND_VOLUME = 0.7F;
    private static final float BOUNCE_VOLUME = 0.3F;
    private static final float LAND_PITCH = 0.7F;
    private static final float CREAK_PITCH = 0.5F;
    private static final float STAND_VOLUME = 1.0F;
    private static final float STAND_PITCH = 0.9F;

    private long kickedAt = Long.MIN_VALUE;
    private long setBackAt = Long.MIN_VALUE;
    private long diedAt = Long.MIN_VALUE;
    private @Nullable UUID kicker;
    private @Nullable GallowsSeatEntity seat;

    /**
     * Creates the block entity of a gallows.
     *
     * @param pos   position of the main part
     * @param state state of the main part
     */
    public GallowsBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GALLOWS, pos, state);
    }

    /**
     * Takes the new state of the main part, see {@link PrisonBlockEntity#setBlockState}; on a client, when the stool is
     * kicked away or set up, it also notes the game time for that movement and plays its sounds.
     *
     * @param state new state of the main part
     */
    @Override
    public void setBlockState(BlockState state) {
        boolean was = isKicked();

        super.setBlockState(state);

        if (this.level == null || !this.level.isClientSide || isKicked() == was)
            return;

        if (isKicked()) {
            this.kickedAt = this.level.getGameTime();
            playKickSounds();
        } else {
            this.setBackAt = this.level.getGameTime();
            playLater(SoundEvents.WOOD_PLACE, STAND_VOLUME, STAND_PITCH, STAND_TICK);
        }
    }

    /**
     * Tells whether the stool is kicked away.
     *
     * @return {@code true} if it lies in front of the gallows
     */
    public boolean isKicked() {
        return getBlockState().getValue(GallowsBlock.KICKED);
    }

    /**
     * Notes on the server that a player kicked the stool away now, saves it and sends the time to everyone who sees the
     * gallows.
     *
     * @param player id of the player
     */
    public void kick(UUID player) {
        if (this.level == null)
            return;

        this.kickedAt = this.level.getGameTime();
        this.kicker = player;
        update();
    }

    /**
     * Notes on the server that the stool was set up again now, saves it and sends the time to everyone who sees the
     * gallows.
     */
    public void setBack() {
        if (this.level == null)
            return;

        this.setBackAt = this.level.getGameTime();
        update();
    }

    /**
     * Notes on the server that the hanged prisoner died now, saves it and sends the time to everyone who sees the
     * gallows, so the swing dies down.
     */
    public void onPrisonerDied() {
        if (this.level == null)
            return;

        this.diedAt = this.level.getGameTime();
        update();
    }

    /**
     * Returns the game time when the stool was last kicked away.
     *
     * @return the time, or {@link Long#MIN_VALUE} if never
     */
    public long getKickedAt() {
        return this.kickedAt;
    }

    /**
     * Returns the game time when the stool last moved, kicked away or set up.
     *
     * @return the time, or {@link Long#MIN_VALUE} if never
     */
    public long getStoolMovedAt() {
        return Math.max(this.kickedAt, this.setBackAt);
    }

    /**
     * Returns the player who last kicked the stool away. Server only.
     *
     * @return the id of the player, or {@code null}
     */
    public @Nullable UUID getKicker() {
        return this.kicker;
    }

    /**
     * Returns how long ago the stool was kicked away while it lies, or set up while it stands.
     *
     * @param partialTick fraction of the current tick
     * @return the time in ticks, or {@link #NEVER_MOVED}
     */
    public float getStoolTicks(float partialTick) {
        long at = isKicked() ? this.kickedAt : this.setBackAt;

        return this.level == null || at == Long.MIN_VALUE ? NEVER_MOVED : this.level.getGameTime() - at + partialTick;
    }

    /**
     * Returns the angles the noose and the hanged body swing by around the bottom of the beam, as the rotations of a
     * bone: X forwards for a positive angle, a pendulum pushed by the kick; Z sideways and Y a twist of the rope, both
     * weaker and slower with periods of their own, so the body wanders in changing ovals and turns a little. All die
     * down, the swing forwards faster, and stop after 1200 ticks; the pendulum is as strong as the hanged prisoner
     * ({@link GallowsSeatEntity#getStrength}), down to {@code WEAKEST_SWING} of it for a dying one, and full for an empty
     * noose. A living prisoner also struggles as long as it hangs: it sways in bursts ({@link #getStruggleBurst}), growing
     * with its strength. All but the push of the kick itself sets in smoothly ({@link #getOnset}), so nothing jumps at the
     * kick. Everything comes back to rest while
     * the stool is set up again or, over vanilla's death animation (20 ticks), after the prisoner died. Counted from the
     * synced times and the health vanilla syncs, so every client shows the same.
     *
     * @param partialTick fraction of the current tick
     * @param hanged      the prisoner hanging here, or {@code null} for an empty noose
     * @param angles      receives the angles around X, Y and Z, in radians
     * @return {@code true} if the body swings, otherwise the angles are all 0
     */
    public boolean getSwing(float partialTick, @Nullable LivingEntity hanged, Vector3f angles) {
        angles.zero();

        float since = getKickTicks(partialTick);
        float rest = since < 0.0F ? 0.0F : getRest(partialTick);

        if (rest <= 0.0F)
            return false;

        float seconds = since / SharedConstants.TICKS_PER_SECOND;
        float onset = getOnset(since);
        float strength = hanged != null && hanged.getVehicle() instanceof GallowsSeatEntity seat ? seat.getStrength(hanged, partialTick) : -1.0F;

        if (since <= SWING_END_TICKS) {
            float weight = strength < 0.0F ? 1.0F : WEAKEST_SWING + (1.0F - WEAKEST_SWING) * strength;
            float slow = weight * (float) Math.exp(-seconds / SLOW_DECAY_SECONDS);

            angles.set(weight * SWING_AMPLITUDE * (float) Math.exp(-seconds / SWING_DECAY_SECONDS) * Mth.sin(seconds / SWING_PERIOD_SECONDS * Mth.TWO_PI),
                    onset * slow * TWIST_AMPLITUDE * Mth.sin(seconds / TWIST_PERIOD_SECONDS * Mth.TWO_PI + TWIST_PHASE),
                    onset * slow * SWAY_AMPLITUDE * Mth.sin(seconds / SWAY_PERIOD_SECONDS * Mth.TWO_PI + SWAY_PHASE));
        }

        if (strength > 0.0F) {
            float phase = getStrugglePhase(hanged);
            float burst = onset * strength * getStruggleBurst(seconds, phase);

            angles.add(burst * STRUGGLE_SWING * Mth.sin(seconds * STRUGGLE_SWING_HERTZ * Mth.TWO_PI + phase),
                    burst * STRUGGLE_TWIST * Mth.sin(seconds * STRUGGLE_TWIST_HERTZ * Mth.TWO_PI + phase * PHASE_TWIST),
                    burst * STRUGGLE_SWAY * Mth.sin(seconds * STRUGGLE_SWAY_HERTZ * Mth.TWO_PI + phase * PHASE_SWAY));
        }

        angles.mul(rest);
        return true;
    }

    /**
     * Returns how hard the prisoner hanging here struggles now: its strength ({@link GallowsSeatEntity#getStrength}),
     * setting in smoothly after the kick ({@link #getOnset}) and brought to rest with the swing while the stool is set
     * up again or after it died. Client only.
     *
     * @param partialTick fraction of the current tick
     * @param hanged      the prisoner
     * @return 0 while it stands on the stool, hangs from another gallows or has no strength left, otherwise up to 1
     */
    public float getStruggle(float partialTick, LivingEntity hanged) {
        float since = getKickTicks(partialTick);

        if (since < 0.0F || !(hanged.getVehicle() instanceof GallowsSeatEntity seat) || seat.getPrison() != this)
            return 0.0F;

        float rest = getRest(partialTick);

        return rest <= 0.0F ? 0.0F : getOnset(since) * rest * seat.getStrength(hanged, partialTick);
    }

    /**
     * Returns the time since the stool was last kicked away, whether it lies or was set up since.
     *
     * @param partialTick fraction of the current tick
     * @return the time in ticks, negative if it was never kicked
     */
    public float getKickTicks(float partialTick) {
        return this.level == null || this.kickedAt == Long.MIN_VALUE ? -1.0F : this.level.getGameTime() - this.kickedAt + partialTick;
    }

    /**
     * Returns how far the hanging has set in after the kick, easing in and out over {@code ONSET_TICKS}, so the pose on
     * the stool passes smoothly into the struggle.
     *
     * @param since ticks since the kick
     * @return the share, 0 at the kick and 1 from the end of the onset on
     */
    private static float getOnset(float since) {
        float share = Mth.clamp(since / ONSET_TICKS, 0.0F, 1.0F);

        return share * share * (3.0F - 2.0F * share);
    }

    /**
     * Returns how much of the pose on the stool is left (the turned head, the legs of a four-legged model drawn
     * together, a flinch): all of it while the prisoner stands on the stool, passing smoothly into the struggle after
     * the kick ({@link #getOnset}) and coming back as the stool is set up again. From the synced times, the same on every
     * client.
     *
     * @param partialTick fraction of the current tick
     * @return 1 on the stool, 0 for a hanged prisoner
     */
    public float getStanding(float partialTick) {
        float since = getKickTicks(partialTick);

        if (since < 0.0F)
            return isKicked() ? 0.0F : 1.0F;

        return 1.0F - (isKicked() ? getOnset(since) : getRest(partialTick));
    }

    /**
     * Returns the phase the struggle of a prisoner starts from, taken from its entity id, the same on every client, so
     * two prisoners side by side do not move alike.
     *
     * @param hanged the prisoner
     * @return the phase in radians
     */
    public static float getStrugglePhase(Entity hanged) {
        return Mth.frac(hanged.getId() * GOLDEN_RATIO) * Mth.TWO_PI;
    }

    /**
     * Returns how much a hanged prisoner of full strength struggles at a moment: bursts of a few seconds, between them
     * a little, from the sum of two slow waves; the same moment on every client.
     *
     * @param seconds seconds since the kick
     * @param phase   phase of the prisoner ({@link #getStrugglePhase})
     * @return the share of the full struggle, 0 to 1
     */
    public static float getStruggleBurst(float seconds, float phase) {
        float wave = BURST_MIDDLE + BURST_PERIOD_SHARE * Mth.sin(seconds / BURST_PERIOD_SECONDS * Mth.TWO_PI + phase)
                + BURST_BEAT_SHARE * Mth.sin(seconds / BURST_BEAT_SECONDS * Mth.TWO_PI + phase * PHASE_TWIST);

        return BURST_FLOOR + (1.0F - BURST_FLOOR) * wave * wave;
    }

    /**
     * Returns how much of the swing and the struggle is left: all of it while the stool lies, less and less while it is
     * set up again and over vanilla's death animation after the prisoner died.
     *
     * @param partialTick fraction of the current tick
     * @return the share, 0 to 1
     */
    private float getRest(float partialTick) {
        if (this.level == null)
            return 0.0F;

        float rest = 1.0F;

        if (!isKicked()) {
            if (this.setBackAt < this.kickedAt)
                return 0.0F;

            rest = 1.0F - (this.level.getGameTime() - this.setBackAt + partialTick) / SET_TICKS;
        }

        if (this.diedAt >= this.kickedAt)
            rest = Math.min(rest, 1.0F - (this.level.getGameTime() - this.diedAt + partialTick) / DEATH_FADE_TICKS);

        return Math.max(0.0F, rest);
    }

    /**
     * Returns the seat whose prisoner a client last saw hang here. Client only.
     *
     * @return the seat, or {@code null}
     */
    public @Nullable GallowsSeatEntity getSeat() {
        return this.seat;
    }

    /**
     * Notes on a client the seat whose prisoner hangs here, so the renderer finds it without searching.
     *
     * @param seat the seat
     */
    public void setSeat(GallowsSeatEntity seat) {
        this.seat = seat;
    }

    /**
     * The noose makes no sound when a prisoner is put in or taken out.
     *
     * @param level unused
     * @param open  unused
     */
    @Override
    protected void playMoveSounds(Level level, boolean open) {
    }

    /**
     * Plays the sounds of a kick at their moments of the animation and of the swing: the kick, the rope pulled tight,
     * the stool landing and bouncing, then the beam creaking at the first swings.
     */
    private void playKickSounds() {
        playLater(SoundEvents.WOOD_HIT, KICK_VOLUME, KICK_PITCH, 0);
        playLater(SoundEvents.LEASH_KNOT_PLACE, ROPE_VOLUME, ROPE_PITCH, ROPE_TICK);
        playLater(SoundEvents.WOODEN_TRAPDOOR_CLOSE, LAND_VOLUME, LAND_PITCH, LAND_TICK);
        playLater(SoundEvents.WOODEN_TRAPDOOR_CLOSE, BOUNCE_VOLUME, LAND_PITCH, BOUNCE_TICK);

        for (int i = 0; i < CREAK_TICKS.length; i++) {
            playLater(SoundEvents.LADDER_STEP, CREAK_VOLUMES[i], CREAK_PITCH, CREAK_TICKS[i]);
        }
    }

    /**
     * Saves the times of the stool, of the death of the prisoner and who kicked the stool.
     *
     * @param tag        tag to write to
     * @param registries registry access
     */
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        if (this.kickedAt != Long.MIN_VALUE)
            tag.putLong(KICKED_AT_KEY, this.kickedAt);

        if (this.setBackAt != Long.MIN_VALUE)
            tag.putLong(SET_BACK_AT_KEY, this.setBackAt);

        if (this.diedAt != Long.MIN_VALUE)
            tag.putLong(DIED_AT_KEY, this.diedAt);

        if (this.kicker != null)
            tag.putUUID(KICKER_KEY, this.kicker);
    }

    /**
     * Reads the times of the stool, of the death of the prisoner and who kicked the stool, from the save or, without the
     * kicker, from the server.
     *
     * @param tag        tag to read from
     * @param registries registry access
     */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.kickedAt = tag.contains(KICKED_AT_KEY) ? tag.getLong(KICKED_AT_KEY) : Long.MIN_VALUE;
        this.setBackAt = tag.contains(SET_BACK_AT_KEY) ? tag.getLong(SET_BACK_AT_KEY) : Long.MIN_VALUE;
        this.diedAt = tag.contains(DIED_AT_KEY) ? tag.getLong(DIED_AT_KEY) : Long.MIN_VALUE;
        this.kicker = tag.hasUUID(KICKER_KEY) ? tag.getUUID(KICKER_KEY) : null;
    }

    /**
     * Sends the times of the stool and of the death with the chunk and on change, but not who kicked the stool.
     *
     * @param registries registry access
     * @return the synced data of the block
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);

        tag.remove(KICKER_KEY);
        return tag;
    }

    /**
     * Opening or closing the gallows moves nothing.
     *
     * @param open unused
     * @return always 0
     */
    @Override
    protected int getMoveTicks(boolean open) {
        return 0;
    }
}
