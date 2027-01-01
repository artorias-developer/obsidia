package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.torture.menu.SearchMenu;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Clicks on worn shackles in an inventory: the own one of a shackled player and the search of a prisoner
 * ({@link SearchMenu}). They come off with a key of their lock on the clicking player, without one but with a lockpick the
 * picking minigame starts ({@link Lockpicking}), otherwise they stay on. A search also puts
 * shackles on. Only the server decides; the client leaves the
 * shackles as they are and gets the change from vanilla's sync. Everything runs once per click, nothing per tick.
 */
public final class WornShackles {
    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private WornShackles() {
    }

    /**
     * Handles a click on a slot of any menu before vanilla does. Called by the torture mixin on both sides. Creative
     * players take the shackles out like any item. A player whose hands are bound cannot reach their own, and a shackled
     * one not those of others.
     *
     * @param menu   the open menu
     * @param index  index of the clicked slot, negative outside of the slots
     * @param button button of the click, or the hotbar slot of a swap
     * @param type   kind of the click
     * @param player the clicking player
     * @return {@code true} if the click puts shackles on or the slot holds worn ones, so vanilla must not touch it
     */
    public static boolean onClicked(AbstractContainerMenu menu, int index, int button, ClickType type, Player player) {
        if (index < 0 || index >= menu.slots.size() || type == ClickType.QUICK_CRAFT || type == ClickType.CLONE)
            return false;

        Slot slot = menu.slots.get(index);

        if (menu instanceof SearchMenu search && putOn(search, slot, button, type, player))
            return true;

        if (!slot.getItem().is(ModItems.SHACKLES) || !isBootsSlot(menu, slot))
            return false;

        LivingEntity wearer = getWearer(menu, slot);

        if (player.isCreative()) {
            if (wearer != null && !player.level().isClientSide)
                Leading.letGo(wearer);

            return false;
        }

        boolean bound = wearer == player ? Prisons.isHeld(player) : Shackles.isShackled(player);

        if (wearer != null && !bound && type != ClickType.PICKUP_ALL && player instanceof ServerPlayer opener)
            open(menu, type, opener, wearer);

        return true;
    }

    /**
     * Puts bound shackles of the searcher on the searched prisoner: from the cursor or with a hotbar key on its boots slot,
     * or with a shift click on them in the searcher's inventory. The rules are those of a click on the prisoner; unbound ones
     * on the boots slot fail with a message, a shift click moves them like any item. The client
     * does not know the prisoner, so it only leaves the click to the server. A swap with a slot no key belongs to, which only
     * a changed client sends, is left to vanilla.
     *
     * @param menu   the search
     * @param slot   the clicked slot
     * @param button button of the click, or the hotbar slot of a swap
     * @param type   kind of the click
     * @param player the searcher
     * @return {@code true} if the click is about putting shackles on
     */
    private static boolean putOn(SearchMenu menu, Slot slot, int button, ClickType type, Player player) {
        boolean boots = SearchMenu.isBootsSlot(slot);
        boolean own = slot.container instanceof Inventory inventory && inventory.player == player;
        ItemStack stack = ItemStack.EMPTY;

        if (boots && type == ClickType.PICKUP)
            stack = menu.getCarried();
        else if (boots && type == ClickType.SWAP && (Inventory.isHotbarSlot(button) || button == Inventory.SLOT_OFFHAND))
            stack = player.getInventory().getItem(button);
        else if (own && type == ClickType.QUICK_MOVE)
            stack = slot.getItem();

        boolean bound = stack.has(ModDataComponents.LOCK);

        if (!stack.is(ModItems.SHACKLES) || !bound && !boots || menu.hasShackles())
            return false;

        LivingEntity target = menu.getEntity();

        if (target == null)
            return true;

        if (!Shackles.canWear(target) || Shackles.isShackled(player))
            return false;

        if (bound)
            Shackles.putOn(player, stack, target);
        else
            Shackles.fail(player, "not_bound");

        return true;
    }

    /**
     * Takes the shackles off with a carried key, onto an empty cursor or into the inventory, or starts picking them; a wrong key on the
     * cursor fails even with a lockpick in the inventory.
     *
     * @param menu   the open menu
     * @param type   kind of the click
     * @param player the clicking player
     * @param wearer the shackled entity
     */
    private static void open(AbstractContainerMenu menu, ClickType type, ServerPlayer player, LivingEntity wearer) {
        Lock lock = Shackles.getLock(wearer);

        if (lock == null || Shackles.hasKey(player, lock)) {
            ItemStack shackles = Shackles.open(wearer);

            if (type == ClickType.PICKUP && menu.getCarried().isEmpty())
                menu.setCarried(shackles);
            else
                player.getInventory().placeItemBackInInventory(shackles);
        } else if (Shackles.isKeyOrRing(menu.getCarried())) {
            Shackles.fail(player, Shackles.getWrongKeyMessage(menu.getCarried()));
        } else if (menu.getCarried().is(ModItems.LOCKPICK) || player.getInventory().contains(stack -> stack.is(ModItems.LOCKPICK))) {
            Lockpicking.startOnShackles(player, null, wearer);
        } else {
            Shackles.fail(player, player.getInventory().contains(Shackles::isKeyOrRing) ? "wrong_key" : "no_key");
        }
    }

    /**
     * Tells whether a slot is the boots slot of a searched entity or of a player's inventory, in the menu of any mod.
     *
     * @param menu the open menu
     * @param slot the slot
     * @return {@code true} if an item in it is worn on the feet
     */
    private static boolean isBootsSlot(AbstractContainerMenu menu, Slot slot) {
        if (menu instanceof SearchMenu)
            return SearchMenu.isBootsSlot(slot);

        return slot.container instanceof Inventory && slot.getContainerSlot() == Inventory.INVENTORY_SIZE + EquipmentSlot.FEET.getIndex();
    }

    /**
     * Returns who wears the item in a boots slot.
     *
     * @param menu the open menu
     * @param slot the boots slot
     * @return the wearer, or {@code null} for a searched entity on the client, which does not know it
     */
    private static @Nullable LivingEntity getWearer(AbstractContainerMenu menu, Slot slot) {
        if (menu instanceof SearchMenu search)
            return search.getEntity();

        return slot.container instanceof Inventory inventory ? inventory.player : null;
    }
}
