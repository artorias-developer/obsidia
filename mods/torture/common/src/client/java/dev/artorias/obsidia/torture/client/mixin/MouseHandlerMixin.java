package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.client.MouseHandler;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the mouse wheel from choosing another hotbar slot while the hands of the own player are tied
 * ({@link Prisons#isTied}).
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private MouseHandlerMixin() {
    }

    /**
     * Lets the wheel change the slot only with free hands. Asked once per turn of the wheel.
     *
     * @param inventory inventory of the own player
     * @param direction direction of the wheel, unused
     * @return {@code false} for a player with tied hands
     */
    @WrapWithCondition(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;swapPaint(D)V"))
    private boolean obsidia$keepSlot(Inventory inventory, double direction) {
        return !Prisons.isTied(inventory.player);
    }
}
