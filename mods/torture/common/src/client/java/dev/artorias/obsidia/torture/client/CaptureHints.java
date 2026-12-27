package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.ClickActions;
import dev.artorias.obsidia.torture.capture.Escape;
import dev.artorias.obsidia.torture.client.registry.ModKeyMappings;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;

/**
 * Hints of the mod on the screen ({@link ActionHints}): what a right click does to the aimed prisoner or prison
 * block, the search key, and how a prisoner gets out alone.
 */
public final class CaptureHints {
    private static final String PREFIX = "hint." + ObsidiaTorture.MOD_ID + ".";
    private static final String SEARCH = PREFIX + "search";
    private static final String ESCAPE = PREFIX + "escape";
    private static final Map<String, String> KEYS = new HashMap<>();

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private CaptureHints() {
    }

    /**
     * Adds the hints of the moment. Costs the ray of a right click once per tick, and one entity query while a
     * cage is aimed at (one more in front of its open door). The translation keys are built once each.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param hints     takes the hints
     */
    public static void collect(Minecraft minecraft, LocalPlayer player, ActionHints.Collector hints) {
        if (player.getVehicle() instanceof PrisonSeatEntity seat && Escape.canTry(seat))
            hints.add(minecraft.options.keyShift, ESCAPE);

        if (player.isHandsBusy())
            return;

        HitResult behind = CageAttackAim.aimThroughBars(player, minecraft.hitResult);
        String action = ClickActions.find(player, ClickAim.aim(player, minecraft.hitResult, behind));

        if (action != null)
            hints.add(minecraft.options.keyUse, KEYS.computeIfAbsent(action, name -> PREFIX + name));

        if (SearchKey.findTarget(player, behind) != null)
            hints.add(ModKeyMappings.SEARCH, SEARCH);
    }
}
