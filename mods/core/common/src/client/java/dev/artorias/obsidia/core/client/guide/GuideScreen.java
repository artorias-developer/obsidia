package dev.artorias.obsidia.core.client.guide;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.core.api.Easing;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Screen of a guide book: an open book with two pages, tabs of the contents and of every chapter on both sides and an arrow in the outer corner
 * of each page. Pages turn with the arrows, the mouse wheel and the arrow or page keys, the leaf folding over the spine.
 * The book opens where it was closed, until the game is left. Everything happens on the client.
 */
public class GuideScreen extends Screen {
    private static final int TEXTURE_WIDTH = 512;
    private static final int TEXTURE_HEIGHT = 256;
    private static final int BOOK_WIDTH = 356;
    private static final int BOOK_HEIGHT = 226;
    private static final int PAGE_WIDTH = 164;
    private static final int PAGE_HEIGHT = 206;
    private static final int LEFT_PAGE = 14;
    private static final int SPINE = LEFT_PAGE + PAGE_WIDTH;
    private static final int PAGE_TOP = 9;
    private static final int TEXT_MARGIN = 14;
    private static final int TEXT_WIDTH = PAGE_WIDTH - 2 * TEXT_MARGIN;
    private static final int TEXT_HEIGHT = 168;
    private static final int FOOTER_Y = PAGE_TOP + 187;
    private static final int TAB_U = 360;
    private static final int TAB_LIT_U = 390;
    private static final int TAB_LEFT_V = 22;
    private static final int TAB_WIDTH = 28;
    private static final int TAB_HEIGHT = 20;
    private static final int TAB_STEP = 21;
    private static final int TAB_TOP = 20;
    private static final int TAB_VISIBLE = 21;
    private static final int TAB_LIT_SHIFT = 3;
    private static final int TAB_ITEM_MARGIN = 3;
    private static final int TAB_ITEM_TOP = 2;
    private static final int ARROW_BACK_U = 360;
    private static final int ARROW_NEXT_U = 378;
    private static final int ARROW_V = 44;
    private static final int ARROW_LIT_V = 56;
    private static final int ARROW_WIDTH = 16;
    private static final int ARROW_HEIGHT = 10;
    private static final int SCREEN_MARGIN = 2;
    private static final int NUMBER_COLOR = 0x8F6F4C;
    private static final int LEAF_Z = 400;
    private static final int LEAF_SHADE_Z = 400;
    private static final int LEAF_SHADE_ALPHA = 90;
    private static final float TURN_MILLIS = 320.0F;
    private static final float MIN_LEAF_WIDTH = 0.02F;
    private static final double NO_MOUSE = -1000.0;
    private static final int NO_TAB = -1;

    private static final Map<String, Integer> LAST_PAGES = new HashMap<>();

    private final Guide guide;
    private final ItemStack book;
    private @Nullable GuidePages pages;
    private int page;
    private int turnedFrom;
    private long turnedAt;
    private boolean turning;
    private float scale = 1.0F;
    private float left;
    private float top;
    private @Nullable GuideBlock dragged;

    /**
     * Creates the screen.
     *
     * @param guide content of the book
     * @param book  item of the book, shown on the tab of the contents
     */
    public GuideScreen(Guide guide, ItemLike book) {
        super(book.asItem().getDescription());
        this.guide = guide;
        this.book = new ItemStack(book);
    }

    /**
     * Places the book in the middle, smaller only if the window has no room for it, and lays out its pages the first time.
     */
    @Override
    protected void init() {
        float bookWidth = BOOK_WIDTH + 2 * (TAB_VISIBLE + TAB_LIT_SHIFT + SCREEN_MARGIN);

        this.scale = Math.min(1.0F, Math.min(this.width / bookWidth, this.height / (float) (BOOK_HEIGHT + 2 * SCREEN_MARGIN)));
        this.left = Math.round((this.width - BOOK_WIDTH * this.scale) / 2.0F);
        this.top = Math.round((this.height - BOOK_HEIGHT * this.scale) / 2.0F);

        if (this.pages != null)
            return;

        this.pages = new GuidePages(this.guide, new GuideStyle(this.font, TEXT_WIDTH, this.guide.getAccent()), TEXT_HEIGHT,
                chapter -> openPage(this.pages.getStart(chapter)));
        this.page = Math.min(LAST_PAGES.getOrDefault(this.guide.getModId(), 0), this.pages.size() - 2);
    }

