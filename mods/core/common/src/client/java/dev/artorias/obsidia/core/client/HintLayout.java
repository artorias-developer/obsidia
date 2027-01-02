package dev.artorias.obsidia.core.client;

import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.core.client.config.HintPosition;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;

/**
 * Room the other parts of the HUD leave to the hints on the screen ({@link ActionHints}): how wide their lines may be
 * beside the hotbar and the boss bars, and how far they move away from the effects, the scoreboard and the chat. Asked once
 * per client tick while hints are shown, never per frame.
 */
public final class HintLayout {
    private static final int MARGIN = 4;
    private static final int MIN_ROOM = 48;
    private static final int HALF_BAR = 91;
    private static final int OFFHAND_SLOT = 29;
    private static final int GOOD_EFFECTS_BOTTOM = 25;
    private static final int BAD_EFFECTS_BOTTOM = 51;
    private static final int CHAT_BOTTOM = 40;
    private static final int MAX_SCORES = 15;
    private static final String HIDDEN_SCORE = "#";
    private static final int SCORE_HEIGHT = 9;
    private static final int SCORE_SHARE = 3;
    private static final int FROM_CROSSHAIR = 26;
    private static final int MESSAGE_TOP = 74;

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private HintLayout() {
    }

    /**
     * Returns how wide a line may be before it has to go on in a new one. At the edges of the screen it ends before the
     * bars in the middle: the hotbar with the offhand slot, the attack indicator and the slots a siege weapon adds on the
     * left, or the boss bars.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param position  position of the line
     * @return the width in GUI pixels
     */
    public static int getRoom(Minecraft minecraft, LocalPlayer player, HintPosition position) {
        int width = minecraft.getWindow().getGuiScaledWidth();

        if (position == HintPosition.CROSSHAIR)
            return Math.max(MIN_ROOM, width - 2 * MARGIN);

        int taken = HALF_BAR;

        if (position == HintPosition.BOTTOM_LEFT || position == HintPosition.BOTTOM_RIGHT)
            taken += getSlots(minecraft, player, position == HintPosition.BOTTOM_LEFT);

        return Math.max(MIN_ROOM, width / 2 - taken - 2 * MARGIN);
    }

    /**
     * Returns the width of what stands beside the hotbar.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param left      whether to look at its left side
     * @return the width in GUI pixels
     */
    private static int getSlots(Minecraft minecraft, LocalPlayer player, boolean left) {
        if (left && player.isPassenger())
            return OFFHAND_SLOT;

        boolean offhandSide = player.getMainArm() == HumanoidArm.RIGHT == left;
        boolean taken = offhandSide ? !player.getOffhandItem().isEmpty()
                : minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR;

        return taken ? OFFHAND_SLOT : 0;
    }

    /**
     * Returns where the lines at a position start: at its own place, or as far from it as another part of the HUD needs.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param position  the position
     * @param height    height of all lines there
     * @return the top of the first line in GUI pixels
     */
    public static int getTop(Minecraft minecraft, LocalPlayer player, HintPosition position, int height) {
        int screen = minecraft.getWindow().getGuiScaledHeight();
        int top = position.getTop(screen, height);

        return switch (position) {
            case TOP_RIGHT -> Math.max(top, getEffectsBottom(player) + MARGIN);
            case RIGHT -> Math.max(top, getScoresBottom(player, screen) + MARGIN);
            case LEFT -> Math.max(MARGIN, Math.min(top, getChatTop(minecraft, screen) - MARGIN - height));
            case BOTTOM_LEFT -> top >= screen - CHAT_BOTTOM ? top : Math.max(MARGIN, Math.min(top, getChatTop(minecraft, screen) - MARGIN - height));
            case CROSSHAIR -> top + height <= screen - MESSAGE_TOP ? top : Math.max(MARGIN, screen / 2 - FROM_CROSSHAIR - height);
            default -> top;
        };
    }

    /**
     * Returns the bottom of the icons of the effects in the upper right corner: good ones in the first row, bad ones in
     * the second.
     *
     * @param player the own player
     * @return the bottom in GUI pixels, 0 without an icon
     */
    private static int getEffectsBottom(LocalPlayer player) {
        int bottom = 0;

        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.showIcon())
                bottom = Math.max(bottom, effect.getEffect().isBeneficial() ? GOOD_EFFECTS_BOTTOM : BAD_EFFECTS_BOTTOM);
        }

        return bottom;
    }

    /**
     * Returns the bottom of the scoreboard at the right edge, which vanilla draws by a third of its height below the
     * middle.
     *
     * @param player the own player
     * @param screen height of the screen
     * @return the bottom in GUI pixels, 0 without a scoreboard
     */
    private static int getScoresBottom(LocalPlayer player, int screen) {
        Scoreboard scoreboard = player.clientLevel.getScoreboard();
        PlayerTeam team = scoreboard.getPlayersTeam(player.getScoreboardName());
        int color = team == null ? -1 : team.getColor().getId();
        Objective objective = color < 0 ? null : scoreboard.getDisplayObjective(Scoreboard.DISPLAY_SLOT_TEAMS_SIDEBAR_START + color);

        if (objective == null)
            objective = scoreboard.getDisplayObjective(Scoreboard.DISPLAY_SLOT_SIDEBAR);

        if (objective == null)
            return 0;

        int scores = 0;

        for (Score score : scoreboard.getPlayerScores(objective)) {
            if (!score.getOwner().startsWith(HIDDEN_SCORE))
                scores++;
        }

        return screen / 2 + Math.min(scores, MAX_SCORES) * SCORE_HEIGHT / SCORE_SHARE;
    }

    /**
     * Returns the top of the place new chat messages may take, whether any is shown now or not, so the lines do not jump
     * with every message.
     *
     * @param minecraft the client instance
     * @param screen    height of the screen
     * @return the top in GUI pixels, the height of the screen with a hidden chat
     */
    private static int getChatTop(Minecraft minecraft, int screen) {
        if (minecraft.options.chatVisibility().get() == ChatVisiblity.HIDDEN)
            return screen;

        ChatComponent chat = minecraft.gui.getChat();

        return screen - CHAT_BOTTOM - (int) Math.ceil(chat.getHeight() * chat.getScale());
    }
}
