package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.FailureMessage;
import dev.artorias.obsidia.core.registry.CoreTags;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.config.ShacklesConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.menu.MobEquipmentContainer;
import dev.artorias.obsidia.torture.menu.SearchMenu;
import dev.artorias.obsidia.torture.registry.ModAttachments;
import dev.artorias.obsidia.torture.registry.ModItems;
import dev.artorias.obsidia.torture.registry.ModTags;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the shackles: putting them on, taking them off with the key, and what happens to them on death, on mob
 * conversion, when a player is recreated alive, when an entity is loaded and when the slowdown setting changes.
 * Everything runs once per event (a click, a death, a load), nothing per tick.
 * <p>
 * A shackled entity carries a {@link ShackledState} (server only, saved with it) and permanent attribute modifiers
 * with the fixed id {@link #MODIFIER_ID}, which vanilla saves and sends to every client tracking it: walking speed
 * lowered by {@link ShacklesConfig#shackledSlowdown} and no attack damage (mobs). This version has no attributes for the
 * jump and the reach, so mixins cancel the jump and keep a shackled player's crosshair off entities. Milk does not
 * remove the modifiers, as they are no effect. Clients tell a shackled entity by the speed modifier
 * ({@link #isShackled}), the only thing they need to know.
 */
public final class Shackles {
    /**
     * Name of every attribute modifier the shackles add.
     */
    public static final String MODIFIER_NAME = ObsidiaTorture.REGISTRAR.id("shackled").toString();
    /**
     * Id of every attribute modifier the shackles add, derived from its name so it stays the same in every game.
     */
    public static final UUID MODIFIER_ID = UUID.nameUUIDFromBytes(MODIFIER_NAME.getBytes(StandardCharsets.UTF_8));

    private static final double PERCENT = 100.0;
    private static final double NONE_LEFT = -1.0;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Shackles() {
    }

    /**
     * Tells whether an entity wears shackles, from its synced speed modifier, so it gives the same answer on the server
     * and on every client.
     *
     * @param entity the entity
     * @return {@code true} if it is shackled
     */
    public static boolean isShackled(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);

        return speed != null && speed.getModifier(MODIFIER_ID) != null;
    }

    /**
     * Handles a right click of a player on an entity, before vanilla's interaction (which would open a villager's
     * trades). Shackles bound to a lock go on a target of {@code obsidia_torture:shackleable}. A click with the main
     * hand on a shackled target is always taken: a bound key of its lock takes the shackles off, another key fails,
     * an empty hand while sneaking opens the search menu ({@link SearchMenu}), anything else starts or stops leading
     * it, whoever clicks ({@link Leading}); a click on an unshackled prisoner held on a seat of a prison block
     * ({@link PrisonSeatEntity}) is consumed without anything, so vanilla does not trade with it; a click on the prisoner one leads
     * with a prison block in reach behind it starts putting the prisoner in instead ({@link Prisons#onPrisonClick}), since the
     * prisoner in front would hide the block from the click. A captor's click on a vehicle with a passenger seat asks
     * whether to seat the prisoner ({@link Seats#onVehicleClick}). A client knows the items, the tags,
     * the game modes and whether the target is shackled, but not the health limit nor the lock of the worn shackles, so
     * it only consumes
     * the click and the server decides; on success the server swings the arm for everyone, the clicking player
     * included. The server also refuses every entity interaction of a shackled player, which a modified client could
     * still send; a player held by a pillory or a guillotine ({@link Prisons}) uses nothing on either side.
     *
     * @param player player clicking
     * @param level  level of the player
     * @param hand   hand of the click
     * @param entity clicked entity
     * @return passed to let vanilla handle the click, consumed on the client, success or failure on the server
     */
    public static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand, Entity entity) {
        if (player.isSpectator())
            return InteractionResult.PASS;

        if (Prisons.isHeld(player) || !level.isClientSide && isShackled(player))
            return InteractionResult.FAIL;

        LivingEntity led = hand == InteractionHand.MAIN_HAND ? Leading.getPrisoner(player) : null;

        if (led != null && entity != led) {
            InteractionResult seat = Seats.onVehicleClick(player, hand, entity, led);

            if (seat != InteractionResult.PASS)
                return seat;
        }

        if (!(entity instanceof LivingEntity target))
            return InteractionResult.PASS;

        ItemStack stack = player.getItemInHand(hand);
        Lock lock = Lock.of(stack);

        if (!isShackled(target)) {
            if (lock != null && stack.is(ModItems.SHACKLES))
                return tryShackle(player, hand, stack, lock, target);

            return target.getVehicle() instanceof PrisonSeatEntity ? InteractionResult.CONSUME : InteractionResult.PASS;
        }

        if (hand != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;

        if (level.isClientSide) {
            if (target.getVehicle() == player && !stack.is(ModItems.KEY) && !(player.isShiftKeyDown() && stack.isEmpty())) {
                BlockPos prison = Prisons.findPrisonBehind(player);

                if (prison != null)
                    Prisons.onPrisonClick(player, prison, target);
            }

            return InteractionResult.CONSUME;
        }

        ShackledState state = ModAttachments.SHACKLED.get(target);

        if (state == null)
            return InteractionResult.FAIL;

        if (lock != null && stack.is(ModItems.KEY)) {
            if (state.lock().id().equals(lock.id()))
                return release(player, hand, state, target);

            return fail(player, "wrong_key");
        }

        if (player.isShiftKeyDown() && stack.isEmpty())
            return openSearch(player, target);

        BlockPos prison = target.getVehicle() == player ? Prisons.findPrisonBehind(player) : null;

        if (prison != null) {
            InteractionResult imprisoned = Prisons.onPrisonClick(player, prison, target);

            if (imprisoned != InteractionResult.PASS)
                return imprisoned;
        }

        return Leading.toggle(player, hand, target);
    }

    /**
     * Refuses the attack of a shackled player on the server; its client cannot reach entities anyway, but a modified
     * one could still send the attack.
     *
     * @param player attacking player
     * @param level  level of the player
     * @return failure for a shackled player on the server and for one held by a pillory or a guillotine, otherwise passed
     */
    public static InteractionResult onAttackEntity(Player player, Level level) {
        return Prisons.isHeld(player) || !level.isClientSide && isShackled(player) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    /**
     * Puts bound shackles on a target. The shackles are used up, also in creative mode, so a lock never exists twice.
     * A shackled mob no longer despawns, so the shackles are not lost with it.
     *
     * @param player player holding the shackles
     * @param hand   hand holding the shackles
     * @param stack  the shackles
     * @param lock   lock of the shackles
     * @param target clicked entity
     * @return passed if the target cannot wear shackles at all, consumed on the client, success or failure on the server
     */
    private static InteractionResult tryShackle(Player player, InteractionHand hand, ItemStack stack, Lock lock, LivingEntity target) {
        if (!target.getType().is(ModTags.SHACKLEABLE) || isProtectedPlayer(target))
            return InteractionResult.PASS;

        if (player.level().isClientSide)
            return InteractionResult.CONSUME;

        ShacklesConfig config = TortureConfig.get().shackles;

        String failure = getCaptureFailure(player, target, config);

        if (failure != null)
            return fail(player, failure);

        putOn(target, lock);
        stack.shrink(1);
        player.swing(hand, true);
        return InteractionResult.SUCCESS;
    }

    /**
     * Opens the search of a shackled player or mob for a player: the target's live items, laid out by its kind. Runs
     * on the server; vanilla opens the screen on the client and syncs the slots.
     *
     * @param player the searcher
     * @param target the shackled target
     * @return success, or pass for an entity that is neither a player nor a mob
     */
    private static InteractionResult openSearch(Player player, LivingEntity target) {
        SearchMenu.Layout layout;
        Container items;

        if (target instanceof Player prisoner) {
            layout = SearchMenu.Layout.PLAYER;
            items = prisoner.getInventory();
        } else if (target instanceof Villager villager) {
            layout = SearchMenu.Layout.VILLAGER;
            items = new MobEquipmentContainer(villager, villager.getInventory());
        } else if (target instanceof Mob mob) {
            layout = SearchMenu.Layout.MOB;
            items = new MobEquipmentContainer(mob, null);
        } else {
            return InteractionResult.PASS;
        }

        player.openMenu(new SimpleMenuProvider((id, inventory, searcher) -> new SearchMenu(layout, id, inventory, items, target),
                Component.translatable("screen.obsidia_torture.search", target.getDisplayName())));
        return InteractionResult.SUCCESS;
    }

    /**
     * Takes the shackles off a prisoner with a key of their lock from the player's inventory and gives them, still
     * bound, to the player. Runs on the server.
     *
     * @param player the player
     * @param target the shackled prisoner
     * @return {@code false} if the player carries no key of the lock, so nothing changed
     */
    public static boolean releaseWithCarriedKey(Player player, LivingEntity target) {
        ShackledState state = ModAttachments.SHACKLED.get(target);

        if (state == null || !hasKey(player, state.lock()))
            return false;

        release(target);
        player.getInventory().placeItemBackInInventory(createShackles(state.lock()));
        return true;
    }

    /**
     * Puts shackles of a lock on a target with the current slowdown, without any check, and removes the effects that
     * bind its legs ({@link CoreTags#LEG_BINDINGS}, like the ropes of a siege bola). Runs on the server.
     *
     * @param target the target, not shackled yet
     * @param lock   lock of the shackles
     */
    public static void putOn(LivingEntity target, Lock lock) {
        ModAttachments.SHACKLED.set(target, new ShackledState(lock));
        addModifiers(target, getSlowdown());

        for (Holder<MobEffect> binding : BuiltInRegistries.MOB_EFFECT.getTagOrEmpty(CoreTags.LEG_BINDINGS)) {
            target.removeEffect(binding.value());
        }

        if (target instanceof Mob mob) {
            mob.setPersistenceRequired();
            mob.setTarget(null);
        }
    }

    /**
     * Takes the shackles off a target, giving nothing back. Runs on the server.
     *
     * @param target the shackled target
     */
    public static void takeOff(LivingEntity target) {
        release(target);
    }

    /**
     * Returns a key bound to a lock.
     *
     * @param lock the lock
     * @return a new key
     */
    public static ItemStack createKey(Lock lock) {
        ItemStack key = new ItemStack(ModItems.KEY);

        lock.attach(key);
        return key;
    }

    /**
     * Takes picked shackles off a player and gives them back still bound. Runs on the server.
     *
     * @param player the player who picked them
     */
    public static void releaseByPick(Player player) {
        ShackledState state = ModAttachments.SHACKLED.get(player);

        if (state == null)
            return;

        release(player);
        player.getInventory().placeItemBackInInventory(createShackles(state.lock()));
    }

    /**
     * Tells whether a player carries a key of the shackles a prisoner wears. Runs on the server.
     *
     * @param player the player
     * @param target the shackled prisoner
     * @return {@code true} if a key of their lock is in the player's inventory
     */
    public static boolean hasCarriedKey(Player player, LivingEntity target) {
        ShackledState state = ModAttachments.SHACKLED.get(target);

        return state != null && hasKey(player, state.lock());
    }

    /**
     * Tells whether a player's inventory holds a key of a lock.
     *
     * @param player the player
     * @param lock   the lock
     * @return {@code true} if a key of it is there
     */
    public static boolean hasKey(Player player, Lock lock) {
        Inventory inventory = player.getInventory();

        for (int index = 0; index < inventory.getContainerSize(); index++) {
            ItemStack stack = inventory.getItem(index);

            if (!stack.is(ModItems.KEY))
                continue;

            Lock key = Lock.of(stack);

            if (key != null && key.id().equals(lock.id()))
                return true;
        }

        return false;
    }

    /**
     * Takes the shackles off a target with the key of their lock and gives them, still bound, to the player. Runs on
     * the server.
     *
     * @param player player holding the key
     * @param hand   hand holding the key
     * @param state  state of the target
     * @param target clicked entity
     * @return success
     */
    private static InteractionResult release(Player player, InteractionHand hand, ShackledState state, LivingEntity target) {
        release(target);
        player.getInventory().placeItemBackInInventory(createShackles(state.lock()));
        player.swing(hand, true);
        return InteractionResult.SUCCESS;
    }

    /**
     * Tells whether a target is a player in creative or spectator mode, who can never be shackled. Clients know the
     * game modes of other players from the player list, so both sides agree.
     *
     * @param target the target
     * @return {@code true} for such a player
     */
    private static boolean isProtectedPlayer(LivingEntity target) {
        return target instanceof Player targetPlayer && (targetPlayer.isCreative() || targetPlayer.isSpectator());
    }

    /**
     * Tells why the server does not let a player shackle a target: its health must be at most the configured share of
     * its maximum, and a player only if the captor could hurt them (PvP on, teams allowing it).
     *
     * @param player the captor
     * @param target the target
     * @param config shackles settings
     * @return the name of the failure message, or {@code null} if the target can be shackled now
     */
    private static @Nullable String getCaptureFailure(Player player, LivingEntity target, ShacklesConfig config) {
        if (target.getHealth() > target.getMaxHealth() * (float) (config.captureHealthPercent / PERCENT))
            return "too_healthy";

        return target instanceof Player targetPlayer && !player.canHarmPlayer(targetPlayer) ? "cannot_harm" : null;
    }

    /**
     * Tells a player why a click failed, in red above the hotbar with a failure click ({@link FailureMessage}).
     * Called on the server.
     *
     * @param player the player
     * @param name   name of the message, {@code message.obsidia_torture.<name>}
     * @return failure, so vanilla does not act on the click
     */
    public static InteractionResult fail(Player player, String name) {
        FailureMessage.show(player, "message." + ObsidiaTorture.MOD_ID + "." + name);
        return InteractionResult.FAIL;
    }

    /**
     * Tells whether a mob is shackled or held by a pillory or a guillotine and so may not attack: it picks no target and drops the one it has. Called by
     * the torture mixins on the server when a mob checks or sets a target; costs two map lookups and a type check.
     *
     * @param mob the mob
     * @return {@code true} if it cannot attack
     */
    public static boolean isDisarmed(LivingEntity mob) {
        return mob instanceof Mob && (isShackled(mob) || Prisons.isHeld(mob));
    }

    /**
     * Lets go of a led prisoner when its captor or itself dies, then takes the shackles off a shackled entity that dies
     * and drops them, still bound, where it died (into the basket in a guillotine,
     * {@link Guillotines#dropIntoBasket}). Called by the loader part after every death on the server; an entity
     * that neither leads nor is shackled costs a few field reads and one attachment lookup.
     *
     * @param entity the entity that died
     */
    public static void onDeath(LivingEntity entity) {
        Leading.letGo(entity);

        ShackledState state = ModAttachments.SHACKLED.get(entity);

        if (state == null)
            return;

        release(entity);
        Guillotines.dropIntoBasket(entity, () -> entity.spawnAtLocation(createShackles(state.lock())));
    }

    /**
     * Keeps the shackles on a mob that converts into another one (a villager struck by lightning), which vanilla
     * creates anew without the old one's modifiers: the new mob gets the same state and modifiers if it can wear
     * shackles, otherwise they drop. The old mob loses its state either way, so a death that follows the conversion
     * drops nothing more. Called by the loader part on every mob conversion on the server; a mob that is not shackled
     * costs one attachment lookup.
     *
     * @param previous  the mob before the conversion
     * @param converted the mob it became
     */
    public static void onConversion(Mob previous, Mob converted) {
        ShackledState state = ModAttachments.SHACKLED.get(previous);

        if (state == null)
            return;

        release(previous);

        if (!converted.getType().is(ModTags.SHACKLEABLE)) {
            converted.spawnAtLocation(createShackles(state.lock()));
            return;
        }

        ModAttachments.SHACKLED.set(converted, state);
        addModifiers(converted, getSlowdown());
        converted.setPersistenceRequired();
    }

    /**
     * Keeps the shackles on a player recreated alive (when leaving the End): vanilla copies only the base values of
     * the attributes, so the modifiers are added again and the state is set on the new player. A player recreated after
     * death has already lost the shackles in {@link #onDeath}. Called by the loader part whenever a player is copied.
     *
     * @param oldPlayer the player before
     * @param newPlayer the new player
     * @param alive     {@code false} if the player died
     */
    public static void onPlayerCopied(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive) {
        ShackledState state = alive ? ModAttachments.SHACKLED.get(oldPlayer) : null;

        if (state == null)
            return;

        ModAttachments.SHACKLED.set(newPlayer, state);
        addModifiers(newPlayer, getSlowdown());
    }

    /**
     * Brings the walking speed modifier of a shackled entity in line with the current slowdown setting, so a change of
     * the setting reaches entities shackled before it. Called by the loader part whenever an entity is loaded on the
     * server: for an entity without the modifier it costs one attribute lookup. A replaced modifier is sent to the
     * tracking clients by vanilla.
     *
     * @param entity the loaded entity
     */
    public static void onLoad(Entity entity) {
        if (!(entity instanceof LivingEntity living))
            return;

        AttributeInstance speed = living.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier modifier = speed != null ? speed.getModifier(MODIFIER_ID) : null;
        double slowdown = getSlowdown();

        if (modifier != null && modifier.getAmount() != slowdown)
            addModifier(living, Attributes.MOVEMENT_SPEED, slowdown);
    }

    /**
     * Applies a changed slowdown setting to every entity loaded on the server, once, when the settings are saved;
     * entities loaded later get it in {@link #onLoad}. Runs on the server thread.
     *
     * @param server the server
     */
    public static void onSlowdownChanged(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                onLoad(entity);
            }
        }
    }

    /**
     * Returns the walking speed change of a shackled entity under the current settings.
     *
     * @return the share of the speed added, -0.3 for 30 percent slower
     */
    private static double getSlowdown() {
        return -TortureConfig.get().shackles.shackledSlowdown / PERCENT;
    }

    /**
     * Lets a led prisoner go, while it is still shackled so that it gets off in front of its captor, then removes the
     * state and every modifier of the shackles.
     *
     * @param entity the shackled entity
     */
    private static void release(LivingEntity entity) {
        Leading.letGo(entity);
        removeModifier(entity, Attributes.MOVEMENT_SPEED);
        removeModifier(entity, Attributes.ATTACK_DAMAGE);
        ModAttachments.SHACKLED.remove(entity);
    }

    /**
     * Adds the permanent modifiers of the shackles; attributes the entity does not have (no reach for mobs, no attack
     * damage for villagers) are skipped.
     *
     * @param entity the entity
     * @param speed  change of the walking speed, a share of it (-0.3 is 30 percent slower)
     */
    private static void addModifiers(LivingEntity entity, double speed) {
        addModifier(entity, Attributes.MOVEMENT_SPEED, speed);
        addModifier(entity, Attributes.ATTACK_DAMAGE, NONE_LEFT);
    }

    /**
     * Adds or replaces the shackles' modifier of one attribute, multiplying its total value.
     *
     * @param entity    the entity
     * @param attribute the attribute
     * @param amount    share of the value added, -1 leaves nothing
     */
    private static void addModifier(LivingEntity entity, Attribute attribute, double amount) {
        AttributeInstance instance = entity.getAttribute(attribute);

        if (instance == null)
            return;

        instance.removeModifier(MODIFIER_ID);
        instance.addPermanentModifier(new AttributeModifier(MODIFIER_ID, MODIFIER_NAME, amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /**
     * Removes the shackles' modifier of one attribute, if the entity has the attribute.
     *
     * @param entity    the entity
     * @param attribute the attribute
     */
    private static void removeModifier(LivingEntity entity, Attribute attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);

        if (instance != null)
            instance.removeModifier(MODIFIER_ID);
    }

    /**
     * Creates the item of shackles bound to a lock.
     *
     * @param lock the lock
     * @return a pair of shackles with the lock
     */
    private static ItemStack createShackles(Lock lock) {
        ItemStack stack = new ItemStack(ModItems.SHACKLES);

        lock.attach(stack);
        return stack;
    }
}
