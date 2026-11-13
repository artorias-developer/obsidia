package dev.artorias.obsidia.entity.projectile;

public interface SiegeProjectile {
	/**
	 * Distance from the projectile's origin back to the tail of its model, in blocks.
	 * Used to place the tail exactly on the weapon's ammo slot, both while loaded and when launched.
	 */
	double getTailOffset();
}
