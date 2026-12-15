package dev.artorias.obsidia.torture.client.screen;

import dev.artorias.obsidia.torture.menu.SearchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Screen of searching a shackled entity: vanilla's chest background cut to the rows of the searched entity's slots
 * ({@link SearchMenu.Layout}), with the cells that hold no slot painted over, and the searcher's inventory below.
 */
public class SearchScreen extends AbstractContainerScreen<SearchMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/container/generic_54.png");
    private static final int WIDTH = 176;
    private static final int BASE_HEIGHT = 114;
    private static final int HEADER = 17;
    private static final int INVENTORY_PART_TOP = 126;
    private static final int INVENTORY_PART_HEIGHT = 96;
    private static final int INVENTORY_LABEL_ABOVE_BOTTOM = 94;
    private static final int PANEL_COLOR = 0xFFC6C6C6;
    private static final int CELL_INSET = 1;

    /**
     * Creates the screen.
     *
     * @param menu      the search menu
     * @param inventory the searcher's inventory
     * @param title     title with the searched entity's name
     */
    public SearchScreen(SearchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = BASE_HEIGHT + menu.getLayout().getRows() * SearchMenu.CELL;
        this.inventoryLabelY = this.imageHeight - INVENTORY_LABEL_ABOVE_BOTTOM;
    }

    /**
     * Draws the screen and the tooltip of the hovered item.
     *
     * @param graphics    graphics to draw with
     * @param mouseX      mouse x in GUI pixels
     * @param mouseY      mouse y in GUI pixels
     * @param partialTick fraction of the current tick
     */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    /**
     * Draws the chest background with as many slot rows as the layout has and paints over the cells without a slot.
     *
     * @param graphics    graphics to draw with
     * @param partialTick fraction of the current tick
     * @param mouseX      mouse x in GUI pixels
     * @param mouseY      mouse y in GUI pixels
     */
    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        SearchMenu.Layout layout = this.menu.getLayout();
        int rows = layout.getRows();
        int top = HEADER + rows * SearchMenu.CELL;

        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0, 0, this.imageWidth, top);
        graphics.blit(BACKGROUND, this.leftPos, this.topPos + top, 0, INVENTORY_PART_TOP, this.imageWidth, INVENTORY_PART_HEIGHT);

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < SearchMenu.COLUMNS; column++) {
                if (layout.hasCell(column, row))
                    continue;

                int x = this.leftPos + SearchMenu.LEFT + column * SearchMenu.CELL - CELL_INSET;
                int y = this.topPos + SearchMenu.TOP + row * SearchMenu.CELL - CELL_INSET;

                graphics.fill(x, y, x + SearchMenu.CELL, y + SearchMenu.CELL, PANEL_COLOR);
            }
        }
    }
}
