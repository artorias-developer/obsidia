package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.core.api.ObsidiaNetworking;
import dev.artorias.obsidia.torture.network.c2s.BindPrisonPayload;
import dev.artorias.obsidia.torture.network.c2s.BindShacklesPayload;
import dev.artorias.obsidia.torture.network.c2s.ImprisonPayload;
import dev.artorias.obsidia.torture.network.c2s.LockpickActionPayload;
import dev.artorias.obsidia.torture.network.c2s.SeatPrisonerPayload;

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
     * Registers every custom payload type and the server handlers of client-to-server payloads; the client handles
     * server-to-client ones in its own initializer.
     */
    public static void init() {
        ObsidiaNetworking.registerServerbound(BindShacklesPayload.TYPE, BindShacklesPayload::handle);
        ObsidiaNetworking.registerServerbound(BindPrisonPayload.TYPE, BindPrisonPayload::handle);
        ObsidiaNetworking.registerServerbound(ImprisonPayload.TYPE, ImprisonPayload::handle);
        ObsidiaNetworking.registerServerbound(SeatPrisonerPayload.TYPE, SeatPrisonerPayload::handle);
        ObsidiaNetworking.registerServerbound(LockpickActionPayload.TYPE, LockpickActionPayload::handle);
    }
}
