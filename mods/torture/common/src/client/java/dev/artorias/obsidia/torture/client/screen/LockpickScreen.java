package dev.artorias.obsidia.torture.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.artorias.obsidia.core.client.api.MouseTurn;
import dev.artorias.obsidia.core.client.api.ObsidiaKeyMappings;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Lockpicking;
import dev.artorias.obsidia.torture.client.registry.ModKeyMappings;
import dev.artorias.obsidia.torture.network.c2s.LockpickActionPayload;
import dev.artorias.obsidia.torture.network.s2c.LockpickResultPayload;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * Lockpicking minigame ({@link Lockpicking}): a lock seen from the front, a fixed iron panel with a ring and a bronze
 * cylinder in it, the tension wrench in the keyhole turning with the cylinder and the pick in the keyhole, drawn about
 * half the window's height tall in whole window pixels per texture pixel, the tools twice as big as the panel's
 * pixels; below the panel is the number of lockpicks left in the whole inventory, the title is only narrated.
 * The cursor is hidden: moving the mouse sideways tilts the pick over the upper half of the lock, as fast as it turns
 * the view in the game. Holding the turn key ({@link ModKeyMappings#TURN_LOCK}) turns the cylinder clockwise as far as the server
 * answers for that angle, during which the pick keeps its angle and its tip follows the middle
 * of the keyhole's round part. In a cylinder that stops short the pick trembles and wears; the wear stays between
 * turns, and at {@link Lockpicking#STRAIN_TICKS} the client ends the turn itself, as it does after a full turn. The
 * server judges every end of a turn by its own clock and answers with the result. A broken pick falls apart and the
 * next one slides in upright. An opened lock stays turned for a moment before the screen closes.
 */
public class LockpickScreen extends Screen {
    private static final Component TITLE = Component.translatable("screen.obsidia_torture.lockpick");
    private static final float FULL_TURN_DEGREES = 90.0F;
    private static final float RETURN_SPEED = 2.0F;
    private static final ResourceLocation PANEL = texture("lock_panel");
    private static final ResourceLocation CYLINDER = texture("lock_cylinder");
    private static final ResourceLocation PICK = texture("lockpick");
    private static final ResourceLocation WRENCH = texture("tension_wrench");
    private static final int PANEL_WIDTH = 228;
    private static final float HOLE_X = 114.0F;
    private static final int PANEL_HEIGHT = 261;
    private static final int CYLINDER_WIDTH = 96;
    private static final int CYLINDER_HEIGHT = 105;
    private static final int WRENCH_WIDTH = 47;
    private static final int WRENCH_HEIGHT = 7;
    private static final float WRENCH_Y = 18.5F;
    private static final int PICK_WIDTH = 7;
    private static final int PICK_HEIGHT = 48;
    private static final float PICK_X = 0.5F;
    private static final float PICK_Y = -17.5F;
    private static final float TOOL_SCALE = 2.0F;
    private static final float UPRIGHT_DEGREES = 90.0F;
    private static final float SCREEN_SHARE = 0.55F;
    private static final float DEGREES_PER_STEP = 0.15F;
    private static final float TREMBLE_DEGREES = 1.5F;
    private static final int BREAK_TICKS = 10;
    private static final int OPENED_TICKS = 14;
    private static final int INSERT_TICKS = 4;
    private static final float INSERT_DISTANCE = 18.0F;
    private static final float FALL_DISTANCE = 100.0F;
    private static final float FALL_DEGREES = 120.0F;
    private static final int TEXT_GAP = 8;
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    private float pickAngle = Lockpicking.MAX_ANGLE / 2;
    private boolean turning;
    private boolean waiting;
    private float reach = Float.NaN;
    private float turn;
    private float previousTurn;
    private int strain;
    private boolean held;
    private int nextPick;
    private int opened;
    private float brokenAngle;
    private float brokenTurn;
    private double lastMouseX = Double.NaN;
    private int lockpicks = -1;
    private Component lockpicksText = Component.empty();

    /**
     * Creates the screen. A turn key already held, such as the one walking forward, has to be pressed again, so its
     * repeats do not start a turn.
     */
    public LockpickScreen() {
        super(TITLE);
        this.held = ObsidiaKeyMappings.isPhysicallyDown(Minecraft.getInstance(), ModKeyMappings.TURN_LOCK);
    }

    /**
     * Returns a texture of the minigame.
     *
     * @param name file name without extension
     * @return its location
     */
    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(ObsidiaTorture.MOD_ID, "textures/gui/lockpick/" + name + ".png");
    }

    /**
     * Hides the cursor and lets the mouse move without the window's edges stopping it.
     */
    @Override
    protected void init() {
        this.lastMouseX = Double.NaN;
        setCursor(GLFW.GLFW_CURSOR_DISABLED);
        countLockpicks();
    }

    /**
     * Gives the cursor back.
     */
    @Override
    public void removed() {
        setCursor(GLFW.GLFW_CURSOR_NORMAL);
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
     * Tilts the pick by the sideways movement of the mouse at the speed it turns the view in the game, unless the lock
     * is being turned or the next pick is not in yet.
     *
     * @param mouseX mouse x in GUI pixels
     * @param mouseY mouse y in GUI pixels
     */
    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        double moved = (mouseX - this.lastMouseX) * this.minecraft.getWindow().getGuiScale();

        this.lastMouseX = mouseX;

        if (Double.isNaN(moved) || this.turning || this.nextPick > 0 || this.opened > 0)
            return;

        double degrees = moved * MouseTurn.stepsPerPixel(this.minecraft.options) * DEGREES_PER_STEP;

        this.pickAngle = (float) Mth.clamp(this.pickAngle - degrees, 0.0, Lockpicking.MAX_ANGLE);
    }

    /**
     * Counts the lockpicks in the whole inventory and renews the text when the number changed.
     */
    private void countLockpicks() {
        int count = this.minecraft.player.getInventory().countItem(ModItems.LOCKPICK);

        if (count == this.lockpicks)
            return;

        this.lockpicks = count;
        this.lockpicksText = Component.translatable("screen.obsidia_torture.lockpick.count", count);
    }

    /**
     * Starts a turn: sends the angle and waits for the reach. A key still held since the last turn has to be pressed
     * again.
     */
    private void pressTurnKey() {
        if (this.turning || this.waiting || this.nextPick > 0 || this.held)
            return;

        this.turning = true;
        this.held = true;
        this.reach = Float.NaN;
        send(LockpickActionPayload.Action.TURN);
    }

    /**
     * Ends the turn the released key started.
     */
    private void releaseTurnKey() {
        if (!this.held)
            return;

        this.held = false;
        endTurn();
    }

    /**
     * Starts a turn when the turn key is a key of the keyboard.
     *
     * @param keyCode   GLFW key code
     * @param scanCode  platform scan code
     * @param modifiers held modifier keys
     * @return {@code true} if the input was handled
     */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!ModKeyMappings.TURN_LOCK.matches(keyCode, scanCode))
            return super.keyPressed(keyCode, scanCode, modifiers);

        pressTurnKey();
        return true;
    }

    /**
     * Ends a turn when the turn key is a key of the keyboard.
     *
     * @param keyCode   GLFW key code
     * @param scanCode  platform scan code
     * @param modifiers held modifier keys
     * @return {@code true} if the input was handled
     */
    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (!ModKeyMappings.TURN_LOCK.matches(keyCode, scanCode))
            return super.keyReleased(keyCode, scanCode, modifiers);

        releaseTurnKey();
        return true;
    }

    /**
     * Starts a turn when the turn key is a mouse button.
     *
     * @param mouseX mouse x in GUI pixels
     * @param mouseY mouse y in GUI pixels
     * @param button GLFW mouse button
     * @return {@code true} if the input was handled
     */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!ModKeyMappings.TURN_LOCK.matchesMouse(button))
            return super.mouseClicked(mouseX, mouseY, button);

        pressTurnKey();
        return true;
    }

    /**
     * Ends a turn when the turn key is a mouse button.
     *
     * @param mouseX mouse x in GUI pixels
     * @param mouseY mouse y in GUI pixels
     * @param button GLFW mouse button
     * @return {@code true} if the input was handled
     */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!ModKeyMappings.TURN_LOCK.matchesMouse(button))
            return super.mouseReleased(mouseX, mouseY, button);

        releaseTurnKey();
        return true;
    }

    /**
     * Ends the turn being held and waits for the server's judgement.
     */
    private void endTurn() {
        if (!this.turning)
            return;

        this.turning = false;
        this.waiting = true;
        send(LockpickActionPayload.Action.RELEASE);
    }

    /**
     * Turns the lock towards the reach while the key is held, adds to the pick's strain in a lock that stopped short
     * and ends the turn itself after a full turn or too much strain; otherwise lets the lock spring back. A fully turned lock stays
     * so until the server answers, and an opened one until the screen closes by itself {@code OPENED_TICKS} later.
     */
    @Override
    public void tick() {
        this.previousTurn = this.turn;

        countLockpicks();

        if (this.nextPick > 0)
            this.nextPick--;

        if (this.opened > 0) {
            this.turn = Math.min(1.0F, this.turn + 1.0F / Lockpicking.TURN_TICKS);

            if (--this.opened == 0)
                onClose();

            return;
        }

        if (this.waiting && this.turn >= 1.0F)
            return;

        if (!this.turning) {
            this.turn = Math.max(0.0F, this.turn - RETURN_SPEED / Lockpicking.TURN_TICKS);
            return;
        }

        if (Float.isNaN(this.reach))
            return;

        if (this.turn < this.reach) {
            this.turn = Math.min(this.reach, this.turn + 1.0F / Lockpicking.TURN_TICKS);
        } else if (this.reach >= 1.0F) {
            endTurn();
        } else if (++this.strain >= Lockpicking.STRAIN_TICKS + Lockpicking.MARGIN_TICKS) {
            endTurn();
        }
    }

    /**
     * Takes the server's answer: the reach of a turn, a lock springing back, a broken pick, or the end of picking.
     *
     * @param payload the answer
     */
    public void onResult(LockpickResultPayload payload) {
        switch (payload.getResult()) {
            case REACH -> this.reach = payload.value();
            case RESET -> {
                this.waiting = false;
                this.strain = Math.round(payload.value());
            }
            case BROKE -> {
                this.waiting = false;
                this.turning = false;
                this.strain = 0;
                this.brokenAngle = this.pickAngle;
                this.brokenTurn = this.turn * FULL_TURN_DEGREES;
                this.pickAngle = Lockpicking.MAX_ANGLE / 2;
                this.nextPick = BREAK_TICKS + INSERT_TICKS;
            }
            case OPENED -> this.opened = OPENED_TICKS;
            case BROKE_LAST, CLOSED -> onClose();
            case STARTED -> {
            }
        }
    }

    /**
     * Sends an action with the pick's angle.
     *
     * @param action the action
     */
    private void send(LockpickActionPayload.Action action) {
        ObsidiaClientPlatform.INSTANCE.sendToServer(new LockpickActionPayload(action, this.pickAngle));
    }

    /**
     * Tells the server that picking ended and closes the screen.
     */
    @Override
    public void onClose() {
        send(LockpickActionPayload.Action.CLOSE);
        super.onClose();
    }

    /**
     * Draws the fixed panel, the cylinder with the tension wrench turned as far as it is, the pick in the keyhole,
     * trembling while it forces the lock, or the pieces of a broken one, and the lockpicks left below the panel. The
     * movement between ticks follows the game's timer, as the game gives screens the length of the frame instead of
     * the fraction of the tick.
     *
     * @param graphics    graphics to draw with
     * @param mouseX      mouse x in GUI pixels
     * @param mouseY      mouse y in GUI pixels
     * @param frameTicks  length of the frame in ticks
     */
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float frameTicks) {
        super.render(graphics, mouseX, mouseY, frameTicks);

        float partialTick = this.minecraft.getTimer().getGameTimeDeltaPartialTick(true);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        float scale = scale();
        float turnDegrees = Mth.lerp(partialTick, this.previousTurn, this.turn) * FULL_TURN_DEGREES;
        PoseStack pose = graphics.pose();

        pose.pushPose();
        pose.translate(centerX, centerY, 0.0F);
        pose.scale(scale, scale, 1.0F);
        blitCentered(graphics, PANEL, PANEL_WIDTH, PANEL_HEIGHT, HOLE_X, PANEL_HEIGHT / 2.0F);

        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(turnDegrees));
        blitCentered(graphics, CYLINDER, CYLINDER_WIDTH, CYLINDER_HEIGHT, CYLINDER_WIDTH / 2.0F, CYLINDER_HEIGHT / 2.0F);
        pose.translate(0.0F, WRENCH_Y, 0.0F);
        pose.scale(TOOL_SCALE, TOOL_SCALE, 1.0F);
        blitCentered(graphics, WRENCH, WRENCH_WIDTH, WRENCH_HEIGHT, 0.0F, WRENCH_HEIGHT / 2.0F);
        pose.popPose();

        float next = Math.max(0.0F, this.nextPick - partialTick);

        if (next > INSERT_TICKS) {
            drawBrokenPick(graphics, 1.0F - (next - INSERT_TICKS) / BREAK_TICKS);
        } else {
            boolean forced = this.turning && this.reach < 1.0F && this.turn >= this.reach;
            float tremble = forced ? Mth.randomBetween(this.minecraft.level.random, -TREMBLE_DEGREES, TREMBLE_DEGREES) : 0.0F;

            moveToPick(pose, turnDegrees, this.pickAngle + tremble);
            pose.translate(0.0F, -INSERT_DISTANCE * next / INSERT_TICKS, 0.0F);
            blitCentered(graphics, PICK, PICK_WIDTH, PICK_HEIGHT, PICK_WIDTH / 2.0F, PICK_HEIGHT);
        }

        pose.popPose();
        graphics.drawCenteredString(this.font, this.lockpicksText, centerX, centerY + Math.round(PANEL_HEIGHT / 2.0F * scale) + TEXT_GAP, TEXT_COLOR);
    }

    /**
     * Moves the origin from the middle of the lock to the pick's tip in the keyhole, along the pick and in its pixels.
     *
     * @param pose        pose to move
     * @param turnDegrees turn of the cylinder in degrees, clockwise
     * @param angle       the pick's angle
     */
    private static void moveToPick(PoseStack pose, float turnDegrees, float angle) {
        pose.mulPose(Axis.ZP.rotationDegrees(turnDegrees));
        pose.translate(PICK_X, PICK_Y, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(UPRIGHT_DEGREES - angle - turnDegrees));
        pose.scale(TOOL_SCALE, TOOL_SCALE, 1.0F);
    }

    /**
     * Draws the two halves of a broken pick fading where it broke, the outer one tumbling down.
     *
     * @param graphics graphics to draw with, the origin in the middle of the lock
     * @param progress how far the pieces are gone, 0 to 1
     */
    private void drawBrokenPick(GuiGraphics graphics, float progress) {
        PoseStack pose = graphics.pose();
        int half = PICK_HEIGHT / 2;

        RenderSystem.enableBlend();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F - progress);

        pose.pushPose();
        moveToPick(pose, this.brokenTurn, this.brokenAngle);
        pose.translate(-PICK_WIDTH / 2.0F, -half, 0.0F);
        graphics.blit(PICK, 0, 0, 0, half, PICK_WIDTH, half, PICK_WIDTH, PICK_HEIGHT);
        pose.popPose();

        pose.pushPose();
        pose.translate(0.0F, FALL_DISTANCE * progress * progress, 0.0F);
        moveToPick(pose, this.brokenTurn, this.brokenAngle);
        pose.translate(0.0F, -half - half / 2.0F, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(FALL_DEGREES * progress));
        pose.translate(-PICK_WIDTH / 2.0F, -half / 2.0F, 0.0F);
        graphics.blit(PICK, 0, 0, 0, 0, PICK_WIDTH, half, PICK_WIDTH, PICK_HEIGHT);
        pose.popPose();

        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /**
     * Draws a whole texture with a given point of it at the current origin.
     *
     * @param graphics graphics to draw with
     * @param texture  texture to draw
     * @param width    texture width in pixels
     * @param height   texture height in pixels
     * @param pivotX   x of the point in texture pixels
     * @param pivotY   y of the point in texture pixels
     */
    private static void blitCentered(GuiGraphics graphics, ResourceLocation texture, int width, int height, float pivotX, float pivotY) {
        PoseStack pose = graphics.pose();

        pose.pushPose();
        pose.translate(-pivotX, -pivotY, 0.0F);
        graphics.blit(texture, 0, 0, 0, 0, width, height, width, height);
        pose.popPose();
    }

    /**
     * Returns the scale of the lock in GUI units: the panel takes about {@link #SCREEN_SHARE} of the window's height,
     * rounded down to a whole number of window pixels per texture pixel (at least one) so that it stays crisp.
     *
     * @return the scale
     */
    private float scale() {
        int windowHeight = this.minecraft.getWindow().getHeight();
        int pixels = Math.max(1, (int) (windowHeight * SCREEN_SHARE / PANEL_HEIGHT));

        return pixels / (float) this.minecraft.getWindow().getGuiScale();
    }

    /**
     * Keeps the game running behind the minigame, also in single player.
     *
     * @return {@code false}
     */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
