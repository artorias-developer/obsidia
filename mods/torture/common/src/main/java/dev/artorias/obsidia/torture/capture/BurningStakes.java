package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.block.entity.BurningStakeBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.BurningStakeSeatEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.network.s2c.BreakHardness;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the burning stake as a prison on top of the shared ones ({@link Prisons}): the prisoner stands on the step
 * with its back against the post and its hands tied behind it by riding an invisible seat
 * ({@link BurningStakeSeatEntity}) and never gets off by itself; the stake has no lock. It is lit like a campfire, with
 * flint and steel, a fire charge or a burning projectile, and put out with a shovel or a water bucket. After the
 * {@code burningStake.igniteDelay} setting the fire reaches the prisoner: it catches fire and takes the
 * {@code burningStake.fireDamagePercent} setting of the health it had then ({@link PrisonSeatEntity#getExecutionHealth}) as fire damage every second until it dies or the fire is put out, credited to
 * whoever lit the stake; whoever else stands in the fire takes the same share of its maximum health like in a fire block. The server does it
 * all in scheduled ticks of the block, one per second while a prisoner burns; clients draw the fire from the synced
 * state.
 */
public final class BurningStakes {
    /**
     * Ticks between two hits of the fire.
     */
    public static final int BURN_INTERVAL = 20;

    private static final float PERCENT = 100.0F;
    private static final int FIRE_SECONDS = 8;
    private static final float SOUND_VOLUME = 1.0F;
    private static final float SOUND_PITCH = 0.8F;
    private static final float SOUND_PITCH_SPREAD = 0.4F;
    private static final float WATER_PITCH = 1.0F;

    private static volatile @Nullable BreakHardness serverBreakHardness;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private BurningStakes() {
    }

    /**
     * Tells whether an entity is tied to a burning stake. Costs a field read and a type check.
     *
     * @param entity the entity
     * @return {@code true} if it is held by one
     */
    public static boolean isHeld(Entity entity) {
        return entity.getVehicle() instanceof BurningStakeSeatEntity;
    }

    /**
     * Tells why a burning stake cannot take a prisoner: the prisoner is a baby, too small for the post, or someone else
     * is tied to it.
     *
     * @param level    level of the stake
     * @param main     position of its main part
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    public static @Nullable String getFailure(Level level, BlockPos main, LivingEntity prisoner) {
        if (prisoner.isBaby())
            return "burning_stake_too_small";

        return Prisons.getSeats(level, main).isEmpty() ? null : "burning_stake_occupied";
    }

    /**
     * Ties a led prisoner to the post on the server: creates the seat, moves the prisoner onto it, looking to the
     * front, and marks the stake taken. If the stake already burns long enough, the fire reaches the prisoner at once.
     *
     * @param level    level of the stake
     * @param stake    block entity of the stake
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    public static void hold(ServerLevel level, PrisonBlockEntity stake, Player captor, LivingEntity prisoner) {
        Prisons.seat(level, stake, captor, prisoner,
                new BurningStakeSeatEntity(level, stake.getBlockPos(), stake.getBlockState().getValue(BurningStakeBlock.FACING)));

        if (stake instanceof BurningStakeBlockEntity burning)
            burning.setBurning(false);

        if (stake.getBlockState().getValue(BurningStakeBlock.LIT))
            level.scheduleTick(stake.getBlockPos(), stake.getBlockState().getBlock(), 1);
    }

    /**
     * Handles a right click with an item that lights the stake (flint and steel, a fire charge) or puts it out (a
     * shovel, a water bucket), like a campfire. Both sides decide from the synced state and play the sound for the
     * clicking player, the server for everyone else; only the server changes the state. In adventure mode it does nothing,
     * see {@link #mayUseFireItem}.
     *
     * @param stack  item in the hand
     * @param level  level of the stake
     * @param main   position of its main part
     * @param player player using the item
     * @param hand   hand of the click
     * @return success, so the arm swings, consumed without anything for such an item that has nothing to do (lighting a
     *         burning stake, adventure mode), so it neither unties the prisoner nor sets fire beside the stake, or passed for other items
     */
    public static InteractionResult useFireItem(ItemStack stack, Level level, BlockPos main, Player player, InteractionHand hand) {
        BlockState state = level.getBlockState(main);

        if (!(state.getBlock() instanceof BurningStakeBlock))
            return InteractionResult.PASS;

        boolean lit = state.getValue(BurningStakeBlock.LIT);

        if (isFireItem(stack) && !mayUseFireItem(player, stack, level, main))
            return InteractionResult.CONSUME;

        if (!lit && stack.is(Items.FLINT_AND_STEEL)) {
            level.playSound(player, main, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, SOUND_VOLUME, level.getRandom().nextFloat() * SOUND_PITCH_SPREAD + SOUND_PITCH);
            setLit(level, main, player, true);
            stack.hurtAndBreak(1, player, user -> user.broadcastBreakEvent(hand));
        } else if (!lit && stack.is(Items.FIRE_CHARGE)) {
            level.playSound(player, main, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, SOUND_VOLUME, level.getRandom().nextFloat() * SOUND_PITCH_SPREAD + SOUND_PITCH);
            setLit(level, main, player, true);

            if (!player.getAbilities().instabuild)
                stack.shrink(1);
        } else if (lit && stack.is(ItemTags.SHOVELS)) {
            level.playSound(player, main, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, SOUND_VOLUME, WATER_PITCH);
            setLit(level, main, player, false);
            stack.hurtAndBreak(1, player, user -> user.broadcastBreakEvent(hand));
        } else if (lit && stack.is(Items.WATER_BUCKET)) {
            level.playSound(player, main, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, SOUND_VOLUME, WATER_PITCH);
            level.playSound(player, main, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, SOUND_VOLUME, WATER_PITCH);
            setLit(level, main, player, false);

            if (!level.isClientSide)
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
        } else if (isFireItem(stack)) {
            return InteractionResult.CONSUME;
        } else {
            return InteractionResult.PASS;
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Tells whether an item lights a burning stake or puts it out.
     *
     * @param stack the item
     * @return {@code true} for flint and steel, a fire charge, a shovel or a water bucket
     */
    static boolean isFireItem(ItemStack stack) {
        return stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE) || stack.is(ItemTags.SHOVELS) || stack.is(Items.WATER_BUCKET);
    }

    /**
     * Tells whether a player may light a stake or put it out with an item, by vanilla's rule for items used on blocks: not in
     * adventure mode, unless the item is allowed on the block ({@code CanPlaceOn}).
     *
     * @param player the player
     * @param stack  the item
     * @param level  level of the stake
     * @param main   position of its main part
     * @return {@code true} if the player may
     */
    static boolean mayUseFireItem(Player player, ItemStack stack, Level level, BlockPos main) {
        return player.mayBuild() || stack.hasAdventureModePlaceTagForBlock(
                level.registryAccess().registryOrThrow(Registries.BLOCK), new BlockInWorld(level, main, false));
    }

    /**
     * Lights an unlit stake on the server without an item, with the sound of flint and steel for everyone, credited to
     * a player. Used by the autopilot of the test command.
     *
     * @param level  level of the stake
     * @param main   position of its main part
     * @param player player credited with the fire, or {@code null}
     */
    public static void light(Level level, BlockPos main, @Nullable Player player) {
        BlockState state = level.getBlockState(main);

        if (level.isClientSide || !(state.getBlock() instanceof BurningStakeBlock) || state.getValue(BurningStakeBlock.LIT))
            return;

        level.playSound(null, main, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, SOUND_VOLUME, level.getRandom().nextFloat() * SOUND_PITCH_SPREAD + SOUND_PITCH);
        setLit(level, main, player, true);
    }

    /**
     * Lights the stake hit by a burning projectile on the server, like a campfire.
     *
     * @param level      level of the stake
     * @param main       position of its main part
     * @param projectile the projectile
     */
    public static void onProjectileHit(Level level, BlockPos main, Projectile projectile) {
        if (level.isClientSide || !projectile.isOnFire() || !projectile.mayInteract(level, main))
            return;

        BlockState state = level.getBlockState(main);

        if (state.getBlock() instanceof BurningStakeBlock && !state.getValue(BurningStakeBlock.LIT))
            setLit(level, main, projectile.getOwner() instanceof Player player ? player : null, true);
    }

    /**
     * Lights the stake or puts it out on the server; the other parts follow through the block's {@code updateShape} and
     * every side notes the change of the fire ({@link BurningStakeBlockEntity#setBlockState}). Lighting notes who lit
     * it, makes the fire grow until the moment it reaches the prisoner ({@link BurningStakeBlockEntity#setGrowTicks})
     * and schedules that moment; putting it out puts out the prisoner too.
     *
     * @param level  level of the stake
     * @param main   position of its main part
     * @param player player who did it, or {@code null}
     * @param lit    whether to light it
     */
    private static void setLit(Level level, BlockPos main, @Nullable Player player, boolean lit) {
        if (level.isClientSide)
            return;

        BlockState state = level.getBlockState(main);

        if (lit && level.getBlockEntity(main) instanceof BurningStakeBlockEntity growing)
            growing.setGrowTicks(getIgniteDelay());

        level.setBlock(main, state.setValue(BurningStakeBlock.LIT, lit), Block.UPDATE_ALL);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, main);

        if (!lit) {
            for (PrisonSeatEntity seat : Prisons.getSeats(level, main)) {
                for (Entity prisoner : seat.getPassengers()) {
                    prisoner.clearFire();
                }
            }
        }

        if (!(level.getBlockEntity(main) instanceof BurningStakeBlockEntity stake))
            return;

        stake.setLighter(lit && player != null ? player.getUUID() : stake.getLighter());

        if (lit)
            level.scheduleTick(main, state.getBlock(), Math.max(1, getIgniteDelay()));
    }

    /**
     * Runs at a scheduled tick of the main part: while the stake burns and somebody is tied to it, the fire hurts every
     * prisoner once a second, from {@link #getIgniteDelay()} ticks after lighting on; a tick scheduled earlier waits for
     * that moment. Whether the fire hurts anybody is noted for the clients. Once every prisoner is dead (burnt or killed otherwise, seen at the latest at the next such tick) the
     * fire goes out by itself. Nothing is scheduled any more once the fire is out or nobody is tied.
     *
     * @param level level of the stake
     * @param main  position of its main part
     * @param state state of the main part
     */
    public static void onTick(ServerLevel level, BlockPos main, BlockState state) {
        if (!state.getValue(BurningStakeBlock.LIT) || !(level.getBlockEntity(main) instanceof BurningStakeBlockEntity stake))
            return;

        boolean tied = false;
        boolean died = false;
        boolean burning = false;
        long wait = stake.getFireChangedAt() == Long.MIN_VALUE ? 0 : stake.getFireChangedAt() + getIgniteDelay() - level.getGameTime();

        for (PrisonSeatEntity seat : Prisons.getSeats(level, main)) {
            for (Entity passenger : seat.getPassengers()) {
                if (!(passenger instanceof LivingEntity prisoner))
                    continue;

                if (!prisoner.isDeadOrDying() && wait <= 0)
                    burning |= burn(level, prisoner, seat.getExecutionHealth(prisoner, stake.getFireChangedAt()), stake.getLighter());

                if (prisoner.isDeadOrDying()) {
                    died = true;
                } else {
                    tied = true;
                }
            }
        }

        stake.setBurning(burning);

        if (died && !tied) {
            setLit(level, main, null, false);
            return;
        }

        if (tied)
            level.scheduleTick(main, state.getBlock(), wait > 0 ? (int) wait : BURN_INTERVAL);
    }

    /**
     * Returns the ticks from lighting until the fire reaches the prisoner, from the {@code burningStake.igniteDelay}
     * setting.
     *
     * @return the delay in ticks
     */
    private static int getIgniteDelay() {
        return Math.round(TortureConfig.get().burningStake.igniteDelay * SharedConstants.TICKS_PER_SECOND);
    }

    /**
     * Returns the damage of one hit of the fire: the {@code burningStake.fireDamagePercent} setting of a health.
     *
     * @param health health of the prisoner when it started to burn, or maximum health of whoever else stands in the fire
     * @return the damage in health points
     */
    private static float getFireDamage(float health) {
        return health * TortureConfig.get().burningStake.fireDamagePercent / PERCENT;
    }

    /**
     * Burns a prisoner: hurts it with fire damage of {@link #getFireDamage},
     * nothing at all when the setting is 0. Whoever lit the stake gets the kill, like a player hitting it. The fire also
     * hurts a mob made invulnerable (the flag of commands, also set on the prisoners of the test command), which keeps
     * the flag; fire resistance and creative mode protect as from any fire. A hit just before, like of a whip, does not
     * shield it from the fire. The prisoner is not set on fire itself: only
     * the fire of the stake around it burns, and it does not keep burning once untied or put out.
     *
     * @param level    level of the stake
     * @param prisoner the prisoner
     * @param health   health the damage is a share of ({@link PrisonSeatEntity#getExecutionHealth})
     * @param lighter  id of the player who lit the stake, or {@code null}
     * @return {@code true} if the fire hurts it, {@code false} if it is protected or the setting is 0
     */
    private static boolean burn(ServerLevel level, LivingEntity prisoner, float health, @Nullable UUID lighter) {
        float damage = getFireDamage(health);

        if (damage <= 0.0F)
            return false;

        Player player = lighter == null ? null : level.getPlayerByUUID(lighter);

        if (player != null)
            prisoner.setLastHurtByPlayer(player);

        boolean invulnerable = prisoner.isInvulnerable() && !(prisoner instanceof Player);

        if (invulnerable)
            prisoner.setInvulnerable(false);

        DamageSource fire = level.damageSources().inFire();
        boolean hurts = !isProtected(prisoner, fire);

        if (hurts) {
            prisoner.invulnerableTime = 0;
            prisoner.hurt(fire, damage);
        }

        if (!prisoner.isDeadOrDying())
            prisoner.setInvulnerable(invulnerable || prisoner.isInvulnerable());

        return hurts;
    }

    /**
     * Tells whether the fire cannot hurt a prisoner at all, by vanilla's own rules: the fire resistance effect, a mob
     * that is immune to fire, an enchantment that makes immune to it, creative mode or the game rule for fire damage.
     * Enchantments that only weaken fire (fire protection) do so in vanilla's damage and do not count here.
     *
     * @param prisoner the prisoner
     * @param fire     the damage source of the fire
     * @return {@code true} if it takes no damage from it
     */
    private static boolean isProtected(LivingEntity prisoner, DamageSource fire) {
        return prisoner.hasEffect(MobEffects.FIRE_RESISTANCE) || prisoner.isInvulnerableTo(fire)
                || prisoner instanceof Player player && player.getAbilities().invulnerable;
    }

    /**
     * Burns an entity standing in the fire of a lit stake, like a fire block: sets it on fire and hurts it by
     * {@link #getFireDamage}. Called on the server by vanilla for entities moving inside the lower
     * parts; the prisoner, who rides its seat, is burned by {@link #onTick} instead.
     *
     * @param entity the entity
     */
    public static void burnStanding(Entity entity) {
        if (!(entity instanceof LivingEntity living) || isHeld(entity))
            return;

        float damage = getFireDamage(living.getMaxHealth());

        if (damage <= 0.0F)
            return;

        if (!entity.fireImmune()) {
            entity.setRemainingFireTicks(entity.getRemainingFireTicks() + 1);

            if (entity.getRemainingFireTicks() == 0)
                entity.setSecondsOnFire(FIRE_SECONDS);
        }

        entity.hurt(entity.damageSources().inFire(), damage);
    }

    /**
     * Returns how much of a burning stake a player breaks per tick: nothing for a tied one, whose hands are bound,
     * otherwise vanilla's formula with the hardness of the {@code burningStake.breakHardness} setting, or of
     * {@code burningStake.occupiedBreakHardness} while a prisoner is tied to it ({@link Prisons#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param main   position of the main part
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player, BlockPos main) {
        if (Prisons.isHeld(player))
            return 0.0F;

        return Prisons.getDestroyProgress(state, player, serverBreakHardness, TortureConfig.get().burningStake,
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
