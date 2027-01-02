package dev.artorias.obsidia.core.client.api;

import dev.artorias.obsidia.core.client.HintLayout;
import dev.artorias.obsidia.core.client.config.ClientConfig;
import dev.artorias.obsidia.core.client.config.HintPosition;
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

/**
 * White lines on the screen saying which key does what right now ({@code [R] Search}). Each mod registers a
 * {@link Source} that names the actions possible at the moment; they are asked once per client tick, the player switches the lines of each mod off or
 * moves them ({@link ClientConfig}), and the lines are
 * built again only when the actions change, so a frame only draws finished text. A line that would reach another part of the HUD goes on in a new one
 * ({@link HintLayout}). Not shown while a screen is open or the
 * HUD is hidden.
 */
public final class ActionHints {
    private static final int MAX_LINES = 6;
    private static final int LINE_HEIGHT = 11;
    private static final int MARGIN = 4;
    private static final int SUBTITLES_BOTTOM = 30;
    private static final int COLOR = 0xFFFFFF;

    private static final List<Source> SOURCES = new ArrayList<>();
    private static final List<ConfigFile<ClientConfig>> CONFIGS = new ArrayList<>();
    private static final Collector COLLECTOR = new Collector();
    private static final KeyMapping[] KEYS = new KeyMapping[MAX_LINES];
    private static final String[] ACTIONS = new String[MAX_LINES];
    private static final int[] ROOMS = new int[MAX_LINES];
    private static final FormattedCharSequence[][] LINES = new FormattedCharSequence[MAX_LINES][];
    private static final int[][] WIDTHS = new int[MAX_LINES][];
    private static final HintPosition[] POSITIONS = new HintPosition[MAX_LINES];
    private static final int[] RANKS = new int[MAX_LINES];
    private static final HintPosition[] PLACES = HintPosition.values();
    private static final int[] TOTALS = new int[PLACES.length];
    private static final int[] TOPS = new int[PLACES.length];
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
                place(minecraft, player, first, COLLECTOR.size, config.hintsPosition);
        }

        count = COLLECTOR.size;

        for (HintPosition position : PLACES) {
            if (TOTALS[position.ordinal()] > 0)
                TOPS[position.ordinal()] = HintLayout.getTop(minecraft, player, position, TOTALS[position.ordinal()] * LINE_HEIGHT);
        }
    }

    /**
     * Places the hints of a source below those other sources have put at the same position, building those that changed
     * or have another room now.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param from      index of its first hint
     * @param to        index after its last hint
     * @param position  position chosen for its mod
     */
    private static void place(Minecraft minecraft, LocalPlayer player, int from, int to, HintPosition position) {
        int room = HintLayout.getRoom(minecraft, player, position);

        for (int i = from; i < to; i++) {
            if (i >= count || KEYS[i] != COLLECTOR.keys[i] || !ACTIONS[i].equals(COLLECTOR.actions[i]) || ROOMS[i] != room)
                build(minecraft.font, i, COLLECTOR.keys[i], COLLECTOR.actions[i], room);

            POSITIONS[i] = position;
            RANKS[i] = TOTALS[position.ordinal()];
            TOTALS[position.ordinal()] += LINES[i].length;
        }
    }

    /**
     * Builds one hint, broken between words into as many lines as it needs.
     *
     * @param font   font of the HUD
     * @param index  index of the hint
     * @param key    key of the action
     * @param action translation key of the action
     * @param room   greatest width of a line
     */
    private static void build(Font font, int index, KeyMapping key, String action, int room) {
        KEYS[index] = key;
        ACTIONS[index] = action;
        ROOMS[index] = room;
        LINES[index] = font.split(Component.literal("[").append(KeyNames.get(key)).append("] ").append(Component.translatable(action)), room)
                .toArray(FormattedCharSequence[]::new);
        WIDTHS[index] = Arrays.stream(LINES[index]).mapToInt(font::width).toArray();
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
            int top = TOPS[position.ordinal()] + RANKS[i] * LINE_HEIGHT;

            for (int line = 0; line < LINES[i].length; line++) {
                graphics.drawString(font, LINES[i][line], position.getLeft(graphics.guiWidth(), WIDTHS[i][line]), top + line * LINE_HEIGHT, COLOR, true);
            }
        }
    }

    /**
     * Returns how far the subtitles in the lower right corner have to move up to stay above the hints there.
     *
     * @return the distance in GUI pixels, 0 when nothing is in their way
     */
    public static int getSubtitleLift() {
        return count == 0 ? 0 : Math.max(0, TOTALS[HintPosition.BOTTOM_RIGHT.ordinal()] * LINE_HEIGHT + MARGIN - SUBTITLES_BOTTOM);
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
