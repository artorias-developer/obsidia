package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.model.ShapedEntities;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Fire pot thrown by the catapult: a clay pot of incendiary mix with arrow physics, falling as fast as an arrow. On its
 * first hit it shatters: an entity it hits takes the arrow damage it was thrown with, then
 * the mix splashes over the ground around the impact ({@link #splash}), sets random spots of it on fire and sets every
 * entity it reaches on fire at once. It is never picked up and leaves no arrow stuck in the entity it hits.
 */
public class CatapultFirePotEntity extends SiegeProjectileEntity {
    /**
     * Gravity of the pot: the same as the boulder's, so the catapult aims both alike.
     */
    public static final double GRAVITY = CatapultBoulderEntity.GRAVITY;
    /**
     * Distance from the origin, the centre of the pot, back to its surface, in blocks (the model reaches 3.5 pixels
     * behind its centre).
     */
    public static final double TAIL_OFFSET = 3.5 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * How far the bottom of the hitbox lies below the entity position, in blocks; the hitbox covers the whole pot,
     * whose centre lies on the entity position.
     */
    public static final double HITBOX_DROP = 5.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Chance of every splashed spot except the impact spot, which always burns, to catch fire.
     */
    public static final float FIRE_CHANCE = 0.6F;
    /**
     * How far the mix runs down below the impact spot, in blocks; lower ground is not reached.
     */
    public static final int FLOW_DEPTH = 8;
    /**
     * How far the mix climbs above the impact spot, in blocks, one block per step.
     */
    public static final int CLIMB_HEIGHT = 1;
    /**
     * How long a splashed entity burns, in seconds.
     */
    public static final float ENTITY_BURN_SECONDS = 8.0F;

    private static final byte SHATTER_EVENT = 64;
    private static final int SHARD_PARTICLES = 16;
    private static final int FLAME_PARTICLES = 12;
    private static final double PARTICLE_SPREAD = 0.3;
    private static final double FEET_SEARCH_HEIGHT = 1.0;
    private static final double FLAME_SIDE_SPEED = 0.05;
    private static final double FLAME_RISE_SPEED = 0.1;
    private static final float SHATTER_SOUND_VOLUME = 2.0F;
    private static final float SHATTER_SOUND_PITCH = 0.8F;
    private static final float FIRE_SOUND_VOLUME = 2.0F;
    private static final float FIRE_SOUND_PITCH = 0.8F;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the pot
     * @param level level the pot exists in
     */
    public CatapultFirePotEntity(EntityType<? extends CatapultFirePotEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a pot made from one item of the given ammo. Its damage is set by the catapult when launched.
     *
     * @param type  entity type of the pot
     * @param level level the pot is created in
     * @param ammo  ammo stack the pot is made from; one item of it is copied
     */
    public CatapultFirePotEntity(EntityType<? extends CatapultFirePotEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Falls as fast as the boulder.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * The pot's back lies {@link #TAIL_OFFSET} behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * The hitbox is lowered so it covers the whole pot, whose centre lies on the entity position.
     *
     * @return {@link #HITBOX_DROP}, in blocks
     */
    @Override
    protected double getHitboxDrop() {
        return HITBOX_DROP;
    }

    /**
     * Deals the arrow damage to the entity, then shatters
     * where it meets the entity's hitbox, see {@link #shatter}. The point is found before the arrow logic runs, because
     * it may bounce the pot off and change its velocity. Vanilla counts a hit living entity's stuck arrows up; a pot
     * leaves none, so the count is set back.
     *
     * @param result the entity that was hit
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        int arrows = target instanceof LivingEntity living ? living.getArrowCount() : 0;
        Vec3 from = position();
        Vec3 impact = ShapedEntities.hitBox(target).clip(from, from.add(getDeltaMovement())).orElse(from);

        super.onHitEntity(result);

        if (level().isClientSide)
            return;

        if (target instanceof LivingEntity living && living.getArrowCount() != arrows)
            living.setArrowCount(arrows);

        shatter(BlockPos.containing(impact));
    }

    /**
     * Shatters in the space in front of the hit face, see {@link #shatter}. A client stops the pot at the hit like a
     * vanilla arrow, so it does not fly on into the block until the server removes it.
     *
     * @param result the block that was hit
     */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide) {
            super.onHitBlock(result);
            return;
        }

        shatter(result.getBlockPos().relative(result.getDirection()));
    }

    /**
     * Splashes the mix from the given spot ({@link #splash}), sets random splashed spots on fire ({@link #ignite}) and
     * every entity standing in a splashed spot at once for {@link #ENTITY_BURN_SECONDS}, then removes the pot. Clients
     * play the shattering and the flare-up themselves from one entity event ({@link #handleEntityEvent}); the fire
     * blocks reach them like any block change. Runs on the server only.
     *
     * @param impact the spot the pot shattered in
     */
    private void shatter(BlockPos impact) {
        BlockPos start = findStart(impact);

        if (start != null) {
            Set<BlockPos> splashed = splash(start, SiegeConfig.get().catapult.fireRadius);

            for (BlockPos pos : splashed) {
                if (pos.equals(start) || this.random.nextFloat() < FIRE_CHANCE)
                    ignite(pos);
            }

            igniteEntities(splashed);
        }

        level().broadcastEntityEvent(this, SHATTER_EVENT);
        discard();
    }

    /**
     * Finds the spot the splash starts from: the impact spot, or the one above it when the impact spot is not open (the
     * pot hit an entity standing in a block such as a slab), dropped down onto the ground ({@link #dropDown}).
     *
     * @param impact the spot the pot shattered in
     * @return the starting spot, or null if there is no open spot or no ground within {@link #FLOW_DEPTH}
     */
    @Nullable
    private BlockPos findStart(BlockPos impact) {
        BlockPos open = isOpen(impact) ? impact : isOpen(impact.above()) ? impact.above() : null;

        return open == null ? null : dropDown(open, impact.getY() - FLOW_DEPTH);
    }

    /**
     * Spreads the mix like a liquid over the ground from the starting spot, within a horizontal disc of the given
     * radius around it: from every splashed spot it runs to the four neighbours; into an open neighbour it falls down
     * to the ground ({@link #dropDown}), so it also reaches lower ground, down steps, slopes and cliffs, at most
     * {@link #FLOW_DEPTH} below the start; onto a blocked neighbour it climbs one block if the spot above it is open and
     * no higher than {@link #CLIMB_HEIGHT} above the start. Walls and higher ground stop it, so it never gets through a
     * wall. A spot is open when fire could replace it ({@link #isOpen}). Visits at most the open spots of the disc, each
     * once, plus up to {@link #FLOW_DEPTH} block reads to fall; it runs once per throw.
     *
     * @param start  the starting spot, open and on the ground
     * @param radius radius of the disc, in blocks
     * @return every splashed spot, each open and on the ground
     */
    private Set<BlockPos> splash(BlockPos start, int radius) {
        int minY = start.getY() - FLOW_DEPTH;
        int maxY = start.getY() + CLIMB_HEIGHT;
        int radiusSqr = radius * radius;
        Set<BlockPos> splashed = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();

        splashed.add(start);
        queue.add(start);

        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();

            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(direction);
                int dx = next.getX() - start.getX();
                int dz = next.getZ() - start.getZ();

                if (dx * dx + dz * dz > radiusSqr)
                    continue;

                BlockPos spot;

                if (isOpen(next))
                    spot = dropDown(next, minY);
                else
                    spot = next.getY() < maxY && isOpen(next.above()) ? next.above() : null;

                if (spot != null && splashed.add(spot))
                    queue.add(spot);
            }
        }

        return splashed;
    }

    /**
     * Lets an open spot fall down to the ground: moves down while the spot below is open.
     *
     * @param pos  an open spot
     * @param minY lowest height the spot may reach
     * @return the lowest open spot above the ground, or null if no ground is reached by {@code minY}
     */
    @Nullable
    private BlockPos dropDown(BlockPos pos, int minY) {
        BlockPos.MutableBlockPos spot = pos.mutable();

        while (isOpen(spot.below())) {
            if (spot.getY() <= minY)
                return null;

            spot.move(Direction.DOWN);
        }

        return spot.immutable();
    }

    /**
     * Checks whether the mix can flow into a spot and fire could take its place: a block that can be replaced (air,
     * grass, flowers, fire) without a fluid in it.
     *
     * @param pos position of the spot
     * @return whether the spot is open
     */
    private boolean isOpen(BlockPos pos) {
        BlockState state = level().getBlockState(pos);

        return state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    /**
     * Sets a splashed spot on fire, replacing grass or flowers in it: the fire vanilla would light there (soul fire on
     * soul soil), if that fire can stay there.
     *
     * @param pos position of the spot
     */
    private void ignite(BlockPos pos) {
        BlockState fire = BaseFireBlock.getState(level(), pos);

        if (fire.canSurvive(level(), pos))
            level().setBlock(pos, fire, Block.UPDATE_ALL_IMMEDIATE);
    }

    /**
     * Sets on fire for {@link #ENTITY_BURN_SECONDS} every entity standing in a splashed spot: its feet are in one, or
     * in the block under one (a slab, a path). On purpose every kind of entity, not only living ones: dropped items,
     * experience orbs, armor stands, vehicles and siege weapons lying or standing there burn as well; vanilla fire
     * immunity still protects the ones that cannot burn. One query of the entities in the box around the splashed
     * spots, grown by {@code FEET_SEARCH_HEIGHT} up and down to reach feet one block above or below a spot.
     *
     * @param splashed every splashed spot
     */
    private void igniteEntities(Set<BlockPos> splashed) {
        AABB box = null;

        for (BlockPos pos : splashed) {
            box = box == null ? new AABB(pos) : box.minmax(new AABB(pos));
        }

        if (box == null)
            return;

        for (Entity entity : level().getEntities(this, box.inflate(0.0, FEET_SEARCH_HEIGHT, 0.0), Entity::isAlive)) {
            BlockPos feet = entity.blockPosition();

            if (splashed.contains(feet) || splashed.contains(feet.above()))
                entity.setSecondsOnFire((int) ENTITY_BURN_SECONDS);
        }
    }

    /**
     * Plays the effects of shattering on a client, see {@link #shatter}: the clay pot breaking, the mix flaring up,
     * clay shards and flames.
     *
     * @param id entity event id
     */
    @Override
    public void handleEntityEvent(byte id) {
        if (id != SHATTER_EVENT) {
            super.handleEntityEvent(id);
            return;
        }

        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.DECORATED_POT_SHATTER, SoundSource.NEUTRAL, SHATTER_SOUND_VOLUME,
                SHATTER_SOUND_PITCH, false);
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, FIRE_SOUND_VOLUME,
                FIRE_SOUND_PITCH, false);

        BlockParticleOption shards = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TERRACOTTA.defaultBlockState());

        for (int i = 0; i < SHARD_PARTICLES; i++) {
            level().addParticle(shards, getX() + this.random.nextGaussian() * PARTICLE_SPREAD,
                    getY() + this.random.nextGaussian() * PARTICLE_SPREAD,
                    getZ() + this.random.nextGaussian() * PARTICLE_SPREAD, 0.0, 0.0, 0.0);
        }

        for (int i = 0; i < FLAME_PARTICLES; i++) {
            level().addParticle(ParticleTypes.FLAME, getX() + this.random.nextGaussian() * PARTICLE_SPREAD,
                    getY() + this.random.nextGaussian() * PARTICLE_SPREAD,
                    getZ() + this.random.nextGaussian() * PARTICLE_SPREAD, this.random.nextGaussian() * FLAME_SIDE_SPEED,
                    this.random.nextDouble() * FLAME_RISE_SPEED, this.random.nextGaussian() * FLAME_SIDE_SPEED);
        }
    }

    /**
     * Fallback item of the pot; it is never picked up.
     *
     * @return a single fire pot item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CATAPULT_FIRE_POT);
    }
}
