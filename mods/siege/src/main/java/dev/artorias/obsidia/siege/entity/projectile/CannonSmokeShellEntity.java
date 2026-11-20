package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.siege.config.CannonConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.CannonSmokeCloudEntity;
import dev.artorias.obsidia.siege.registry.ModEntities;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Smoke shell fired by the cannon: a hollow iron ball full of a smoke mix with a burning fuse, flying like a cannon ball
 * and trailing a thin smoke. On its first hit it bursts into a {@link CannonSmokeCloudEntity} of the radius
 * {@link dev.artorias.obsidia.siege.config.CannonConfig#smokeRadius} around the impact; an entity it hits first takes
 * the arrow damage it was fired with. It is never picked up and leaves no arrow stuck in the entity it hits.
 */
public class CannonSmokeShellEntity extends SiegeProjectileEntity implements GeoEntity {
    /**
     * Gravity of the shell: the same as a cannon ball's, so the cannon aims both alike.
     */
    public static final double GRAVITY = CannonBallEntity.GRAVITY;
    /**
     * Distance from the origin, the centre of the shell, back to its surface, in blocks (the ball is 4 pixels across;
     * the fuse stands on its top).
     */
    public static final double TAIL_OFFSET = 2.0 / 16.0;

    private static final double SURFACE_GAP = 0.01;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the shell
     * @param level level the shell exists in
     */
    public CannonSmokeShellEntity(EntityType<? extends CannonSmokeShellEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a shell made from one item of the given ammo.
     *
     * @param type  entity type of the shell
     * @param level level the shell is created in
     * @param ammo  ammo stack the shell is made from; one item of it is copied
     */
    public CannonSmokeShellEntity(EntityType<? extends CannonSmokeShellEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Falls as fast as a cannon ball.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * The shell's back lies its radius, {@link #TAIL_OFFSET}, behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * Moves the shell like an arrow; in flight each client adds a puff of smoke behind it every tick by itself.
     */
    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide && !isRemoved() && !this.inGround) {
            Vec3 tail = position().subtract(getDeltaMovement().normalize().scale(TAIL_OFFSET));

            level().addParticle(ParticleTypes.SMOKE, tail.x, tail.y, tail.z, 0.0, 0.0, 0.0);
        }
    }

    /**
     * Deals the arrow damage to the entity, then bursts where the path enters the entity's hitbox ({@link #burst}). The
     * point is found before the arrow logic runs, because it may bounce the shell off and change its velocity. Vanilla
     * counts a hit living entity's stuck arrows up; a shell leaves none, so the count is set back.
     *
     * @param result the entity that was hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        int arrows = target instanceof LivingEntity living ? living.getArrowCount() : 0;
        Vec3 from = position();
        Vec3 impact = target.getBoundingBox().clip(from, from.add(getDeltaMovement())).orElse(from);

        super.onHitEntity(result);

        if (level().isClientSide)
            return;

        if (target instanceof LivingEntity living && living.getArrowCount() != arrows)
            living.setArrowCount(arrows);

        burst(impact);
    }

    /**
     * Bursts just in front of the hit face ({@link #burst}). A client stops the shell at the hit like a vanilla arrow,
     * so it does not fly on into the block until the server removes it.
     *
     * @param result the block that was hit
     */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide) {
            super.onHitBlock(result);
            return;
        }

        Direction face = result.getDirection();

        burst(result.getLocation().add(face.getStepX() * SURFACE_GAP, face.getStepY() * SURFACE_GAP, face.getStepZ() * SURFACE_GAP));
    }

    /**
     * Leaves a smoke cloud centred on the given point with the radius and duration from the settings, then removes the shell. The
     * cloud plays the burst on every client itself, so no event is sent. Runs on the server only.
     *
     * @param center centre of the cloud
     */
    private void burst(Vec3 center) {
        CannonConfig config = SiegeConfig.get().cannon;

        level().addFreshEntity(new CannonSmokeCloudEntity(ModEntities.CANNON_SMOKE_CLOUD, level(), center, config.smokeRadius,
                config.smokeSeconds * SharedConstants.TICKS_PER_SECOND));
        discard();
    }

    /**
     * Fallback item of the shell; it is never picked up.
     *
     * @return a single smoke shell item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CANNON_SMOKE_SHELL);
    }

    /**
     * The shell has no animations.
     *
     * @param controllers registrar of animation controllers, left empty
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    /**
     * Returns the GeckoLib animation cache.
     *
     * @return the GeckoLib animation cache of this shell
     */
    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
