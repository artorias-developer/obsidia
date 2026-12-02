package dev.artorias.obsidia.siege.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.siege.entity.projectile.base.ExplosiveProjectileEntity;
import dev.artorias.obsidia.siege.entity.siege.MantletEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Common mixin into explosions: lets an explosive siege projectile (cannon ball, catapult boulder) shrink the list of blocks its explosion destroys once vanilla has
 * computed it, so the blocks are chosen exactly like TNT's and only their number changes, and lets a mantlet shield the
 * entities behind it from the damage like a held shield, see {@link MantletEntity#shieldsFrom}; the knockback stays.
 * Entities are hit only on the server.
 */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ExplosionMixin() {
    }

    /**
     * Spares an entity a mantlet shields from the explosion's damage. The vanilla check runs first, so mantlets are
     * looked for only around entities the explosion would damage.
     *
     * @param calculator damage calculator of the explosion
     * @param explosion  this explosion
     * @param entity     entity the explosion hits
     * @param original   the vanilla check
     * @return false for a shielded entity, otherwise the vanilla answer
     */
    @WrapOperation(method = "explode()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/ExplosionDamageCalculator;shouldDamageEntity(Lnet/minecraft/world/level/Explosion;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean obsidia$skipShieldedDamage(ExplosionDamageCalculator calculator, Explosion explosion, Entity entity,
            Operation<Boolean> original) {
        return original.call(calculator, explosion, entity) && !MantletEntity.shieldsFrom(explosion, entity);
    }

    /**
     * After vanilla has computed the blocks to destroy and hit the entities, hands the explosion to the explosive
     * projectile that caused it, see {@link ExplosiveProjectileEntity#limitBlocksToBlow}. This runs before the blocks are destroyed and
     * before the server sends the list to clients, so they get the reduced list. Explosions on the client, built from
     * that packet, have no source entity and are left alone.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "explode()V", at = @At("TAIL"))
    private void obsidia$limitProjectileBlocks(CallbackInfo info) {
        Explosion explosion = (Explosion) (Object) this;

        if (explosion.getDirectSourceEntity() instanceof ExplosiveProjectileEntity projectile)
            projectile.limitBlocksToBlow(explosion);
    }
}
