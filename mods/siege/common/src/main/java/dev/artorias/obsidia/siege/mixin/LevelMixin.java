package dev.artorias.obsidia.siege.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.siege.entity.projectile.base.ExplosiveProjectileEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Common mixin into every level: the explosions of explosive siege projectiles drop blocks with decay.
 */
@Mixin(Level.class)
public abstract class LevelMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LevelMixin() {
    }

    /**
     * Makes an explosion of an {@link ExplosiveProjectileEntity} that would drop every destroyed block drop them with
     * decay, as TNT does under the {@code tntExplosionDropDecay} game rule: the farther from the centre, the fewer
     * blocks drop, so a bombardment does not cover the ground with items that every entity search then has to walk
     * through. Other explosions keep vanilla's choice.
     *
     * @param interaction block interaction vanilla picked from the game rule
     * @param entity      source entity of the explosion, or null
     * @return {@link Explosion.BlockInteraction#DESTROY_WITH_DECAY} instead of {@link Explosion.BlockInteraction#DESTROY}
     * for an explosive siege projectile, otherwise the given interaction
     */
    @ModifyExpressionValue(method = "explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;ZLnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/level/Explosion;",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getDestroyType(Lnet/minecraft/world/level/GameRules$Key;)Lnet/minecraft/world/level/Explosion$BlockInteraction;"))
    private Explosion.BlockInteraction obsidia$decayProjectileDrops(Explosion.BlockInteraction interaction,
                                                                    @Local(argsOnly = true) @Nullable Entity entity) {
        return entity instanceof ExplosiveProjectileEntity && interaction == Explosion.BlockInteraction.DESTROY
                ? Explosion.BlockInteraction.DESTROY_WITH_DECAY
                : interaction;
    }
}
