package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.torture.registry.ModItems;
import dev.artorias.obsidia.torture.registry.ModTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the sack over the head of a prisoner: who gets it, who takes it off and why the prisoner itself cannot. The
 * worn sack is an ordinary item in the head slot, so vanilla syncs, saves and drops it and nothing else is stored or
 * sent; its wearer's own client darkens the view. Everything runs once per event (a click, a conversion), nothing per
 * tick. On mobs the sack is only seen, it changes nothing they do.
 */
public final class Sacks {
    private static final double HEAD_RADIUS_SHARE = 0.5;

    private static final float TAKE_OFF_PITCH = 1.2F;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Sacks() {
    }

    /**
     * Tells whether an entity wears a sack over its head, from its synced equipment, so it gives the same answer on every
     * side.
     *
     * @param entity the entity
     * @return {@code true} if a sack is in its head slot
     */
    public static boolean isSacked(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SACK);
    }

    /**
     * Tells whether a sack can go on an entity now: it is of {@link ModTags#SACKABLE}, shackled or held on the seat of a
     * prison block, wears no sack yet and is no player in creative or spectator mode.
     *
     * @param target the entity
     * @return {@code true} if a click with a sack is meant for it
     */
    public static boolean canWear(LivingEntity target) {
        return target.getType().is(ModTags.SACKABLE) && Shackles.isCaptive(target)
                && !isSacked(target) && !Shackles.isProtectedPlayer(target);
    }

    /**
     * Tells whether a right click of a player takes the sack off an entity: with an empty main hand,
     * aimed at the sacked head. A captor's click on the prisoner they lead never does, since the head is
     * right in front of them and the click lets the prisoner go.
     *
     * @param player player clicking
     * @param target clicked entity
     * @param point  where the click hit the hitbox of the entity
     * @return {@code true} if the click is meant for the sack
     */
    public static boolean isTakenOff(Player player, LivingEntity target, Vec3 point) {
        return player.getMainHandItem().isEmpty() && isSacked(target) && target.getVehicle() != player
                && isHeadAimed(player, target, point);
    }

    /**
     * Handles a right click with the main hand on an entity, before the shackles look at it: a sack in the hand goes on a
     * prisoner ({@link #canWear}) or takes off the one the target wears, wherever it is hit, an empty hand takes it off the
     * head ({@link #isTakenOff}); both also off one freed in it. The client only
     * consumes and ends the click, the server decides and swings the arm for everyone.
     *
     * @param player player clicking, not shackled and not held
     * @param stack  item in the main hand
     * @param target clicked entity
     * @param hit    where the entity was hit, or {@code null} for a click sent without aiming
     * @return passed if the click is about no sack, consumed on the client, success or failure on the server
     */
    static InteractionResult onUseEntity(Player player, ItemStack stack, LivingEntity target, @Nullable EntityHitResult hit) {
        boolean putOn = stack.is(ModItems.SACK) && canWear(target);

        if (!putOn && !(stack.is(ModItems.SACK) && isSacked(target)) && (hit == null || !isTakenOff(player, target, hit.getLocation())))
            return InteractionResult.PASS;

        if (player.level().isClientSide) {
            Prisons.endClick();
            return InteractionResult.CONSUME;
        }

        return putOn ? putOn(player, stack, target) : takeOff(player, target);
    }

    /**
     * Refuses a use of a wearable item in the hand of a player that would swap their sack for it (a helmet), while they
     * cannot take the sack off. Called by {@link Shackles#onUseItem} on both sides.
     *
     * @param player    the player
     * @param equipable the wearable item in the hand
     * @return failure for such an item, otherwise passed
     */
    static InteractionResult onUseItem(Player player, Equipable equipable) {
        return equipable.getEquipmentSlot() == EquipmentSlot.HEAD && isStuck(player, player.getItemBySlot(EquipmentSlot.HEAD))
                ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    /**
     * Tells whether an item worn on the head of a player is a sack they cannot take off themselves: they are shackled or
     * their hands are bound ({@link Prisons#isHeld}). Creative players can, like armor with the curse of binding.
     *
     * @param player the wearer
     * @param worn   item in their head slot
     * @return {@code true} if it stays on
     */
    public static boolean isStuck(Player player, ItemStack worn) {
        return worn.is(ModItems.SACK) && !player.isCreative() && (Shackles.isShackled(player) || Prisons.isHeld(player));
    }

    /**
     * Keeps the sack on a mob that converts into another one without its equipment (a villager into a zombie villager or
     * a witch); if the new mob can wear none, the sack drops. Vanilla has already moved the equipment of the
     * conversions that keep it. Called by the loader part on every mob conversion on the server.
     *
     * @param previous  the mob before the conversion
     * @param converted the mob it became
     */
    public static void onConversion(Mob previous, Mob converted) {
        if (!isSacked(previous))
            return;

        ItemStack sack = previous.getItemBySlot(EquipmentSlot.HEAD).copy();

        previous.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);

        if (converted.getType().is(ModTags.SACKABLE))
            wear(converted, sack);
        else
            converted.spawnAtLocation(sack);
    }

    /**
     * Puts one sack on a target on the server. What it wore on the head goes back to a player's inventory or falls at the
     * feet of a mob; a helmet with the curse of binding stays on, except for a creative captor.
     *
     * @param player the captor
     * @param stack  the sacks in the main hand
     * @param target the prisoner
     * @return success, or failure for a cursed helmet
     */
    private static InteractionResult putOn(Player player, ItemStack stack, LivingEntity target) {
        ItemStack worn = target.getItemBySlot(EquipmentSlot.HEAD).copy();

        if (!player.isCreative() && EnchantmentHelper.has(worn, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
            return Shackles.fail(player, "cursed_helmet");

        wear(target, stack.copyWithCount(1));
        stack.consume(1, player);

        if (target instanceof Player prisoner)
            prisoner.getInventory().placeItemBackInInventory(worn);
        else
            target.spawnAtLocation(worn);

        player.swing(InteractionHand.MAIN_HAND, true);
        return InteractionResult.SUCCESS;
    }

    /**
     * Takes the sack off a target on the server and gives it to the player.
     *
     * @param player the player
     * @param target the sacked entity
     * @return success
     */
    private static InteractionResult takeOff(Player player, LivingEntity target) {
        ItemStack sack = target.getItemBySlot(EquipmentSlot.HEAD).copy();

        Shackles.setWorn(target, EquipmentSlot.HEAD, ItemStack.EMPTY);
        Shackles.playAt(target, SoundEvents.ARMOR_EQUIP_LEATHER.value(), TAKE_OFF_PITCH);
        player.getInventory().placeItemBackInInventory(sack);
        player.swing(InteractionHand.MAIN_HAND, true);
        return InteractionResult.SUCCESS;
    }

    /**
     * Puts a sack into the head slot; a mob always drops it on death and no longer despawns, so it is not lost, and it loses its
     * target, as it sees nobody.
     *
     * @param target the wearer
     * @param sack   one sack
     */
    private static void wear(LivingEntity target, ItemStack sack) {
        Shackles.setWorn(target, EquipmentSlot.HEAD, sack);

        if (target instanceof Mob mob) {
            mob.setGuaranteedDrop(EquipmentSlot.HEAD);
            mob.setPersistenceRequired();
            mob.setTarget(null);
        }
    }

    /**
     * Tells whether a click goes through the head of an entity: its line passes the eyes within half the width of the
     * entity. The eyes are in the middle of the head in every pose, also in a pillory and lying in a guillotine. Uses the
     * point the client sent, so both sides decide the same.
     *
     * @param player player clicking
     * @param target clicked entity
     * @param point  where the click hit the hitbox
     * @return {@code true} if the head is aimed at
     */
    private static boolean isHeadAimed(Player player, LivingEntity target, Vec3 point) {
        Vec3 eye = player.getEyePosition();
        Vec3 toHead = target.getEyePosition().subtract(eye);
        double along = toHead.dot(point.subtract(eye).normalize());
        double radius = target.getBbWidth() * HEAD_RADIUS_SHARE;

        return toHead.lengthSqr() - along * along <= radius * radius;
    }
}
