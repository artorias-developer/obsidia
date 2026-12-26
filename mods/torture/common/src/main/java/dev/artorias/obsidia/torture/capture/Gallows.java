package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.GallowsBlock;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.network.s2c.BreakHardness;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the gallows as a prison on top of the shared ones ({@link Prisons}): the prisoner stands on the stool with
 * its neck in the noose by riding an invisible seat ({@link GallowsSeatEntity}) and never gets off by itself; the
 * gallows has no lock. A click on the stool kicks it away or sets it up again. After the {@code gallows.chokeDelay}
 * setting the hanged prisoner starts to choke: the {@code gallows.chokeDamagePercent} setting of its maximum health as
 * damage of the type {@code obsidia_torture:gallows} every second, through armour, until it dies or the stool stands
 * again, credited to whoever kicked the stool. The server does it all
 * in scheduled ticks of the block, one per second while somebody chokes; clients play the stool, the swing and the
 * sounds from the synced state.
 */
public final class Gallows {
    /**
     * Damage type of choking on the rope.
     */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ObsidiaTorture.REGISTRAR.id("gallows"));
    /**
     * Ticks between two hits of choking.
     */
    public static final int CHOKE_INTERVAL = 20;
    /**
     * Divisor turning a percent setting into a fraction.
     */
    private static final float PERCENT = 100.0F;

    private static volatile @Nullable BreakHardness serverBreakHardness;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Gallows() {
    }

    /**
     * Tells whether an entity is held by a gallows. Costs a field read and a type check.
     *
     * @param entity the entity
     * @return {@code true} if its neck is in a noose
     */
    public static boolean isHeld(Entity entity) {
        return entity.getVehicle() instanceof GallowsSeatEntity;
    }

    /**
     * Tells whether an entity hangs on a gallows: held by it with the stool kicked away. Other entities cost a field
     * read and a type check.
     *
     * @param entity the entity
     * @return {@code true} if it hangs by its neck
     */
    public static boolean isHanged(Entity entity) {
        return entity.getVehicle() instanceof GallowsSeatEntity seat && seat.getPrison() instanceof GallowsBlockEntity gallows && gallows.isKicked();
    }

    /**
     * Notes the death of an entity held by a gallows on its block entity, so every client lets the swing die down. Runs
     * on the server once per death; other entities cost a field read and a type check.
     *
     * @param entity the dead entity
     */
    public static void onDeath(LivingEntity entity) {
        if (entity.getVehicle() instanceof GallowsSeatEntity seat && seat.getPrison() instanceof GallowsBlockEntity gallows)
            gallows.onPrisonerDied();
    }

    /**
     * Tells why a gallows cannot take a prisoner: the prisoner is a baby, too small for the noose, the stool is kicked
     * away or someone else hangs there.
     *
     * @param level    level of the gallows
     * @param prison   block entity of the gallows
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    public static @Nullable String getFailure(Level level, PrisonBlockEntity prison, LivingEntity prisoner) {
        if (prisoner.isBaby())
            return "gallows_too_small";

        if (!(prison instanceof GallowsBlockEntity gallows) || gallows.isKicked())
            return "gallows_no_stool";

        return Prisons.getSeats(level, prison.getBlockPos()).isEmpty() ? null : "gallows_occupied";
    }

    /**
     * Puts a led prisoner on the stool on the server: creates the seat, moves the prisoner onto it, looking to the
     * front, and marks the noose taken.
     *
     * @param level    level of the gallows
     * @param gallows  block entity of the gallows
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    public static void hold(ServerLevel level, PrisonBlockEntity gallows, Player captor, LivingEntity prisoner) {
        Prisons.seat(level, gallows, captor, prisoner,
                new GallowsSeatEntity(level, gallows.getBlockPos(), gallows.getBlockState().getValue(GallowsBlock.FACING)));
    }

    /**
     * Handles a click on the stool: a standing one is kicked away, credited to the player, a fallen one set up again.
     * Both sides decide from the synced state and wait until the last movement of the stool has ended.
     * The kick schedules the start of choking.
     *
     * @param level  level of the gallows
     * @param main   position of its main part
     * @param player the player
     * @return success, so the arm swings, or consumed without anything while the stool still moves
     */
    public static ItemInteractionResult useStool(Level level, BlockPos main, Player player) {
        BlockState state = level.getBlockState(main);

        if (!(state.getBlock() instanceof GallowsBlock) || !(level.getBlockEntity(main) instanceof GallowsBlockEntity gallows)
                || !hasStoolStopped(level, gallows))
            return ItemInteractionResult.CONSUME;

        if (!level.isClientSide) {
            boolean kick = !state.getValue(GallowsBlock.KICKED);

            level.setBlock(main, state.setValue(GallowsBlock.KICKED, kick), Block.UPDATE_ALL);

            if (kick) {
                gallows.kick(player.getUUID());
                stopSwallowing(level, main);
                level.scheduleTick(main, state.getBlock(), Math.max(1, getChokeDelay()));
            } else {
                gallows.setBack();
            }
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Ends the meal or the drink of whoever starts to hang, on the server: nothing goes down a closed throat
     * ({@link Prisons#cannotSwallow}).
     *
     * @param level level of the gallows
     * @param main  position of its main part
     */
    private static void stopSwallowing(Level level, BlockPos main) {
        for (PrisonSeatEntity seat : Prisons.getSeats(level, main)) {
            if (seat.getFirstPassenger() instanceof LivingEntity prisoner)
                prisoner.stopUsingItem();
        }
    }

    /**
     * Tells whether the last movement of the stool has ended.
     *
     * @param level   level of the gallows
     * @param gallows block entity of the gallows
     * @return {@code true} if it never moved or its animation is over
     */
    private static boolean hasStoolStopped(Level level, GallowsBlockEntity gallows) {
        long moved = gallows.getStoolMovedAt();

        return moved == Long.MIN_VALUE || level.getGameTime() - moved >= (gallows.isKicked() ? GallowsBlockEntity.KICK_TICKS : GallowsBlockEntity.SET_TICKS);
    }

    /**
     * Runs at a scheduled tick of the main part: while the stool lies and somebody hangs, every hanged prisoner chokes
     * once a second, from {@link #getChokeDelay()} ticks after the kick on; a tick scheduled by an earlier kick waits for
     * that moment. Nothing is scheduled any more once the stool stands or nobody hangs.
     *
     * @param level level of the gallows
     * @param main  position of its main part
     * @param state state of the main part
     */
    public static void onTick(ServerLevel level, BlockPos main, BlockState state) {
        if (!state.getValue(GallowsBlock.KICKED) || !(level.getBlockEntity(main) instanceof GallowsBlockEntity gallows))
            return;

        boolean hanged = false;
        long wait = gallows.getKickedAt() == Long.MIN_VALUE ? 0 : gallows.getKickedAt() + getChokeDelay() - level.getGameTime();

        for (PrisonSeatEntity seat : Prisons.getSeats(level, main)) {
            for (Entity passenger : seat.getPassengers()) {
                if (!(passenger instanceof LivingEntity prisoner))
                    continue;

                hanged = true;

                if (wait <= 0)
                    choke(level, prisoner, gallows.getKicker());
            }
        }

        if (hanged)
            level.scheduleTick(main, state.getBlock(), wait > 0 ? (int) wait : CHOKE_INTERVAL);
    }

    /**
     * Returns the ticks from the kick until the prisoner starts to choke, from the {@code gallows.chokeDelay} setting.
     *
     * @return the delay in ticks
     */
    private static int getChokeDelay() {
        return Math.round(TortureConfig.get().gallows.chokeDelay * SharedConstants.TICKS_PER_SECOND);
    }

    /**
     * Hurts a hanged prisoner by choking: the {@code gallows.chokeDamagePercent} setting of its maximum health, nothing at
     * all when the setting is 0. Whoever kicked the stool gets the kill, like a player hitting it: its loot, its
     * experience and the death message name them. Choking also hurts a mob made invulnerable (the flag of commands,
     * also set on the prisoners of the test command), which keeps the flag; creative players do not choke.
     *
     * @param level    level of the gallows
     * @param prisoner the prisoner
     * @param kicker   id of the player who kicked the stool, or {@code null}
     */
    private static void choke(ServerLevel level, LivingEntity prisoner, @Nullable UUID kicker) {
        float damage = prisoner.getMaxHealth() * TortureConfig.get().gallows.chokeDamagePercent / PERCENT;

        if (damage <= 0.0F)
            return;

        Player player = kicker == null ? null : level.getPlayerByUUID(kicker);

        if (player != null)
            prisoner.setLastHurtByPlayer(player);

        boolean invulnerable = prisoner.isInvulnerable() && !(prisoner instanceof Player);

        if (invulnerable)
            prisoner.setInvulnerable(false);

        prisoner.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE)), damage);

        if (!prisoner.isDeadOrDying())
            prisoner.setInvulnerable(invulnerable || prisoner.isInvulnerable());
    }

    /**
     * Returns how much of a gallows a player breaks per tick: nothing for a hanged one, whose hands are bound, otherwise
     * vanilla's formula with the hardness of the {@code gallows.breakHardness} setting, or of
     * {@code gallows.occupiedBreakHardness} while a prisoner is held in it ({@link Prisons#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param main   position of the main part
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player, BlockPos main) {
        if (Prisons.isHeld(player))
            return 0.0F;

        return Prisons.getDestroyProgress(state, player, serverBreakHardness, TortureConfig.get().gallows,
                Prisons.isOccupied(player.level(), main));
    }

    /**
     * Keeps the hardness a remote server sent, or forgets it when the client plays on its own server.
     *
     * @param hardness the server's hardnesses, or {@code null} to use the own settings
     */
    static void setServerBreakHardness(@Nullable BreakHardness hardness) {
        serverBreakHardness = hardness;
    }
}
