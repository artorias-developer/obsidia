package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.siege.network.c2s.BreakSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.FireSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.ReloadSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.SelectAmmoCellPayload;
import dev.artorias.obsidia.siege.network.c2s.SwitchSeatPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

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
        PayloadTypeRegistry.playC2S().register(BreakSiegeWeaponPayload.TYPE, BreakSiegeWeaponPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(FireSiegeWeaponPayload.TYPE, FireSiegeWeaponPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReloadSiegeWeaponPayload.TYPE, ReloadSiegeWeaponPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectAmmoCellPayload.TYPE, SelectAmmoCellPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SwitchSeatPayload.TYPE, SwitchSeatPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BreakSiegeWeaponPayload.TYPE, BreakSiegeWeaponPayload::handle);
        ServerPlayNetworking.registerGlobalReceiver(FireSiegeWeaponPayload.TYPE, FireSiegeWeaponPayload::handle);
        ServerPlayNetworking.registerGlobalReceiver(ReloadSiegeWeaponPayload.TYPE, ReloadSiegeWeaponPayload::handle);
        ServerPlayNetworking.registerGlobalReceiver(SelectAmmoCellPayload.TYPE, SelectAmmoCellPayload::handle);
        ServerPlayNetworking.registerGlobalReceiver(SwitchSeatPayload.TYPE, SwitchSeatPayload::handle);
    }
}
