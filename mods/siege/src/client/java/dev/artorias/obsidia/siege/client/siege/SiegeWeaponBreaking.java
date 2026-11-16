package dev.artorias.obsidia.siege.client.siege;

import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.network.c2s.BreakSiegeWeaponPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
    private SiegeWeaponBreaking() {
    }

    /**
     * Hooks breaking into the end of every client tick, after the crosshair target is updated, and forgets the target
     * on disconnect, so the old world is not kept in memory and nothing is sent without a connection.
     */
    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(SiegeWeaponBreaking::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> target = null);
    }

    /**
     * Tells the server which siege weapon the player is breaking: the one under the crosshair while the attack key
     * is held by a survival player who is not operating any siege weapon. Changes of target send a stop for the old
     * weapon and a start for the new one. The arm keeps swinging while breaking, like when mining a block. Without a
     * player (out of the world) there is no connection to send on, and the server has already dropped the breaking
     * together with the player, so the target is just forgotten.
     *
     * @param minecraft the client instance
     */
    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;

        if (player == null) {
            target = null;
            return;
        }

        SiegeWeaponEntity current = null;

        if (minecraft.screen == null && minecraft.options.keyAttack.isDown()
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

        if (target != null)
            player.swing(InteractionHand.MAIN_HAND);
    }
}
