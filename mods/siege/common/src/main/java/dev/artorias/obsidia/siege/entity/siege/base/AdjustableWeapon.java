package dev.artorias.obsidia.siege.entity.siege.base;

import net.minecraft.world.entity.player.Player;

/**
 * A siege weapon with a part its gunner, or a player aiming at it from outside while nobody sits at it, adjusts while holding the increase or the decrease key (the length of the
 * cloud ladder). The player's client sends the held direction only when it changes; the weapon keeps changing the part
 * on the server until the direction becomes 0, the part reaches its limit or the player may no longer operate the weapon.
 */
public interface AdjustableWeapon {
    /**
     * Starts or stops adjusting the part. Called on the server; a player who may not operate the weapon
     * ({@link SiegeWeaponEntity#canOperate}) is ignored.
     *
     * @param player    player who pressed or released the keys
     * @param direction 1 while increasing, -1 while decreasing, 0 to stop
     */
    void adjust(Player player, int direction);
}
