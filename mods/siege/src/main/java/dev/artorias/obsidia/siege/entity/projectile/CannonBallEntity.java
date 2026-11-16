package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;
import java.util.List;

/**
 * Cannon ball in flight: the arrow physics of {@link BallistaBoltEntity} (exact fast velocity sync, entity hits),
 * falling half as fast as an arrow and drawn with its own GeckoLib model. On its first hit, an entity or a block, it
 * explodes with the power of TNT, leaving a crater of a configured share of TNT's size, and vanishes.
 */
public class CannonBallEntity extends BallistaBoltEntity implements GeoEntity {
    /**
     * Gravity of the ball: half of an arrow's.
     */
    public static final double GRAVITY = ARROW_GRAVITY / 2.0;
    /**
     * Distance from the origin, the centre of the ball, back to its surface, in blocks (the model is 4 pixels across).
     */
    public static final double TAIL_OFFSET = 2.0 / 16.0;
    /**
     * Power of the explosion on hit, the same as TNT's, so it deals the same damage to entities.
     */
    public static final float EXPLOSION_POWER = 4.0F;
    /**
     * Margin around an entity's hitbox within which vanilla arrows hit it, in blocks; the explosion after a direct hit
     * goes off where the ball's path enters this enlarged hitbox.
     */
    public static final double ENTITY_HIT_MARGIN = 0.3;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the ball
     * @param level level the ball exists in
     */
    public CannonBallEntity(EntityType<? extends CannonBallEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a cannon ball made from one item of the given ammo. Its damage is set by the cannon when launched.
     *
     * @param type  entity type of the ball
     * @param level level the ball is created in
     * @param ammo  ammo stack the ball is made from; one item of it is copied
     */
    public CannonBallEntity(EntityType<? extends CannonBallEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Falls half as fast as an arrow.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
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
     * Deals the direct hit damage like an arrow, then explodes where the ball meets the entity's hitbox, see
     * {@link #explode}. The point is found before the arrow logic runs, because it may bounce the ball off and change
     * its velocity.
     *
     * @param result the entity that was hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Vec3 from = position();
        Vec3 impact = result.getEntity().getBoundingBox().inflate(ENTITY_HIT_MARGIN)
                .clip(from, from.add(getDeltaMovement()))
                .orElse(from);

        super.onHitEntity(result);
        explode(impact);
    }

    /**
     * Explodes instead of sticking into the block, with the centre where the ball touches the block, see {@link #explode}.
     *
     * @param result the block that was hit
     */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        Vec3 back = getDeltaMovement().normalize().scale(TAIL_OFFSET);

        explode(result.getLocation().subtract(back));
    }

    /**
     * Explodes at the impact point with {@link #EXPLOSION_POWER}, breaking blocks like TNT (a smaller crater, see
     * {@link #limitBlocksToBlow}), and removes the ball. Vanilla arrows handle a hit before moving, so the ball's own
     * position is still the one of the previous tick, up to a whole tick of flight short of the target; an explosion
     * there would go off in the air, too far away to break the blocks.
     * Runs on the server only; clients get the explosion and the removal from it. The ball is the explosion's source,
     * so the explosion does not push it and its damage is credited to whoever fired it.
     *
     * @param center centre of the explosion
     */
    private void explode(Vec3 center) {
        if (level().isClientSide)
            return;

        level().explode(this, center.x, center.y, center.z, EXPLOSION_POWER, Level.ExplosionInteraction.TNT);
        discard();
    }

    /**
     * Keeps only the blocks of the explosion closest to its centre and drops the rest, so the crater's size is
     * {@link dev.artorias.obsidia.siege.config.CannonConfig#craterSize} percent of TNT's. The crater's volume goes with the
     * cube of its size, so the cube of that share of the blocks is kept (an eighth for half the size), rounded up; at
     * 100 percent the ball breaks exactly what TNT would. Vanilla has already picked the blocks exactly as for
     * TNT (same power, blast resistance and protected blocks), so the ball destroys the same kinds of blocks as TNT, in
     * a smaller crater of the same shape. Damage and knockback to entities are untouched.
     * Called by {@code ExplosionMixin} when the explosion of this ball has computed its blocks.
     *
     * @param explosion the explosion caused by this ball
     */
    public void limitBlocksToBlow(Explosion explosion) {
        List<BlockPos> toBlow = explosion.getToBlow();
        double scale = SiegeConfig.get().cannon.craterSize / 100.0;
        int keep = (int) Math.ceil(toBlow.size() * scale * scale * scale);

        if (keep >= toBlow.size())
            return;

        Vec3 center = explosion.center();
        toBlow.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(center)));
        toBlow.subList(keep, toBlow.size()).clear();
    }

    /**
     * Fallback ammo item when the ball was created without ammo.
     *
     * @return a single cannon ball item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CANNON_BALL);
    }

    /**
     * The ball has no animations.
     *
     * @param controllers registrar of animation controllers, left empty
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    /**
     * Returns the GeckoLib animation cache.
     *
     * @return the GeckoLib animation cache of this ball
     */
    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
