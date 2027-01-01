package dev.artorias.obsidia.core.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Small window over the creative inventory with every variant of an item, opened under its slot.
 */
public final class VariantPicker {
    private static final int COLUMNS = 8;
    private static final int CELL = 18;
    private static final int ITEM_SIZE = 16;
    private static final int OFFSET_Y = 22;
    private static final int MARGIN = 4;
    private static final int DEPTH = 400;

    private final List<ItemStack> variants;
    private final int left;
    private final int top;
    private final int width;
    private final int height;

    /**
     * Opens the window under a slot, moved as far as needed to stay on the screen.
     *
     * @param variants     the variants
     * @param slotX        left edge of the slot on the screen
     * @param slotY        upper edge of the slot on the screen
     * @param screenWidth  width of the screen
     * @param screenHeight height of the screen
     */
    public VariantPicker(List<ItemStack> variants, int slotX, int slotY, int screenWidth, int screenHeight) {
        this.variants = variants;
        this.width = Math.min(variants.size(), COLUMNS) * CELL;
        this.height = Mth.positiveCeilDiv(variants.size(), COLUMNS) * CELL;
        this.left = Mth.clamp(slotX - 1, MARGIN, Math.max(MARGIN, screenWidth - this.width - MARGIN));
        this.top = Mth.clamp(slotY + OFFSET_Y, MARGIN, Math.max(MARGIN, screenHeight - this.height - MARGIN));
    }

    /**
     * Finds the variant under the mouse.
     *
     * @param mouseX mouse x on the screen
     * @param mouseY mouse y on the screen
     * @return the variant, not to be changed, or an empty stack
     */
    public ItemStack getHovered(double mouseX, double mouseY) {
        int index = getHoveredIndex(mouseX, mouseY);

        return index < 0 ? ItemStack.EMPTY : this.variants.get(index);
    }

    /**
     * Finds the number of the variant under the mouse.
     *
     * @param mouseX mouse x on the screen
     * @param mouseY mouse y on the screen
     * @return the number, -1 if there is none
     */
    private int getHoveredIndex(double mouseX, double mouseY) {
        if (mouseX < this.left || mouseY < this.top || mouseX >= this.left + this.width || mouseY >= this.top + this.height)
            return -1;

        int index = (int) (mouseX - this.left) / CELL + (int) (mouseY - this.top) / CELL * COLUMNS;

        return index < this.variants.size() ? index : -1;
    }

    /**
     * Draws the window over the items and tooltips of the inventory.
     *
     * @param graphics GUI graphics to draw with
     * @param mouseX   mouse x on the screen
     * @param mouseY   mouse y on the screen
     */
    public void render(GuiGraphics graphics, int mouseX, int mouseY) {
        int hovered = getHoveredIndex(mouseX, mouseY);

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, DEPTH);
        TooltipRenderUtil.renderTooltipBackground(graphics, this.left, this.top, this.width, this.height, 0);

        for (int index = 0; index < this.variants.size(); index++) {
            int x = this.left + index % COLUMNS * CELL + (CELL - ITEM_SIZE) / 2;
            int y = this.top + index / COLUMNS * CELL + (CELL - ITEM_SIZE) / 2;

            graphics.renderItem(this.variants.get(index), x, y);

            if (index == hovered)
                AbstractContainerScreen.renderSlotHighlight(graphics, x, y, 0);
        }

        graphics.pose().popPose();
    }
}
