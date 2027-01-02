package dev.artorias.obsidia.siege.client.hud;

import dev.artorias.obsidia.core.api.LockedPassengers;
import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.siege.client.registry.ModKeyMappings;
import dev.artorias.obsidia.siege.entity.siege.CloudLadderEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.item.RepairHammerItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Hints of the mod on the screen ({@link ActionHints}): mounting, loading, unloading, repairing and operating the
 * aimed siege weapon, and the keys of the operated one. Everything is told from synced state.
 */
public final class SiegeWeaponHints {
    private static final String REPAIR = "hint.obsidia_siege.repair";
    private static final String MOUNT = "hint.obsidia_siege.mount";
    private static final String LOAD = "hint.obsidia_siege.load";
    private static final String UNLOAD = "hint.obsidia_siege.unload";
    private static final String HOLD_RELOAD = "hint.obsidia_siege.hold_reload";
    private static final String RELOAD = "hint.obsidia_siege.reload";
    private static final String FIRE = "hint.obsidia_siege.fire";
    private static final String STRIKE = "hint.obsidia_siege.strike";
    private static final String EXTEND = "hint.obsidia_siege.extend";
    private static final String RETRACT = "hint.obsidia_siege.retract";
    private static final String SWITCH_SEAT = "hint.obsidia_siege.switch_seat";
    private static final String DISMOUNT = "hint.obsidia_siege.dismount";

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private SiegeWeaponHints() {
    }

    /**
     * Adds the hints of the moment.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param hints     takes the hints
     */
    public static void collect(Minecraft minecraft, LocalPlayer player, ActionHints.Collector hints) {
        if (player.getVehicle() instanceof SiegeWeaponEntity operated)
            collectOperated(minecraft, player, operated, hints);
        else if (!player.isHandsBusy() && minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof SiegeWeaponEntity aimed)
            collectAimed(minecraft, player, aimed, hints);
    }

    /**
     * Adds what a right click on a weapon does. A player carrying somebody (a prisoner of the torture mod) puts them into
     * the weapon instead of mounting, which is a hint of that mod. A hammer in the off hand repairs only when the main
     * hand does not mount. Loading, and unloading while sneaking, come before mounting. Then adds the keys of a weapon
     * the player can operate from outside.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param weapon    the aimed weapon
     * @param hints     takes the hints
     */
    private static void collectAimed(Minecraft minecraft, LocalPlayer player, SiegeWeaponEntity weapon, ActionHints.Collector hints) {
        if (player.getMainHandItem().getItem() instanceof RepairHammerItem && RepairHammerItem.needsRepair(weapon, player))
            hints.add(minecraft.options.keyUse, REPAIR);
        else if (weapon.canUnload(player))
            hints.add(minecraft.options.keyUse, UNLOAD);
        else if (weapon.canLoad(player))
            hints.add(minecraft.options.keyUse, LOAD);
        else if (!player.isVehicle() && weapon.canMount(player))
            hints.add(minecraft.options.keyUse, MOUNT);
        else if (player.getOffhandItem().getItem() instanceof RepairHammerItem && RepairHammerItem.needsRepair(weapon, player))
            hints.add(minecraft.options.keyUse, REPAIR);

        if (weapon.canOperateFromOutside(player))
            collectKeys(weapon, weapon.getState() == SiegeWeaponEntity.STATE_RELOADING, HOLD_RELOAD, hints);
    }

    /**
     * Adds the keys that reload, fire and adjust a weapon, those that do something now.
     *
     * @param weapon       the operated or aimed weapon
     * @param drawing      whether the reload key also does something now although the weapon is not undrawn
     * @param reloadAction translation key of what the reload key does
     * @param hints        takes the hints
     */
    private static void collectKeys(SiegeWeaponEntity weapon, boolean drawing, String reloadAction, ActionHints.Collector hints) {
        if (weapon.getProperties().armed() && (drawing || weapon.getState() == SiegeWeaponEntity.STATE_UNLOADED))
            hints.add(ModKeyMappings.RELOAD, reloadAction);
        else if (weapon.getProperties().armed() && weapon.isLoaded())
            hints.add(ModKeyMappings.FIRE, weapon.getProperties().usesAmmo() ? FIRE : STRIKE);

        if (weapon instanceof CloudLadderEntity ladder) {
            if (ladder.getExtension() < 1.0F)
                hints.add(ModKeyMappings.INCREASE, EXTEND);

            if (ladder.getExtension() > 0.0F)
                hints.add(ModKeyMappings.DECREASE, RETRACT);
        }
    }

    /**
     * Adds the keys of the operated weapon that do something now: reloading an undrawn one, firing a drawn one, also
     * without ammo, since the message of that shot says what is missing, moving the ladder until its end, switching to a free seat, and getting off unless locked on it.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param weapon    the operated weapon
     * @param hints     takes the hints
     */
    private static void collectOperated(Minecraft minecraft, LocalPlayer player, SiegeWeaponEntity weapon, ActionHints.Collector hints) {
        if (weapon.isDying())
            return;

        if (weapon.getGunner() == player)
            collectKeys(weapon, false, RELOAD, hints);

        boolean locked = LockedPassengers.isLocked(player);
        int seat = weapon.getSeat(player);

        if (seat == SiegeWeaponEntity.SEAT_GUNNER && weapon.isSeatFree(SiegeWeaponEntity.SEAT_AMMO))
            hints.add(ModKeyMappings.SEAT_RIGHT, SWITCH_SEAT);
        else if (seat == SiegeWeaponEntity.SEAT_AMMO && weapon.isSeatFree(SiegeWeaponEntity.SEAT_GUNNER) && !locked)
            hints.add(ModKeyMappings.SEAT_LEFT, SWITCH_SEAT);

        if (!locked)
            hints.add(minecraft.options.keyShift, DISMOUNT);
    }
}
