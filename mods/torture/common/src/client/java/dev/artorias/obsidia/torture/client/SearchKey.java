package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.PassengerSeatVehicle;
import dev.artorias.obsidia.core.client.api.ObsidiaKeyMappings;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.client.registry.ModKeyMappings;
import dev.artorias.obsidia.torture.network.c2s.SearchPrisonerPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The key that searches the prisoner the own player aims at ({@link ModKeyMappings#SEARCH}), whatever is in the hand.
 */
public final class SearchKey {
    private static boolean wasDown;

    /**
     * Prevents instantiation; the class only holds static client state.
     */
    private SearchKey() {
    }

    /**
     * Asks the server for the search when the key goes down on a prisoner. Called by the loader part at the end of every
     * client tick; costs one key state, the prisoner is looked for only on a press.
     *
     * @param minecraft the client instance
     */
    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        boolean down = player != null && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.SEARCH);
        boolean pressed = down && !wasDown && minecraft.screen == null;

        wasDown = down;

        if (!pressed)
            return;

        LivingEntity target = findTarget(player, CageAttackAim.aimThroughBars(player, minecraft.hitResult));

        if (target != null)
            ObsidiaClientPlatform.INSTANCE.sendToServer(new SearchPrisonerPayload(target.getId()));
    }

    /**
     * Returns the prisoner a press of the key searches, also one behind the bars of a cage. None on a siege weapon, where
     * the same key reloads.
     *
     * @param player the own player
     * @param aimed  what {@link CageAttackAim#aimThroughBars} found, or {@code null}
     * @return the prisoner, or {@code null}
     */
    static @Nullable LivingEntity findTarget(LocalPlayer player, @Nullable HitResult aimed) {
        if (player.getVehicle() instanceof PassengerSeatVehicle)
            return null;

        return aimed instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target
                && Shackles.canSearch(player, target) ? target : null;
    }
}
