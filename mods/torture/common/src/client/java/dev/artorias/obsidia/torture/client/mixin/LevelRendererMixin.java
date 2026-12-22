package dev.artorias.obsidia.torture.client.mixin;

import dev.artorias.obsidia.torture.block.PrisonBlock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Draws the cracks of breaking any part of a cage, a pillory, a guillotine or a gallows on its whole model. Vanilla
 * draws cracks on a block entity only for its own position, and only the main part of these blocks has one, so
 * breaking another part (the only one in reach while a prisoner's hitbox covers the main part) showed no cracks.
 * Runs only when a crack stage changes, never per frame.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    /**
     * Level drawn by the renderer, or {@code null} before one is set.
     */
    @Shadow
    private ClientLevel level;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LevelRendererMixin() {
    }

    /**
     * Moves the cracks of a part of a prison block to its main part, which draws the whole model.
     *
     * @param pos position of the broken block
     * @return the position of the main part for a prison block, otherwise {@code pos}
     */
    @ModifyVariable(method = "destroyBlockProgress", at = @At("HEAD"), argsOnly = true)
    private BlockPos obsidia$crackMainPart(BlockPos pos) {
        if (this.level == null)
            return pos;

        BlockState state = this.level.getBlockState(pos);

        return state.getBlock() instanceof PrisonBlock block ? block.getMainPos(pos, state) : pos;
    }
}
