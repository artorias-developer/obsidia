package dev.artorias.obsidia.torture.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The items of a searched mob seen as one container: its equipment in the order of {@link #EQUIPMENT} and, for a
 * villager, its inventory after it. Every read and write goes straight to the mob, so nothing is copied; an item put
 * into an equipment slot always drops when the mob dies, like an item a player gave it.
 */
public class MobEquipmentContainer implements Container {
    /**
     * Equipment slots in the order of the container: armor from head to feet, then the hands.
     */
    public static final EquipmentSlot[] EQUIPMENT = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private final Mob mob;
    private final @Nullable SimpleContainer inventory;

    /**
     * Creates the container of a mob.
     *
     * @param mob       the searched mob
     * @param inventory its own inventory (a villager's), or {@code null}
     */
    public MobEquipmentContainer(Mob mob, @Nullable SimpleContainer inventory) {
        this.mob = mob;
        this.inventory = inventory;
    }

    /**
     * Returns the number of slots: the equipment and the inventory.
     *
     * @return the size
     */
    @Override
    public int getContainerSize() {
        return EQUIPMENT.length + (this.inventory != null ? this.inventory.getContainerSize() : 0);
    }

    /**
     * Tells whether the mob holds and wears nothing and its inventory is empty.
     *
     * @return {@code true} if every slot is empty
     */
    @Override
    public boolean isEmpty() {
        for (int index = 0; index < getContainerSize(); index++) {
            if (!getItem(index).isEmpty())
                return false;
        }

        return true;
    }

    /**
     * Returns the item in a slot.
     *
     * @param index the slot
     * @return the item, the live stack of the mob
     */
    @Override
    public ItemStack getItem(int index) {
        if (index < EQUIPMENT.length)
            return this.mob.getItemBySlot(EQUIPMENT[index]);

        return this.inventory != null ? this.inventory.getItem(index - EQUIPMENT.length) : ItemStack.EMPTY;
    }

    /**
     * Takes part of the item in a slot.
     *
     * @param index the slot
     * @param count how many to take
     * @return the taken items
     */
    @Override
    public ItemStack removeItem(int index, int count) {
        ItemStack stack = getItem(index);

        if (stack.isEmpty() || count <= 0)
            return ItemStack.EMPTY;

        ItemStack taken = stack.split(count);

        setItem(index, stack);
        return taken;
    }

    /**
     * Takes the whole item in a slot.
     *
     * @param index the slot
     * @return the item
     */
    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack stack = getItem(index);

        setItem(index, ItemStack.EMPTY);
        return stack;
    }

    /**
     * Puts an item into a slot; an equipment item put in always drops when the mob dies.
     *
     * @param index the slot
     * @param stack the item
     */
    @Override
    public void setItem(int index, ItemStack stack) {
        if (index < EQUIPMENT.length) {
            this.mob.setItemSlot(EQUIPMENT[index], stack);

            if (!stack.isEmpty())
                this.mob.setGuaranteedDrop(EQUIPMENT[index]);
        } else if (this.inventory != null) {
            this.inventory.setItem(index - EQUIPMENT.length, stack);
        }
    }

    /**
     * Nothing to mark: the mob saves its own items.
     */
    @Override
    public void setChanged() {
    }

    /**
     * The search menu decides whether it stays open.
     *
     * @param player unused
     * @return always {@code true}
     */
    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    /**
     * Empties every slot.
     */
    @Override
    public void clearContent() {
        for (int index = 0; index < getContainerSize(); index++) {
            setItem(index, ItemStack.EMPTY);
        }
    }
}
