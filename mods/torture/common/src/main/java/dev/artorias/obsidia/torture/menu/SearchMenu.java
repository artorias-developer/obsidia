package dev.artorias.obsidia.torture.menu;

import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.registry.ModItems;
import dev.artorias.obsidia.torture.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Menu of searching a shackled entity or one held in a prison block ({@link Shackles#isCaptive}): its items in the upper part, laid out by {@link Layout}, and the searcher's
 * inventory below, like a chest. Items can be taken and put in both ways; the server works on the entity's live items
 * and vanilla syncs the slots, the client only has an empty copy of the right size. The server closes it when the
 * entity is gone, no longer a captive or out of the searcher's reach ({@link #stillValid}, vanilla asks every tick
 * while it is open).
 */
public class SearchMenu extends AbstractContainerMenu {
    /**
     * Size of a slot cell in the screen, in pixels.
     */
    public static final int CELL = 18;
    /**
     * X of the first column of slots.
     */
    public static final int LEFT = 8;
    /**
     * Y of the first row of the searched entity's slots.
     */
    public static final int TOP = 18;
    /**
     * Gap between the searched entity's rows and the searcher's inventory, as in vanilla's chest.
     */
    public static final int INVENTORY_GAP = 13;
    /**
     * Gap between the searcher's inventory and hotbar.
     */
    public static final int HOTBAR_GAP = 4;
    /**
     * Columns of the searcher's inventory.
     */
    public static final int COLUMNS = 9;

    private static final int INVENTORY_ROWS = 3;
    private static final int HOTBAR_SIZE = 9;
    private static final int PLAYER_SLOTS = INVENTORY_ROWS * COLUMNS + HOTBAR_SIZE;
    private static final double REACH_MARGIN = 4.0;
    private static final int VILLAGER_INVENTORY = 8;

    private final Layout layout;
    private final Container target;
    private final @Nullable LivingEntity entity;

    /**
     * Creates the menu.
     *
     * @param layout    layout of the searched entity's slots
     * @param id        id of the menu
     * @param inventory the searcher's inventory
     * @param target    the searched entity's items
     * @param entity    the searched entity on the server, {@code null} on the client
     */
    public SearchMenu(Layout layout, int id, Inventory inventory, Container target, @Nullable LivingEntity entity) {
        super(layout.getType(), id);
        this.layout = layout;
        this.target = target;
        this.entity = entity;

        LivingEntity owner = entity != null ? entity : inventory.player;

        for (Layout.Cell cell : layout.cells) {
            int x = LEFT + cell.column() * CELL;
            int y = TOP + cell.row() * CELL;

            addSlot(cell.equipment() != null ? new EquipmentContainerSlot(target, cell.index(), x, y, owner, cell.equipment())
                    : new Slot(target, cell.index(), x, y));
        }

        int inventoryTop = TOP + layout.rows * CELL + INVENTORY_GAP;

        for (int row = 0; row < INVENTORY_ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                addSlot(new Slot(inventory, HOTBAR_SIZE + row * COLUMNS + column, LEFT + column * CELL, inventoryTop + row * CELL));
            }
        }

        for (int column = 0; column < HOTBAR_SIZE; column++) {
            addSlot(new Slot(inventory, column, LEFT + column * CELL, inventoryTop + INVENTORY_ROWS * CELL + HOTBAR_GAP));
        }
    }

    /**
     * Creates the client copy of a menu, with empty slots the server fills.
     *
     * @param layout    layout of the searched entity's slots
     * @param id        id of the menu
     * @param inventory the searcher's inventory
     * @return the menu
     */
    public static SearchMenu client(Layout layout, int id, Inventory inventory) {
        return new SearchMenu(layout, id, inventory, new SimpleContainer(layout.size), null);
    }

    /**
     * Returns the layout of the searched entity's slots.
     *
     * @return the layout
     */
    public Layout getLayout() {
        return this.layout;
    }

    /**
     * Returns the searched entity.
     *
     * @return the entity, or {@code null} on the client
     */
    public @Nullable LivingEntity getEntity() {
        return this.entity;
    }

    /**
     * Tells whether a slot of a search menu holds the boots of the searched entity. The same on both sides.
     *
     * @param slot the slot
     * @return {@code true} for the boots slot
     */
    public static boolean isBootsSlot(Slot slot) {
        return slot instanceof EquipmentContainerSlot equipment && equipment.getEquipmentSlot() == EquipmentSlot.FEET;
    }

    /**
     * Tells whether the searched entity wears shackles, from its boots slot. The same on both sides.
     *
     * @return {@code true} if they are there
     */
    public boolean hasShackles() {
        for (Slot slot : this.slots) {
            if (isBootsSlot(slot))
                return slot.getItem().is(ModItems.SHACKLES);
        }

        return false;
    }

    /**
     * Keeps the menu open while the searched entity is alive, in the same level, still searchable for the searcher
     * ({@link Shackles#canSearch}: a captive, and the searcher's own hands are free) and within its reach for entities
     * plus a margin like vanilla's containers. Always true on the client, which never closes it itself.
     *
     * @param player the searcher
     * @return {@code true} if the search goes on
     */
    @Override
    public boolean stillValid(Player player) {
        return this.entity == null || this.entity.isAlive() && player.level() == this.entity.level() && Shackles.canSearch(player, this.entity)
                && PlayerReach.canReachEntity(player, this.entity, REACH_MARGIN);
    }

    /**
     * Moves an item with a shift click: from the searched entity to the searcher's inventory, or from the inventory into
     * the first of the entity's slots that takes it.
     *
     * @param player the searcher
     * @param index  index of the clicked slot
     * @return the moved item before the move, or empty if nothing moved
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);

        if (!slot.hasItem())
            return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int targetSlots = this.layout.cells.length;
        boolean moved = index < targetSlots ? moveItemStackTo(stack, targetSlots, targetSlots + PLAYER_SLOTS, true)
                : moveItemStackTo(stack, 0, targetSlots, false);

        if (!moved)
            return ItemStack.EMPTY;

        if (stack.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();

        return original;
    }

    /**
     * Layout of a searched entity's slots in rows of {@link #COLUMNS}, one per kind of entity, each with its own menu
     * type so that the client builds the same slots from the type alone.
     */
    public enum Layout {
        /**
         * A player: armor and the offhand in the first row, then the inventory and the hotbar, as indexed in
         * {@link Inventory}.
         */
        PLAYER(5, Inventory.SLOT_OFFHAND + 1, new Cell[]{
                new Cell(armorIndex(EquipmentSlot.HEAD), 0, 0, EquipmentSlot.HEAD),
                new Cell(armorIndex(EquipmentSlot.CHEST), 1, 0, EquipmentSlot.CHEST),
                new Cell(armorIndex(EquipmentSlot.LEGS), 2, 0, EquipmentSlot.LEGS),
                new Cell(armorIndex(EquipmentSlot.FEET), 3, 0, EquipmentSlot.FEET),
                new Cell(Inventory.SLOT_OFFHAND, 5, 0, EquipmentSlot.OFFHAND)}, true),
        /**
         * A mob: armor, then both hands, as indexed in {@link MobEquipmentContainer}.
         */
        MOB(1, MobEquipmentContainer.EQUIPMENT.length, mobCells(), false),
        /**
         * A villager: a mob's row, then its inventory.
         */
        VILLAGER(2, MobEquipmentContainer.EQUIPMENT.length + VILLAGER_INVENTORY, villagerCells(), false);

        private final int rows;
        private final int size;
        private final Cell[] cells;

        /**
         * Creates a layout.
         *
         * @param rows       number of rows
         * @param size       size of the container
         * @param cells      the special cells, or every cell
         * @param withPlayer whether the player's inventory and hotbar follow the special cells
         */
        Layout(int rows, int size, Cell[] cells, boolean withPlayer) {
            this.rows = rows;
            this.size = size;
            this.cells = withPlayer ? withInventory(cells) : cells;
        }

        /**
         * Returns the number of rows of the searched entity's slots.
         *
         * @return the rows
         */
        public int getRows() {
            return this.rows;
        }

        /**
         * Tells whether a cell of the upper part holds a slot, so the screen covers the others.
         *
         * @param column column of the cell
         * @param row    row of the cell
         * @return {@code true} if a slot is there
         */
        public boolean hasCell(int column, int row) {
            for (Cell cell : this.cells) {
                if (cell.column() == column && cell.row() == row)
                    return true;
            }

            return false;
        }

        /**
         * Returns the menu type of the layout.
         *
         * @return the registered type
         */
        public MenuType<SearchMenu> getType() {
            return switch (this) {
                case PLAYER -> ModMenus.SEARCH_PLAYER;
                case MOB -> ModMenus.SEARCH_MOB;
                case VILLAGER -> ModMenus.SEARCH_VILLAGER;
            };
        }

        /**
         * Adds a player's inventory (three rows) and hotbar (the last row) after the special cells.
         *
         * @param special armor and offhand cells
         * @return every cell
         */
        private static Cell[] withInventory(Cell[] special) {
            Cell[] cells = new Cell[special.length + PLAYER_SLOTS];

            System.arraycopy(special, 0, cells, 0, special.length);

            for (int index = 0; index < PLAYER_SLOTS; index++) {
                int inventoryIndex = index < INVENTORY_ROWS * COLUMNS ? HOTBAR_SIZE + index : index - INVENTORY_ROWS * COLUMNS;

                cells[special.length + index] = new Cell(inventoryIndex, index % COLUMNS, 1 + index / COLUMNS, null);
            }

            return cells;
        }

        /**
         * Returns a mob's cells: armor in the first four columns, the hands after a gap.
         *
         * @return the cells
         */
        private static Cell[] mobCells() {
            Cell[] cells = new Cell[MobEquipmentContainer.EQUIPMENT.length];

            for (int index = 0; index < cells.length; index++) {
                EquipmentSlot slot = MobEquipmentContainer.EQUIPMENT[index];

                cells[index] = new Cell(index, slot.isArmor() ? index : index + 1, 0, slot);
            }

            return cells;
        }

        /**
         * Returns the index of an armor piece in a player's {@link Inventory}: after the inventory and the hotbar.
         *
         * @param slot the armor slot
         * @return the index of the item
         */
        private static int armorIndex(EquipmentSlot slot) {
            return Inventory.INVENTORY_SIZE + slot.getIndex();
        }

        /**
         * Returns a villager's cells: a mob's row and the inventory in the second row.
         *
         * @return the cells
         */
        private static Cell[] villagerCells() {
            Cell[] mob = mobCells();
            Cell[] cells = new Cell[mob.length + VILLAGER_INVENTORY];

            System.arraycopy(mob, 0, cells, 0, mob.length);

            for (int index = 0; index < VILLAGER_INVENTORY; index++) {
                cells[mob.length + index] = new Cell(mob.length + index, index, 1, null);
            }

            return cells;
        }

        /**
         * One slot of the searched entity in the upper part.
         *
         * @param index     index of the item in the container
         * @param column    column of the cell
         * @param row       row of the cell
         * @param equipment equipment slot with its rules, or {@code null} for a plain slot
         */
        private record Cell(int index, int column, int row, @Nullable EquipmentSlot equipment) {
        }
    }
}
