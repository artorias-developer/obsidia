package dev.artorias.obsidia.client;

import dev.artorias.obsidia.client.registry.ModEntityRenderers;
import dev.artorias.obsidia.client.registry.ModKeyMappings;
import dev.artorias.obsidia.client.siege.SiegeWeaponBreaking;
import dev.artorias.obsidia.client.siege.SiegeWeaponControls;
import net.fabricmc.api.ClientModInitializer;

public class ObsidiaClient implements ClientModInitializer {
	/**
	 * Registers client-only content. Every client registry class lives in {@code client.registry}
	 * and exposes an {@code init()}.
	 */
	@Override
	public void onInitializeClient() {
		ModEntityRenderers.init();
		ModKeyMappings.init();
		SiegeWeaponControls.init();
		SiegeWeaponBreaking.init();
	}
}
