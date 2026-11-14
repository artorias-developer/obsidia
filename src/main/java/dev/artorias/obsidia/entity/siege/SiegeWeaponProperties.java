package dev.artorias.obsidia.entity.siege;

/**
 * Immutable tuning of a {@link SiegeWeaponEntity}: timings, aim limits, gunner seat, ammo slot position, health and
 * break hardness. Created with {@link #builder(String)}.
 *
 * @param name             asset name; animations are looked up as {@code animation.<name>.reload} and {@code animation.<name>.fire}
 * @param reloadTicks      length of the reload, should match the reload animation
 * @param fireTicks        how long the weapon stays in the firing state, should match the fire animation
 * @param launchTicks      tick of the firing state at which the projectile leaves, i.e. when the fire animation releases it
 * @param minPitch         highest aim in degrees (negative is up)
 * @param maxPitch         lowest aim in degrees
 * @param seatDistance     how far behind the turret pivot the gunner stands, in blocks
 * @param seatHeight       gunner attachment height above the weapon's feet, in blocks
 * @param pitchPivotHeight height of the {@code trough} bone pivot above the weapon's feet, in blocks
 * @param ammoSlotForward  distance of the {@code bolt_slot} bone pivot in front of the trough pivot, in blocks
 * @param ammoSlotUp       height of the {@code bolt_slot} bone pivot above the trough pivot, in blocks
 * @param maxHealth        health points; 2 points are one heart in the HUD, 20 points are one row; the default when
 *                         the weapon reads it from its config, see {@link SiegeWeaponEntity#getConfiguredMaxHealth()}
 * @param breakHardness    block-like hardness for breaking by holding the attack key (oak planks are 2); the default
 *                         when the weapon reads it from its config, see {@link SiegeWeaponEntity#getBreakHardness()}
 */
public record SiegeWeaponProperties(
		String name,
		int reloadTicks,
		int fireTicks,
		int launchTicks,
		float minPitch,
		float maxPitch,
		double seatDistance,
		double seatHeight,
		double pitchPivotHeight,
		double ammoSlotForward,
		double ammoSlotUp,
		float maxHealth,
		float breakHardness
) {
	/**
	 * Creates the tuning of a {@link SiegeWeaponEntity}; the components are described on the record.
	 */
	public SiegeWeaponProperties {
	}

	/**
	 * Starts building the properties of a weapon.
	 *
	 * @param name asset name of the weapon
	 * @return a builder with defaults suitable for a medium sized weapon
	 */
	public static Builder builder(String name) {
		return new Builder(name);
	}

	/**
	 * Fluent builder of {@link SiegeWeaponProperties}, starting from defaults suitable for a medium sized weapon.
	 * Time values are given in seconds and model positions in Blockbench pixels, then converted to ticks and blocks.
	 */
	public static final class Builder {
		private final String name;
		private int reloadTicks = 100;
		private int fireTicks = 20;
		private int launchTicks = 1;
		private float minPitch = -30.0F;
		private float maxPitch = 20.0F;
		private double seatDistance = 1.6;
		private double seatHeight = 0.3;
		private double pitchPivotHeight = 0.9;
		private double ammoSlotForward = 0.5;
		private double ammoSlotUp = 0.0;
		private float maxHealth = 40.0F;
		private float breakHardness = 3.0F;

		/**
		 * Starts a builder for the weapon with the given asset name.
		 *
		 * @param name asset name of the weapon
		 */
		private Builder(String name) {
			this.name = name;
		}

		/**
		 * Sets the reload duration in seconds.
		 *
		 * @param seconds reload duration, rounded to whole ticks
		 * @return this builder
		 */
		public Builder reloadSeconds(float seconds) {
			this.reloadTicks = Math.round(seconds * 20);
			return this;
		}

		/**
		 * Sets the firing state duration in seconds.
		 *
		 * @param seconds firing state duration, rounded to whole ticks
		 * @return this builder
		 */
		public Builder fireSeconds(float seconds) {
			this.fireTicks = Math.round(seconds * 20);
			return this;
		}

		/**
		 * Sets the moment the projectile leaves, in seconds after firing starts, rounded to whole ticks (minimum 1).
		 *
		 * @param seconds delay from the start of firing to the launch
		 * @return this builder
		 */
		public Builder launchSeconds(float seconds) {
			this.launchTicks = Math.max(1, Math.round(seconds * 20));
			return this;
		}

		/**
		 * Sets the pitch limits in degrees, negative is up.
		 *
		 * @param min highest aim in degrees
		 * @param max lowest aim in degrees
		 * @return this builder
		 */
		public Builder pitch(float min, float max) {
			this.minPitch = min;
			this.maxPitch = max;
			return this;
		}

		/**
		 * Sets where the gunner stands: distance behind the turret pivot and height, in blocks.
		 *
		 * @param distance distance behind the turret pivot, in blocks
		 * @param height   attachment height above the weapon's feet, in blocks
		 * @return this builder
		 */
		public Builder seat(double distance, double height) {
			this.seatDistance = distance;
			this.seatHeight = height;
			return this;
		}

		/**
		 * Sets where the ammo lies, matching the model in Blockbench pixels: the {@code trough} pivot height
		 * and the {@code bolt_slot} pivot offset from it (forward along the barrel and up).
		 *
		 * @param pitchPivotHeight height of the {@code trough} pivot above the weapon's feet, in pixels
		 * @param forward          distance of the {@code bolt_slot} pivot in front of the trough pivot, in pixels
		 * @param up               height of the {@code bolt_slot} pivot above the trough pivot, in pixels
		 * @return this builder
		 */
		public Builder ammoSlotPixels(double pitchPivotHeight, double forward, double up) {
			this.pitchPivotHeight = pitchPivotHeight / 16.0;
			this.ammoSlotForward = forward / 16.0;
			this.ammoSlotUp = up / 16.0;
			return this;
		}

		/**
		 * Sets the health in points; 20 points are one row of hearts in the HUD.
		 *
		 * @param health maximum health points
		 * @return this builder
		 */
		public Builder maxHealth(float health) {
			this.maxHealth = health;
			return this;
		}

		/**
		 * Sets the hardness used when a survival player breaks the weapon by holding the attack key.
		 * Breaking takes as long as a wooden block of this hardness: 1.5 * hardness seconds by hand, faster with an axe.
		 *
		 * @param hardness block-like hardness
		 * @return this builder
		 */
		public Builder breakHardness(float hardness) {
			this.breakHardness = hardness;
			return this;
		}

		/**
		 * Creates the properties from the values set so far.
		 *
		 * @return the immutable properties
		 */
		public SiegeWeaponProperties build() {
			return new SiegeWeaponProperties(this.name, this.reloadTicks, this.fireTicks, this.launchTicks, this.minPitch, this.maxPitch,
					this.seatDistance, this.seatHeight, this.pitchPivotHeight, this.ammoSlotForward, this.ammoSlotUp, this.maxHealth, this.breakHardness);
		}
	}
}
