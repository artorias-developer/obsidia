package dev.artorias.obsidia.core.client.guide;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Picture of a model that turns slowly and can be turned with the mouse. A gallery has the name of the shown entry and a row of
 * items below it that choose the entry. Names of several lines take their room from the picture.
 */
final class ModelBlock extends GuideBlock {
    private static final int PICTURE_HEIGHT = 92;
    private static final int PADDING = 6;
    private static final int SPACE_BELOW = 5;
    private static final int NAME_SPACE = 3;
    private static final int ITEM_SIZE = 17;
    private static final int MODEL_Z = 200;
    private static final float TILT = 20.0F;
    private static final float START_YAW = 145.0F;
    private static final float DEGREES_PER_MILLI = 0.02F;
    private static final float DEGREES_PER_PIXEL = 2.0F;
    private static final int SHADOW_COLOR = 0x30402810;
    private static final int SHADOW_STEPS = 6;
    private static final float SHADOW_SHARE = 0.9F;
    private static final int TOP_COLOR = 0xFFEBD8AE;
    private static final int BOTTOM_COLOR = 0xFFD6BA86;
    private static final float MAX_BLOCK_PIXELS = 46.0F;

    private final GuideStyle style;
    private final List<GuideModel> models;
    private final List<GuideEntry> entries;
    private final GuideSelection selection;
    private final List<List<FormattedCharSequence>> names;
    private final int nameHeight;
    private final int pictureHeight;
    private final int perRow;
    private float yaw = START_YAW;
    private long drawnAt = Util.getMillis();
    private boolean held;

    /**
     * Creates the picture.
     *
     * @param style     style of the pages
     * @param models    the models, one of which is shown
     * @param entries   entries of the gallery the models belong to, empty for a single model without a name
     * @param selection which model is shown
     */
    ModelBlock(GuideStyle style, List<GuideModel> models, List<GuideEntry> entries, GuideSelection selection) {
        super(PICTURE_HEIGHT + SPACE_BELOW + (entries.isEmpty() ? 0
                : NAME_SPACE + GuideStyle.LINE_HEIGHT + Mth.positiveCeilDiv(entries.size(), style.width() / ITEM_SIZE) * ITEM_SIZE));
        this.style = style;
        this.models = models;
        this.entries = entries;
        this.selection = selection;
        this.names = splitNames(style, entries);
        this.nameHeight = getNameHeight(this.names);
        this.pictureHeight = entries.isEmpty() ? PICTURE_HEIGHT : PICTURE_HEIGHT + NAME_SPACE + GuideStyle.LINE_HEIGHT - this.nameHeight;
        this.perRow = style.width() / ITEM_SIZE;
    }

    /**
     * Breaks the names of the entries into lines as wide as the page.
     *
     * @param style   style of the pages
     * @param entries the entries
     * @return the lines of every name
     */
    private static List<List<FormattedCharSequence>> splitNames(GuideStyle style, List<GuideEntry> entries) {
        return entries.stream().map(entry -> style.font().split(entry.stack().getHoverName(), style.width())).toList();
    }

    /**
     * Returns the height kept for the names, that of the longest one, so that the items stay in place when another entry is chosen.
     *
     * @param names lines of the names
     * @return the height
     */
    private static int getNameHeight(List<List<FormattedCharSequence>> names) {
        return NAME_SPACE + names.stream().mapToInt(List::size).max().orElse(0) * GuideStyle.LINE_HEIGHT;
    }

    /**
     * Draws the frame, the model and the entries of a gallery.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    @Override
    public void render(GuideView view, int x, int y) {
        GuiGraphics graphics = view.getGraphics();
        int width = this.style.width();

        graphics.fill(x, y, x + width, y + this.pictureHeight, GuideStyle.LINE_COLOR);
        graphics.fillGradient(x + 1, y + 1, x + width - 1, y + this.pictureHeight - 1, TOP_COLOR, BOTTOM_COLOR);
        turn();
        drawModel(graphics, this.models.get(this.selection.get()), x, y);

        if (this.entries.isEmpty())
            return;

        int lineY = y + this.pictureHeight + NAME_SPACE;

        for (FormattedCharSequence line : this.names.get(this.selection.get())) {
            graphics.drawString(this.style.font(), line, x + (width - this.style.font().width(line)) / 2, lineY, this.style.accent(), false);
            lineY += GuideStyle.LINE_HEIGHT;
        }

        for (int index = 0; index < this.entries.size(); index++) {
            int itemX = x + index % this.perRow * ITEM_SIZE;
            int itemY = y + this.pictureHeight + this.nameHeight + index / this.perRow * ITEM_SIZE;

            if (index == this.selection.get())
                ItemBlock.drawSlot(graphics, itemX - 1, itemY - 1, ITEM_SIZE + 1);

            view.drawItem(this.entries.get(index).stack(), itemX, itemY);
        }
    }

    /**
     * Turns the model by the time since the last frame, unless it is held with the mouse.
     */
    private void turn() {
        long now = Util.getMillis();

        if (!this.held)
            this.yaw = Mth.wrapDegrees(this.yaw + (now - this.drawnAt) * DEGREES_PER_MILLI);

        this.drawnAt = now;
    }

