package dev.artorias.obsidia.entity.projectile;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;

public class BallistaBoltEntity extends AbstractArrow implements SiegeProjectile {
	public static final double ARROW_GRAVITY = 0.05;
	public static final double GRAVITY = ARROW_GRAVITY / 3.0;
	public static final double TAIL_OFFSET = 0.675;
	public static final int SPECTRAL_GLOW_TICKS = 200;

	private static final EntityDataAccessor<ItemStack> DATA_AMMO =
			SynchedEntityData.defineId(BallistaBoltEntity.class, EntityDataSerializers.ITEM_STACK);

	/**
	 * Constructor used by the entity type (client spawn packets, loading from disk).
	 */
	public BallistaBoltEntity(EntityType<? extends BallistaBoltEntity> type, Level level) {
		super(type, level);
	}

	/**
	 * Projectile fired by a ballista, made from one arrow of any vanilla kind. The arrow is returned on pickup,
	 * a tipped arrow applies its potion effects on hit and a spectral arrow makes the target glow.
	 * It falls 3 times slower than an arrow ({@link #GRAVITY}); the ballista sets its base damage when launching it,
	 * and like any arrow the final damage scales with the current speed.
	 */
	public BallistaBoltEntity(EntityType<? extends BallistaBoltEntity> type, Level level, ItemStack ammo) {
		super(type, 0, 0, 0, level, ammo.copyWithCount(1), null);
		this.entityData.set(DATA_AMMO, ammo.copyWithCount(1));
	}

	/**
	 * Adds the ammo item to the synced data, so the client knows which arrow to draw.
	 */
	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_AMMO, ItemStack.EMPTY);
	}

	/**
	 * @return the item this bolt was made from, synced to the client
	 */
	public ItemStack getAmmo() {
		return this.entityData.get(DATA_AMMO);
	}

	/**
	 * Restores the synced ammo from the pickup item saved by {@link AbstractArrow}.
	 */
	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.entityData.set(DATA_AMMO, getPickupItemStackOrigin().copy());
	}

	/**
	 * @return the potion carried by a tipped arrow, or empty contents for other arrows
	 */
	public PotionContents getPotionContents() {
		return getAmmo().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
	}

	/**
	 * Spawns potion-colored particles on the client while a tipped bolt flies, like a vanilla tipped arrow.
	 */
	@Override
	public void tick() {
		super.tick();

		if (!level().isClientSide || this.inGround && this.inGroundTime % 5 != 0)
			return;

		PotionContents potion = getPotionContents();

		if (!potion.hasEffects())
			return;

		int color = potion.getColor();

		for (int i = 0; i < 2; i++) {
			level().addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, color),
					getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0.0, 0.0, 0.0);
		}
	}

	/**
	 * Applies the effects of the ammo after a hit: potion effects of a tipped arrow (base potion at 1/8 duration,
	 * like vanilla arrows, custom effects as is) and glowing from a spectral arrow.
	 */
	@Override
	protected void doPostHurtEffects(LivingEntity target) {
		super.doPostHurtEffects(target);

		Entity source = getEffectSource();
		PotionContents potion = getPotionContents();

		potion.potion().ifPresent(holder -> {
			for (MobEffectInstance effect : holder.value().getEffects()) {
				target.addEffect(new MobEffectInstance(effect.getEffect(), Math.max(effect.mapDuration(duration -> duration / 8), 1),
						effect.getAmplifier(), effect.isAmbient(), effect.isVisible()), source);
			}
		});

		for (MobEffectInstance effect : potion.customEffects()) {
			target.addEffect(effect, source);
		}

		if (getAmmo().is(Items.SPECTRAL_ARROW))
			target.addEffect(new MobEffectInstance(MobEffects.GLOWING, SPECTRAL_GLOW_TICKS, 0), source);
	}

	/**
	 * Falls 3 times slower than an arrow.
	 */
	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	/**
	 * The arrow model spans from 0.675 blocks behind its origin to 0.225 in front of it.
	 */
	@Override
	public double getTailOffset() {
		return TAIL_OFFSET;
	}

	/**
	 * Never hits the weapon it was fired from or anything riding it.
	 */
	@Override
	protected boolean canHitEntity(Entity target) {
		Entity owner = getOwner();

		if (owner != null && (target == owner.getVehicle() || owner.isPassengerOfSameVehicle(target)))
			return false;

		return super.canHitEntity(target);
	}

	/**
	 * Fallback pickup item when the bolt was created without ammo.
	 */
	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(Items.ARROW);
	}
}
