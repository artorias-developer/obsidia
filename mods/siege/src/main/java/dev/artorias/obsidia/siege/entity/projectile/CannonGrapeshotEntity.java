package dev.artorias.obsidia.siege.entity.projectile;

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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Grapeshot pellet: one of the {@link dev.artorias.obsidia.siege.entity.siege.CannonEntity#GRAPESHOT_PELLETS} small
 * iron balls a grapeshot charge scatters into at the muzzle, with arrow physics, falling like a cannon ball and drawn
 * with its own GeckoLib model. On its first hit it vanishes: an entity takes the arrow damage the pellet was fired
 * with, even when other pellets of the same shot hit it in the same moment; a block only stops it, with a knock each
 * client plays itself. It never lies around: it vanishes after {@link #MAX_AGE} ticks of flight, is never picked up
 * and leaves no arrow stuck in the entity it hits.
 */
public class CannonGrapeshotEntity extends SiegeProjectileEntity implements GeoEntity {
    /**
     * Gravity of the pellet: the cannon ball's, so the shot is aimed the same way.
     */
    public static final double GRAVITY = CannonBallEntity.GRAVITY;
    /**
     * Distance from the origin, the centre of the pellet, back to its surface, in blocks (the model is 2 pixels
     * across).
     */
    public static final double TAIL_OFFSET = 1.0 / 16.0;
    /**
     * Ticks of flight after which a pellet that hit nothing vanishes on the server.
     */
    public static final int MAX_AGE = 40;

    private static final float HIT_SOUND_VOLUME = 0.5F;
    private static final float HIT_SOUND_PITCH = 1.6F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the pellet
     * @param level level the pellet exists in
     */
    public CannonGrapeshotEntity(EntityType<? extends CannonGrapeshotEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a pellet made from one item of the given ammo. Its damage is set by the cannon when launched.
     *
     * @param type  entity type of the pellet
     * @param level level the pellet is created in
     * @param ammo  ammo stack the pellet is made from; one item of it is copied
     */
    public CannonGrapeshotEntity(EntityType<? extends CannonGrapeshotEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Falls like a cannon ball.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * The pellet's back lies its radius behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * Ticks like any siege projectile; on the server removes a pellet that has flown {@link #MAX_AGE} ticks.
     */
    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide && this.tickCount >= MAX_AGE)
            discard();
    }

    /**
     * An iron pellet knocks on what it hits.
     *
     * @return the chain hit sound
     */
    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.CHAIN_HIT;
    }

    /**
     * Deals the arrow damage to the entity, then vanishes. The pellets of one shot reach a target together, so its
     * damage cooldown is cleared first and every pellet counts. Vanilla counts a hit living entity's stuck arrows up; a
     * pellet leaves none, so the count is set back.
     *
     * @param result the entity that was hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        int arrows = target instanceof LivingEntity living ? living.getArrowCount() : 0;

        if (!level().isClientSide)
            target.invulnerableTime = 0;

        super.onHitEntity(result);

        if (level().isClientSide)
            return;

        if (target instanceof LivingEntity living && living.getArrowCount() != arrows)
            living.setArrowCount(arrows);

        discard();
    }

    /**
     * Vanishes on the server. A client stops the pellet at the hit like a vanilla arrow, so it does not fly on into the
     * block until the server removes it, and plays the knock itself, so the server sends no sound for every pellet.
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
     * Fallback item of the pellet; it is never picked up.
     *
     * @return a single grapeshot item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CANNON_GRAPESHOT);
    }

    /**
     * The pellet has no animations.
     *
     * @param controllers registrar of animation controllers, left empty
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    /**
     * Returns the GeckoLib animation cache.
     *
     * @return the GeckoLib animation cache of this pellet
     */
    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
