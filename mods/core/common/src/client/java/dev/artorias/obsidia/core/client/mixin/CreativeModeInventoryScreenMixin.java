package dev.artorias.obsidia.core.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Client mixin into the creative inventory: draws the mod emblem texture as the Obsidia tab icon. Vanilla tab icons
 * can only be item stacks, and registering a fake item just for the icon would leak it into commands and item list
 * mods, so the icon is a GUI texture drawn in place of the item.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
    @Unique
    private static final ResourceLocation OBSIDIA$TAB_ICON = ObsidiaCore.REGISTRAR.id("textures/gui/sprites/creative_tab.png");

    @Unique
    private static final int OBSIDIA$ICON_SIZE = 16;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private CreativeModeInventoryScreenMixin() {
    }

    /**
     * Draws the emblem texture at the icon position of the Obsidia tab button and keeps the vanilla item icon of every
     * other tab. Wrapping the item call reuses the position vanilla has already computed for the tab.
     *
     * @param graphics GUI graphics the icon is drawn with
     * @param stack    icon item of the tab, empty for the Obsidia tab
     * @param x        left edge of the icon
     * @param y        top edge of the icon
     * @param original vanilla item rendering call
     * @param tab      tab whose button is being drawn
     */
    @WrapOperation(
            method = "renderTabButton",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;II)V")
    )
    private void obsidia$renderTabIcon(GuiGraphics graphics, ItemStack stack, int x, int y, Operation<Void> original,
                                       @Local(argsOnly = true) CreativeModeTab tab) {
        if (tab == ObsidiaCreativeTab.TAB)
            graphics.blit(OBSIDIA$TAB_ICON, x, y, 0.0F, 0.0F, OBSIDIA$ICON_SIZE, OBSIDIA$ICON_SIZE, OBSIDIA$ICON_SIZE, OBSIDIA$ICON_SIZE);
        else
            original.call(graphics, stack, x, y);
    }
}
