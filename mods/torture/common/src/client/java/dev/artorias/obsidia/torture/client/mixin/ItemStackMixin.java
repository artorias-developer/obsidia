package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hides the attribute modifiers of the whip and the shackles in their tooltips: a client knows only its own settings, which may differ from those of the
 * server. In this version an item cannot ask for that itself.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ItemStackMixin() {
    }

    /**
     * Adds the attribute modifiers to the hidden parts of the tooltip of a whip and of shackles. Other tooltips cost two item
     * checks.
     *
     * @param flags hidden parts of the tooltip
     * @return the hidden parts
     */
    @ModifyExpressionValue(method = "getTooltipLines", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getHideFlags()I"))
    private int obsidia$hideModifiers(int flags) {
        ItemStack stack = (ItemStack) (Object) this;

        return stack.is(ModItems.WHIP) || stack.is(ModItems.SHACKLES) ? flags | ItemStack.TooltipPart.MODIFIERS.getMask() : flags;
    }
}
