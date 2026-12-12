package dev.artorias.obsidia.core.client.render;

import dev.artorias.obsidia.core.registry.CoreTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Decides whether the selection outline of the targeted block is drawn; called by each loader's client part before
 * the vanilla outline is rendered.
 */
public final class BlockOutlines {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private BlockOutlines() {
    }

    /**
     * Whether the outline of the targeted block is drawn: not for blocks in {@link CoreTags#NO_OUTLINE}.
     *
     * @param level the client level
     * @param hit   the crosshair target, or null
     * @return false to skip the outline of a block in the tag, true otherwise
     */
    public static boolean shouldDraw(Level level, HitResult hit) {
        return !(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK
                || !level.getBlockState(blockHit.getBlockPos()).is(CoreTags.NO_OUTLINE);
    }
}
