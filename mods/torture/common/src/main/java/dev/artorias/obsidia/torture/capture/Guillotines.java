package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.GuillotineBlade;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.block.entity.GuillotineBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.GuillotineSeatEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.network.s2c.BreakHardness;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PlayerHeadItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the guillotine as a prison on top of the shared ones ({@link Prisons}): the prisoner lies on the bench with
 * its neck in the boards by riding an invisible seat ({@link GuillotineSeatEntity}), and only while the blade is up. The
 * winch raises the blade, the lever drops it; both act on a click and one scheduled block tick, never per tick. When the
 * blade hits, the prisoner dies by the {@code obsidia_torture:guillotine} damage, credited to whoever pulled the lever,
 * and its head, if vanilla has one for it, falls into the basket. Nobody else is hurt.
 */
public final class Guillotines {
    /**
     * Height of the guillotine, in blocks.
     */
    public static final double HEIGHT = 47.25 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Damage type of the falling blade.
     */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ObsidiaTorture.REGISTRAR.id("guillotine"));

    private static final double BASKET_AHEAD = 4.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double BASKET_HEIGHT = 2.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static @Nullable Vec3 dropTarget;
    private static final Map<EntityType<?>, Item> HEADS = Map.of(
            EntityType.ZOMBIE, Items.ZOMBIE_HEAD,
            EntityType.SKELETON, Items.SKELETON_SKULL,
            EntityType.WITHER_SKELETON, Items.WITHER_SKELETON_SKULL,
            EntityType.CREEPER, Items.CREEPER_HEAD,
            EntityType.PIGLIN, Items.PIGLIN_HEAD,
            EntityType.PLAYER, Items.PLAYER_HEAD);

    private static volatile @Nullable BreakHardness serverBreakHardness;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Guillotines() {
    }

    /**
     * Tells whether an entity is held by a guillotine. Costs a field read and a type check.
     *
     * @param entity the entity
     * @return {@code true} if it lies in one
     */
    public static boolean isHeld(Entity entity) {
        return entity.getVehicle() instanceof GuillotineSeatEntity;
    }

    /**
     * Tells why an unlocked guillotine cannot take a prisoner: the prisoner is a baby, too small for the boards, the
     * blade is not up or someone else is in it.
     *
     * @param level    level of the guillotine
     * @param prison   block entity of the guillotine
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    public static @Nullable String getFailure(Level level, PrisonBlockEntity prison, LivingEntity prisoner) {
        if (prisoner.isBaby())
            return "guillotine_too_small";

        if (!(prison instanceof GuillotineBlockEntity guillotine) || guillotine.getBlade() != GuillotineBlade.UP)
            return "guillotine_blade_down";

        return Prisons.getSeats(level, prison.getBlockPos()).isEmpty() ? null : "guillotine_occupied";
    }

    /**
     * Lays a led prisoner on the bench on the server: creates the seat, moves the prisoner onto it, looking to the front,
     * and closes the upper board, which every client then moves and sounds from the synced state.
     *
     * @param level      level of the guillotine
     * @param guillotine block entity of the guillotine
     * @param captor     the captor
     * @param prisoner   the led prisoner
     */
    public static void hold(ServerLevel level, PrisonBlockEntity guillotine, Player captor, LivingEntity prisoner) {
        Prisons.seat(level, guillotine, captor, prisoner,
                new GuillotineSeatEntity(level, guillotine.getBlockPos(), guillotine.getBlockState().getValue(GuillotineBlock.FACING)));
    }

    /**
     * Handles a click on the winch: a fallen blade starts to rise, and the lever holds it when the raising animation
     * ends. Both sides decide from the synced blade and wait until a falling blade has ended its drop.
     *
     * @param level level of the guillotine
     * @param main  position of its main part
     * @return success, so the arm swings, or consumed without anything when the blade is not down or still falls
     */
    public static InteractionResult useWinch(Level level, BlockPos main) {
        BlockState state = level.getBlockState(main);

        if (!(state.getBlock() instanceof GuillotineBlock) || state.getValue(GuillotineBlock.BLADE) != GuillotineBlade.DOWN
                || level.getBlockEntity(main) instanceof GuillotineBlockEntity guillotine && guillotine.isBladeDropping())
            return InteractionResult.CONSUME;

        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(main, state.getBlock()))
            moveBlade(level, main, state, GuillotineBlade.RAISING, GuillotineBlockEntity.RAISE_TICKS);

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Handles a click on the lever: a raised blade falls and strikes {@value GuillotineBlockEntity#HIT_TICKS} ticks
     * later, credited to the player. Both sides decide from the synced blade.
     *
     * @param level  level of the guillotine
     * @param main   position of its main part
     * @param player the player pulling the lever
     * @return success, so the arm swings, or consumed without anything when the blade is not up
     */
    public static InteractionResult useLever(Level level, BlockPos main, Player player) {
        BlockState state = level.getBlockState(main);

        if (!(state.getBlock() instanceof GuillotineBlock) || state.getValue(GuillotineBlock.BLADE) != GuillotineBlade.UP)
            return InteractionResult.CONSUME;

        if (!level.isClientSide && level.getBlockEntity(main) instanceof GuillotineBlockEntity guillotine) {
            guillotine.setExecutioner(player.getUUID());
            moveBlade(level, main, state, GuillotineBlade.DOWN, GuillotineBlockEntity.HIT_TICKS);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Moves the blade on the server and schedules the end of the movement; the other parts follow through the block's
     * {@code updateShape}, and every client animates and sounds it from the synced state.
     *
     * @param level level of the guillotine
     * @param main  position of its main part
     * @param state state of the main part
     * @param blade the new state of the blade
     * @param ticks ticks until the movement ends
     */
    private static void moveBlade(Level level, BlockPos main, BlockState state, GuillotineBlade blade, int ticks) {
        level.setBlock(main, state.setValue(GuillotineBlock.BLADE, blade), Block.UPDATE_ALL);
        level.scheduleTick(main, state.getBlock(), ticks);
    }

    /**
     * Ends a movement of the blade at its scheduled tick: a rising blade is now held up, a falling one strikes the
     * prisoner, if any.
     *
     * @param level level of the guillotine
     * @param main  position of its main part
     * @param state state of the main part
     */
    public static void onBladeTick(ServerLevel level, BlockPos main, BlockState state) {
        GuillotineBlade blade = state.getValue(GuillotineBlock.BLADE);

        if (blade == GuillotineBlade.RAISING) {
            level.setBlock(main, state.setValue(GuillotineBlock.BLADE, GuillotineBlade.UP), Block.UPDATE_ALL);
            return;
        }

        if (blade != GuillotineBlade.DOWN || !(level.getBlockEntity(main) instanceof GuillotineBlockEntity guillotine))
            return;

        UUID executioner = guillotine.getExecutioner();
        Vec3 basket = getBasket(main, state.getValue(GuillotineBlock.FACING));

        guillotine.setExecutioner(null);

        for (PrisonSeatEntity seat : Prisons.getSeats(level, main)) {
            for (Entity passenger : seat.getPassengers()) {
                if (passenger instanceof LivingEntity prisoner)
                    behead(level, prisoner, executioner == null ? null : level.getPlayerByUUID(executioner), basket);
            }
        }
    }

    /**
     * Returns the point a head and the drops of an executed prisoner fall to: in the middle of the basket, just above its
     * bottom.
     *
     * @param main  position of the main part
     * @param front side the front of the guillotine faces
     * @return the point in the level
     */
    private static Vec3 getBasket(BlockPos main, Direction front) {
        return Vec3.atBottomCenterOf(main).add(Vec3.atLowerCornerOf(front.getNormal()).scale(BASKET_AHEAD)).add(0.0, BASKET_HEIGHT, 0.0);
    }

    /**
     * Runs vanilla's death drops of a prisoner held by a guillotine so they lie in the basket with its head
     * ({@link #getBasket}), without the random throw of vanilla: its items, equipment, inventory, experience and
     * shackles would otherwise fly out of its body, which lies in the frame.
     * While they run, every item and experience orb added to the level is put there before it is sent to clients
     * ({@link #placeDrop}), so they see it only where it lies. Others drop where they are; the check is one field read
     * and a type check per death.
     *
     * @param prisoner the dying entity
     * @param drop     vanilla's drops
     */
    public static void dropIntoBasket(LivingEntity prisoner, Runnable drop) {
        if (!(prisoner.getVehicle() instanceof GuillotineSeatEntity seat)) {
            drop.run();
            return;
        }

        dropTarget = getBasket(seat.blockPosition(), seat.getDirection());

        try {
            drop.run();
        } finally {
            dropTarget = null;
        }
    }

    /**
     * Puts an item or experience orb added to the level during the drops of {@link #dropIntoBasket} into the basket, at
     * rest. Called by the torture mixin at the head of {@code ServerLevel.addFreshEntity}; outside those
     * drops it costs one field read.
     *
     * @param entity the entity being added
     */
    public static void placeDrop(Entity entity) {
        Vec3 target = dropTarget;

        if (target != null && (entity instanceof ItemEntity || entity instanceof ExperienceOrb)) {
            entity.setPos(target);
            entity.setDeltaMovement(Vec3.ZERO);
        }
    }

    /**
     * Kills a prisoner with the blade and drops its head into the basket. Whoever pulled the lever gets the kill, like
     * a player hitting it: its loot, its experience and the death message name them. The blade also kills a mob made
     * invulnerable (the flag of commands, also set on the prisoners of the test command); a mob that survives, saved by a
     * totem, keeps the flag. Creative players survive.
     *
     * @param level       level of the guillotine
     * @param prisoner    the prisoner
     * @param executioner the player who pulled the lever, or {@code null}
     * @param basket      where the head falls
     */
    private static void behead(ServerLevel level, LivingEntity prisoner, @Nullable Player executioner, Vec3 basket) {
        if (executioner != null)
            prisoner.setLastHurtByPlayer(executioner);

        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));

        boolean invulnerable = prisoner.isInvulnerable() && !(prisoner instanceof Player);

        if (invulnerable)
            prisoner.setInvulnerable(false);

        boolean hurt = prisoner.hurt(source, Float.MAX_VALUE);

        if (!prisoner.isDeadOrDying()) {
            prisoner.setInvulnerable(invulnerable || prisoner.isInvulnerable());
            return;
        }

        if (!hurt)
            return;

        ItemStack head = getHead(level, prisoner);

        if (head.isEmpty())
            return;

        ItemEntity item = new ItemEntity(level, basket.x, basket.y, basket.z, head, 0.0, 0.0, 0.0);

        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    /**
     * Returns the head of a beheaded prisoner: the vanilla head of its type, with the skin of a player. Mobs drop it only
     * while mobs drop loot ({@code doMobLoot}).
     *
     * @param level    level of the prisoner
     * @param prisoner the prisoner
     * @return the head, or an empty stack when there is none
     */
    private static ItemStack getHead(ServerLevel level, LivingEntity prisoner) {
        Item item = HEADS.get(prisoner.getType());

        if (item == null)
            return ItemStack.EMPTY;

        if (!(prisoner instanceof Player player))
            return level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT) ? new ItemStack(item) : ItemStack.EMPTY;

        ItemStack head = new ItemStack(item);

        head.getOrCreateTag().put(PlayerHeadItem.TAG_SKULL_OWNER, NbtUtils.writeGameProfile(new CompoundTag(), player.getGameProfile()));
        return head;
    }

    /**
     * Returns how much of a guillotine a player breaks per tick: nothing for a held one, whose hands are bound, otherwise
     * vanilla's formula with the hardness of the {@code guillotine.breakHardness} setting, or of
     * {@code guillotine.occupiedBreakHardness} while a prisoner is held in it ({@link Prisons#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param main   position of the main part
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player, BlockPos main) {
        if (Prisons.isHeld(player))
            return 0.0F;

        return Prisons.getDestroyProgress(state, player, serverBreakHardness, TortureConfig.get().guillotine,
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
