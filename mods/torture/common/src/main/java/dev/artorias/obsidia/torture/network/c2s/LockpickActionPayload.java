package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Lockpicking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * An action of a player picking a lock ({@link Lockpicking}): a turn at an angle, its release, or closing the screen.
 *
 * @param action the action, an ordinal of {@link Action}
 * @param angle  the pick's angle for a turn, otherwise unused
 */
public record LockpickActionPayload(byte action, float angle) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<LockpickActionPayload> TYPE = new PayloadType<>(ObsidiaTorture.REGISTRAR.id("lockpick_action"),
            buf -> new LockpickActionPayload(buf.readByte(), buf.readFloat()));

    /**
     * Creates the payload of an action.
     *
     * @param action the action
     * @param angle  the pick's angle for a turn
     */
    public LockpickActionPayload(Action action, float angle) {
        this((byte) action.ordinal(), angle);
    }

    /**
     * Identifies this payload on the network.
     *
     * @return {@link #TYPE}
     */
    @Override
    public PayloadType<?> type() {
        return TYPE;
    }

    /**
     * Writes the data of the payload.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeByte(this.action);
        buf.writeFloat(this.angle);
    }

    /**
     * Passes the action to {@link Lockpicking}, which checks the session; an unknown action is ignored. Runs on the
     * server thread.
     *
     * @param payload received payload
     * @param player  player who sent the payload
     */
    public static void handle(LockpickActionPayload payload, ServerPlayer player) {
        Action[] actions = Action.values();

        if (payload.action() < 0 || payload.action() >= actions.length)
            return;

        switch (actions[payload.action()]) {
            case TURN -> Lockpicking.onTurn(player, payload.angle());
            case RELEASE -> Lockpicking.onRelease(player);
            case CLOSE -> Lockpicking.onClose(player);
        }
    }

    /**
     * Actions of a picker.
     */
    public enum Action {
        /**
         * The turn key was pressed with the pick at an angle.
         */
        TURN,
        /**
         * The turn key was released, or the client ended the turn itself (full turn, strained pick).
         */
        RELEASE,
        /**
         * The screen was closed.
         */
        CLOSE
    }
}
