package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.core.api.ObsidiaNetworking;
import dev.artorias.obsidia.torture.network.c2s.BindPrisonPayload;
import dev.artorias.obsidia.torture.network.c2s.BindShacklesPayload;
import dev.artorias.obsidia.torture.network.c2s.ImprisonPayload;
import dev.artorias.obsidia.torture.network.c2s.LockpickActionPayload;
import dev.artorias.obsidia.torture.network.c2s.SeatPrisonerPayload;
import dev.artorias.obsidia.torture.network.s2c.LockpickResultPayload;
import dev.artorias.obsidia.torture.network.s2c.PrisonHardnessPayload;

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
        ObsidiaNetworking.registerServerbound(BindPrisonPayload.TYPE, BindPrisonPayload.CODEC, BindPrisonPayload::handle);
        ObsidiaNetworking.registerServerbound(ImprisonPayload.TYPE, ImprisonPayload.CODEC, ImprisonPayload::handle);
        ObsidiaNetworking.registerServerbound(SeatPrisonerPayload.TYPE, SeatPrisonerPayload.CODEC, SeatPrisonerPayload::handle);
        ObsidiaNetworking.registerServerbound(LockpickActionPayload.TYPE, LockpickActionPayload.CODEC, LockpickActionPayload::handle);
        ObsidiaNetworking.registerClientbound(PrisonHardnessPayload.TYPE, PrisonHardnessPayload.CODEC);
        ObsidiaNetworking.registerClientbound(LockpickResultPayload.TYPE, LockpickResultPayload.CODEC);
    }
}