    /**
     * Draws a model as large as fits into the picture at any turn, seen a little from above, with a shadow below it.
     *
     * @param graphics GUI graphics to draw with
     * @param model    the model
     * @param x        left edge of the picture
     * @param y        top edge of the picture
     */
    private void drawModel(GuiGraphics graphics, GuideModel model, int x, int y) {
        float sin = Mth.sin(TILT * Mth.DEG_TO_RAD);
        float depth = model.getRadius() * sin;
        float tall = model.getHeight() * Mth.cos(TILT * Mth.DEG_TO_RAD) + 2.0F * depth;
        float scale = Math.min(MAX_BLOCK_PIXELS * model.getMagnification(),
                Math.min((this.style.width() - 2 * PADDING) / (2.0F * model.getRadius()), (this.pictureHeight - 2 * PADDING) / tall));
        float middleX = x + this.style.width() / 2.0F;
        float groundY = y + this.pictureHeight / 2.0F + scale * (tall / 2.0F - depth);

        drawShadow(graphics, middleX, groundY, scale * model.getRadius(), scale * depth);
        graphics.flush();

        PoseStack poseStack = graphics.pose();

        poseStack.pushPose();
        poseStack.translate(middleX, groundY, MODEL_Z);
        poseStack.scale(scale, -scale, scale);
        poseStack.mulPose(Axis.XP.rotationDegrees(TILT));
        poseStack.mulPose(Axis.YP.rotationDegrees(this.yaw));
        model.render(poseStack, graphics.bufferSource());
        poseStack.popPose();
    }

    /**
     * Draws a soft oval on the ground, of strips that get narrower away from the middle.
     *
     * @param graphics GUI graphics to draw with
     * @param x        middle of the oval
     * @param y        middle of the oval
     * @param width    half its width
     * @param height   half its height
     */
    private static void drawShadow(GuiGraphics graphics, float x, float y, float width, float height) {
        for (int step = -SHADOW_STEPS; step < SHADOW_STEPS; step++) {
            float share = (step + 0.5F) / SHADOW_STEPS;
            int half = Math.round(width * Mth.sqrt(1.0F - share * share) * SHADOW_SHARE);
            int top = Math.round(y + height * step / SHADOW_STEPS);
            int bottom = Math.round(y + height * (step + 1) / SHADOW_STEPS);

            if (bottom > top)
                graphics.fill(Math.round(x) - half, top, Math.round(x) + half, bottom, SHADOW_COLOR);
        }
    }

    /**
     * Holds the model for turning or shows the clicked entry.
     *
     * @param x x of the mouse in the block
     * @param y y of the mouse in the block
     * @return true if the picture or an entry was clicked
     */
    @Override
    public boolean click(double x, double y) {
        if (y < this.pictureHeight) {
            this.held = true;
            return true;
        }

        double rowsY = y - this.pictureHeight - this.nameHeight;
        int column = (int) (x / ITEM_SIZE);
        int index = (int) (rowsY / ITEM_SIZE) * this.perRow + column;

        if (rowsY < 0.0 || column >= this.perRow || index >= this.entries.size())
            return false;

        this.selection.set(index);
        return true;
    }

    /**
     * Turns the held model.
     *
     * @param distance distance moved to the right
     */
    @Override
    public void drag(double distance) {
        if (this.held)
            this.yaw = Mth.wrapDegrees(this.yaw + (float) distance * DEGREES_PER_PIXEL);
    }

    /**
     * Lets the model turn by itself again.
     */
    @Override
    public void release() {
        this.held = false;
    }
}
