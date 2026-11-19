package dev.artorias.obsidia.core.block;

/**
 * Implemented by every server level through a mixin, so each level keeps its own {@link BlockDamage}, freed together
 * with the level.
 */
public interface BlockDamageHolder {
    /**
     * Returns the block damage of this level.
     *
     * @return the block damage, created on first use
     */
    BlockDamage obsidia$getBlockDamage();
}
