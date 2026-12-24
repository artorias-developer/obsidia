package dev.artorias.obsidia.core.client.wheel;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.client.api.MouseTurn;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Wheel of choices about something the player clicked: every choice is a wooden inlay of a round lock plate with its
 * icon, as big as the art's cells (every pixel of the item a cell), in the style of the lock of the lockpicking
 * minigame ({@link WheelPainter}).
 * The cursor is hidden; moving the mouse turns a pointer around the hub and picks the sector it points at, whose name
 * shows in the middle, and a left click runs the picked choice. Escape closes the wheel without a choice, and it closes
 * by itself once what it is about is gone or out of reach. The game keeps running behind it. Nothing is sent or done
 * until a choice is run; the image is painted when the wheel opens and when another sector is picked.
 */
public class ActionWheelScreen extends Screen {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ObsidiaCore.MOD_ID, "dynamic/action_wheel");
    private static final double POINTER_REACH = 48.0;
    private static final double DEAD_ZONE = 14.0;
    private static final double POINTER_SPEED = 0.3;
    private static final int ICON_SIZE = 16;
    private static final int POINTER_CELLS = 4;
    private static final int LABEL_WIDTH = 66;
    private static final int LINE_HEIGHT = 10;
    private static final int LABEL_COLOR = 0xFFF0DCAA;
    private static final int TITLE_COLOR = 0xFF9A9AA6;
    private static final int POINTER_COLOR = 0xFFD6D6D2;
    private static final int POINTER_EDGE = 0xFF100E10;
    private static final float SCREEN_SHARE = 0.6F;
    private static final float TICK_PITCH = 1.7F;
    private static final float TICK_VOLUME = 0.3F;
    private static final int SHADE_TOP = 0x50000000;
    private static final int SHADE_BOTTOM = 0x80000000;

    private final List<WheelOption> options;
    private final BooleanSupplier valid;
    private DynamicTexture texture;
    private WheelPainter painter;
    private int selected = -1;
    private @Nullable Component labelText;
    private List<FormattedCharSequence> labelLines = List.of();
    private int[] labelX = new int[0];
    private double pointerX;
    private double pointerY;
    private double lastMouseX = Double.NaN;
    private double lastMouseY = Double.NaN;

    /**
     * Creates the wheel.
     *
     * @param title   what the choices are about, shown in the middle while nothing is picked
     * @param options the choices, at least one; a single one is picked from the start
     * @param valid   tells every tick whether what the wheel is about is still there and in reach
     */
    public ActionWheelScreen(Component title, List<WheelOption> options, BooleanSupplier valid) {
        super(title);
        this.options = List.copyOf(options);
        this.valid = valid;

        if (this.options.size() == 1)
            this.selected = 0;
    }

    /**
     * Forgets the art of the wheel read so far; called by the loader part when the client's resources reload.
     */
    public static void clearCache() {
        WheelPainter.clearCache();
    }

    /**
     * Hides the cursor, lets the mouse move without the window's edges stopping it and paints the wheel the first time.
     */
    @Override
    protected void init() {
        this.lastMouseX = Double.NaN;
        this.lastMouseY = Double.NaN;
        setCursor(GLFW.GLFW_CURSOR_DISABLED);

        if (this.texture == null) {
            this.painter = WheelPainter.get(this.minecraft.getResourceManager());

            if (this.painter == null) {
                onClose();
                return;
            }

            this.texture = new DynamicTexture(new NativeImage(WheelPainter.SIZE, WheelPainter.SIZE, false));
            this.minecraft.getTextureManager().register(TEXTURE, this.texture);
            repaint();
        }
    }

    /**
     * Gives the cursor back and frees the image.
     */
    @Override
    public void removed() {
        setCursor(GLFW.GLFW_CURSOR_NORMAL);

        if (this.texture != null) {
            this.minecraft.getTextureManager().release(TEXTURE);
            this.texture = null;
        }
    }

    /**
     * Sets the cursor mode with the cursor in the middle of the window.
     *
     * @param mode GLFW cursor mode
     */
    private void setCursor(int mode) {
        Window window = this.minecraft.getWindow();

        InputConstants.grabOrReleaseMouse(window.getWindow(), mode, window.getScreenWidth() / 2.0, window.getScreenHeight() / 2.0);
    }

    /**
     * Paints the wheel with the picked sector into the image and uploads it.
     */
    private void repaint() {
        NativeImage image = this.texture.getPixels();

        if (image != null) {
            this.painter.paint(image, this.options.size(), this.selected);
            this.texture.upload();
        }
    }

    /**
     * Closes the wheel once what it is about is gone or out of reach.
     */
    @Override
    public void tick() {
        if (!this.valid.getAsBoolean())
            onClose();
    }

    /**
     * Moves the pointer by the movement of the mouse, as fast as the mouse turns the view in the game, and picks the
     * sector it points at once it is out of the middle.
     *
     * @param mouseX mouse x in GUI pixels
     * @param mouseY mouse y in GUI pixels
     */
    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        double scale = this.minecraft.getWindow().getGuiScale();
        double movedX = (mouseX - this.lastMouseX) * scale;
        double movedY = (mouseY - this.lastMouseY) * scale;

        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;

        if (Double.isNaN(movedX) || Double.isNaN(movedY))
            return;

        double speed = MouseTurn.stepsPerPixel(this.minecraft.options) * POINTER_SPEED;

        this.pointerX += movedX * speed;
        this.pointerY += movedY * speed;

        double length = Math.sqrt(this.pointerX * this.pointerX + this.pointerY * this.pointerY);

        if (length > POINTER_REACH) {
            this.pointerX *= POINTER_REACH / length;
            this.pointerY *= POINTER_REACH / length;
        }

        if (length > DEAD_ZONE)
            select(WheelPainter.sectorAt(Math.atan2(this.pointerY, this.pointerX), this.options.size()));
    }

    /**
     * Picks a sector, with a quiet click and a new image when it changes.
     *
     * @param index index of the sector
     */
    private void select(int index) {
        if (index == this.selected)
            return;

        this.selected = index;
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), TICK_PITCH, TICK_VOLUME));
        repaint();
    }

    /**
     * Runs the picked choice on a left click, after closing the wheel; a click with nothing picked does nothing.
     *
     * @param mouseX mouse x in GUI pixels
     * @param mouseY mouse y in GUI pixels
     * @param button GLFW mouse button
     * @return {@code true}, the click belongs to the wheel
     */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && this.selected >= 0) {
            WheelOption option = this.options.get(this.selected);

            onClose();
            option.action().run();
        }

        return true;
    }

    /**
     * Darkens the game behind the wheel a little, without vanilla's blur.
     *
     * @param graphics    graphics to draw with
     * @param mouseX      mouse x in GUI pixels
     * @param mouseY      mouse y in GUI pixels
     * @param partialTick fraction of the current tick
     */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, this.width, this.height, SHADE_TOP, SHADE_BOTTOM);
    }

    /**
     * Draws the wheel in the middle of the screen like the lock of the lockpicking minigame: about
     * {@link #SCREEN_SHARE} of the window's height, rounded to the nearest whole number of window pixels per pixel of
     * the image so it stays crisp, fewer if it would not fit the window, at least one; the image, the icons, the pointer in the hole and the name of the picked
     * choice or, with nothing picked, the title.
     *
     * @param graphics    graphics to draw with
     * @param mouseX      mouse x in GUI pixels
     * @param mouseY      mouse y in GUI pixels
     * @param partialTick fraction of the current tick
     */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        Window window = this.minecraft.getWindow();
        int pixels = Math.max(1, Math.round(window.getHeight() * SCREEN_SHARE / WheelPainter.SIZE));

        while (pixels > 1 && WheelPainter.SIZE * pixels > window.getHeight()) {
            pixels--;
        }

        float guiScale = (float) window.getGuiScale();
        int left = (window.getWidth() - WheelPainter.SIZE * pixels) / 2;
        int top = (window.getHeight() - WheelPainter.SIZE * pixels) / 2;

        graphics.pose().pushPose();
        graphics.pose().translate(left / guiScale, top / guiScale, 0.0F);
        graphics.pose().scale(pixels / guiScale, pixels / guiScale, 1.0F);
        graphics.blit(TEXTURE, 0, 0, 0.0F, 0.0F, WheelPainter.SIZE, WheelPainter.SIZE, WheelPainter.SIZE, WheelPainter.SIZE);
        drawIcons(graphics);
        drawPointer(graphics);
        drawLabel(graphics);
        graphics.pose().popPose();
    }

    /**
     * Draws the icon of every choice in the middle of its sector, {@link WheelPainter#CELL} times its size, so every
     * pixel of the item is a cell of the art, on the cells of the art.
     *
     * @param graphics graphics to draw with, its origin at the top left of the image
     */
    private void drawIcons(GuiGraphics graphics) {
        int count = this.options.size();

        for (int i = 0; i < count; i++) {
            double angle = WheelPainter.sectorAngle(i, count);
            float radius = WheelPainter.iconRadius(angle);
            float x = WheelPainter.CENTER_X + (float) Math.cos(angle) * radius;
            float y = WheelPainter.CENTER_Y + (float) Math.sin(angle) * radius;
            int size = ICON_SIZE * WheelPainter.CELL;

            graphics.pose().pushPose();
            graphics.pose().translate(onCells(x - size / 2.0F), onCells(y - size / 2.0F), 0.0F);
            graphics.pose().scale(WheelPainter.CELL, WheelPainter.CELL, 1.0F);
            graphics.renderItem(this.options.get(i).icon(), 0, 0);
            graphics.pose().popPose();
        }
    }

    /**
     * Draws the pointer, a light square of cells with a dark edge one cell wide on the cells of the art, inside the hole
     * in the direction the mouse moved, once it is out of the middle.
     *
     * @param graphics graphics to draw with, its origin at the top left of the image
     */
    private void drawPointer(GuiGraphics graphics) {
        double length = Math.sqrt(this.pointerX * this.pointerX + this.pointerY * this.pointerY);

        if (length <= DEAD_ZONE)
            return;

        float radius = WheelPainter.pointerRadius(Math.atan2(this.pointerY, this.pointerX));
        int size = POINTER_CELLS * WheelPainter.CELL;
        int x = onCells(WheelPainter.CENTER_X + (float) (this.pointerX / length) * radius - size / 2.0F);
        int y = onCells(WheelPainter.CENTER_Y + (float) (this.pointerY / length) * radius - size / 2.0F);

        graphics.fill(x, y, x + size, y + size, POINTER_EDGE);
        graphics.fill(x + WheelPainter.CELL, y + WheelPainter.CELL, x + size - WheelPainter.CELL, y + size - WheelPainter.CELL, POINTER_COLOR);
    }

    /**
     * Rounds a position on the image to the nearest edge of a cell of the art.
     *
     * @param position position in pixels of the image
     * @return the nearest multiple of {@link WheelPainter#CELL}
     */
    private static int onCells(float position) {
        return Math.round(position / WheelPainter.CELL) * WheelPainter.CELL;
    }

    /**
     * Draws the name of the picked choice on the plate in the middle, wrapped to fit it, or the title in gray while
     * nothing is picked. The text is wrapped and measured only when another one is shown ({@link #layOutLabel}).
     *
     * @param graphics graphics to draw with, its origin at the top left of the image
     */
    private void drawLabel(GuiGraphics graphics) {
        boolean picked = this.selected >= 0;
        Component text = picked ? this.options.get(this.selected).label() : this.title;

        if (text != this.labelText)
            layOutLabel(text);

        int top = Math.round(WheelPainter.CENTER_Y) - this.labelLines.size() * LINE_HEIGHT / 2 + 1;

        for (int i = 0; i < this.labelLines.size(); i++) {
            graphics.drawString(this.font, this.labelLines.get(i), this.labelX[i], top + i * LINE_HEIGHT, picked ? LABEL_COLOR : TITLE_COLOR, true);
        }
    }

    /**
     * Wraps a text to the plate and centres each of its lines.
     *
     * @param text the text to show
     */
    private void layOutLabel(Component text) {
        this.labelText = text;
        this.labelLines = this.font.split(text, LABEL_WIDTH);
        this.labelX = new int[this.labelLines.size()];

        for (int i = 0; i < this.labelX.length; i++) {
            this.labelX[i] = Math.round(WheelPainter.CENTER_X) - this.font.width(this.labelLines.get(i)) / 2;
        }
    }

    /**
     * Keeps the game running behind the wheel, also in single player.
     *
     * @return {@code false}
     */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
