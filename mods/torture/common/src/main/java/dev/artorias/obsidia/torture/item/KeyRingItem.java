package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Shackles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Key ring. Holds up to {@link #MAX_KEYS} bound keys in the item tag {@link #ITEM_KEY} and opens every
 * lock one of them opens, like that key in the hand. Keys are hung on it and taken off in an inventory with right
 * clicks, like the items of a vanilla bundle: vanilla calls the item on both sides and syncs the slots, so nothing is
 * sent for it.
 */
public class KeyRingItem extends Item {
    /**
     * Most keys on one ring.
     */
    public static final int MAX_KEYS = 8;
    /**
     * Key of the list of keys in the tag of a ring; an empty ring has none. Vanilla saves the tag with the item and sends
     * it to clients, which list the keys in the tooltip and decide clicks with the ring.
     */
    public static final String ITEM_KEY = "obsidia_torture:keys";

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
     * Tells whether a ring holds any key.
     *
     * @param ring the ring
     * @return {@code true} if it does
     */
    public static boolean hasKeys(ItemStack ring) {
        CompoundTag tag = ring.getTag();

        return tag != null && tag.contains(ITEM_KEY, Tag.TAG_LIST);
    }

    /**
     * Tells whether a key on a ring opens a lock. Compares the ids in the tag without building the keys, as the hints ask
     * this every tick while a lock is aimed at.
     *
     * @param ring the ring
     * @param lock the lock
     * @return {@code true} if one of its keys does
     */
    public static boolean hasKey(ItemStack ring, Lock lock) {
        CompoundTag tag = ring.getTag();

        if (tag == null)
            return false;

        ListTag keys = tag.getList(ITEM_KEY, Tag.TAG_COMPOUND);

        for (int i = 0; i < keys.size(); i++) {
            if (lock.isIn(keys.getCompound(i).getCompound("tag")))
                return true;
        }

        return false;
    }

    /**
     * Reads the keys on a ring.
     *
     * @param ring the ring
     * @return a new list of its keys in the order they were hung, empty for any other item
     */
    private static List<ItemStack> readKeys(ItemStack ring) {
        List<ItemStack> keys = new ArrayList<>(MAX_KEYS);
        CompoundTag tag = ring.getTag();

        if (tag == null)
            return keys;

        ListTag saved = tag.getList(ITEM_KEY, Tag.TAG_COMPOUND);

        for (int i = 0; i < saved.size(); i++) {
            ItemStack key = ItemStack.of(saved.getCompound(i));

            if (!key.isEmpty())
                keys.add(key);
        }

        return keys;
    }

    /**
     * Writes the keys of a ring into its tag. A ring left empty loses the tag, so it equals a new one.
     *
     * @param ring the ring
     * @param keys its keys in the order they were hung
     */
    private static void writeKeys(ItemStack ring, List<ItemStack> keys) {
        if (keys.isEmpty()) {
            ring.removeTagKey(ITEM_KEY);
            return;
        }

        ListTag saved = new ListTag();

        for (ItemStack key : keys)
            saved.add(key.save(new CompoundTag()));

        ring.addTagElement(ITEM_KEY, saved);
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
        List<ItemStack> keys = readKeys(ring);

        if (KeyItem.isKey(clicked)) {
            if (canHang(clicked, keys, player))
                hang(ring, keys, slot.safeTake(1, 1, player), player);

            return true;
        }

        if (!clicked.isEmpty() || keys.isEmpty())
            return false;

        if (slot.mayPlace(keys.get(keys.size() - 1)))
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

        List<ItemStack> keys = readKeys(ring);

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
        ItemStack ring = entity.getItem();
        List<ItemStack> keys = readKeys(ring);

        if (keys.isEmpty())
            return;

        writeKeys(ring, List.of());
        ItemUtils.onContainerDestroyed(entity, keys.stream());
    }

    /**
     * Adds the number of keys and the name of the lock of each.
     *
     * @param ring    the ring
     * @param level   level the tooltip is shown in, or null, unused
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags, unused
     */
    @Override
    public void appendHoverText(ItemStack ring, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        int header = lines.size();

        for (ItemStack key : readKeys(ring)) {
            Lock lock = Lock.of(key);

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
        boolean bound = Lock.isBound(key);

        if (bound && keys.size() < MAX_KEYS)
            return true;

        if (player.level().isClientSide)
            Shackles.fail(player, bound ? "key_ring_full" : "key_not_bound");

        return false;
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
        writeKeys(ring, keys);
        play(player, SoundEvents.CHAIN_PLACE);
    }

    /**
     * Takes the key hung last off a ring.
     *
     * @param ring   the ring
     * @param keys   copy of its keys, not empty
     * @param player the player, whose click everyone near hears
     * @return the key
     */
    private static ItemStack takeLast(ItemStack ring, List<ItemStack> keys, Player player) {
        ItemStack key = keys.remove(keys.size() - 1);

        writeKeys(ring, keys);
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
