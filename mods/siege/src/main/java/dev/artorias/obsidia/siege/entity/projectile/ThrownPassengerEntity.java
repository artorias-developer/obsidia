package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.siege.config.CatapultConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.registry.ModDamageTypes;
import dev.artorias.obsidia.siege.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Invisible projectile a player thrown by a catapult rides until it lands. It flies exactly like a
 * {@link CatapultBoulderEntity} (the arrow physics and exact velocity sync of {@link BallistaBoltEntity}, the boulder's
 * gravity), so the player follows the boulder's path; the server moves it and every client simulates the same flight,
 * so the rider's view stays smooth. The rider lies face down along the flight (the player pose is set by
 * {@code PlayerMixin}). On its first hit, a block or an entity, it does no damage to what it hits: the rider gets off
 * where the carrier is, just before the hit, loses a share of their health unless the landing is soft
 * ({@link #hurtOnLanding}) and the carrier
 * vanishes on its next tick, as it does as soon as nobody rides it. It is
 * never saved (its entity type is not serialized) and carries no item.
 */
public class ThrownPassengerEntity extends BallistaBoltEntity {
    /**
     * Gravity of the carrier: the same as the boulder's.
     */
    public static final double GRAVITY = CatapultBoulderEntity.GRAVITY;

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
     * Removes the carrier on the server once nobody rides it, before it moves: after landing, or when the rider got
     * off in the air. Removing it a tick after the rider gets off lets the tracker send the rider's new position first.
     */
    @Override
    public void tick() {
        if (!level().isClientSide && !isVehicle()) {
            discard();
            return;
        }

        super.tick();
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
     * Lands on the first block in the way instead of sticking into it, see {@link #land}.
     *
     * @param result the block that was hit
     */
    @Override
    protected void onHitBlock(BlockHitResult result) {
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
     * Checks whether the rider lands softly, as a fall would not hurt them: in water, or on or in a block of the
     * {@code obsidia_siege:soft_landing} tag (blocks resetting the fall like cobwebs and ladders, slime blocks, powder
     * snow). Blocks without collision, such as cobwebs, are flown into rather than hit, so the block at the carrier is
     * checked as well as the hit block.
     *
     * @param rider    the rider who has just landed
     * @param hitBlock the block that was hit, or null when an entity was hit
     * @return whether the landing does no damage
     */
    private boolean isSoftLanding(LivingEntity rider, @Nullable BlockPos hitBlock) {
        if (isInWater() || rider.isInWater())
            return true;

        if (level().getBlockState(blockPosition()).is(ModTags.SOFT_LANDING))
            return true;

        return hitBlock != null && level().getBlockState(hitBlock).is(ModTags.SOFT_LANDING);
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
        float lost = rider.getHealth() * (1.0F - SiegeConfig.get().catapult.landingHealthKept / 100.0F);

        if (lost > 0.0F)
            rider.hurt(damageSources().source(ModDamageTypes.CATAPULT_LANDING), lost + rider.getAbsorptionAmount());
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
     * The rider gets off where the carrier is: in the air just before the hit, because arrows handle a hit before
     * they move.
     *
     * @param passenger the rider getting off
     * @return the carrier's position
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return position();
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
}
