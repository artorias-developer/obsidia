package dev.artorias.obsidia.torture.client.screen;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Yes or no question to a captor about the led prisoner: whether to take the shackles off before caging it, whether to
 * seat it in a vehicle. Both answers close the screen; closing it otherwise answers nothing. The game keeps running
 * behind it.
 */
public class QuestionScreen extends Screen {
    private static final int BUTTON_WIDTH = 98;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 4;
    private static final int TITLE_ABOVE_BUTTONS = 20;
    private static final int TEXT_COLOR = 0xFFFFFF;

    private final BooleanConsumer onAnswer;

    /**
     * Creates the question.
     *
     * @param question the question
     * @param onAnswer given {@code true} for yes, {@code false} for no
     */
    public QuestionScreen(Component question, BooleanConsumer onAnswer) {
        super(question);
        this.onAnswer = onAnswer;
    }

    /**
     * Places yes and no in the middle of the screen.
     */
    @Override
    protected void init() {
        int left = (this.width - BUTTON_WIDTH * 2 - BUTTON_GAP) / 2;
        int top = this.height / 2 - BUTTON_HEIGHT / 2;

        addRenderableWidget(Button.builder(CommonComponents.GUI_YES, button -> answer(true))
                .bounds(left, top, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_NO, button -> answer(false))
                .bounds(left + BUTTON_WIDTH + BUTTON_GAP, top, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    /**
     * Passes the answer on and closes the question.
     *
     * @param yes whether the answer is yes
     */
    private void answer(boolean yes) {
        this.onAnswer.accept(yes);
        onClose();
    }

    /**
     * Draws the background, the buttons and the question above them.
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
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - BUTTON_HEIGHT / 2 - TITLE_ABOVE_BUTTONS,
                TEXT_COLOR);
    }

    /**
     * Keeps the game running behind the question, also in single player.
     *
     * @return {@code false}
     */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
