package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.mixin.AbstractArrowAccessor;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;

/**
 * Projectile fired by a ballista, made from one arrow of any vanilla kind. The arrow is returned on pickup,
 * a tipped arrow applies its potion effects on hit and a spectral arrow makes the target glow.
 * It falls 4 times slower than an arrow ({@link #GRAVITY}).
 */
public class BallistaBoltEntity extends SiegeProjectileEntity {
    /**
     * Gravity of the bolt, in blocks per tick squared, 4 times weaker than an arrow's: with
     * {@link dev.artorias.obsidia.siege.entity.siege.BallistaEntity#BOLT_SPEED} a bolt sinks about 1 block below the
     * crosshair at 64 blocks and 5 at 128, and the ballista reaches about 415 blocks at its highest elevation.
     */
    public static final double GRAVITY = 0.0125;
    /**
     * Distance from the origin back to the tail of the vanilla arrow model, in blocks.
     */
    public static final double TAIL_OFFSET = 0.675;
    /**
     * Duration of the glowing effect applied by a spectral bolt, in ticks.
     */
    public static final int SPECTRAL_GLOW_TICKS = 200;
    /**
     * How often a tipped bolt stuck in a block spawns its potion particles, in ticks, like a vanilla tipped arrow.
     */
    public static final int STUCK_PARTICLE_INTERVAL = 5;
    /**
     * Number of potion particles a tipped bolt spawns at a time, like a vanilla tipped arrow.
     */
    public static final int POTION_PARTICLES = 2;
    /**
     * How long a bolt lies in a block before it disappears, in ticks: 30 seconds, half of a vanilla arrow's minute, so
     * the bolts of a bombardment do not pile up in the entity sections every search walks through.
     */
    public static final int GROUND_LIFETIME_TICKS = 600;

    private static final double POTION_PARTICLE_SPREAD = 0.5;
    private static final int POTION_DURATION_DIVISOR = 8;
    private static final int NO_POTION_COLOR = -1;
    private static final double COLOR_CHANNEL_MAX = 255.0;
    private static final EntityDataAccessor<ItemStack> DATA_AMMO =
            SynchedEntityData.defineId(BallistaBoltEntity.class, EntityDataSerializers.ITEM_STACK);

    private int potionColor = NO_POTION_COLOR;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the bolt
     * @param level level the bolt exists in
     */
    public BallistaBoltEntity(EntityType<? extends BallistaBoltEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a bolt made from one item of the given ammo, which is also its pickup item and is synced to clients.
     *
     * @param type  entity type of the bolt
     * @param level level the bolt is created in
     * @param ammo  ammo stack the bolt is made from; one item of it is copied
     */
    public BallistaBoltEntity(EntityType<? extends BallistaBoltEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
        this.entityData.set(DATA_AMMO, ammo.copyWithCount(1));
    }

    /**
     * Adds the ammo item to the synced data, so the client knows which arrow to draw.
     */
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_AMMO, ItemStack.EMPTY);
    }

    /**
     * Returns the ammo item of this bolt.
     *
     * @return the item this bolt was made from, synced to the client
     */
    public ItemStack getAmmo() {
        return this.entityData.get(DATA_AMMO);
    }

    /**
     * Restores the synced ammo from the pickup item saved by the arrow, in addition to the data of
     * {@link SiegeProjectileEntity#readAdditionalSaveData}.
     *
     * @param tag saved entity data
     */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_AMMO, getPickupItemStackOrigin().copy());
    }

    /**
     * Prepares the potion particle color on the client when the synced ammo arrives, so a flying bolt does not read the
     * potion of its ammo every tick.
     *
     * @param key synced data entry that changed
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        if (DATA_AMMO.equals(key) && level().isClientSide)
            updatePotionColor();
    }

    /**
     * Takes the particle color of a tipped bolt from its ammo, or clears it for ammo without effects.
     */
    private void updatePotionColor() {
        ItemStack ammo = getAmmo();

        this.potionColor = PotionUtils.getMobEffects(ammo).isEmpty() ? NO_POTION_COLOR : PotionUtils.getColor(ammo);
    }

    /**
     * Spawns potion-colored particles on the client while a tipped bolt flies, like a vanilla tipped arrow, using the
     * particle color taken when the ammo arrived ({@link #updatePotionColor()}).
     */
    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide || this.potionColor == NO_POTION_COLOR || this.inGround && this.inGroundTime % STUCK_PARTICLE_INTERVAL != 0)
            return;

        double red = (this.potionColor >> 16 & 0xFF) / COLOR_CHANNEL_MAX;
        double green = (this.potionColor >> 8 & 0xFF) / COLOR_CHANNEL_MAX;
        double blue = (this.potionColor & 0xFF) / COLOR_CHANNEL_MAX;

        for (int i = 0; i < POTION_PARTICLES; i++) {
            level().addParticle(ParticleTypes.ENTITY_EFFECT, getRandomX(POTION_PARTICLE_SPREAD), getRandomY(),
                    getRandomZ(POTION_PARTICLE_SPREAD), red, green, blue);
        }
    }

    /**
     * Counts the time the bolt lies in a block like a vanilla arrow (the same counter, saved and reset by vanilla) and
     * removes it after {@link #GROUND_LIFETIME_TICKS} instead of a vanilla arrow's minute. Runs on the server only.
     */
    @Override
    protected void tickDespawn() {
        super.tickDespawn();

        if (((AbstractArrowAccessor) this).obsidia$getLife() >= GROUND_LIFETIME_TICKS)
            discard();
    }

    /**
     * Applies the effects of the ammo after a hit: potion effects of a tipped arrow (base potion at 1/8 duration,
     * like vanilla arrows, custom effects as is) and glowing from a spectral arrow.
     *
     * @param target living entity that was hit
     */
    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);

        Entity source = getEffectSource();
        ItemStack ammo = getAmmo();

        for (MobEffectInstance effect : PotionUtils.getPotion(ammo).getEffects()) {
            target.addEffect(new MobEffectInstance(effect.getEffect(), Math.max(effect.mapDuration(duration -> duration / POTION_DURATION_DIVISOR), 1),
                    effect.getAmplifier(), effect.isAmbient(), effect.isVisible()), source);
        }

        for (MobEffectInstance effect : PotionUtils.getCustomEffects(ammo)) {
            target.addEffect(effect, source);
        }

        if (getAmmo().is(Items.SPECTRAL_ARROW))
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, SPECTRAL_GLOW_TICKS, 0), source);
    }

    /**
     * Falls with {@link #GRAVITY}.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * A bolt stuck in the ground can be picked up like the arrow it was made from.
     *
     * @return always {@code true}
     */
    @Override
    protected boolean canBePickedUp() {
        return true;
    }

    /**
     * A bolt is an arrow and stays stuck in the living entity it hits, as vanilla arrows do.
     *
     * @return always {@code true}
     */
    @Override
    protected boolean leavesStuckArrow() {
        return true;
    }

    /**
     * A vanilla arrow fired from the ballista deals exactly its base damage like every siege projectile, but shields
     * block it like a vanilla arrow.
     *
     * @return false
     */
    @Override
    public boolean isModAmmo() {
        return false;
    }

    /**
     * The arrow model spans from 0.675 blocks behind its origin to 0.225 in front of it.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * Fallback pickup item when the bolt was created without ammo.
     *
     * @return a single vanilla arrow
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}
