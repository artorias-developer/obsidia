package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Key ring. Holds up to {@link #MAX_KEYS} bound keys in the item component {@code obsidia_torture:keys} and opens every
 * lock one of them opens, like that key in the hand. Keys are hung on it and taken off in an inventory with right
 * clicks, like the items of a vanilla bundle: vanilla calls the item on both sides and syncs the slots, so nothing is
 * sent for it.
 */
public class KeyRingItem extends Item {
    /**
     * Most keys on one ring.
     */
    public static final int MAX_KEYS = 8;

    private static final String TOOLTIP_KEY = "tooltip.obsidia_torture.keys";
    private static final float VOLUME = 0.6F;
    private static final float PITCH = 1.6F;

    /**
     * Creates the item.
     *
     * @param properties item properties
     */
    public KeyRingItem(Properties properties) {
        super(properties);
    }

    /**
     * Returns the keys on a ring, not to be changed.
     *
     * @param ring the ring
     * @return its keys in the order they were hung, none for any other item
     */
    public static Iterable<ItemStack> getKeys(ItemStack ring) {
        return ring.getOrDefault(ModDataComponents.KEYS, ItemContainerContents.EMPTY).nonEmptyItems();
    }

    /**
     * Handles a right click with the ring on the cursor on a slot: a bound key there is hung on the ring, an empty slot
     * gets the key hung last. A key that cannot hang stays with a message; an empty ring and other items get vanilla's click.
     *
     * @param ring   the ring on the cursor
     * @param slot   the clicked slot
     * @param action button of the click
     * @param player the clicking player
     * @return {@code true} if the click is about the keys of the ring
     */
    @Override
    public boolean overrideStackedOnOther(ItemStack ring, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY)
            return false;

        ItemStack clicked = slot.getItem();
        List<ItemStack> keys = copyKeys(ring);

        if (KeyItem.isKey(clicked)) {
            if (canHang(clicked, keys, player))
                hang(ring, keys, slot.safeTake(1, 1, player), player);

            return true;
        }

        if (!clicked.isEmpty() || keys.isEmpty())
            return false;

        if (slot.mayPlace(keys.getLast()))
            slot.safeInsert(takeLast(ring, keys, player));

        return true;
    }

    /**
     * Handles a right click on the ring in a slot: a bound key on the cursor is hung on it, an empty cursor gets the key
     * hung last. A key that cannot hang stays on the cursor with a message; an empty ring and other items get vanilla's click.
     *
     * @param ring    the ring in the slot
     * @param carried item on the cursor
     * @param slot    slot of the ring
     * @param action  button of the click
     * @param player  the clicking player
     * @param cursor  access to the cursor
     * @return {@code true} if the click is about the keys of the ring
     */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack ring, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess cursor) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player))
            return false;

        List<ItemStack> keys = copyKeys(ring);

        if (KeyItem.isKey(carried)) {
            if (canHang(carried, keys, player))
                hang(ring, keys, carried.split(1), player);

            return true;
        }

        if (!carried.isEmpty() || keys.isEmpty())
            return false;

        cursor.set(takeLast(ring, keys, player));
        return true;
    }

    /**
     * Drops the keys of a ring destroyed on the ground, like a vanilla bundle.
     *
     * @param entity the destroyed item entity
     */
    @Override
    public void onDestroyed(ItemEntity entity) {
        ItemContainerContents keys = entity.getItem().remove(ModDataComponents.KEYS);

        if (keys != null)
            ItemUtils.onContainerDestroyed(entity, keys.nonEmptyItemsCopy());
    }

    /**
     * Adds the number of keys and the name of the lock of each.
     *
     * @param ring    the ring
     * @param context tooltip context, unused
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags, unused
     */
    @Override
    public void appendHoverText(ItemStack ring, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int header = lines.size();

        for (ItemStack key : getKeys(ring)) {
            Lock lock = key.get(ModDataComponents.LOCK);

            if (lock != null)
                lines.add(Component.literal(" " + lock.name()).withStyle(ChatFormatting.WHITE));
        }

        lines.add(header, Component.translatable(TOOLTIP_KEY, lines.size() - header, MAX_KEYS).withStyle(ChatFormatting.GRAY));
    }

    /**
     * Tells whether a key can hang on a ring: it is bound to a lock, as an empty one opens nothing and has to be bound in
     * the hand first, and the ring has room. Otherwise the client of the player shows why not: it decides the click the
     * same way as the server, which so sends nothing, and in creative mode the server does not see the click at all.
     *
     * @param key    the key
     * @param keys   keys on the ring
     * @param player the clicking player
     * @return {@code true} if it can
     */
    private static boolean canHang(ItemStack key, List<ItemStack> keys, Player player) {
        boolean bound = key.has(ModDataComponents.LOCK);

        if (bound && keys.size() < MAX_KEYS)
            return true;

        if (player.level().isClientSide)
            Shackles.fail(player, bound ? "key_ring_full" : "key_not_bound");

        return false;
    }

    /**
     * Copies the keys of a ring into a list to change; the component itself never changes.
     *
     * @param ring the ring
     * @return its keys in the order they were hung
     */
    private static List<ItemStack> copyKeys(ItemStack ring) {
        List<ItemStack> keys = new ArrayList<>(MAX_KEYS);

        getKeys(ring).forEach(key -> keys.add(key.copy()));
        return keys;
    }

    /**
     * Hangs a key on a ring.
     *
     * @param ring   the ring, not full
     * @param keys   copy of its keys
     * @param key    the key, empty if the player may not take it
     * @param player the player, whose click everyone near hears
     */
    private static void hang(ItemStack ring, List<ItemStack> keys, ItemStack key, Player player) {
        if (key.isEmpty())
            return;

        keys.add(key);
        ring.set(ModDataComponents.KEYS, ItemContainerContents.fromItems(keys));
        play(player, SoundEvents.CHAIN_PLACE);
    }

    /**
     * Takes the key hung last off a ring. A ring left empty loses the component, so it equals a new one.
     *
     * @param ring   the ring
     * @param keys   copy of its keys, not empty
     * @param player the player, whose click everyone near hears
     * @return the key
     */
    private static ItemStack takeLast(ItemStack ring, List<ItemStack> keys, Player player) {
        ItemStack key = keys.removeLast();

        if (keys.isEmpty())
            ring.remove(ModDataComponents.KEYS);
        else
            ring.set(ModDataComponents.KEYS, ItemContainerContents.fromItems(keys));

        play(player, SoundEvents.CHAIN_BREAK);
        return key;
    }

    /**
     * Plays the clink of a key: the client of the player plays it at once, the server sends it only to the others.
     *
     * @param player the player
     * @param sound  the sound
     */
    private static void play(Player player, SoundEvent sound) {
        player.playSound(sound, VOLUME, PITCH);
    }
}
