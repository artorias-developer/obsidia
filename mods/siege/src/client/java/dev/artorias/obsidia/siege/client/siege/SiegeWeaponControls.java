package dev.artorias.obsidia.siege.client.siege;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.client.api.ObsidiaKeyMappings;
import dev.artorias.obsidia.siege.client.registry.ModKeyMappings;
import dev.artorias.obsidia.siege.entity.siege.base.AdjustableWeapon;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.network.c2s.AdjustSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.FireSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.ReloadSiegeWeaponPayload;
import dev.artorias.obsidia.siege.network.c2s.SelectAmmoCellPayload;
import dev.artorias.obsidia.siege.network.c2s.SwitchSeatPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Client controls of the operated siege weapon: ammo bar selection, the reload and fire keys, the seat keys, and the
 * ammo slots and propellant count cached once per tick for the HUD.
 */
public final class SiegeWeaponControls {
    private static int selectedAmmo;
    private static boolean reloadWasDown;
    private static boolean fireWasDown;
    private static boolean seatLeftWasDown;
    private static boolean seatRightWasDown;
    private static int adjustSent;
    private static boolean wasGunner;
    @Nullable
    private static SiegeWeaponEntity lastWeapon;
    private static final int[] AMMO_SLOTS = new int[SiegeWeaponEntity.AMMO_BAR_SIZE];
    private static int ammoSlotCount;
    private static int propellantCount;

    /**
     * Prevents instantiation; the class only holds static client state.
     */
    private SiegeWeaponControls() {
    }

