package dev.artorias.obsidia.siege.entity.projectile;

/**
 * Projectile fired by a siege weapon that knows where the tail of its model is, so it can be placed exactly on the
 * weapon's ammo slot.
 */
public interface SiegeProjectile {
    /**
     * Distance from the projectile's origin back to the tail of its model, in blocks.
     * Used to place the tail exactly on the weapon's ammo slot, both while loaded and when launched.
     *
     * @return the tail offset in blocks
     */
    double getTailOffset();
}
