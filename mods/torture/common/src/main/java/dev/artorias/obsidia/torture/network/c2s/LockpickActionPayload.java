package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Lockpicking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * An action of a player picking a lock ({@link Lockpicking}): a turn at an angle, its release, or closing the screen.
 *
 * @param action the action, an ordinal of {@link Action}
 * @param angle  the pick's angle for a turn, otherwise unused
 */
public record LockpickActionPayload(byte action, float angle) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<LockpickActionPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("lockpick_action"));
    /**
     * Codec of the payload: the action and the angle.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, LockpickActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, LockpickActionPayload::action,
            ByteBufCodecs.FLOAT, LockpickActionPayload::angle,
            LockpickActionPayload::new
    );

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
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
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
