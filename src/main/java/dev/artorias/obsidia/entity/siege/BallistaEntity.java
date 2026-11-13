package dev.artorias.obsidia.entity.siege;

import dev.artorias.obsidia.entity.projectile.BallistaArrowEntity;
import dev.artorias.obsidia.entity.projectile.BallistaBoltEntity;
import dev.artorias.obsidia.registry.ModEntities;
import dev.artorias.obsidia.registry.ModItems;
import dev.artorias.obsidia.registry.ModTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ballista: 60 health (three rows of hearts), loads anything in the {@code obsidia:ballista_ammo} item tag
 * (all vanilla arrows and the ballista arrow), reloads for 5 seconds and fires a {@link BallistaBoltEntity}.
 */
public class BallistaEntity extends SiegeWeaponEntity {
	/**
	 * Tuning of the ballista.
	 */
	public static final SiegeWeaponProperties PROPERTIES = SiegeWeaponProperties.builder("ballista")
			.reloadSeconds(5)
			.fireSeconds(0.05F)
			.launchSeconds(0.05F)
			.pitch(-30, 20)
			.seat(1.3, 0.4)
			.ammoSlotPixels(14.4, 8, 1.1)
			.maxHealth(60)
			.build();

	/**
	 * Launch speed of the projectile, in blocks per tick.
	 */
	public static final float BOLT_SPEED = 6.0F;
	/**
	 * Random spread of the projectile direction, same scale as vanilla bows; none, the bolt flies exactly along the aim.
	 */
	public static final float BOLT_INACCURACY = 0.0F;
	/**
	 * Damage of an arrow from a fully drawn bow, the reference for ballista damage.
	 */
	public static final double BOW_ARROW_DAMAGE = 6.0;
	/**
	 * Damage of a vanilla arrow fired by the ballista, relative to {@link #BOW_ARROW_DAMAGE}.
	 */
	public static final double ARROW_DAMAGE_MULTIPLIER = 3.0;
	/**
	 * Damage of a ballista arrow, relative to {@link #BOW_ARROW_DAMAGE}.
	 */
	public static final double BALLISTA_ARROW_DAMAGE_MULTIPLIER = 6.0;

	/**
	 * Creates a ballista with {@link #PROPERTIES}. The bolt leaves on the first tick of the fire animation, when the
	 * string snaps forward; the fire animation itself is one tick long (0.0417 s).
	 *
	 * @param type  entity type of the ballista
	 * @param level level the ballista exists in
	 */
	public BallistaEntity(EntityType<? extends BallistaEntity> type, Level level) {
		super(type, level, PROPERTIES);
	}

	/**
	 * Returns the item that places a ballista.
	 *
	 * @return the ballista item
	 */
	@Override
	protected Item getItem() {
		return ModItems.BALLISTA;
	}

	/**
	 * Accepts items from the {@code obsidia:ballista_ammo} tag.
	 *
	 * @param stack stack to check
	 * @return whether the stack is not empty and is in the tag
	 */
	@Override
	public boolean isAmmo(ItemStack stack) {
		return !stack.isEmpty() && stack.is(ModTags.BALLISTA_AMMO);
	}

	/**
	 * The ballista arrow becomes a {@link BallistaArrowEntity} with its own model; vanilla arrows become a
	 * {@link BallistaBoltEntity} carrying the arrow item (tipped and spectral effects included).
	 *
	 * @param ammo ammo item the projectile is made from
	 * @return a new, not yet positioned or spawned projectile
	 */
	@Override
	public BallistaBoltEntity createProjectile(ItemStack ammo) {
		if (ammo.is(ModItems.BALLISTA_ARROW))
			return new BallistaArrowEntity(ModEntities.BALLISTA_ARROW, level(), ammo);

		return new BallistaBoltEntity(ModEntities.BALLISTA_BOLT, level(), ammo);
	}

	/**
	 * Base damage for the launched projectile. Damage is relative to an arrow from a fully drawn bow
	 * ({@link #BOW_ARROW_DAMAGE}): a vanilla arrow fired by the ballista hits {@link #ARROW_DAMAGE_MULTIPLIER} times
	 * harder (18), the ballista arrow {@link #BALLISTA_ARROW_DAMAGE_MULTIPLIER} times (36). Arrows multiply their base
	 * damage by their speed, so it is divided by {@link #BOLT_SPEED} here.
	 *
	 * @param ammo ammo item being launched
	 * @return base damage to set on the projectile
	 */
	public static double baseDamageFor(ItemStack ammo) {
		double multiplier = ammo.is(ModItems.BALLISTA_ARROW) ? BALLISTA_ARROW_DAMAGE_MULTIPLIER : ARROW_DAMAGE_MULTIPLIER;

		return multiplier * BOW_ARROW_DAMAGE / BOLT_SPEED;
	}

	/**
	 * Launches the bolt with its tail at the given launch position. The bolt can be picked up again as its ammo item,
	 * by anyone if fired by a survival player and only by creative players otherwise.
	 *
	 * @param gunner    the player who fired, may be null if they left the world meanwhile
	 * @param ammo      the loaded ammo item
	 * @param tail      world position of the projectile's tail at launch
	 * @param direction normalized aim direction
	 */
	@Override
	protected void launch(@Nullable Player gunner, ItemStack ammo, Vec3 tail, Vec3 direction) {
		BallistaBoltEntity bolt = createProjectile(ammo);
		Vec3 origin = tail.add(direction.scale(bolt.getTailOffset()));

		bolt.setPos(origin);
		bolt.setBaseDamage(baseDamageFor(ammo));
		bolt.setOwner(gunner);
		bolt.pickup = gunner == null || gunner.getAbilities().instabuild
				? AbstractArrow.Pickup.CREATIVE_ONLY
				: AbstractArrow.Pickup.ALLOWED;
		bolt.shoot(direction.x, direction.y, direction.z, BOLT_SPEED, BOLT_INACCURACY);
		level().addFreshEntity(bolt);
		level().playSound(null, origin.x, origin.y, origin.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.5F, 0.6F);
	}
}
