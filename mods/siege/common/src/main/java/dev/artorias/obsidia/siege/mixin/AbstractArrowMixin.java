package dev.artorias.obsidia.siege.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.core.mixin.DamageSourcesAccessor;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.registry.ModDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Common mixin into arrows: lets the carrier of a player thrown by a catapult trace its move once a tick against
 * blocks with collision, blocks without collision and fluids together, instead of a second trace of its own next to
 * the vanilla one, which sees only block collision; makes the direct hit of every siege projectile deal exactly its
 * base damage, and of one made from the mod's own ammo as a damage type shields do not block.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private AbstractArrowMixin() {
    }

    /**
     * Makes a flying siege projectile fall with its own gravity ({@link SiegeProjectileEntity#getGravity()}) instead
     * of the gravity vanilla arrows fall with, which is a constant of the arrow tick in this version; every other
     * arrow keeps the vanilla gravity.
     *
     * @param gravity the vanilla arrow gravity
     * @return the gravity subtracted from the vertical velocity this tick
     */
    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.05F))
    private double obsidia$siegeProjectileGravity(double gravity) {
        if ((Object) this instanceof SiegeProjectileEntity projectile)
            return projectile.getGravity();

        return gravity;
    }

    /**
     * Replaces the block trace of a flying arrow's move by {@link ThrownPassengerEntity#clipFlightPath} for the
     * thrown passenger's carrier; every other arrow keeps the vanilla trace.
     *
     * @param level    level the arrow flies in
     * @param context  the vanilla trace of the move
     * @param original the vanilla trace call
     * @return the first block or fluid the move touches, or a miss
     */
    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;")
    )
    private BlockHitResult obsidia$clipThrownPassenger(Level level, ClipContext context, Operation<BlockHitResult> original) {
        if ((Object) this instanceof ThrownPassengerEntity carrier)
            return carrier.clipFlightPath(context.getFrom(), context.getTo());

        return original.call(level, context);
    }

    /**
     * Replaces the vanilla arrow damage of a direct hit by {@link ModDamageTypes#SIEGE_PROJECTILE} for siege
     * projectiles made from the mod's own ammo ({@link SiegeProjectileEntity#isModAmmo()}), which differs from it only in that
     * shields do not block it; every other arrow, vanilla arrows fired from the ballista included, keeps the vanilla
     * damage.
     *
     * @param sources  damage sources of the arrow's level
     * @param arrow    the arrow that hit
     * @param owner    the arrow's owner, or the arrow itself without one
     * @param original the vanilla damage source call
     * @return the damage source of the hit
     */
    @WrapOperation(
            method = "onHitEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSources;arrow(Lnet/minecraft/world/entity/projectile/AbstractArrow;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/damagesource/DamageSource;")
    )
    private DamageSource obsidia$siegeProjectileDamage(DamageSources sources, AbstractArrow arrow, Entity owner,
                                                       Operation<DamageSource> original) {
        if (arrow instanceof SiegeProjectileEntity projectile && projectile.isModAmmo())
            return ((DamageSourcesAccessor) sources).obsidia$source(ModDamageTypes.SIEGE_PROJECTILE, arrow, owner);

        return original.call(sources, arrow, owner);
    }

    /**
     * Makes a direct hit of every siege projectile, vanilla arrows fired from the ballista included, deal exactly its
     * base damage, the value from the settings, instead of the vanilla base damage times the current speed rounded up
     * plus the random critical bonus; every other arrow keeps the vanilla damage.
     *
     * @param target   the entity that was hit
     * @param source   damage source of the hit
     * @param amount   the vanilla damage of the hit
     * @param original the vanilla damage call
     * @return whether the entity took the damage
     */
    @WrapOperation(
            method = "onHitEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z")
    )
    private boolean obsidia$siegeProjectileFixedDamage(Entity target, DamageSource source, float amount,
                                                       Operation<Boolean> original) {
        if ((Object) this instanceof SiegeProjectileEntity projectile)
            return original.call(target, source, (float) projectile.getBaseDamage());

        return original.call(target, source, amount);
    }
}
