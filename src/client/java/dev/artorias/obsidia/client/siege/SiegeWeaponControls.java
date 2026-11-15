package dev.artorias.obsidia.client.siege;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.client.registry.ModKeyMappings;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import dev.artorias.obsidia.network.c2s.FireSiegeWeaponPayload;
import dev.artorias.obsidia.network.c2s.ReloadSiegeWeaponPayload;
import dev.artorias.obsidia.network.c2s.SelectAmmoCellPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Client controls of the operated siege weapon: ammo bar selection, the reload and fire keys, and the ammo slots and
 * propellant count cached once per tick for the HUD.
 */
public final class SiegeWeaponControls {
    private static int selectedAmmo;
    private static boolean reloadWasDown;
    private static boolean fireWasDown;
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
     * Selects an ammo bar cell and tells the server, which swaps the ammo on a drawn weapon.
     *
     * @param cell ammo bar cell, 0 to {@link SiegeWeaponEntity#AMMO_BAR_SIZE} - 1
     */
    public static void select(int cell) {
        if (cell == selectedAmmo)
            return;

        selectedAmmo = cell;
        ClientPlayNetworking.send(new SelectAmmoCellPayload(cell));
    }

    /**
     * While operating a weapon:
     * <ul>
     *     <li>right after mounting the current selection is sent to the server;</li>
     *     <li>hotbar keys 1-4 select an ammo bar cell, the other hotbar keys and swap-hands are swallowed;</li>
     *     <li>the reload key starts drawing the weapon; the server puts the selected ammo on it when drawing ends;</li>
     *     <li>the fire key fires.</li>
     * </ul>
     * Reload and fire are read from the physical key state instead of {@link KeyMapping#consumeClick()}:
     * vanilla allows only one mapping per key to receive clicks, and fire defaults to F, shared with swap-hands.
     *
     * @param minecraft the client instance
     */
    private static void tick(Minecraft minecraft) {
        SiegeWeaponEntity weapon = getOperatedWeapon();
        LocalPlayer player = minecraft.player;

        if (weapon == null || player == null) {
            reloadWasDown = false;
            fireWasDown = false;
            lastWeapon = null;
            ammoSlotCount = 0;
            propellantCount = 0;
            return;
        }

        Item propellant = weapon.getPropellant();

        ammoSlotCount = weapon.findAmmoSlots(player.getInventory(), AMMO_SLOTS);
        propellantCount = propellant != null ? player.getInventory().countItem(propellant) : 0;

        if (weapon != lastWeapon) {
            lastWeapon = weapon;
            ClientPlayNetworking.send(new SelectAmmoCellPayload(selectedAmmo));
        }

        for (int i = 0; i < minecraft.options.keyHotbarSlots.length; i++) {
            while (minecraft.options.keyHotbarSlots[i].consumeClick()) {
                if (i < SiegeWeaponEntity.AMMO_BAR_SIZE)
                    select(i);
            }
        }

        while (minecraft.options.keySwapOffhand.consumeClick()) {
        }

        boolean inGame = minecraft.screen == null;
        boolean reloadDown = inGame && isPhysicallyDown(minecraft, ModKeyMappings.RELOAD);
        boolean fireDown = inGame && isPhysicallyDown(minecraft, ModKeyMappings.FIRE);

        if (reloadDown && !reloadWasDown)
            ClientPlayNetworking.send(ReloadSiegeWeaponPayload.INSTANCE);

        if (fireDown && !fireWasDown)
            ClientPlayNetworking.send(FireSiegeWeaponPayload.INSTANCE);

        reloadWasDown = reloadDown;
        fireWasDown = fireDown;
    }

    /**
     * Reads the physical state of the key or mouse button bound to a mapping, bypassing vanilla click handling.
     *
     * @param minecraft the client instance, provides the window handle
     * @param mapping   key mapping whose bound key is checked
     * @return whether the key or mouse button bound to the mapping is held right now
     */
    private static boolean isPhysicallyDown(Minecraft minecraft, KeyMapping mapping) {
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(mapping);
        long window = minecraft.getWindow().getWindow();

        if (key.equals(InputConstants.UNKNOWN))
            return false;

        if (key.getType() == InputConstants.Type.MOUSE)
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;

        return InputConstants.isKeyDown(window, key.getValue());
    }
}
