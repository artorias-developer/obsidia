package dev.artorias.obsidia.torture.fabric.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a shackled entity from rising in water and lava, so it sinks unless it is led.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityMixin() {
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
