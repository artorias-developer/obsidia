package dev.artorias.obsidia.core.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Common invoker of the private factories of {@link DamageSources}, so a mod can create damage sources of its own
 * damage types on every loader.
 */
@Mixin(DamageSources.class)
public interface DamageSourcesAccessor {
    /**
     * Creates a damage source of a damage type without an attacker.
     *
     * @param type key of the damage type
     * @return the damage source
     */
    @Invoker("source")
    DamageSource obsidia$source(ResourceKey<DamageType> type);

    /**
     * Creates a damage source of a damage type with the entity that dealt the damage and the entity responsible for it.
     *
     * @param type    key of the damage type
     * @param direct  entity that dealt the damage, such as a projectile
     * @param causing entity responsible for the damage, such as the shooter
     * @return the damage source
     */
    @Invoker("source")
    DamageSource obsidia$source(ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity causing);
}
