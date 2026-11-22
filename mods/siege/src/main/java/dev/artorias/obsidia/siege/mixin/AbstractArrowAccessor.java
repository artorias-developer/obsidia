package dev.artorias.obsidia.siege.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Common accessor of how long an arrow has been lying in a block, so a siege projectile can despawn sooner than a
 * vanilla arrow.
 */
@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {
    /**
     * Returns the ticks the arrow has been lying in a block, counted and saved by vanilla.
     *
     * @return the arrow's {@code life}
     */
    @Accessor("life")
    int obsidia$getLife();
}