    /**
     * Draws the tabs, the book, the turning leaf and the tooltip.
     *
     * @param graphics    GUI graphics to draw with
     * @param mouseX      x of the mouse
     * @param mouseY      y of the mouse
     * @param partialTick fraction of the current tick
     */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        float turned = getTurned();
        GuideView view = new GuideView(graphics, this.turning ? NO_MOUSE : toBookX(mouseX), this.turning ? NO_MOUSE : toBookY(mouseY));
        PoseStack poseStack = graphics.pose();

        poseStack.pushPose();
        poseStack.translate(this.left, this.top, 0.0F);
        poseStack.scale(this.scale, this.scale, 1.0F);
        drawTabs(view);
        graphics.blit(this.guide.getTexture(), 0, 0, 0.0F, 0.0F, BOOK_WIDTH, BOOK_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);

        if (this.turning) {
            boolean forward = this.page > this.turnedFrom;

            drawPage(view, forward ? this.turnedFrom : this.page);
            drawPage(view, (forward ? this.page : this.turnedFrom) + 1);
            drawLeaf(view, forward, turned);
        } else {
            drawPage(view, this.page);
            drawPage(view, this.page + 1);
        }

        poseStack.popPose();

        if (view.getItem() != null)
            graphics.renderTooltip(this.font, view.getItem(), mouseX, mouseY);
        else if (view.getText() != null)
            graphics.renderTooltip(this.font, view.getText(), mouseX, mouseY);
    }

    /**
     * Returns how far the leaf has turned and ends the turn when it lies flat.
     *
     * @return 0 to 1
     */
    private float getTurned() {
        float share = (Util.getMillis() - this.turnedAt) / TURN_MILLIS;

        if (share >= 1.0F)
            this.turning = false;

        return Easing.smooth(Mth.clamp(share, 0.0F, 1.0F));
    }

    /**
     * Draws the turning leaf over the pages: it gets narrower towards the spine with the page it shows first and wider on the other side with the
     * page on its back, darker the steeper it stands.
     *
     * @param view    the frame
     * @param forward whether it turns to the left
     * @param turned  how far it has turned, 0 to 1
     */
    private void drawLeaf(GuideView view, boolean forward, float turned) {
        boolean front = turned < 0.5F;
        int shown = (front ? this.turnedFrom : this.page) + (forward == front ? 1 : 0);
        float width = Math.max(MIN_LEAF_WIDTH, Math.abs(Mth.cos(turned * Mth.PI)));
        int x = getPageX(shown);
        GuiGraphics graphics = view.getGraphics();
        PoseStack poseStack = graphics.pose();

        graphics.flush();
        poseStack.pushPose();
        poseStack.translate(SPINE, 0.0F, LEAF_Z);
        poseStack.scale(width, 1.0F, 1.0F);
        poseStack.translate(-SPINE, 0.0F, 0.0F);
        graphics.blit(this.guide.getTexture(), x, PAGE_TOP, x, PAGE_TOP, PAGE_WIDTH, PAGE_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        drawPage(view, shown);
        graphics.fill(x, PAGE_TOP, x + PAGE_WIDTH, PAGE_TOP + PAGE_HEIGHT, LEAF_SHADE_Z, (int) ((1.0F - width) * LEAF_SHADE_ALPHA) << 24);
        graphics.flush();
        poseStack.popPose();
    }

    /**
     * Returns the left edge of a page in the book.
     *
     * @param index index of the page
     * @return left edge; even pages lie on the left
     */
    private static int getPageX(int index) {
        return index % 2 == 0 ? LEFT_PAGE : SPINE;
    }

    /**
     * Draws the text of a page, its number and its arrow.
     *
     * @param view  the frame
     * @param index index of the page
     */
    private void drawPage(GuideView view, int index) {
        GuiGraphics graphics = view.getGraphics();
        int x = getPageX(index);

        for (GuidePages.Placed placed : this.pages.getBlocks(index)) {
            placed.block().render(view, x + TEXT_MARGIN, PAGE_TOP + TEXT_MARGIN + placed.y());
        }

        Component number = Component.literal(Integer.toString(index + 1));

        if (index > 0)
            graphics.drawString(this.font, number, x + (PAGE_WIDTH - this.font.width(number)) / 2, FOOTER_Y, NUMBER_COLOR, false);

        if (!hasArrow(index))
            return;

        int arrowX = getArrowX(index);
        boolean lit = view.isOver(arrowX, FOOTER_Y, ARROW_WIDTH, ARROW_HEIGHT);

        graphics.blit(this.guide.getTexture(), arrowX, FOOTER_Y, index % 2 == 0 ? ARROW_BACK_U : ARROW_NEXT_U, lit ? ARROW_LIT_V : ARROW_V, ARROW_WIDTH,
                ARROW_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    /**
     * Tells whether a page has an arrow: every left one but the first, every right one but the last.
     *
     * @param index index of the page
     * @return true if it has
     */
    private boolean hasArrow(int index) {
        return index > 0 && index < this.pages.size() - 1;
    }

    /**
     * Returns the left edge of the arrow of a page.
     *
     * @param index index of the page
     * @return left edge in the book
     */
    private static int getArrowX(int index) {
        return index % 2 == 0 ? LEFT_PAGE + TEXT_MARGIN : SPINE + PAGE_WIDTH - TEXT_MARGIN - ARROW_WIDTH;
    }

    /**
     * Draws the tabs, which the book then partly covers; the one of the open chapter is brighter and sticks out farther.
     *
     * @param view the frame
     */
    private void drawTabs(GuideView view) {
        GuiGraphics graphics = view.getGraphics();
        int selected = this.pages.getChapter(this.page) + 1;

        for (int tab = 0; tab < getTabCount(); tab++) {
            boolean lit = tab == selected;
            boolean leftSide = isLeftTab(tab);
            int shift = lit ? TAB_LIT_SHIFT : 0;
            int x = leftSide ? -TAB_VISIBLE - shift : BOOK_WIDTH + TAB_VISIBLE + shift - TAB_WIDTH;
            int y = getTabY(tab);
            int itemX = leftSide ? x + TAB_ITEM_MARGIN : x + TAB_WIDTH - TAB_ITEM_MARGIN - 16;

            graphics.blit(this.guide.getTexture(), x, y, lit ? TAB_LIT_U : TAB_U, leftSide ? TAB_LEFT_V : 0, TAB_WIDTH, TAB_HEIGHT, TEXTURE_WIDTH,
                    TEXTURE_HEIGHT);
            graphics.renderFakeItem(tab == 0 ? this.book : this.guide.getChapters().get(tab - 1).getIcon(), itemX, y + TAB_ITEM_TOP);

            if (view.isOver(leftSide ? x : BOOK_WIDTH, y, TAB_VISIBLE + shift, TAB_HEIGHT))
                view.setTooltip(tab == 0 ? Component.translatable("guide.obsidia_core.contents") : this.guide.getChapters().get(tab - 1).getTitle());
        }
    }

    /**
     * Returns the number of tabs: the contents and every chapter.
     *
     * @return number of tabs
     */
    private int getTabCount() {
        return this.guide.getChapters().size() + 1;
    }

    /**
     * Tells on which side a tab is; the first half is on the left.
     *
     * @param tab index of the tab
     * @return true for the left side
     */
    private boolean isLeftTab(int tab) {
        return tab < Mth.positiveCeilDiv(getTabCount(), 2);
    }

    /**
     * Returns the top edge of a tab.
     *
     * @param tab index of the tab
     * @return top edge in the book
     */
    private int getTabY(int tab) {
        return TAB_TOP + (isLeftTab(tab) ? tab : tab - Mth.positiveCeilDiv(getTabCount(), 2)) * TAB_STEP;
    }

    /**
     * Returns the tab at a point.
     *
     * @param x x in the book
     * @param y y in the book
     * @return index of the tab, -1 if there is none
     */
    private int findTab(double x, double y) {
        for (int tab = 0; tab < getTabCount(); tab++) {
            if (GuideView.contains(x - (isLeftTab(tab) ? -TAB_VISIBLE : BOOK_WIDTH), y - getTabY(tab), TAB_VISIBLE, TAB_HEIGHT))
                return tab;
        }

        return NO_TAB;
    }

    /**
     * Converts a position of the mouse to the book.
     *
     * @param x x on the screen
     * @return x in the book
     */
    private double toBookX(double x) {
        return (x - this.left) / this.scale;
    }

    /**
     * Converts a position of the mouse to the book.
     *
     * @param y y on the screen
     * @return y in the book
     */
    private double toBookY(double y) {
        return (y - this.top) / this.scale;
    }

    /**
     * Turns to the two pages a page is on, if they are not open already; a turn still going on is finished at once.
     *
     * @param index index of the page; outside of the book nothing happens
     */
    private void openPage(int index) {
        int target = index - Math.floorMod(index, 2);

        if (target < 0 || target >= this.pages.size() || target == this.page)
            return;

        this.turnedFrom = this.page;
        this.turnedAt = Util.getMillis();
        this.turning = true;
        this.page = target;
        LAST_PAGES.put(this.guide.getModId(), target);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    /**
     * Handles a left click on a tab, an arrow or a part of a page.
     *
     * @param mouseX x of the mouse
     * @param mouseY y of the mouse
     * @param button the mouse button
     * @return true if something was clicked
     */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT)
            return super.mouseClicked(mouseX, mouseY, button);

        double x = toBookX(mouseX);
        double y = toBookY(mouseY);
        int tab = findTab(x, y);

        if (tab != NO_TAB) {
            openPage(tab == 0 ? 0 : this.pages.getStart(tab - 1));
            return true;
        }

        return clickPage(this.page, x, y) || clickPage(this.page + 1, x, y) || super.mouseClicked(mouseX, mouseY, button);
    }

    /**
     * Handles a left click on the arrow or a block of a page.
     *
     * @param index index of the page
     * @param x     x in the book
     * @param y     y in the book
     * @return true if something was clicked
     */
    private boolean clickPage(int index, double x, double y) {
        if (hasArrow(index) && GuideView.contains(x - getArrowX(index), y - FOOTER_Y, ARROW_WIDTH, ARROW_HEIGHT)) {
            openPage(index % 2 == 0 ? this.page - 2 : this.page + 2);
            return true;
        }

        for (GuidePages.Placed placed : this.pages.getBlocks(index)) {
            double blockX = x - getPageX(index) - TEXT_MARGIN;
            double blockY = y - PAGE_TOP - TEXT_MARGIN - placed.y();

            if (GuideView.contains(blockX, blockY, TEXT_WIDTH, placed.block().getHeight()) && placed.block().click(blockX, blockY)) {
                this.dragged = placed.block();
                return true;
            }
        }

        return false;
    }

    /**
     * Passes a drag to the block it began on.
     *
     * @param mouseX x of the mouse
     * @param mouseY y of the mouse
     * @param button the mouse button
     * @param dragX  distance moved to the right
     * @param dragY  distance moved down
     * @return true if a block is being dragged
     */
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.dragged == null)
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);

        this.dragged.drag(dragX / this.scale);
        return true;
    }

    /**
     * Ends a drag.
     *
     * @param mouseX x of the mouse
     * @param mouseY y of the mouse
     * @param button the mouse button
     * @return true if a block was being dragged
     */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.dragged == null)
            return super.mouseReleased(mouseX, mouseY, button);

        this.dragged.release();
        this.dragged = null;
        return true;
    }

    /**
     * Turns the pages with the mouse wheel, down for the next ones.
     *
     * @param mouseX  x of the mouse
     * @param mouseY  y of the mouse
     * @param scrollX sideways movement of the wheel, unused
     * @param scrollY movement of the wheel, positive upwards
     * @return always true
     */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0)
            openPage(scrollY > 0.0 ? this.page - 2 : this.page + 2);

        return true;
    }

    /**
     * Turns the pages with the arrow and page keys, opens the contents with Home and closes the book with the inventory key.
     *
     * @param keyCode   the key
     * @param scanCode  its scan code
     * @param modifiers held modifier keys
     * @return true if the key was used
     */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> openPage(this.page - 2);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> openPage(this.page + 2);
            case GLFW.GLFW_KEY_HOME -> openPage(0);
            default -> {
                if (!this.minecraft.options.keyInventory.matches(keyCode, scanCode))
                    return super.keyPressed(keyCode, scanCode, modifiers);

                onClose();
            }
        }

        return true;
    }

    /**
     * Keeps the game running behind the book, as others may act meanwhile.
     *
     * @return always false
     */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
