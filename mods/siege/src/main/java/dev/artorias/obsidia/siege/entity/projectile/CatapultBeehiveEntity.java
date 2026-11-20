package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.HiveBees;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Predicate;

/**
 * Beehive thrown by the catapult: a woven straw skep full of bees with arrow physics, falling as fast as an arrow. On its
 * first hit it breaks and releases angry vanilla bees at the impact ({@link #releaseBees}); an entity hit directly first
 * takes the arrow damage. It is never picked up and leaves no arrow stuck in the entity it hits.
 */
public class CatapultBeehiveEntity extends SiegeProjectileEntity implements GeoEntity {
    /**
     * Gravity of the beehive: the same as an arrow's.
     */
    public static final double GRAVITY = ARROW_GRAVITY;
    /**
     * Distance from the origin, the centre of the beehive, back to its surface, in blocks (the model reaches 5 pixels
     * behind its centre).
     */
    public static final double TAIL_OFFSET = 5.0 / 16.0;
    /**
     * How far from the impact the bees look for the player they are angry at, in blocks.
     */
    public static final double ANGER_RANGE = 16.0;
    /**
     * Largest sideways offset of a released bee from the impact, in blocks.
     */
    public static final double BEE_SPREAD = 0.3;

    private static final Predicate<Entity> ANGER_TARGET = EntitySelector.LIVING_ENTITY_STILL_ALIVE.and(EntitySelector.NO_CREATIVE_OR_SPECTATOR);
    private static final byte BREAK_EVENT = 64;
    private static final int STRAW_PARTICLES = 16;
    private static final double PARTICLE_SPREAD = 0.3;
    private static final double SURFACE_GAP = 0.01;
    private static final float BREAK_SOUND_VOLUME = 1.5F;
    private static final float BREAK_SOUND_PITCH = 0.8F;
    private static final float BEES_SOUND_VOLUME = 1.5F;
    private static final float BEES_SOUND_PITCH = 1.0F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the beehive
     * @param level level the beehive exists in
     */
    public CatapultBeehiveEntity(EntityType<? extends CatapultBeehiveEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a beehive made from one item of the given ammo.
     *
     * @param type  entity type of the beehive
     * @param level level the beehive is created in
     * @param ammo  ammo stack the beehive is made from; one item of it is copied
     */
    public CatapultBeehiveEntity(EntityType<? extends CatapultBeehiveEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Falls as fast as an arrow.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * The beehive's back lies {@link #TAIL_OFFSET} behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * Deals the arrow damage to the entity, then breaks where the path entered its hitbox, so the bees start on the
     * entity ({@link #breakOpen}). The point is taken before the vanilla hit, which may turn the beehive back. The stuck
     * arrow count the vanilla hit raises is set back, since nothing stays stuck in the entity. A client stops the
     * beehive like a vanilla arrow, so it does not fly on until the server removes it.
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

        breakOpen(impact);
    }

    /**
     * Breaks against the hit face, so the bees start in front of it, touching it ({@link #breakOpen}). A client stops
     * the beehive at the hit like a vanilla arrow, so it does not fly on into the block until the server removes it.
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
        EntityType<?> bee = EntityType.BEE;
        double half = (face.getAxis() == Direction.Axis.Y ? bee.getHeight() : bee.getWidth()) / 2.0 + SURFACE_GAP;

        breakOpen(result.getLocation().add(face.getStepX() * half, face.getStepY() * half, face.getStepZ() * half));
    }

    /**
     * Releases the bees around the given point ({@link #releaseBees}), then removes the beehive. Clients play the
     * breaking themselves from one entity event ({@link #handleEntityEvent}). Runs on the server only.
     *
     * @param center point the bees' hitboxes are centred around
     */
    private void breakOpen(Vec3 center) {
        releaseBees(center);
        level().broadcastEntityEvent(this, BREAK_EVENT);
        discard();
    }

    /**
     * Releases {@link dev.artorias.obsidia.siege.config.CatapultConfig#beeCount} vanilla bees, their hitboxes centred
     * up to {@link #BEE_SPREAD} sideways from the given point, every one angry: at the nearest player within
     * {@link #ANGER_RANGE} who is alive and neither creative nor spectator (one player search for all bees), or with no
     * one to sting yet if there is none. They are marked with {@link HiveBees#TAG}, so until they sting they stay
     * angry and attack every player they see.
     *
     * @param center point the bees' hitboxes are centred around
     */
    private void releaseBees(Vec3 center) {
        Player target = level().getNearestPlayer(center.x, center.y, center.z, ANGER_RANGE, ANGER_TARGET);
        int count = SiegeConfig.get().catapult.beeCount;

        for (int i = 0; i < count; i++) {
            Bee bee = EntityType.BEE.create(level());

            if (bee == null)
                return;

            bee.moveTo(center.x + (this.random.nextDouble() * 2.0 - 1.0) * BEE_SPREAD, center.y - bee.getBbHeight() / 2.0,
                    center.z + (this.random.nextDouble() * 2.0 - 1.0) * BEE_SPREAD, this.random.nextFloat() * 360.0F, 0.0F);

            if (target != null) {
                bee.setPersistentAngerTarget(target.getUUID());
                bee.setTarget(target);
            }

            bee.startPersistentAngerTimer();
            bee.addTag(HiveBees.TAG);
            level().addFreshEntity(bee);
        }
    }

    /**
     * Plays the effects of breaking on a client, see {@link #breakOpen}: the straw tearing, the bees leaving and bits of
     * straw.
     *
     * @param id entity event id
     */
    @Override
    public void handleEntityEvent(byte id) {
        if (id != BREAK_EVENT) {
            super.handleEntityEvent(id);
            return;
        }

        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.GRASS_BREAK, SoundSource.NEUTRAL, BREAK_SOUND_VOLUME,
                BREAK_SOUND_PITCH, false);
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.BEEHIVE_EXIT, SoundSource.NEUTRAL, BEES_SOUND_VOLUME,
                BEES_SOUND_PITCH, false);

        BlockParticleOption straw = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState());

        for (int i = 0; i < STRAW_PARTICLES; i++)
            level().addParticle(straw, getX() + this.random.nextGaussian() * PARTICLE_SPREAD,
                    getY() + this.random.nextGaussian() * PARTICLE_SPREAD,
                    getZ() + this.random.nextGaussian() * PARTICLE_SPREAD, 0.0, 0.0, 0.0);
    }

    /**
     * Fallback item of the beehive; it is never picked up.
     *
     * @return a single beehive item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CATAPULT_BEEHIVE);
    }

    /**
     * The beehive has no animations.
     *
     * @param controllers registrar of animation controllers, left empty
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    /**
     * Returns the GeckoLib animation cache.
     *
     * @return the GeckoLib animation cache of this beehive
     */
    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
