package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when the gunner presses the reload key. Carries no data.
 */
public record ReloadSiegeWeaponPayload() implements ObsidiaPayload {
    /**
     * The only instance; the payload carries no data.
     */
    public static final ReloadSiegeWeaponPayload INSTANCE = new ReloadSiegeWeaponPayload();
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<ReloadSiegeWeaponPayload> TYPE = new PayloadType<>(
            ObsidiaSiege.REGISTRAR.id("reload_siege_weapon"), buf -> INSTANCE);

    /**
     * Writes nothing; the payload carries no data.
     *
     * @param buf buffer to write into, unused
     */
    @Override
    public void write(FriendlyByteBuf buf) {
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
     * Starts drawing the weapon the sender is riding. Runs on the server thread.
     *
     * @param payload received payload, carries no data
     * @param player  player who sent the payload
     */
    public static void handle(ReloadSiegeWeaponPayload payload, ServerPlayer player) {
        if (player.getVehicle() instanceof SiegeWeaponEntity weapon)
            weapon.tryReload(player);
    }
}
