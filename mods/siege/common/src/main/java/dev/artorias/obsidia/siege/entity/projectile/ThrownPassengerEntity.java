package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.core.mixin.DamageSourcesAccessor;
import dev.artorias.obsidia.siege.config.CatapultConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModDamageTypes;
import dev.artorias.obsidia.siege.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible projectile a player or a mob thrown by a catapult rides until it lands. It flies exactly like a
 * {@link CatapultBoulderEntity} (the arrow physics and exact velocity sync of {@link SiegeProjectileEntity}, the boulder's
 * gravity), so the player follows the boulder's path; the server moves it and every client simulates the same flight,
 * so the rider's view stays smooth. The rider lies face down along the flight (the player pose is set by
 * {@code PlayerMixin}). The rider cannot get off in the air ({@code PlayerMixin}). The flight ends on the first touch
 * of anything that is not air: a solid block or an entity is hit as by an arrow and the rider gets off where the
 * carrier is, just before the hit; a fluid or a block without collision (grass, cobweb) is entered and the rider gets
 * off where the carrier enters it ({@link #landInPassable}). The arrow physics trace the move once a tick against both
 * kinds of blocks and fluids ({@link #clipFlightPath}, used by {@code AbstractArrowMixin}). The landing does no damage to what is touched; the rider
 * loses a share of their health unless the landing is soft ({@link #hurtOnLanding}) and the carrier vanishes on its
 * next tick, as it does as soon as nobody rides it. It carries no item. In a chunk saved during the flight it is saved
 * with a mob riding it, since vanilla saves a passenger only with its vehicle, and flies on once loaded; a player lands
 * before leaving the game ({@link #landOnLogout}).
 */
public class ThrownPassengerEntity extends SiegeProjectileEntity {
    /**
     * Gravity of the carrier: the same as the boulder's.
     */
    public static final double GRAVITY = CatapultBoulderEntity.GRAVITY;

    private static final float FULL_HEALTH_PERCENT = 100.0F;

    private boolean landed;

    /**
     * Constructor used by the entity type (client spawn packets) and by the catapult.
     *
     * @param type  entity type of the carrier
     * @param level level the carrier exists in
     */
    public ThrownPassengerEntity(EntityType<? extends ThrownPassengerEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Removes the carrier on the server once nobody rides it, before it moves: after landing, or when the rider left it
     * otherwise (teleported, disconnected, died). Removing it a tick after the rider gets off lets the tracker send the
     * rider's new position first. Once it has landed in a fluid or a block without collision
     * ({@link #landInPassable}) it stands still until the server removes it.
     */
    @Override
    public void tick() {
        if (!level().isClientSide && !isVehicle()) {
            discard();
            return;
        }

        if (this.landed)
            return;

        super.tick();
    }

    /**
     * Traces this tick's move for the arrow physics in place of their own trace, which sees only block collision: the
     * first touch of a block's collision shape, of the outline of a block without collision (grass, cobweb) or of a
     * fluid, whichever comes first along the line, so one trace a tick finds both the blocks the carrier hits and the
     * ones it enters. Called by {@code AbstractArrowMixin} on both sides, with the same values as the vanilla trace.
     *
     * @param from start of the move
     * @param to   end of the move
     * @return the first block or fluid touched, or a miss at {@code to}
     */
    public BlockHitResult clipFlightPath(Vec3 from, Vec3 to) {
        return BlockGetter.traverseBlocks(from, to, new FlightClip(level(), from, to, CollisionContext.of(this)),
                ThrownPassengerEntity::clipBlock, ThrownPassengerEntity::missFlightPath);
    }

    /**
     * Traces the move through one block: its collision shape, or its outline when it has no collision, and its fluid,
     * returning the nearer hit, as the vanilla trace does for one kind of shape.
     *
     * @param clip the move being traced
     * @param pos  block the line passes through
     * @return the nearer hit in this block, or null to go on with the next block
     */
    @Nullable
    private static BlockHitResult clipBlock(FlightClip clip, BlockPos pos) {
        BlockState state = clip.level().getBlockState(pos);
        VoxelShape collision = state.getCollisionShape(clip.level(), pos, clip.collision());
        VoxelShape shape = collision.isEmpty() ? state.getShape(clip.level(), pos, clip.collision()) : collision;
        BlockHitResult blockHit = clip.level().clipWithInteractionOverride(clip.from(), clip.to(), pos, shape, state);
        FluidState fluid = state.getFluidState();
        BlockHitResult fluidHit = fluid.isEmpty() ? null : fluid.getShape(clip.level(), pos).clip(clip.from(), clip.to(), pos);
        double blockDistance = blockHit == null ? Double.MAX_VALUE : clip.from().distanceToSqr(blockHit.getLocation());
        double fluidDistance = fluidHit == null ? Double.MAX_VALUE : clip.from().distanceToSqr(fluidHit.getLocation());

        return blockDistance <= fluidDistance ? blockHit : fluidHit;
    }

    /**
     * Returns the miss of a move that touched nothing, as the vanilla trace does.
     *
     * @param clip the move being traced
     * @return a miss at the end of the move
     */
    private static BlockHitResult missFlightPath(FlightClip clip) {
        Vec3 back = clip.from().subtract(clip.to());

        return BlockHitResult.miss(clip.to(), Direction.getNearest(back.x, back.y, back.z), BlockPos.containing(clip.to()));
    }

    /**
     * Ends the flight of a rider who logs out in the air, called on the server by {@code PlayerListMixin} before the
     * player is saved, so leaving the game does not put off the landing. The carrier drops straight down to the first
     * block or fluid below it in the same column, which lies in the rider's own loaded chunk, and lands there as usual
     * ({@link #land}): the rider gets off on that spot and is hurt unless the landing is soft. Above the void the rider
     * is left where they are.
     */
    public void landOnLogout() {
        Vec3 from = position();
        BlockHitResult hit = clipFlightPath(from, new Vec3(from.x, level().getMinBuildHeight(), from.z));

        if (hit.getType() == HitResult.Type.MISS)
            return;

        setPos(hit.getLocation());
        setDeltaMovement(Vec3.ZERO);
        this.landed = true;
        land(hit.getBlockPos());
    }

    /**
     * Checks whether a block the carrier touched is entered rather than hit: a block holding a fluid (also a
     * waterlogged one, whose surface is touched first) or a block without collision, which an arrow flies through.
     *
     * @param pos the block touched
     * @return whether the carrier lands in the block
     */
    private boolean isPassable(BlockPos pos) {
        return !level().getFluidState(pos).isEmpty()
                || level().getBlockState(pos).getCollisionShape(level(), pos, CollisionContext.of(this)).isEmpty();
    }

    /**
     * Ends the flight where the move enters a fluid or a block without collision: the carrier is put at that point
     * and stopped, and the rider gets off there ({@link #land}). Runs on both sides, so a client stops the rider at the
     * same point instead of flying on until the server lets them off.
     *
     * @param hit the fluid or block entered
     */
    private void landInPassable(BlockHitResult hit) {
        setPos(hit.getLocation());
        setDeltaMovement(Vec3.ZERO);
        this.landed = true;
        land(hit.getBlockPos());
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
     * The carrier starts on the bottom of the cup, where the rider sits.
     *
     * @return 0
     */
    @Override
    public double getTailOffset() {
        return 0.0;
    }

    /**
     * Lands on the first entity in the way without hurting it, see {@link #land}.
     *
     * @param result the entity that was hit, unused
     */
    @Override
    protected void onHitEntity(EntityHitResult result) {
        land(null);
    }

    /**
     * Lands on the first block in the way instead of sticking into it, see {@link #land}; a fluid or a block without
     * collision is entered instead, see {@link #landInPassable}. A client stops the carrier at the hit like a vanilla
     * arrow, so the rider does not fly on into the block until the server lets them off.
     *
     * @param result the block that was hit
     */
    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (isPassable(result.getBlockPos())) {
            landInPassable(result);
            return;
        }

        if (level().isClientSide) {
            super.onHitBlock(result);
            return;
        }

        land(result.getBlockPos());
    }

    /**
     * Lets the rider get off and, unless the landing is soft ({@link #isSoftLanding}), hurts them for it, on the
     * server; clients get both from the server.
     *
     * @param hitBlock the block that was hit, or null when an entity was hit
     */
    private void land(@Nullable BlockPos hitBlock) {
        if (level().isClientSide)
            return;

        Entity rider = getFirstPassenger();

        ejectPassengers();

        if (rider instanceof LivingEntity living && !isSoftLanding(living, hitBlock))
            hurtOnLanding(living);
    }

    /**
     * Checks whether the rider lands softly: in water or lava (also a fluid entered this tick, not yet seen by the
     * carrier's fluid state; lava burns the rider by itself), or on or in a block of the
     * {@code obsidia_siege:soft_landing} tag (blocks resetting the fall like cobwebs and ladders, slime blocks, powder
     * snow). Blocks without collision, such as cobwebs, are flown into rather than hit, so the block at the carrier is
     * checked as well as the hit block.
     *
     * @param rider    the rider who has just landed
     * @param hitBlock the block that was hit, or null when an entity was hit
     * @return whether the landing does no damage
     */
    private boolean isSoftLanding(LivingEntity rider, @Nullable BlockPos hitBlock) {
        if (isInWater() || rider.isInWater() || isInLava() || rider.isInLava())
            return true;

        if (level().getBlockState(blockPosition()).is(ModTags.SOFT_LANDING))
            return true;

        return hitBlock != null && (level().getFluidState(hitBlock).is(FluidTags.WATER)
                || level().getFluidState(hitBlock).is(FluidTags.LAVA) || level().getBlockState(hitBlock).is(ModTags.SOFT_LANDING));
    }

    /**
     * Leaves the rider {@link CatapultConfig#landingHealthKept} percent of their current health: the damage is the
     * rest of the health plus any absorption hearts, which would otherwise take it first, dealt as
     * {@link ModDamageTypes#CATAPULT_LANDING}, which armor, shields, enchantments, effects and the cooldown after a
     * hit do not reduce. At 0 percent the landing kills, unless a totem saves the rider; creative players take
     * nothing, as from any damage.
     *
     * @param rider the rider who has just landed
     */
    private void hurtOnLanding(LivingEntity rider) {
        float lost = rider.getHealth() * (1.0F - SiegeConfig.get().catapult.landingHealthKept / FULL_HEALTH_PERCENT);

        if (lost > 0.0F)
            rider.hurt(((DamageSourcesAccessor) damageSources()).obsidia$source(ModDamageTypes.CATAPULT_LANDING), lost + rider.getAbsorptionAmount());
    }

    /**
     * Never hits its own rider.
     *
     * @param target entity the carrier is about to hit
     * @return whether the carrier may hit the entity
     */
    @Override
    protected boolean canHitEntity(Entity target) {
        return !hasPassenger(target) && super.canHitEntity(target);
    }

    /**
     * Puts the rider's position on the carrier's.
     *
     * @param passenger  the rider
     * @param dimensions dimensions of the carrier, unused
     * @param scale      scale of the carrier, unused
     * @return the rider's own vehicle attachment point, so the rider's position is the carrier's
     */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return passenger.getVehicleAttachmentPoint(this);
    }

    /**
     * Positions the rider and, on clients, turns the rider's body along the flight, so they lie head first.
     *
     * @param passenger    the rider
     * @param moveFunction function that moves the passenger to its attachment position
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);

        Vec3 motion = getDeltaMovement();

        if (level().isClientSide && passenger instanceof LivingEntity living && motion.horizontalDistanceSqr() > 0.0)
            living.setYBodyRot((float) (Mth.atan2(-motion.x, motion.z) * Mth.RAD_TO_DEG));
    }

    /**
     * The rider gets off where the carrier is: in the air just before the hit of a solid block or an entity, because
     * arrows handle a hit before they move, or where it entered a fluid or a block without collision.
     *
     * @param passenger the rider getting off
     * @return the carrier's position
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return position();
    }

    /**
     * Saves only the velocity: vanilla's arrow data holds the item, and an empty one cannot be saved. Everything left out
     * has a default when loaded.
     *
     * @param tag entity data to write into
     */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        saveVelocity(tag);
    }

    /**
     * The carrier carries no item.
     *
     * @return an empty stack
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return ItemStack.EMPTY;
    }

    /**
     * One move traced by {@link #clipFlightPath}, handed to the per-block functions so they need no capturing lambda.
     *
     * @param level     level the carrier flies in
     * @param from      start of the move
     * @param to        end of the move
     * @param collision collision context of the carrier
     */
    private record FlightClip(Level level, Vec3 from, Vec3 to, CollisionContext collision) {
    }
}