    /**
     * Hooks the controls into the start of every client tick, before vanilla processes key clicks.
     */
    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(SiegeWeaponControls::tick);
    }

    /**
     * Returns the siege weapon the local player is riding.
     *
     * @return the weapon the local player is operating, or null
     */
    @Nullable
    public static SiegeWeaponEntity getOperatedWeapon() {
        LocalPlayer player = Minecraft.getInstance().player;

        return player != null && player.getVehicle() instanceof SiegeWeaponEntity weapon ? weapon : null;
    }

    /**
     * Returns the selected ammo bar cell.
     *
     * @return index of the selected cell in the ammo bar, 0 to {@link SiegeWeaponEntity#AMMO_BAR_SIZE} - 1
     */
    public static int getSelectedAmmo() {
        return selectedAmmo;
    }

    /**
     * Returns the inventory slots the ammo bar shows; only the first {@link #getAmmoSlotCount()} entries are valid.
     *
     * @return reused array of inventory slots shown in the ammo bar, refreshed once per client tick so the HUD does not
     * scan the inventory every frame; callers must not modify it
     */
    public static int[] getAmmoSlots() {
        return AMMO_SLOTS;
    }

    /**
     * Returns how many ammo bar cells are filled.
     *
     * @return number of valid entries in {@link #getAmmoSlots()}, 0 when no weapon is operated
     */
    public static int getAmmoSlotCount() {
        return ammoSlotCount;
    }

    /**
     * Returns how much propellant the local player carries for the operated weapon.
     *
     * @return total count of the weapon's {@link SiegeWeaponEntity#getPropellant() propellant} in the inventory,
     * refreshed once per client tick; 0 when no weapon is operated or it needs none
     */
    public static int getPropellantCount() {
        return propellantCount;
    }

    /**
     * Moves the ammo bar selection like the mouse wheel moves the hotbar selection, wrapping around.
     *
     * @param direction scroll amount from the mouse wheel; its sign gives the direction
     */
    public static void scroll(double direction) {
        select(Mth.positiveModulo(selectedAmmo - (int) Math.signum(direction), SiegeWeaponEntity.AMMO_BAR_SIZE));
    }

    /**
     * Selects an ammo bar cell and, while the local player is the gunner, tells the server, which swaps the ammo on a
     * drawn weapon. Another passenger only changes the selection the server gets once they take the gunner seat.
     *
     * @param cell ammo bar cell, 0 to {@link SiegeWeaponEntity#AMMO_BAR_SIZE} - 1
     */
    public static void select(int cell) {
        if (cell == selectedAmmo)
            return;

        selectedAmmo = cell;

        if (wasGunner)
            ClientPlayNetworking.send(new SelectAmmoCellPayload(cell));
    }

    /**
     * While riding a weapon:
     * <ul>
     *     <li>right after taking the gunner seat the current selection is sent to the server;</li>
     *     <li>hotbar keys 1-4 select an ammo bar cell, the other hotbar keys and swap-hands are swallowed;</li>
     *     <li>in the gunner seat of an armed weapon, the reload key starts drawing the weapon (the server puts the
     *     selected ammo on it when drawing ends) and the fire key fires; an unarmed one (the mantlet) sends neither;</li>
     *     <li>in the gunner seat of an {@link AdjustableWeapon} (the cloud ladder), holding the increase or the
     *     decrease key adjusts it, see {@link #tickAdjusting}; the vanilla actions sharing these keys (the inventory and
     *     dropping the held item by default) do nothing there;</li>
     *     <li>with the ammo seat enabled, the seat keys move the player to the free seat on the left or the right of
     *     their seat in the HUD, see {@link #switchSeat}.</li>
     * </ul>
     * These keys are read from the physical key state instead of {@link KeyMapping#consumeClick()}: vanilla allows
     * only one mapping per key to receive clicks, and fire defaults to F, shared with swap-hands, the seat keys to
     * A and D, shared with strafing, and the increase and decrease keys to E and Q, shared with the inventory and
     * dropping.
     *
     * @param minecraft the client instance
     */
    private static void tick(Minecraft minecraft) {
        SiegeWeaponEntity weapon = getOperatedWeapon();
        LocalPlayer player = minecraft.player;

        if (weapon == null || player == null) {
            reloadWasDown = false;
            fireWasDown = false;
            seatLeftWasDown = false;
            seatRightWasDown = false;
            adjustSent = 0;
            wasGunner = false;
            lastWeapon = null;
            ammoSlotCount = 0;
            propellantCount = 0;
            return;
        }

        Item propellant = weapon.getPropellant();

        ammoSlotCount = weapon.findAmmoSlots(player.getInventory(), AMMO_SLOTS);
        propellantCount = propellant != null ? player.getInventory().countItem(propellant) : 0;

        boolean gunner = weapon.getGunner() == player;

        if (gunner && (weapon != lastWeapon || !wasGunner))
            ClientPlayNetworking.send(new SelectAmmoCellPayload(selectedAmmo));

        if (weapon != lastWeapon)
            adjustSent = 0;

        lastWeapon = weapon;
        wasGunner = gunner;

        for (int i = 0; i < minecraft.options.keyHotbarSlots.length; i++) {
            while (minecraft.options.keyHotbarSlots[i].consumeClick()) {
                if (i < SiegeWeaponEntity.AMMO_BAR_SIZE)
                    select(i);
            }
        }

        discardClicks(minecraft.options.keySwapOffhand);

        boolean inGame = minecraft.screen == null;
        boolean reloadDown = inGame && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.RELOAD);
        boolean fireDown = inGame && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.FIRE);
        boolean seatLeftDown = inGame && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.SEAT_LEFT);
        boolean seatRightDown = inGame && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.SEAT_RIGHT);

        boolean armedGunner = gunner && weapon.getProperties().armed();

        if (armedGunner && reloadDown && !reloadWasDown)
            ClientPlayNetworking.send(ReloadSiegeWeaponPayload.INSTANCE);

        if (armedGunner && fireDown && !fireWasDown)
            ClientPlayNetworking.send(FireSiegeWeaponPayload.INSTANCE);

        tickAdjusting(minecraft, weapon, gunner, inGame);

        if (seatLeftDown && !seatLeftWasDown)
            switchSeat(weapon, player, -1);

        if (seatRightDown && !seatRightWasDown)
            switchSeat(weapon, player, 1);

        reloadWasDown = reloadDown;
        fireWasDown = fireDown;
        seatLeftWasDown = seatLeftDown;
        seatRightWasDown = seatRightDown;
    }

    /**
     * Sends the direction the gunner of an adjustable weapon holds whenever it changes: 1 while only the increase key
     * is held, -1 while only the decrease key is, otherwise 0 (also while a screen is open). The server keeps
     * adjusting until it gets 0, so nothing is sent while a key stays held. Presses of the vanilla mappings bound to
     * the same keys are dropped, so the inventory does not open and the held item is not dropped.
     *
     * @param minecraft the client instance
     * @param weapon    the weapon the local player rides
     * @param gunner    whether the local player is its gunner
     * @param inGame    whether no screen is open
     */
    private static void tickAdjusting(Minecraft minecraft, SiegeWeaponEntity weapon, boolean gunner, boolean inGame) {
        if (!gunner || !(weapon instanceof AdjustableWeapon)) {
            adjustSent = 0;
            return;
        }

        discardSharedClicks(minecraft.options.keyInventory);
        discardSharedClicks(minecraft.options.keyDrop);

        boolean increase = inGame && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.INCREASE);
        boolean decrease = inGame && ObsidiaKeyMappings.isPhysicallyDown(minecraft, ModKeyMappings.DECREASE);
        int direction = (increase ? 1 : 0) - (decrease ? 1 : 0);

        if (direction != adjustSent)
            ClientPlayNetworking.send(new AdjustSiegeWeaponPayload((byte) direction));

        adjustSent = direction;
    }

    /**
     * Drops the queued presses of a vanilla key mapping when it is bound to the same key as the increase or the
     * decrease key.
     *
     * @param key vanilla key mapping
     */
    private static void discardSharedClicks(KeyMapping key) {
        InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(key);

        if (bound.equals(KeyBindingHelper.getBoundKeyOf(ModKeyMappings.INCREASE))
                || bound.equals(KeyBindingHelper.getBoundKeyOf(ModKeyMappings.DECREASE)))
            discardClicks(key);
    }

    /**
     * Drops every press of a key queued since the last tick, so the vanilla action bound to it does nothing.
     *
     * @param key key mapping whose presses are dropped
     */
    private static void discardClicks(KeyMapping key) {
        boolean clicked;

        do {
            clicked = key.consumeClick();
        } while (clicked);
    }

    /**
     * Asks the server to move the local player to the neighbouring seat in the HUD order (the gunner seat on the
     * left, the ammo seat on the right), when the weapon has the ammo seat enabled and that seat is free as this
     * client sees it, or is the empty ammo seat of an undrawn weapon, so the server can tell the player it is not
     * ready; the server checks it again.
     *
     * @param weapon the weapon the player rides
     * @param player the local player
     * @param step   -1 for the seat on the left, 1 for the seat on the right
     */
    private static void switchSeat(SiegeWeaponEntity weapon, LocalPlayer player, int step) {
        int seat = weapon.getSeat(player);

        if (!weapon.isAmmoSeatEnabled() || seat == SiegeWeaponEntity.NO_SEAT)
            return;

        int target = seat + step;

        if (target < 0 || target >= weapon.getSeatCount())
            return;

        if (weapon.isSeatFree(target) || (target == SiegeWeaponEntity.SEAT_AMMO && weapon.getAmmoSeatPassenger() == null))
            ClientPlayNetworking.send(new SwitchSeatPayload(target));
    }
}
