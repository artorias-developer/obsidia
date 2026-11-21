package dev.artorias.obsidia.core.mixin;

import dev.artorias.obsidia.core.model.ShapedEntityLevel;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Common mixin into every level, server and client: keeps the chunks the shaped entities loaded in it may reach, see
 * {@link ShapedEntityLevel}.
 */
@Mixin(Level.class)
public abstract class LevelMixin implements ShapedEntityLevel {
    @Unique
    private final Long2IntOpenHashMap obsidia$shapedChunks = new Long2IntOpenHashMap();

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LevelMixin() {
    }

    /**
     * Returns the chunks of this level the loaded shaped entities may reach.
     *
     * @return the marked chunks with the number of shaped entities reaching each
     */
    @Override
    public Long2IntOpenHashMap obsidia$getShapedChunks() {
        return this.obsidia$shapedChunks;
    }
}
