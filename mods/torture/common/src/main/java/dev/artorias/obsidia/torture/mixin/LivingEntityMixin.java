package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.artorias.obsidia.torture.capture.Guillotines;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a shackled mob from attacking: vanilla's targeting (goals, brains, revenge) asks whether the mob can attack
 * an entity before picking it and while keeping it, so a shackled mob picks no target and drops the one it has, melee
 * and ranged alike. Shackled players are held by the shackles' own rules.
 * Also lays the drops of a prisoner dying in a guillotine in front of its basket
 * ({@link Guillotines#dropIntoBasket}), and keeps a shackled entity from rising in water and lava, so it sinks unless it is led.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityMixin() {
    }

    /**
     * Answers that a shackled mob can attack nothing. Only an attack vanilla would allow costs the check.
     *
     * @param canAttack vanilla's answer
     * @return {@code false} for a shackled mob, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"))
    private boolean obsidia$disarmShackled(boolean canAttack) {
        return canAttack && !Shackles.isDisarmed((LivingEntity) (Object) this);
    }

    /**
     * Lays the loot, equipment, inventory and experience of a prisoner dying in a guillotine in front of its basket.
     *
     * @param level    level of the entity
     * @param source   cause of the death
     * @param original vanilla's drops
     */
    @WrapMethod(method = "dropAllDeathLoot")
    private void obsidia$dropLootBeforeBasket(ServerLevel level, DamageSource source, Operation<Void> original) {
        Guillotines.dropIntoBasket((LivingEntity) (Object) this, () -> original.call(level, source));
    }

    /**
     * Skips the rise of a shackled entity in water and lava, players and mobs alike, so it sinks. A led prisoner rides its captor
     * and never gets here. Only an entity rising in a fluid costs the check.
     *
     * @param entity the entity rising
     * @param fluid  tag of the fluid it rises in, unused
     * @return {@code false} for a shackled entity, otherwise {@code true}
     */
    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;jumpInLiquid(Lnet/minecraft/tags/TagKey;)V"))
    private boolean obsidia$sinkShackled(LivingEntity entity, TagKey<Fluid> fluid) {
        return !Shackles.isShackled(entity);
    }
}
