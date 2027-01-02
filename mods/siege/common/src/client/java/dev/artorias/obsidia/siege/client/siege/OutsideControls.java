package dev.artorias.obsidia.siege.client.siege;

import dev.artorias.obsidia.core.client.api.ObsidiaKeyMappings;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.siege.client.registry.ModKeyMappings;
import dev.artorias.obsidia.siege.entity.siege.base.AdjustableWeapon;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.network.c2s.AdjustSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.FireSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.ReloadSiegeWeaponPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Client controls of a siege weapon nobody sits at, for a player aiming at it: the reload key draws it while held, the
 * fire key fires it and the increase and decrease keys adjust it. Looking away acts like releasing the keys. The
 * weapon is turned and rolled only from the gunner seat.
 */
public final class OutsideControls {
    /**
     * How often the start of drawing is sent again while the reload key stays held, in ticks: the server ignores it
     * while the player draws the weapon, and starts when a shot has ended or another player has stopped drawing.
     */
    public static final int RELOAD_RESEND_INTERVAL = 10;

    @Nullable
    private static SiegeWeaponEntity aimed;
    @Nullable
    private static SiegeWeaponEntity reloading;
    private static int reloadingTicks;
    @Nullable
    private static SiegeWeaponEntity adjusting;
    private static int adjustSent;
    private static boolean fireWasDown;
    private static boolean useHeld;

    /**
     * Prevents instantiation; the class only holds static client state.
     */
    private OutsideControls() {
    }

    /**
     * Returns the weapon whose drawing the crosshair shows to the local player who does not sit at it.
     *
     * @return the aimed weapon the player can operate from outside while it is being drawn, otherwise null
     */
    @Nullable
    public static SiegeWeaponEntity getDrawingWeapon() {
        return aimed != null && !aimed.isRemoved() && aimed.getState() == SiegeWeaponEntity.STATE_RELOADING ? aimed : null;
    }

    /**
     * Reads the keys for the aimed weapon. Called once per client tick while the local player rides no siege weapon,
     * before vanilla processes key clicks. The keys are read only while a weapon is aimed at. Presses of the vanilla
     * keys bound to the same keys (swapping hands, the inventory and dropping by default) do nothing then.
     *
     * @param minecraft the client instance
     */
    static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;

        if (player == null) {
            forget();
            return;
        }

        if (useHeld && !minecraft.options.keyUse.isDown())
            useHeld = false;

        boolean inGame = minecraft.screen == null;

        aimed = findAimed(minecraft, player);

        boolean armed = aimed != null && aimed.getProperties().armed();

        tickFire(minecraft, armed, inGame);
        tickReload(armed && !aimed.isLoaded() && inGame && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.RELOAD) ? aimed : null);
        tickAdjusting(minecraft, inGame);
    }

    /**
     * Stops what the player does to a weapon from outside, when the player gets on a siege weapon.
     */
    static void release() {
        aimed = null;
        useHeld = false;
        fireWasDown = true;
        tickReload(null);
        stopAdjusting();
    }

    /**
     * Forgets everything without sending, once the client has left the world.
     */
    private static void forget() {
        aimed = null;
        reloading = null;
        adjusting = null;
        adjustSent = 0;
        useHeld = false;
        fireWasDown = true;
    }

    /**
     * Finds the weapon under the crosshair that the player may operate from outside.
     *
     * @param minecraft the client instance
     * @param player    the local player
     * @return the weapon, or null
     */
    @Nullable
    private static SiegeWeaponEntity findAimed(Minecraft minecraft, LocalPlayer player) {
        if (!(minecraft.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof SiegeWeaponEntity weapon))
            return null;

        return !player.isHandsBusy() && weapon.canOperateFromOutside(player) ? weapon : null;
    }

    /**
     * Sends a shot when the fire key is pressed while aiming at an armed weapon. A key already held when the crosshair
     * reaches the weapon does not fire it.
     *
     * @param minecraft the client instance
     * @param armed     whether an armed weapon is aimed at
     * @param inGame    whether no screen is open
     */
    private static void tickFire(Minecraft minecraft, boolean armed, boolean inGame) {
        if (!armed) {
            fireWasDown = true;
            return;
        }

        SiegeWeaponControls.discardSharedClicks(minecraft.options.keySwapOffhand, ModKeyMappings.FIRE);

        boolean fireDown = inGame && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.FIRE);

        if (fireDown && !fireWasDown)
            ObsidiaClientPlatform.INSTANCE.sendToServer(new FireSiegeWeaponPayload(aimed.getId()));

        fireWasDown = fireDown;
    }

    /**
     * Tells the server when drawing starts and stops, and now and then that it goes on
     * ({@link #RELOAD_RESEND_INTERVAL}).
     *
     * @param current undrawn weapon aimed at with the reload key held, or null
     */
    private static void tickReload(@Nullable SiegeWeaponEntity current) {
        if (current != reloading) {
            if (reloading != null && !reloading.isRemoved())
                ObsidiaClientPlatform.INSTANCE.sendToServer(new ReloadSiegeWeaponPayload(reloading.getId(), false));

            if (current != null)
                ObsidiaClientPlatform.INSTANCE.sendToServer(new ReloadSiegeWeaponPayload(current.getId(), true));

            reloading = current;
            reloadingTicks = 0;
        } else if (reloading != null && ++reloadingTicks % RELOAD_RESEND_INTERVAL == 0) {
            ObsidiaClientPlatform.INSTANCE.sendToServer(new ReloadSiegeWeaponPayload(reloading.getId(), true));
        }
    }

    /**
     * Sends the direction held for the aimed adjustable weapon when it changes, and a stop to one the player no longer
     * aims at.
     *
     * @param minecraft the client instance
     * @param inGame    whether no screen is open
     */
    private static void tickAdjusting(Minecraft minecraft, boolean inGame) {
        SiegeWeaponEntity current = aimed instanceof AdjustableWeapon ? aimed : null;

        if (current != adjusting) {
            stopAdjusting();
            adjusting = current;
        }

        if (current != null)
            adjustSent = SiegeWeaponControls.sendAdjusting(minecraft, current, inGame, adjustSent);
    }

    /**
     * Tells the server to stop adjusting the weapon if a direction was held.
     */
    private static void stopAdjusting() {
        if (adjusting != null && adjustSent != 0 && !adjusting.isRemoved())
            ObsidiaClientPlatform.INSTANCE.sendToServer(new AdjustSiegeWeaponPayload(adjusting.getId(), (byte) 0));

        adjusting = null;
        adjustSent = 0;
    }

    /**
     * Decides whether vanilla handles the use key now. A click that loads or unloads a weapon counts once: vanilla
     * repeats a held click every few ticks, and the next one would already get the player on the loaded weapon.
     *
     * @param minecraft the client instance
     * @return whether the use key is still held from a click that loaded or unloaded a weapon
     */
    public static boolean skipsUse(Minecraft minecraft) {
        if (useHeld)
            return true;

        useHeld = minecraft.player != null && !minecraft.player.isHandsBusy() && minecraft.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof SiegeWeaponEntity weapon && (weapon.canUnload(minecraft.player) || weapon.canLoad(minecraft.player));
        return false;
    }
}
