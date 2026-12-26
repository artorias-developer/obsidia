package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps a player in a prison block, the cage included ({@link Prisons#isConfined}), from placing blocks. The click itself
 * stays, so the door of the cage opens with a block in the hand and berries are still eaten.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private BlockItemMixin() {
    }

    /**
     * Refuses to place the block, on both sides. Costs a type check per placed block.
     *
     * @param context the placement
     * @param info    callback of the injection, set to failure for a player in a prison block
     */
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void obsidia$keepFromPlacing(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> info) {
        Player player = context.getPlayer();

        if (player != null && Prisons.isConfined(player))
            info.setReturnValue(InteractionResult.FAIL);
    }
}
