package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a shackled mob from attacking: vanilla's targeting (goals, brains, revenge) asks whether the mob can attack
 * an entity before picking it and while keeping it, so a shackled mob picks no target and drops the one it has, melee
 * and ranged alike. Shackled players are held by the shackles' own rules.
 * Also lays the drops of a prisoner dying in a guillotine or an iron maiden inside it
 * ({@link Prisons#dropInPlace}). The mixin of the same name of each loader part keeps a shackled entity from rising in
 * water and lava.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityMixin() {
    }

    /**
     * Answers that a shackled mob, one in a prison block or one with a sack over its head can attack nothing. Only an attack vanilla would allow costs the check.
     *
     * @param canAttack vanilla's answer
     * @return {@code false} for such a mob, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"))
    private boolean obsidia$disarmShackled(boolean canAttack) {
        return canAttack && !Shackles.isDisarmed((LivingEntity) (Object) this);
    }

    /**
     * Lays the loot, equipment, inventory and experience of a prisoner dying in a guillotine or an iron
     * maiden inside it.
     *
     * @param level    level of the entity
     * @param source   cause of the death
     * @param original vanilla's drops
     */
    @WrapMethod(method = "dropAllDeathLoot")
    private void obsidia$dropLootInPlace(ServerLevel level, DamageSource source, Operation<Void> original) {
        Prisons.dropInPlace((LivingEntity) (Object) this, () -> original.call(level, source));
    }
}
