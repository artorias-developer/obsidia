package dev.artorias.obsidia.client.siege;

import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import dev.artorias.obsidia.network.c2s.BreakSiegeWeaponPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Client side of breaking siege weapons by holding the attack key: tracks the targeted weapon and tells the server
 * when breaking starts and stops.
 */
public final class SiegeWeaponBreaking {
	@Nullable
	private static SiegeWeaponEntity target;

	/**
	 * Prevents instantiation; the class only holds static client state.
	 */
	private SiegeWeaponBreaking() {}

	/**
	 * Hooks breaking into the end of every client tick, after the crosshair target is updated.
	 */
	public static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(SiegeWeaponBreaking::tick);
	}

	/**
	 * Tells the server which siege weapon the player is breaking: the one under the crosshair while the attack key
	 * is held by a survival player who is not operating any siege weapon. Changes of target send a stop for the old
	 * weapon and a start for the new one. The arm keeps swinging while breaking, like when mining a block.
	 *
	 * @param minecraft the client instance
	 */
	private static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		SiegeWeaponEntity current = null;

		if (player != null && minecraft.screen == null && minecraft.options.keyAttack.isDown()
				&& !player.isCreative() && !player.isSpectator() && player.mayBuild()
				&& minecraft.hitResult instanceof EntityHitResult hit
				&& hit.getEntity() instanceof SiegeWeaponEntity weapon && !(player.getVehicle() instanceof SiegeWeaponEntity)) {
			current = weapon;
		}

		if (current != target) {
			if (target != null && !target.isRemoved())
				ClientPlayNetworking.send(new BreakSiegeWeaponPayload(target.getId(), false));

			if (current != null)
				ClientPlayNetworking.send(new BreakSiegeWeaponPayload(current.getId(), true));

			target = current;
		}

		if (target != null && player != null)
			player.swing(InteractionHand.MAIN_HAND);
	}
}
