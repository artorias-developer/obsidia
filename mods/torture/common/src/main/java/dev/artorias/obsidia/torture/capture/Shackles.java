package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.FailureMessage;
import dev.artorias.obsidia.core.registry.CoreTags;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.config.ShacklesConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.item.KeyRingItem;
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
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the shackles: putting them on, taking them off with the key, and what happens to them on death, on mob
 * conversion and when the slowdown setting changes. Everything runs once per event (a click, a death, a load), nothing
 * per tick.
 * <p>
 * The worn shackles are the item in the boots slot, with their lock, and nothing else: vanilla saves it, sends it to
 * every client tracking the wearer and applies its attribute modifiers ({@link
 * dev.artorias.obsidia.torture.item.ShacklesItem#getDefaultAttributeModifiers}): walking speed lowered by {@link
 * ShacklesConfig#shackledSlowdown} and no attack damage (mobs). This version has no attributes for the jump, the step
 * height and the reach, so mixins cancel the jump, raise the step to a whole block and keep a shackled player's crosshair
 * off entities. Milk does not remove the modifiers, as they are no effect. Clicks on the slot in an inventory go through
 * {@link WornShackles}.
 */
public final class Shackles {
    /**
     * Name of every attribute modifier of the worn shackles.
     */
    public static final String MODIFIER_NAME = ObsidiaTorture.REGISTRAR.id("shackled").toString();
    /**
     * Id of every attribute modifier the shackles add, derived from its name so it stays the same in every game.
     */
    public static final UUID MODIFIER_ID = UUID.nameUUIDFromBytes(MODIFIER_NAME.getBytes(StandardCharsets.UTF_8));

    private static final double PERCENT = 100.0;
    private static final float SOUND_VOLUME = 1.0F;
    private static final float PUT_ON_PITCH = 0.8F;
    private static final float TAKE_OFF_PITCH = 1.1F;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Shackles() {
    }

    /**
     * Tells whether an entity wears shackles, from its synced equipment, so it gives the same answer on the server and on
     * every client.
     *
     * @param entity the entity
     * @return {@code true} if they are in its boots slot
     */
    public static boolean isShackled(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SHACKLES);
    }

    /**
     * Tells whether an entity is a prisoner others may search and put a sack on: it is shackled or held on the seat of a
     * prison block, with or without shackles. Told from synced state on every side.
     *
     * @param entity the entity
     * @return {@code true} if it is one
     */
    public static boolean isCaptive(LivingEntity entity) {
        return isShackled(entity) || entity.getVehicle() instanceof PrisonSeatEntity;
    }

    /**
     * Tells whether shackles can go on an entity at all, whatever its health: it is of {@link ModTags#SHACKLEABLE}, wears
     * none yet and is no player in creative or spectator mode. The same on every side.
     *
     * @param target the entity
     * @return {@code true} if a click with bound shackles is meant for it
     */
    public static boolean canWear(LivingEntity target) {
        return target.getType().is(ModTags.SHACKLEABLE) && !isShackled(target) && !isProtectedPlayer(target);
    }

    /**
     * Handles a right click of a player on an entity, before vanilla's interaction (which would open a villager's
     * trades). A click about the sack over the head of a prisoner comes first ({@link Sacks#onUseEntity}). Shackles bound to a lock go on a target of {@code obsidia_torture:shackleable}, unbound ones fail with a message, unless the other hand holds an empty key: that click binds them ({@link #isBindingClick}). A click with the main
     * hand on a shackled target is always taken: a bound key of its lock takes the shackles off, another or an empty key fails, a lockpick starts picking them ({@link Lockpicking}; neither on the prisoner one leads),
     * anything else starts or stops leading
     * it, whoever clicks ({@link Leading}); a click on an unshackled prisoner held on a seat of a prison block
     * ({@link PrisonSeatEntity}) is consumed without anything, so vanilla does not trade with it; a click on the prisoner one leads
     * with a prison block in reach behind it puts the prisoner in instead ({@link Prisons#onPrisonClick}), since the
     * prisoner in front would hide the block from the click. A captor's click on a vehicle with a passenger seat
     * seats the prisoner ({@link Seats#onVehicleClick}). A client knows the items, the tags,
     * the game modes and whether the target is shackled, but not the health limit, so it only consumes
     * the click and the server decides; on success the server swings the arm for everyone, the clicking player
     * included. The server also refuses every entity interaction of a shackled player, which a modified client could
     * still send; a player held by a pillory or a guillotine ({@link Prisons}) uses nothing on either side.
     *
     * @param player player clicking
     * @param level  level of the player
     * @param hand   hand of the click
     * @param entity clicked entity
     * @param hit    where the entity was hit, or {@code null} for a click sent without aiming
     * @return passed to let vanilla handle the click, consumed on the client, success or failure on the server
     */
    public static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand, Entity entity, @Nullable EntityHitResult hit) {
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
        InteractionResult sack = hand == InteractionHand.MAIN_HAND ? Sacks.onUseEntity(player, stack, target, hit) : InteractionResult.PASS;

        if (sack != InteractionResult.PASS)
            return sack;

        if (isBindingClick(player, target)) {
            KeyItem.startBinding(level);
            return InteractionResult.CONSUME;
        }

        if (!isShackled(target)) {
            if (stack.is(ModItems.SHACKLES))
                return tryShackle(player, hand, stack, target);

            return isCaptive(target) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }

        if (hand != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;

        if (level.isClientSide) {
            if (target.getVehicle() == player) {
                BlockPos prison = Prisons.findPrisonBehind(player);

                if (prison != null)
                    Prisons.onPrisonClick(player, prison, target);
            }

            return InteractionResult.CONSUME;
        }

        boolean leads = target.getVehicle() == player;

        if (!leads && isKeyOrRing(stack)) {
            Lock own = getLock(target);

            if (own == null || !isKey(stack, own))
                return fail(player, getWrongKeyMessage(stack));

            releaseTo(player, target);
            player.swing(hand, true);
            return InteractionResult.SUCCESS;
        }

        if (!leads && stack.is(ModItems.LOCKPICK) && player instanceof ServerPlayer picker) {
            Lockpicking.startOnShackles(picker, hand, target);
            return InteractionResult.SUCCESS;
        }

        BlockPos prison = leads ? Prisons.findPrisonBehind(player) : null;

        if (prison != null) {
            InteractionResult imprisoned = Prisons.onPrisonClick(player, prison, target);

            if (imprisoned != InteractionResult.PASS)
                return imprisoned;
        }

        return Leading.toggle(player, hand, target);
    }

    /**
     * Refuses a use of the item in the hand of a player that would swap the worn shackles for it (boots), or a sack they
     * cannot take off ({@link Sacks#onUseItem}). Creative players can. Called by the loader part on both sides after
     * {@link Prisons#onItemUsed}.
     *
     * @param player the player
     * @param hand   hand with the item
     * @return failure for such an item, otherwise passed
     */
    public static InteractionResult onUseItem(Player player, InteractionHand hand) {
        Equipable equipable = Equipable.get(player.getItemInHand(hand));

        if (equipable == null || player.isCreative())
            return InteractionResult.PASS;

        if (equipable.getEquipmentSlot() == EquipmentSlot.FEET && isShackled(player))
            return InteractionResult.FAIL;

        return Sacks.onUseItem(player, equipable);
    }

    /**
     * Refuses the attack of a shackled player on the server; its client cannot reach entities anyway, but a modified
     * one could still send the attack.
     *
     * @param player attacking player
     * @param level  level of the player
     * @return failure for a shackled player on the server and for one in a prison block, the cage included, otherwise passed
     */
    public static InteractionResult onAttackEntity(Player player, Level level) {
        return Prisons.isConfined(player) || !level.isClientSide && isShackled(player) ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    /**
     * Tells whether a click on an entity binds the empty key and the unbound shackles in the hands instead: on one the
     * shackles would go on or a captive, whose click would otherwise be taken. On any other entity vanilla gets the click
     * and uses the item, which binds them too.
     *
     * @param player the player
     * @param target the clicked entity
     * @return {@code true} if it does
     */
    static boolean isBindingClick(Player player, LivingEntity target) {
        return !isShackled(target) && KeyItem.canBind(player) && (canWear(target) || isCaptive(target));
    }

    /**
     * Puts bound shackles on a target; unbound ones only tell the player to bind a key first. The shackles are used up, also in creative mode, so a lock never exists twice.
     * A shackled mob no longer despawns, so the shackles are not lost with it.
     *
     * @param player player holding the shackles
     * @param hand   hand holding the shackles
     * @param stack  the shackles
     * @param target clicked entity
     * @return passed if the target cannot wear shackles at all, consumed on the client, success or failure on the server
     */
    private static InteractionResult tryShackle(Player player, InteractionHand hand, ItemStack stack, LivingEntity target) {
        if (!canWear(target))
            return InteractionResult.PASS;

        if (player.level().isClientSide)
            return InteractionResult.CONSUME;

        if (!Lock.isBound(stack))
            return fail(player, "not_bound");

        InteractionResult result = putOn(player, stack, target);

        if (result == InteractionResult.SUCCESS)
            player.swing(hand, true);

        return result;
    }

    /**
     * Puts bound shackles of a player on a target on the server, if its health and the rules of PvP allow it, otherwise
     * tells the player why not. Everyone near hears the chain.
     *
     * @param player the captor
     * @param stack  the shackles, used up
     * @param target the target, one that {@link #canWear} them
     * @return success, or failure with a message
     */
    static InteractionResult putOn(Player player, ItemStack stack, LivingEntity target) {
        String failure = getCaptureFailure(player, target, TortureConfig.get().shackles);

        if (failure != null)
            return fail(player, failure);

        wear(target, stack.split(1));
        playAt(target, SoundEvents.ARMOR_EQUIP_CHAIN, PUT_ON_PITCH);
        return InteractionResult.SUCCESS;
    }

    /**
     * Tells whether a player may search an entity: it is another captive ({@link #isCaptive}) and the player is neither
     * shackled, held nor a spectator. Told from synced state on every side.
     *
     * @param player the searcher
     * @param target the entity
     * @return {@code true} if the search key is meant for it
     */
    public static boolean canSearch(Player player, LivingEntity target) {
        return target != player && isCaptive(target) && !player.isSpectator() && !isShackled(player) && !Prisons.isHeld(player);
    }

    /**
     * Opens the search ({@link SearchMenu}) of a captive player or mob for a player: the target's live items, laid out by
     * its kind; nothing for an entity that is neither. Runs on the server after {@link #canSearch}; vanilla opens the
     * screen on the client and syncs the slots.
     *
     * @param player the searcher
     * @param target the captive
     */
    public static void search(Player player, LivingEntity target) {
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
            return;
        }

        player.openMenu(new SimpleMenuProvider((id, inventory, searcher) -> new SearchMenu(layout, id, inventory, items, target),
                Component.translatable("screen.obsidia_torture.search", target.getDisplayName())));
    }

    /**
     * Puts new shackles of a lock on a target without any check, see {@link #wear}. Runs on the server.
     *
     * @param target the target, not shackled yet
     * @param lock   lock of the shackles
     */
    public static void putOn(LivingEntity target, Lock lock) {
        wear(target, createShackles(lock));
    }

    /**
     * Puts shackles into the boots slot of a target and removes the effects that bind its legs
     * ({@link CoreTags#LEG_BINDINGS}, like the ropes of a siege bola). The boots it wore, also cursed ones, go to the
     * inventory of a player or fall at the feet of a mob. A mob always drops the shackles on death.
     *
     * @param target   the target, not shackled yet
     * @param shackles the shackles
     */
    private static void wear(LivingEntity target, ItemStack shackles) {
        ItemStack boots = target.getItemBySlot(EquipmentSlot.FEET).copy();

        setWorn(target, EquipmentSlot.FEET, shackles);

        if (target instanceof Player prisoner)
            prisoner.getInventory().placeItemBackInInventory(boots);
        else
            target.spawnAtLocation(boots);

        for (Holder<MobEffect> binding : BuiltInRegistries.MOB_EFFECT.getTagOrEmpty(CoreTags.LEG_BINDINGS)) {
            target.removeEffect(binding.value());
        }

        if (target instanceof Mob mob) {
            mob.setGuaranteedDrop(EquipmentSlot.FEET);
            mob.setPersistenceRequired();
            mob.setTarget(null);
        }
    }

    /**
     * Puts an item into an armor slot on the server and tells the wearer's own client at once: vanilla tells it only
     * through the open menu, and a chest has no armor slots.
     *
     * @param target the wearer
     * @param slot   the armor slot
     * @param stack  the item, or empty
     */
    static void setWorn(LivingEntity target, EquipmentSlot slot, ItemStack stack) {
        target.setItemSlot(slot, stack);

        if (target instanceof ServerPlayer player)
            player.connection.send(new ClientboundContainerSetSlotPacket(ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0,
                    Inventory.INVENTORY_SIZE + slot.getIndex(), stack.copy()));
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
     * Returns a key bound to a lock, of the metal of its difficulty.
     *
     * @param lock the lock
     * @return a new key
     */
    public static ItemStack createKey(Lock lock) {
        ItemStack key = new ItemStack(switch (lock.difficulty()) {
            case EASY -> ModItems.COPPER_KEY;
            case MEDIUM -> ModItems.IRON_KEY;
            case HARD -> ModItems.GOLDEN_KEY;
        });

        lock.attach(key);
        return key;
    }

    /**
     * Takes the shackles off an entity and gives them, still bound, to a player. Runs on the server.
     *
     * @param player the player who opened them
     * @param target the shackled entity, may be the player
     */
    static void releaseTo(Player player, LivingEntity target) {
        player.getInventory().placeItemBackInInventory(open(target));
    }

    /**
     * Takes the shackles off an entity whose lock was opened; everyone near hears the chain. One held between the open
     * doors of an iron maiden is free then ({@link IronMaidens#onUnshackled}). Runs on the server.
     *
     * @param target the shackled entity
     * @return the shackles, still bound
     */
    static ItemStack open(LivingEntity target) {
        playAt(target, SoundEvents.ARMOR_EQUIP_CHAIN, TAKE_OFF_PITCH);

        ItemStack shackles = release(target);

        IronMaidens.onUnshackled(target);
        return shackles;
    }

    /**
     * Plays the sound of something done to a prisoner for everyone near. Runs on the server.
     *
     * @param target the prisoner
     * @param sound  the sound
     * @param pitch  its pitch
     */
    public static void playAt(LivingEntity target, SoundEvent sound, float pitch) {
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), sound, target.getSoundSource(), SOUND_VOLUME, pitch);
    }

    /**
     * Returns the lock of the shackles an entity wears. The same on every side.
     *
     * @param entity the entity
     * @return the lock, or {@code null} if it wears none or they are not bound
     */
    static @Nullable Lock getLock(LivingEntity entity) {
        return isShackled(entity) ? Lock.of(entity.getItemBySlot(EquipmentSlot.FEET)) : null;
    }

    /**
     * Tells whether a player carries a key of a lock, also on a key ring, in the inventory or on the cursor of an open menu.
     *
     * @param player the player
     * @param lock   the lock
     * @return {@code true} if a key of it is there
     */
    static boolean hasKey(Player player, Lock lock) {
        return isKey(player.containerMenu.getCarried(), lock) || player.getInventory().hasAnyMatching(stack -> isKey(stack, lock));
    }

    /**
     * Tells whether an item is a key of a lock or a key ring with one on it.
     *
     * @param stack the item
     * @param lock  the lock
     * @return {@code true} if it opens the lock
     */
    static boolean isKey(ItemStack stack, Lock lock) {
        if (stack.is(ModItems.KEY_RING))
            return KeyRingItem.hasKey(stack, lock);

        Lock key = KeyItem.isKey(stack) ? Lock.of(stack) : null;

        return key != null && key.id().equals(lock.id());
    }

    /**
     * Tells whether an item is a key or a key ring, bound or empty.
     *
     * @param stack the item
     * @return {@code true} if a click with it is about a lock
     */
    static boolean isKeyOrRing(ItemStack stack) {
        return KeyItem.isKey(stack) || stack.is(ModItems.KEY_RING);
    }

    /**
     * Tells whether a key is bound to a lock, or a key ring holds any key.
     *
     * @param stack the key or the key ring
     * @return {@code true} if it opens some lock
     */
    static boolean isBound(ItemStack stack) {
        return stack.is(ModItems.KEY_RING) ? KeyRingItem.hasKeys(stack) : Lock.isBound(stack);
    }

    /**
     * Returns the message for a key or a key ring that does not open a lock.
     *
     * @param stack the key or the key ring
     * @return name of the message for {@link #fail}
     */
    static String getWrongKeyMessage(ItemStack stack) {
        return stack.is(ModItems.KEY_RING) ? "no_key_on_ring" : "wrong_key";
    }

    /**
     * Tells whether a target is a player in creative or spectator mode, who can never be shackled nor get a sack. Clients know the
     * game modes of other players from the player list, so both sides agree.
     *
     * @param target the target
     * @return {@code true} for such a player
     */
    static boolean isProtectedPlayer(LivingEntity target) {
        return target instanceof Player targetPlayer && (targetPlayer.isCreative() || targetPlayer.isSpectator());
    }

    /**
     * Tells why the server does not let a player shackle a target: its health must be at most the configured share of
     * its maximum, unless it is already held on the seat of a prison block or its legs are bound ({@link #hasBoundLegs}), and a player only if the captor could hurt them (PvP on, teams allowing it).
     *
     * @param player the captor
     * @param target the target
     * @param config shackles settings
     * @return the name of the failure message, or {@code null} if the target can be shackled now
     */
    private static @Nullable String getCaptureFailure(Player player, LivingEntity target, ShacklesConfig config) {
        if (target.getHealth() > target.getMaxHealth() * (float) (config.captureHealthPercent / PERCENT)
                && !(target.getVehicle() instanceof PrisonSeatEntity) && !hasBoundLegs(target))
            return "too_healthy";

        return target instanceof Player targetPlayer && !player.canHarmPlayer(targetPlayer) ? "cannot_harm" : null;
    }

    /**
     * Tells whether an effect binds the legs of a target ({@link CoreTags#LEG_BINDINGS}), like the ropes of a siege bola.
     * Looked up on the server only when a healthy target is clicked with shackles.
     *
     * @param target the target
     * @return {@code true} if its legs are bound
     */
    private static boolean hasBoundLegs(LivingEntity target) {
        for (MobEffectInstance effect : target.getActiveEffects()) {
            if (BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.getEffect()).is(CoreTags.LEG_BINDINGS))
                return true;
        }

        return false;
    }

    /**
     * Tells a player why a click failed, in red above the hotbar with a failure click ({@link FailureMessage}).
     * Called on the server, or only on the client of the player for a click it decides itself.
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
     * Tells whether a mob is shackled, in a prison block, the cage included, or sees nothing for a sack over its head, and so may not
     * attack: it picks no target and drops the one it has. Called by the torture mixins on the server when a mob checks or sets a target;
     * costs a look at the boots and the head slot and two type checks.
     *
     * @param mob the mob
     * @return {@code true} if it cannot attack
     */
    public static boolean isDisarmed(LivingEntity mob) {
        return mob instanceof Mob && (isShackled(mob) || mob.getVehicle() instanceof PrisonSeatEntity || Sacks.isSacked(mob));
    }

    /**
     * Lets go of a led prisoner when its captor or itself dies, then drops the shackles of a dead entity, still bound,
     * where it died (inside a guillotine or an iron maiden, {@link Prisons#dropInPlace}), if vanilla has not dropped them
     * with the other equipment (a baby, or game rules that keep items). Called by the loader part after every death on
     * the server; an entity that neither leads nor is shackled costs a few field reads.
     *
     * @param entity the entity that died
     */
    public static void onDeath(LivingEntity entity) {
        if (entity.getVehicle() instanceof Player)
            entity.stopRiding();

        Leading.letGo(entity);

        if (!isShackled(entity))
            return;

        ItemStack shackles = release(entity);

        Prisons.dropInPlace(entity, () -> entity.spawnAtLocation(shackles));
    }

    /**
     * Keeps the shackles on a mob that converts into another one, also when vanilla leaves the equipment behind (a
     * villager struck by lightning); if the new mob cannot wear shackles, they drop. The old mob loses them either way, so
     * a death that follows the conversion drops nothing more. Called by the loader part on every mob conversion on the
     * server, after vanilla has moved the equipment of the conversions that keep it.
     *
     * @param previous  the mob before the conversion
     * @param converted the mob it became
     */
    public static void onConversion(Mob previous, Mob converted) {
        Mob wearer = isShackled(previous) ? previous : converted;

        if (!isShackled(wearer))
            return;

        ItemStack shackles = release(wearer);

        if (converted.getType().is(ModTags.SHACKLEABLE))
            wear(converted, shackles);
        else
            converted.spawnAtLocation(shackles);
    }

    /**
     * Turns the shackles of an entity saved by a version before they were worn in the boots slot (up to 1.1.1: an attached
     * lock and permanent modifiers) into the item, one tick later, since its boots may fall into the level, which cannot
     * take new entities while it loads others. Called by the loader part whenever an entity is loaded on the server; costs
     * one attachment lookup for any other entity.
     *
     * @param entity the loaded entity
     */
    public static void onLoad(Entity entity) {
        MinecraftServer server = entity.getServer();

        if (server == null || !(entity instanceof LivingEntity living) || ModAttachments.SHACKLED.get(entity) == null)
            return;

        server.tell(new TickTask(server.getTickCount(), () -> {
            ShackledState state = ModAttachments.SHACKLED.get(living);

            if (state == null || living.isRemoved())
                return;

            ModAttachments.SHACKLED.remove(living);
            removeModifier(living, Attributes.MOVEMENT_SPEED);
            removeModifier(living, Attributes.ATTACK_DAMAGE);
            putOn(living, state.lock());
        }));
    }

    /**
     * Applies a changed slowdown setting to every shackled entity loaded on the server, once, when the settings are saved;
     * entities loaded later get it with the modifiers of the item. Vanilla sends a replaced modifier to the tracking
     * clients. Runs on the server thread.
     *
     * @param server the server
     */
    public static void onSlowdownChanged(MinecraftServer server) {
        AttributeModifier slowdown = new AttributeModifier(MODIFIER_ID, MODIFIER_NAME, getSlowdown(), AttributeModifier.Operation.MULTIPLY_TOTAL);

        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                AttributeInstance speed = entity instanceof LivingEntity living && isShackled(living)
                        ? living.getAttribute(Attributes.MOVEMENT_SPEED) : null;

                if (speed != null) {
                    speed.removeModifier(MODIFIER_ID);
                    speed.addTransientModifier(slowdown);
                }
            }
        }
    }

    /**
     * Returns the walking speed change of a shackled entity under the current settings.
     *
     * @return the share of the speed added, -0.3 for 30 percent slower
     */
    public static double getSlowdown() {
        return -TortureConfig.get().shackles.shackledSlowdown / PERCENT;
    }

    /**
     * Lets a led prisoner go, while it is still shackled so that it gets off in front of its captor, then empties its
     * boots slot; vanilla removes the modifiers with the item. Runs on the server.
     *
     * @param entity the shackled entity
     * @return the shackles, still bound
     */
    static ItemStack release(LivingEntity entity) {
        Leading.letGo(entity);

        ItemStack shackles = entity.getItemBySlot(EquipmentSlot.FEET).copy();

        setWorn(entity, EquipmentSlot.FEET, ItemStack.EMPTY);
        return shackles;
    }

    /**
     * Removes the permanent modifier older versions gave one attribute, if the entity has the attribute.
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
