package dev.artorias.obsidia.torture.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Opens the attack cooldown and the length of a swing of living entities for the delayed hit of the whip.
 */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    /**
     * Reads the ticks since the last attack.
     *
     * @return the ticks
     */
    @Accessor("attackStrengthTicker")
    int obsidia$getAttackStrengthTicker();

    /**
     * Sets the ticks since the last attack.
     *
     * @param ticks the ticks
     */
    @Accessor("attackStrengthTicker")
    void obsidia$setAttackStrengthTicker(int ticks);

    /**
     * Computes the length of a swing with the effects of the entity.
     *
     * @return the length, in ticks
     */
    @Invoker("getCurrentSwingDuration")
    int obsidia$getSwingDuration();
}
