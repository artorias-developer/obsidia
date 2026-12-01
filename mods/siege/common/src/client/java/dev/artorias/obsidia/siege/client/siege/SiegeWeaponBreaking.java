package dev.artorias.obsidia.siege.client.siege;

import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.network.c2s.BreakSiegeWeaponPayload;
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
    /**
     * How often the start of breaking is sent again while the player keeps breaking the same weapon, in ticks.
     */
    public static final int START_RESEND_INTERVAL = 10;

    @Nullable
    private static SiegeWeaponEntity target;
    private static int targetTicks;

    /**
     * Prevents instantiation; the class only holds static client state.
     */
    private SiegeWeaponBreaking() {
    }

    /**
     * Forgets the target, so the old world is not kept in memory and nothing is sent without a connection. Called by
     * the loader part of the mod when the client disconnects.
     */
    public static void onDisconnect() {
        target = null;
    }

    /**
     * Tells the server which siege weapon the player is breaking: the one under the crosshair while the attack key
     * is held by a survival player who is not operating any siege weapon. Changes of target send a stop for the old
     * weapon and a start for the new one. While the target stays the same the start is sent again every
     * {@link #START_RESEND_INTERVAL} ticks: the server ignores it while the player is breaking, and restarts the breaking
     * it has dropped (the player briefly out of its reach, or the first start refused), which the client cannot see.
     * The arm keeps swinging while breaking, like when mining a block. Without a
     * player (out of the world) there is no connection to send on, and the server has already dropped the breaking
     * together with the player, so the target is just forgotten.
     * Called by the loader part of the mod at the end of every client tick, after the crosshair target is updated.
     *
     * @param minecraft the client instance
     */
    public static void tick(Minecraft minecraft) {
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
                ObsidiaClientPlatform.INSTANCE.sendToServer(new BreakSiegeWeaponPayload(target.getId(), false));

            if (current != null)
                ObsidiaClientPlatform.INSTANCE.sendToServer(new BreakSiegeWeaponPayload(current.getId(), true));

            target = current;
            targetTicks = 0;
        } else if (target != null && ++targetTicks % START_RESEND_INTERVAL == 0) {
            ObsidiaClientPlatform.INSTANCE.sendToServer(new BreakSiegeWeaponPayload(target.getId(), true));
        }

        if (target != null)
            player.swing(InteractionHand.MAIN_HAND);
    }
}
