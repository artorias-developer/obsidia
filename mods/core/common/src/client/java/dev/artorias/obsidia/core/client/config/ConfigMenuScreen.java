package dev.artorias.obsidia.core.client.config;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.config.ConfigFile;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * First settings screen of a mod, opened from Mod Menu: one button for the client settings, one for the server settings.
 * Each opens its own screen, which comes back here when it is closed.
 */
public final class ConfigMenuScreen extends Screen {
    private static final String CORE_PREFIX = "config." + ObsidiaCore.MOD_ID + ".";
    private static final int BUTTON_WIDTH = 200;
    private static final int BUTTON_SPACING = 8;

    private final Screen parent;
    private final String modId;
    private final ConfigFile<ClientConfig> clientFile;
    private final UnaryOperator<Screen> serverScreen;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);

    /**
     * Creates the screen.
     *
     * @param parent       screen to return to when this one is closed
     * @param modId        id of the mod, whose {@code config.<mod id>.title} is the title
     * @param clientFile   client settings file of the mod
     * @param serverScreen creates the screen of the server settings, given the screen it returns to
     */
    public ConfigMenuScreen(@Nullable Screen parent, String modId, ConfigFile<ClientConfig> clientFile, UnaryOperator<Screen> serverScreen) {
        super(Component.translatable("config." + modId + ".title"));
        this.parent = parent;
        this.modId = modId;
        this.clientFile = clientFile;
        this.serverScreen = serverScreen;
    }

    /**
     * Builds the title, the two buttons in the middle and Done below.
     */
    @Override
    protected void init() {
        this.layout.addToHeader(new StringWidget(this.title, this.font));

        GridLayout.RowHelper buttons = this.layout.addToContents(new GridLayout().rowSpacing(BUTTON_SPACING)).createRowHelper(1);

        buttons.addChild(Button.builder(Component.translatable(CORE_PREFIX + "client"),
                button -> open(new ClientConfigScreen(this, this.modId, this.clientFile))).width(BUTTON_WIDTH).build());
        buttons.addChild(Button.builder(Component.translatable(CORE_PREFIX + "server"),
                button -> open(this.serverScreen.apply(this))).width(BUTTON_WIDTH).build());
        this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(BUTTON_WIDTH).build());
        this.layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }

    /**
     * Opens a screen.
     *
     * @param screen the screen
     */
    private void open(@Nullable Screen screen) {
        if (this.minecraft != null)
            this.minecraft.setScreen(screen);
    }

    /**
     * Lays the widgets out for the current window size.
     */
    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();
    }

    /**
     * Draws the screen background under the widgets; in this version a screen draws it itself.
     *
     * @param graphics    graphics to draw with
     * @param mouseX      mouse x
     * @param mouseY      mouse y
     * @param partialTick partial tick
     */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /**
     * Returns to the parent screen.
     */
    @Override
    public void onClose() {
        open(this.parent);
    }
}
