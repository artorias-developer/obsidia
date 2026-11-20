package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.registry.ModItems;
import dev.artorias.obsidia.siege.registry.ModMobEffects;
import dev.artorias.obsidia.siege.registry.ModTags;
import net.minecraft.SharedConstants;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Bola fired by the ballista: three small iron weights on ropes tied together. It lies folded on the ballista; at
 * launch it unfolds while it starts spinning ({@link #FIRE_ANIMATION}), then spins on ({@link #SPIN_ANIMATION}), both
 * GeckoLib animations from Blockbench. It flies like a ballista bolt, so the ballista aims it alike.
 * <p>
 * A hit on anything carrying a living rider (a mount, a boat, a siege weapon) goes to the first living rider instead,
 * so the vehicle takes nothing and never deflects the bola; a rider hit directly is treated the same. The bola only
 * hurts what it can tie, only humanoids of the {@link ModTags#ENTANGLEABLE} tag: a rider ({@link #canWrap}), anything
 * else if it stands on the ground ({@link #canEntangle}). That entity takes the bola's damage and gets {@link ModMobEffects#ENTANGLED} for
 * {@link dev.artorias.obsidia.siege.config.BallistaConfig#entangleSeconds} (a rider is thrown off first); the bola
 * stays on its legs. One bola never ties more than one entity. Anything it cannot tie, and any block, takes no damage:
 * the bola falls to the ground as an item, also when it was fired from creative mode. It leaves no arrow stuck
 * in the entity it hits.
 */
public class BallistaBolaEntity extends SiegeProjectileEntity implements GeoEntity {
    /**
     * Gravity of the bola: the same as a ballista bolt's, so the ballista aims both alike.
     */
    public static final double GRAVITY = BallistaBoltEntity.GRAVITY;
    /**
     * Distance from the origin, the knot of the ropes, back to the back of the rear weight, in blocks.
     */
    public static final double TAIL_OFFSET = 4.75 / 16.0;
    /**
     * Name of the animation played once at launch: the ropes unfold while the bola starts spinning.
     */
    public static final String FIRE_ANIMATION = "animation.ballista_bola.fire";
    /**
     * Name of the looped animation after {@link #FIRE_ANIMATION}: the bola spins with its ropes spread.
     */
    public static final String SPIN_ANIMATION = "animation.ballista_bola.spin";

    private static final RawAnimation FLIGHT = RawAnimation.begin().thenPlay(FIRE_ANIMATION).thenLoop(SPIN_ANIMATION);

    private static final float HIT_SOUND_VOLUME = 1.0F;
    private static final float HIT_SOUND_PITCH = 0.8F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private LivingEntity riderToBind;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the bola
     * @param level level the bola exists in
     */
    public BallistaBolaEntity(EntityType<? extends BallistaBolaEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a bola made from one item of the given ammo. Its damage is set by the ballista when launched.
     *
     * @param type  entity type of the bola
     * @param level level the bola is created in
     * @param ammo  ammo stack the bola is made from; one item of it is copied
     */
    public BallistaBolaEntity(EntityType<? extends BallistaBolaEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Tells whether the bola can tie an entity standing on the ground: it must be one the ropes fit ({@link #canWrap})
     * and stand on the ground.
     *
     * @param target the living entity that was hit
     * @return whether the target gets entangled
     */
    public static boolean canEntangle(LivingEntity target) {
        return canWrap(target) && target.onGround();
    }

    /**
     * Tells whether the ropes fit an entity at all: only humanoids in the {@link ModTags#ENTANGLEABLE} tag. The only
     * condition for a rider, who is never on the ground.
     *
     * @param target the living entity
     * @return whether the ropes fit it
     */
    public static boolean canWrap(LivingEntity target) {
        return target.getType().is(ModTags.ENTANGLEABLE);
    }

    /**
     * Falls as fast as a ballista bolt.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * The back of the rear weight lies {@link #TAIL_OFFSET} behind the knot.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * Iron weights clank on a hit.
     *
     * @return {@link SoundEvents#CHAIN_HIT}
     */
    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.CHAIN_HIT;
    }

    /**
     * After the damage throws a rider off ({@link #riderToBind}) and entangles the entity that was hit; only entities
     * that can be tied get this far ({@link #onHitEntity}).
     *
     * @param target living entity that was hit
     */
    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);

        if (target == this.riderToBind)
            target.stopRiding();

        int duration = SiegeConfig.get().ballista.entangleSeconds * SharedConstants.TICKS_PER_SECOND;

        target.addEffect(new MobEffectInstance(ModMobEffects.ENTANGLED, duration, 0, false, false, true), getEffectSource());
    }

    /**
     * Returns the rider a hit on an entity goes to: the entity itself if it is a living rider, otherwise the first
     * living entity riding it.
     *
     * @param hit the hit entity
     * @return the rider to bind, or null if there is none
     */
    @Nullable
    private static LivingEntity riderOf(Entity hit) {
        if (hit instanceof LivingEntity living && hit.isPassenger())
            return living;

        for (Entity passenger : hit.getPassengers()) {
            if (passenger instanceof LivingEntity living)
                return living;
        }

        return null;
    }

    /**
     * On the server picks the entity the bola ties: the first living rider ({@link #riderOf}) if there is one, otherwise
     * the hit entity. If it cannot be tied (a rider the ropes do not fit, {@link #canWrap}; anything else that cannot be
     * entangled, {@link #canEntangle}; a vehicle or other entity that is not living), nothing is hurt: the bola plays its
     * hit sound and falls to the ground as an item ({@link #dropAsItem}). Otherwise that entity is hit like by an arrow
     * (the vehicle under a rider takes nothing), and {@link #doPostHurtEffects} ties it. Vanilla counts a hit living
     * entity's stuck arrows up; a bola leaves none, so the count is set back. A client runs the vanilla hit, the server
     * decides.
     *
     * @param result the entity that was hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide) {
            super.onHitEntity(result);
            return;
        }

        Entity hit = result.getEntity();
        LivingEntity rider = riderOf(hit);
        LivingEntity target = rider != null ? rider : hit instanceof LivingEntity living ? living : null;

        if (target == null || (rider != null ? !canWrap(rider) : !canEntangle(target))) {
            playSound(getDefaultHitGroundSoundEvent(), HIT_SOUND_VOLUME, HIT_SOUND_PITCH);
            dropAsItem();
            discard();
            return;
        }

        int arrows = target.getArrowCount();

        this.riderToBind = rider;
        super.onHitEntity(target == hit ? result : new EntityHitResult(target, result.getLocation()));

        if (target.getArrowCount() != arrows)
            target.setArrowCount(arrows);
    }

    /**
     * A bola does not stick in blocks: the server drops it as an item ({@link #dropAsItem}) and removes it. A client
     * stops it at the hit like a vanilla arrow, so it does not fly on into the block until the server removes it, and
     * plays the hit sound itself.
     *
     * @param result the block that was hit
     */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide) {
            super.onHitBlock(result);
            level().playLocalSound(getX(), getY(), getZ(), getDefaultHitGroundSoundEvent(), SoundSource.NEUTRAL, HIT_SOUND_VOLUME,
                    HIT_SOUND_PITCH, false);
            return;
        }

        dropAsItem();
        discard();
    }

    /**
     * Drops the bola item where the bola is, unless picking it up is not allowed at all; a bola fired from creative mode
     * drops too, like a vanilla arrow from creative mode stays to be picked up.
     */
    private void dropAsItem() {
        if (this.pickup != Pickup.DISALLOWED)
            spawnAtLocation(getPickupItem());
    }

    /**
     * Fallback pickup item when the bola was created without ammo.
     *
     * @return a single bola item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.BALLISTA_BOLA);
    }

    /**
     * Plays {@link #FIRE_ANIMATION} once and then loops {@link #SPIN_ANIMATION} on a bola that has ticked, so from its
     * launch on; the bola drawn on a loaded ballista never ticks and stays folded in the rest pose of the model.
     *
     * @param controllers registrar of animation controllers
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "flight", 0,
                state -> this.tickCount > 0 ? state.setAndContinue(FLIGHT) : PlayState.STOP));
    }

    /**
     * Returns the GeckoLib animation cache.
     *
     * @return the GeckoLib animation cache of this bola
     */
    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
