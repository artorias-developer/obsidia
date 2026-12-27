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
 * Hints of the mod on the screen ({@link ActionHints}): mounting and repairing the aimed siege weapon, and the keys
 * of the operated one. Everything is told from synced state.
 */
public final class SiegeWeaponHints {
    private static final String REPAIR = "hint.obsidia_siege.repair";
    private static final String MOUNT = "hint.obsidia_siege.mount";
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
     * hand does not mount.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param weapon    the aimed weapon
     * @param hints     takes the hints
     */
    private static void collectAimed(Minecraft minecraft, LocalPlayer player, SiegeWeaponEntity weapon, ActionHints.Collector hints) {
        if (player.getMainHandItem().getItem() instanceof RepairHammerItem && RepairHammerItem.needsRepair(weapon, player))
            hints.add(minecraft.options.keyUse, REPAIR);
        else if (!player.isVehicle() && weapon.canMount(player))
            hints.add(minecraft.options.keyUse, MOUNT);
        else if (player.getOffhandItem().getItem() instanceof RepairHammerItem && RepairHammerItem.needsRepair(weapon, player))
            hints.add(minecraft.options.keyUse, REPAIR);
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

        if (weapon.getGunner() == player) {
            if (weapon.getProperties().armed() && weapon.getState() == SiegeWeaponEntity.STATE_UNLOADED)
                hints.add(ModKeyMappings.RELOAD, RELOAD);
            else if (weapon.getProperties().armed() && weapon.isLoaded())
                hints.add(ModKeyMappings.FIRE, weapon.getProperties().usesAmmo() ? FIRE : STRIKE);

            if (weapon instanceof CloudLadderEntity ladder) {
                if (ladder.getExtension() < 1.0F)
                    hints.add(ModKeyMappings.INCREASE, EXTEND);

                if (ladder.getExtension() > 0.0F)
                    hints.add(ModKeyMappings.DECREASE, RETRACT);
            }
        }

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
