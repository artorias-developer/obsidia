package dev.artorias.obsidia.torture.menu;

import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Slot of a searched entity's armor or hand with vanilla's rules: an armor slot takes only one item made for it, armor
 * with the curse of binding stays on (except for a creative searcher), and an empty slot shows vanilla's outline.
 */
public class EquipmentContainerSlot extends Slot {
    private final LivingEntity owner;
    private final EquipmentSlot slot;

    /**
     * Creates the slot.
     *
     * @param container container of the searched entity's items
     * @param index     index of the item in the container
     * @param x         x of the slot in the screen
     * @param y         y of the slot in the screen
     * @param owner     the entity deciding which slot an item is made for (the searched one, or the searcher on the
     *                  client, which decides the same)
     * @param slot      the equipment slot
     */
    public EquipmentContainerSlot(Container container, int index, int x, int y, LivingEntity owner, EquipmentSlot slot) {
        super(container, index, x, y);
        this.owner = owner;
        this.slot = slot;
    }

    /**
     * Returns the equipment slot shown.
     *
     * @return the equipment slot
     */
    public EquipmentSlot getEquipmentSlot() {
        return this.slot;
    }

    /**
     * Armor slots hold one item.
     *
     * @return 1 for armor, otherwise vanilla's stack limit
     */
    @Override
    public int getMaxStackSize() {
        return this.slot.isArmor() ? 1 : super.getMaxStackSize();
    }

    /**
     * Takes only an item made for an armor slot; hands take anything.
     *
     * @param stack the item
     * @return {@code true} if it fits
     */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return !this.slot.isArmor() || this.owner.getEquipmentSlotForItem(stack) == this.slot;
    }

    /**
     * Keeps cursed armor on, like vanilla does in the player's own inventory.
     *
     * @param player the searcher
     * @return {@code false} for armor with the curse of binding and a searcher not in creative mode
     */
    @Override
    public boolean mayPickup(Player player) {
        ItemStack stack = getItem();

        if (this.slot.isArmor() && !stack.isEmpty() && !player.isCreative()
                && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
            return false;

        return super.mayPickup(player);
    }

    /**
     * Shows vanilla's outline of an empty armor slot or offhand.
     *
     * @return the atlas and the sprite, or {@code null} for the main hand
     */
    @Override
    public @Nullable Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
        ResourceLocation icon = switch (this.slot) {
            case HEAD -> InventoryMenu.EMPTY_ARMOR_SLOT_HELMET;
            case CHEST -> InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE;
            case LEGS -> InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS;
            case FEET -> InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS;
            case OFFHAND -> InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD;
            default -> null;
        };

        return icon != null ? Pair.of(InventoryMenu.BLOCK_ATLAS, icon) : null;
    }
}
