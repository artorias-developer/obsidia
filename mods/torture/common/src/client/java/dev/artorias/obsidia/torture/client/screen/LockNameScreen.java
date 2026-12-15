package dev.artorias.obsidia.torture.client.screen;

import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.torture.capture.Lock;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import org.lwjgl.glfw.GLFW;

import java.util.function.Function;

/**
 * Screen for the name of a new lock, opened by an empty key held with unbound shackles or used on an unbound cage: a
 * text field, done and cancel. Done (or Enter) sends the name to the server, which binds the key and the shackles or
 * the cage if they are still free; the name cannot be changed afterwards. The game keeps running behind it.
 */
public class LockNameScreen extends Screen {
    private static final Component TITLE = Component.translatable("screen.obsidia_torture.lock_name");
    private static final Component HINT = Component.translatable("screen.obsidia_torture.lock_name.hint");
    private static final int FIELD_WIDTH = 200;
    private static final int FIELD_HEIGHT = 20;
    private static final int BUTTON_WIDTH = 98;
    private static final int BUTTON_GAP = 4;
    private static final int TITLE_ABOVE_FIELD = 20;
    private static final int BUTTONS_BELOW_FIELD = 30;
    private static final int TEXT_COLOR = 0xFFFFFF;

    private final Function<String, ObsidiaPayload> payload;
    private EditBox field;
    private Button doneButton;

    /**
     * Creates the screen.
     *
     * @param payload builds the payload that binds the lock from the typed name
     */
    public LockNameScreen(Function<String, ObsidiaPayload> payload) {
        super(TITLE);
        this.payload = payload;
    }

    /**
     * Places the text field in the middle of the screen with the buttons below it; done stays inactive while the name
     * is empty. The typed text survives a resize, which builds the widgets again.
     */
    @Override
    protected void init() {
        String typed = this.field != null ? this.field.getValue() : "";
        int left = (this.width - FIELD_WIDTH) / 2;
        int top = this.height / 2 - FIELD_HEIGHT / 2;

        this.field = new EditBox(this.font, left, top, FIELD_WIDTH, FIELD_HEIGHT, TITLE);
        this.field.setMaxLength(Lock.MAX_NAME_LENGTH);
        this.field.setHint(HINT);
        this.field.setValue(typed);
        this.field.setResponder(value -> updateDoneButton());
        addRenderableWidget(this.field);
        this.doneButton = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> confirm())
                .bounds(left, top + BUTTONS_BELOW_FIELD, BUTTON_WIDTH, FIELD_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(left + BUTTON_WIDTH + BUTTON_GAP, top + BUTTONS_BELOW_FIELD, BUTTON_WIDTH, FIELD_HEIGHT).build());
        updateDoneButton();
        setInitialFocus(this.field);
    }

    /**
     * Makes done active only while the field holds a name the server accepts.
     */
    private void updateDoneButton() {
        this.doneButton.active = Lock.toName(this.field.getValue()) != null;
    }

    /**
     * Sends the name to the server and closes the screen; does nothing while the name is empty.
     */
    private void confirm() {
        if (!this.doneButton.active)
            return;

        ObsidiaClientPlatform.INSTANCE.sendToServer(this.payload.apply(this.field.getValue()));
        onClose();
    }

    /**
     * Confirms the name with Enter, like vanilla's text screens.
     *
     * @param keyCode   GLFW key code
     * @param scanCode  platform scan code
     * @param modifiers held modifier keys
     * @return {@code true} if the key was handled
     */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            confirm();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /**
     * Draws the background, the widgets and the title above the text field.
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
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.field.getY() - TITLE_ABOVE_FIELD, TEXT_COLOR);
    }

    /**
     * Blinks the text cursor of the field.
     */
    @Override
    public void tick() {
        this.field.tick();
    }

    /**
     * Keeps the game running behind the screen, also in single player, like the sign editor.
     *
     * @return {@code false}
     */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
