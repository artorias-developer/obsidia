package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.core.api.ObsidiaNetworking;
import dev.artorias.obsidia.siege.network.c2s.AdjustSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.BreakSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.FireSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.ReloadSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.SelectAmmoCellPayload;
import dev.artorias.obsidia.siege.network.c2s.SwitchSeatPayload;

/**
 * Registry of the mod's custom network payloads and the server handlers of client-to-server payloads.
 */
public final class ModPayloads {
    /**
     * Prevents instantiation; the class only holds static registration.
     */
    private ModPayloads() {
    }

    /**
     * Registers every custom payload type and the server handlers of client-to-server payloads.
     * Client handlers of server-to-client payloads belong to the client registry.
     */
    public static void init() {
        ObsidiaNetworking.registerServerbound(AdjustSiegeWeaponPayload.TYPE, AdjustSiegeWeaponPayload.CODEC, AdjustSiegeWeaponPayload::handle);
        ObsidiaNetworking.registerServerbound(BreakSiegeWeaponPayload.TYPE, BreakSiegeWeaponPayload.CODEC, BreakSiegeWeaponPayload::handle);
        ObsidiaNetworking.registerServerbound(FireSiegeWeaponPayload.TYPE, FireSiegeWeaponPayload.CODEC, FireSiegeWeaponPayload::handle);
        ObsidiaNetworking.registerServerbound(ReloadSiegeWeaponPayload.TYPE, ReloadSiegeWeaponPayload.CODEC, ReloadSiegeWeaponPayload::handle);
        ObsidiaNetworking.registerServerbound(SelectAmmoCellPayload.TYPE, SelectAmmoCellPayload.CODEC, SelectAmmoCellPayload::handle);
        ObsidiaNetworking.registerServerbound(SwitchSeatPayload.TYPE, SwitchSeatPayload.CODEC, SwitchSeatPayload::handle);
    }
}
