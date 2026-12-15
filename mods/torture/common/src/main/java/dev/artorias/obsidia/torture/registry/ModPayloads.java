package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.core.api.ObsidiaNetworking;
import dev.artorias.obsidia.torture.network.c2s.BindCagePayload;
import dev.artorias.obsidia.torture.network.c2s.BindShacklesPayload;
import dev.artorias.obsidia.torture.network.c2s.CagePrisonerPayload;
import dev.artorias.obsidia.torture.network.c2s.LockpickActionPayload;
import dev.artorias.obsidia.torture.network.c2s.SeatPrisonerPayload;
import dev.artorias.obsidia.torture.network.s2c.CageHardnessPayload;
import dev.artorias.obsidia.torture.network.s2c.LockpickResultPayload;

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
        ObsidiaNetworking.registerServerbound(BindShacklesPayload.TYPE, BindShacklesPayload.CODEC, BindShacklesPayload::handle);
        ObsidiaNetworking.registerServerbound(BindCagePayload.TYPE, BindCagePayload.CODEC, BindCagePayload::handle);
        ObsidiaNetworking.registerServerbound(CagePrisonerPayload.TYPE, CagePrisonerPayload.CODEC, CagePrisonerPayload::handle);
        ObsidiaNetworking.registerServerbound(SeatPrisonerPayload.TYPE, SeatPrisonerPayload.CODEC, SeatPrisonerPayload::handle);
        ObsidiaNetworking.registerServerbound(LockpickActionPayload.TYPE, LockpickActionPayload.CODEC, LockpickActionPayload::handle);
        ObsidiaNetworking.registerClientbound(CageHardnessPayload.TYPE, CageHardnessPayload.CODEC);
        ObsidiaNetworking.registerClientbound(LockpickResultPayload.TYPE, LockpickResultPayload.CODEC);
    }
}
