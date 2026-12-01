package dev.artorias.obsidia.siege.mixin;

import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Common accessor of the centre of an explosion, which this version keeps private.
 */
@Mixin(Explosion.class)
public interface ExplosionAccessor {
    /**
     * Returns the x of the explosion centre.
     *
     * @return the centre x
     */
    @Accessor("x")
    double obsidia$getX();

    /**
     * Returns the y of the explosion centre.
     *
     * @return the centre y
     */
    @Accessor("y")
    double obsidia$getY();

    /**
     * Returns the z of the explosion centre.
     *
     * @return the centre z
     */
    @Accessor("z")
    double obsidia$getZ();
}
