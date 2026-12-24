package dev.artorias.obsidia.siege.entity.projectile.base;

import dev.artorias.obsidia.siege.mixin.ExplosionAccessor;
import dev.artorias.obsidia.core.model.ShapedEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Heavy projectile that explodes on its first hit: the arrow physics of {@link SiegeProjectileEntity} (exact fast
 * velocity sync, entity hits) drawn with its own AzureLib model. On its first hit, an entity or a block, it explodes with the
 * power of TNT, leaving a crater of a configured number of TNT's blocks ({@link #getCraterBlocks()}), and vanishes; it is
 * never picked up. Subclasses give the gravity, the size ({@link #getTailOffset()}) and the crater size.
 */
public abstract class ExplosiveProjectileEntity extends SiegeProjectileEntity {
    /**
     * Power of the explosion on hit, the same as TNT's, so it deals the same damage to entities.
     */
    public static final float EXPLOSION_POWER = 4.0F;
    /**
     * Margin around an entity's hitbox within which vanilla arrows hit it, in blocks; the explosion after a direct hit
     * goes off where the projectile's path enters this enlarged hitbox.
     */
    public static final double ENTITY_HIT_MARGIN = 0.3;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the projectile
     * @param level level the projectile exists in
     */
    protected ExplosiveProjectileEntity(EntityType<? extends ExplosiveProjectileEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a projectile made from one item of the given ammo. Its damage is set by the weapon when launched.
     *
     * @param type  entity type of the projectile
     * @param level level the projectile is created in
     * @param ammo  ammo stack the projectile is made from; one item of it is copied
     */
    protected ExplosiveProjectileEntity(EntityType<? extends ExplosiveProjectileEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Returns the number of blocks the explosion breaks, read from the settings of the weapon that fires the
     * projectile. Called on the server only, once per explosion.
     *
     * @return number of blocks to break, at least 1; fewer are broken where TNT would break fewer
     */
    protected abstract int getCraterBlocks();

    /**
     * Deals the direct hit damage like an arrow, then explodes where the projectile meets the entity's hitbox, see
     * {@link #explode}. The point is found before the arrow logic runs, because it may bounce the projectile off and
     * change its velocity.
     *
     * @param result the entity that was hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Vec3 from = position();
        Vec3 impact = ShapedEntities.hitBox(result.getEntity()).inflate(ENTITY_HIT_MARGIN)
                .clip(from, from.add(getDeltaMovement()))
                .orElse(from);

        super.onHitEntity(result);
        explode(impact);
    }

    /**
     * Explodes instead of sticking into the block, with the centre where the projectile touches the block: the hit
     * point pulled back along the flight by {@link #getTailOffset()}, see {@link #explode}. A client stops the
     * projectile at the hit like a vanilla arrow, so it does not fly on into the block until the server removes it.
     *
     * @param result the block that was hit
     */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide) {
            super.onHitBlock(result);
            return;
        }

        Vec3 back = getDeltaMovement().normalize().scale(getTailOffset());

        explode(result.getLocation().subtract(back));
    }

    /**
     * Explodes at the impact point with {@link #EXPLOSION_POWER}, breaking blocks like TNT (a smaller crater, see
     * {@link #limitBlocksToBlow}), and removes the projectile. Vanilla arrows handle a hit before moving, so the
     * projectile's own position is still the one of the previous tick, up to a whole tick of flight short of the
     * target; an explosion there would go off in the air, too far away to break the blocks.
     * Runs on the server only; clients get the explosion and the removal from it. The projectile is the explosion's
     * source, so the explosion does not push it and its damage is credited to whoever fired it.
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
     * Keeps only the {@link #getCraterBlocks()} blocks of the explosion closest to its centre and drops the rest; where
     * TNT would break no more, the projectile breaks exactly what TNT would. Vanilla also lists the air the rays pass
     * through (and skips it when destroying), so the air is dropped first and only real blocks are counted. Vanilla has already picked the blocks
     * exactly as for TNT (same power, blast resistance and protected blocks), so the projectile destroys the same kinds
     * of blocks as TNT, in a smaller crater of the same shape. Blocks whoever fired the projectile may not break
     * ({@link #mayBreak}) are dropped before counting. Damage and knockback to entities are untouched.
     * Called by {@code ExplosionMixin} when the explosion of this projectile has computed its blocks.
     *
     * @param explosion the explosion caused by this projectile
     */
    public void limitBlocksToBlow(Explosion explosion) {
        List<BlockPos> toBlow = explosion.getToBlow();
        Entity owner = getOwner();

        if (owner instanceof Player)
            toBlow.removeIf(pos -> !mayBreak(owner, pos));

        int keep = getCraterBlocks();

        if (keep >= toBlow.size())
            return;

        toBlow.removeIf(pos -> level().getBlockState(pos).isAir());

        if (keep >= toBlow.size())
            return;

        Vec3 center = explosionCenter(explosion);

        toBlow.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(center)));
        toBlow.subList(keep, toBlow.size()).clear();
    }

    /**
     * Returns the centre of an explosion, which this version keeps private.
     *
     * @param explosion the explosion
     * @return its centre
     */
    public static Vec3 explosionCenter(Explosion explosion) {
        ExplosionAccessor accessor = (ExplosionAccessor) explosion;

        return new Vec3(accessor.obsidia$getX(), accessor.obsidia$getY(), accessor.obsidia$getZ());
    }
}
