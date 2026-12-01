package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Small cannon ball of the multi-barrel cannon in flight, with arrow physics, falling like the cannon ball, so it is
 * aimed the same way, and drawn with its own AzureLib model. It never explodes and never breaks blocks: an entity it
 * hits takes the arrow damage it was fired with, a block only stops it, with a knock each client plays itself; either
 * way it vanishes on its first hit, is never picked up and leaves no arrow stuck in the entity it hits.
 */
public class MultiBarrelCannonBallEntity extends SiegeProjectileEntity {
    /**
     * Distance from the origin, the centre of the ball, back to its surface, in blocks (the model is 2 pixels across).
     */
    public static final double TAIL_OFFSET = 1.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * How far the bottom of the hitbox lies below the entity position, in blocks; the hitbox covers the whole ball,
     * whose centre lies on the entity position.
     */
    public static final double HITBOX_DROP = 1.0 / ModelUnits.PIXELS_PER_BLOCK;

    private static final float HIT_SOUND_VOLUME = 0.7F;
    private static final float HIT_SOUND_PITCH = 1.2F;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the ball
     * @param level level the ball exists in
     */
    public MultiBarrelCannonBallEntity(EntityType<? extends MultiBarrelCannonBallEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a small cannon ball made from one item of the given ammo. Its damage is set by the cannon when launched.
     *
     * @param type  entity type of the ball
     * @param level level the ball is created in
     * @param ammo  ammo stack the ball is made from; one item of it is copied
     */
    public MultiBarrelCannonBallEntity(EntityType<? extends MultiBarrelCannonBallEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Falls like the cannon ball.
     *
     * @return {@link CannonBallEntity#GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return CannonBallEntity.GRAVITY;
    }

    /**
     * The ball's back lies its radius behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * The hitbox is lowered so it covers the whole ball, whose centre lies on the entity position.
     *
     * @return {@link #HITBOX_DROP}, in blocks
     */
    @Override
    protected double getHitboxDrop() {
        return HITBOX_DROP;
    }

    /**
     * An iron ball knocks on what it hits.
     *
     * @return the chain hit sound
     */
    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.CHAIN_HIT;
    }

    /**
     * Deals the arrow damage to the entity, then vanishes. Vanilla counts a hit living entity's stuck arrows up; the
     * ball leaves none, so the count is set back.
     *
     * @param result the entity that was hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        int arrows = target instanceof LivingEntity living ? living.getArrowCount() : 0;

        super.onHitEntity(result);

        if (level().isClientSide)
            return;

        if (target instanceof LivingEntity living && living.getArrowCount() != arrows)
            living.setArrowCount(arrows);

        discard();
    }

    /**
     * Vanishes on the server without touching the block. A client stops the ball at the hit like a vanilla arrow, so
     * it does not fly on into the block until the server removes it, and plays the knock itself, so the server sends
     * no sound.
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

        discard();
    }

    /**
     * Fallback item of the ball; it is never picked up.
     *
     * @return a single small cannon ball item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.MULTI_BARREL_CANNON_BALL);
    }
}
