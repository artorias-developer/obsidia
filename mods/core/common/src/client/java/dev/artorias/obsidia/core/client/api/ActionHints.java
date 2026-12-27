package dev.artorias.obsidia.core.client.api;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.client.config.ClientConfig;
import dev.artorias.obsidia.core.client.config.HintPosition;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.core.config.ConfigFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

/**
 * White lines on the screen saying which key does what right now ({@code [R] Search}). Each mod registers a
 * {@link Source} that names the actions possible at the moment; they are asked once per client tick, the player switches the lines of each mod off or
 * moves them ({@link ClientConfig}), and the lines are
 * built again only when the actions change, so a frame only draws finished text. Not shown while a screen is open or the
 * HUD is hidden.
 */
public final class ActionHints {
    private static final int MAX_LINES = 6;
    private static final int LINE_HEIGHT = 11;
    private static final int COLOR = 0xFFFFFF;
    private static final Component RIGHT_MOUSE = Component.translatable("hint.obsidia_core.right_mouse");
    private static final Component LEFT_MOUSE = Component.translatable("hint.obsidia_core.left_mouse");

    private static final List<Source> SOURCES = new ArrayList<>();
    private static final List<ConfigFile<ClientConfig>> CONFIGS = new ArrayList<>();
    private static final Collector COLLECTOR = new Collector();
    private static final KeyMapping[] KEYS = new KeyMapping[MAX_LINES];
    private static final String[] ACTIONS = new String[MAX_LINES];
    private static final FormattedCharSequence[] LINES = new FormattedCharSequence[MAX_LINES];
    private static final int[] WIDTHS = new int[MAX_LINES];
    private static final HintPosition[] POSITIONS = new HintPosition[MAX_LINES];
    private static final int[] RANKS = new int[MAX_LINES];
    private static final int[] TOTALS = new int[HintPosition.values().length];
    private static int count;

    /**
     * Prevents instantiation; the class only holds static client state.
     */
    private ActionHints() {
    }

    /**
     * Adds a source of hints. Called from a client initializer.
     *
     * @param config client settings of the mod: whether and where its hints are shown
     * @param source names the possible actions once per tick, not asked while they are switched off
     */
    public static void register(ConfigFile<ClientConfig> config, Source source) {
        CONFIGS.add(config);
        SOURCES.add(source);
    }

    /**
     * Asks every source for the actions possible now. Called by the loader part at the end of every client tick, when
     * vanilla has found what the player aims at. An open screen forgets the lines, so changed keys, settings and
     * languages show once it closes.
     *
     * @param minecraft the client instance
     */
    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;

        if (player == null || minecraft.screen != null || minecraft.options.hideGui || player.isSpectator()) {
            count = 0;
            return;
        }

        COLLECTOR.size = 0;
        Arrays.fill(TOTALS, 0);

        for (int i = 0; i < SOURCES.size(); i++) {
            ClientConfig config = CONFIGS.get(i).get();

            if (!config.hints)
                continue;

            int first = COLLECTOR.size;

            SOURCES.get(i).collect(minecraft, player, COLLECTOR);

            if (COLLECTOR.size > first)
                place(first, COLLECTOR.size, config.hintsPosition);
        }

        for (int i = 0; i < COLLECTOR.size; i++) {
            if (i >= count || KEYS[i] != COLLECTOR.keys[i] || !ACTIONS[i].equals(COLLECTOR.actions[i]))
                build(minecraft.font, i, COLLECTOR.keys[i], COLLECTOR.actions[i]);
        }

        count = COLLECTOR.size;
    }

    /**
     * Places the lines of a source below those other sources have put at the same position.
     *
     * @param from     index of its first line
     * @param to       index after its last line
     * @param position position chosen for its mod
     */
    private static void place(int from, int to, HintPosition position) {
        for (int i = from; i < to; i++) {
            POSITIONS[i] = position;
            RANKS[i] = TOTALS[position.ordinal()]++;
        }
    }

    /**
     * Builds one line.
     *
     * @param font   font of the HUD
     * @param index  index of the line
     * @param key    key of the action
     * @param action translation key of the action
     */
    private static void build(Font font, int index, KeyMapping key, String action) {
        KEYS[index] = key;
        ACTIONS[index] = action;
        LINES[index] = Component.literal("[").append(getKeyName(key)).append("] ").append(Component.translatable(action)).getVisualOrderText();
        WIDTHS[index] = font.width(LINES[index]);
    }

    /**
     * Returns the name of the key bound to a mapping, short for the two main mouse buttons, whose vanilla names are long.
     *
     * @param mapping the mapping
     * @return the name
     */
    private static Component getKeyName(KeyMapping mapping) {
        InputConstants.Key key = ObsidiaClientPlatform.INSTANCE.getBoundKey(mapping);

        if (key.getType() == InputConstants.Type.MOUSE) {
            if (key.getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT)
                return RIGHT_MOUSE;

            if (key.getValue() == GLFW.GLFW_MOUSE_BUTTON_LEFT)
                return LEFT_MOUSE;
        }

        return mapping.getTranslatedKeyMessage();
    }

    /**
     * Draws the lines, each at the position chosen for its mod. Without any it costs a field read per frame.
     *
     * @param graphics GUI graphics to draw with
     */
    public static void render(GuiGraphics graphics) {
        if (count == 0)
            return;

        Font font = Minecraft.getInstance().font;

        for (int i = 0; i < count; i++) {
            HintPosition position = POSITIONS[i];
            int x = position.getLeft(graphics.guiWidth(), WIDTHS[i]);
            int y = position.getTop(graphics.guiHeight(), TOTALS[position.ordinal()] * LINE_HEIGHT) + RANKS[i] * LINE_HEIGHT;

            graphics.drawString(font, LINES[i], x, y, COLOR, true);
        }
    }

    /**
     * Names the actions the player can do right now.
     */
    @FunctionalInterface
    public interface Source {
        /**
         * Adds the possible actions, from top to bottom. Called once per client tick in the game, never per frame.
         *
         * @param minecraft the client instance
         * @param player    the own player, not in spectator mode
         * @param hints     takes the actions
         */
        void collect(Minecraft minecraft, LocalPlayer player, Collector hints);
    }

    /**
     * Takes the actions of the sources in arrays reused every tick.
     */
    public static final class Collector {
        private final KeyMapping[] keys = new KeyMapping[MAX_LINES];
        private final String[] actions = new String[MAX_LINES];
        private int size;

        /**
         * Creates the only collector.
         */
        private Collector() {
        }

        /**
         * Adds an action. One of a key that is not bound is left out, as are those that no longer fit.
         *
         * @param key    key that does it
         * @param action translation key of its name, {@code hint.<mod id>.<action>}
         */
        public void add(KeyMapping key, String action) {
            if (this.size == MAX_LINES || key.isUnbound())
                return;

            this.keys[this.size] = key;
            this.actions[this.size] = action;
            this.size++;
        }
    }
}
