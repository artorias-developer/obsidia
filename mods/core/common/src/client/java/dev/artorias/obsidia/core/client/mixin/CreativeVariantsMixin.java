package dev.artorias.obsidia.core.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.core.api.ItemVariants;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import dev.artorias.obsidia.core.client.VariantPicker;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client mixin into the creative inventory for the items of the Obsidia tab that have variants ({@link ItemVariants}): their
 * slots show the next variant every second, and a right click with an empty hand opens all variants to choose from. A
 * click on the slot itself takes the variant it shows, as in vanilla. The list of shown items is changed once per second, never per frame,
 * and only while the tab is open; the server is not involved.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeVariantsMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
    @Unique
    private static final int OBSIDIA$VARIANT_MILLIS = 1000;

    @Unique
    private static final int OBSIDIA$RIGHT_BUTTON = 1;

    @Unique
    private static final Component OBSIDIA$VARIANTS_HINT =
            Component.translatable("tooltip.obsidia_core.variants").withStyle(ChatFormatting.DARK_GRAY);

    @Shadow
    private static CreativeModeTab selectedTab;

    @Shadow
    private float scrollOffs;

    /**
     * Number of the second whose variants are shown.
     */
    @Unique
    private long obsidia$second;

    /**
     * The open window with the variants of an item.
     */
    @Unique
    private @Nullable VariantPicker obsidia$picker;

    /**
     * Whether the release of a mouse button belongs to a press on the window and must not reach the slots.
     */
    @Unique
    private boolean obsidia$ownsRelease;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     *
     * @param menu      unused
     * @param inventory unused
     * @param title     unused
     */
    private CreativeVariantsMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    /**
     * Shows the next variants when a second has passed, but not while one is being chosen.
     *
     * @param info callback of the injected method, unused
     */
    @Inject(method = "containerTick", at = @At("TAIL"))
    private void obsidia$changeVariants(CallbackInfo info) {
        if (selectedTab == ObsidiaCreativeTab.TAB && this.obsidia$picker == null && Util.getMillis() / OBSIDIA$VARIANT_MILLIS != this.obsidia$second)
            obsidia$showVariants();
    }

    /**
     * Shows the current variants in a tab that was just selected.
     *
     * @param tab  selected tab
     * @param info callback of the injected method, unused
     */
    @Inject(method = "selectTab", at = @At("TAIL"))
    private void obsidia$showSelectedVariants(CreativeModeTab tab, CallbackInfo info) {
        this.obsidia$picker = null;

        if (tab == ObsidiaCreativeTab.TAB)
            obsidia$showVariants();
    }

    /**
     * Shows the current variants in a tab whose contents vanilla has rebuilt.
     *
     * @param items display items of the selected tab
     * @param info  callback of the injected method, unused
     */
    @Inject(method = "refreshCurrentTabContents", at = @At("TAIL"))
    private void obsidia$showRefreshedVariants(Collection<ItemStack> items, CallbackInfo info) {
        this.obsidia$picker = null;

        if (selectedTab == ObsidiaCreativeTab.TAB)
            obsidia$showVariants();
    }

    /**
     * Takes the clicked variant and closes the window, closes it on a click beside it, or opens it on a right click on an item
     * with variants. Shift takes a full stack.
     *
     * @param mouseX mouse x on the screen
     * @param mouseY mouse y on the screen
     * @param button pressed mouse button
     * @param info   callback of the injected method, set to handled if the click was for the window
     */
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void obsidia$clickVariant(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> info) {
        this.obsidia$ownsRelease = false;

        if (this.obsidia$picker != null) {
            ItemStack variant = this.obsidia$picker.getHovered(mouseX, mouseY);

            if (!variant.isEmpty())
                this.menu.setCarried(variant.copyWithCount(hasShiftDown() ? variant.getMaxStackSize() : 1));

            this.obsidia$picker = null;
        } else {
            if (button != OBSIDIA$RIGHT_BUTTON || !this.menu.getCarried().isEmpty() || obsidia$getHoveredVariants().isEmpty())
                return;

            this.obsidia$picker = new VariantPicker(obsidia$getHoveredVariants(), this.leftPos + this.hoveredSlot.x, this.topPos + this.hoveredSlot.y,
                    this.width, this.height);
        }

        this.obsidia$ownsRelease = true;
        info.setReturnValue(true);
    }

    /**
     * Keeps the release after a click for the window from the slots, where it would put the taken item down.
     *
     * @param mouseX mouse x on the screen
     * @param mouseY mouse y on the screen
     * @param button released mouse button
     * @param info   callback of the injected method, set to handled after a click for the window
     */
    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void obsidia$releaseVariant(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> info) {
        if (!this.obsidia$ownsRelease)
            return;

        this.obsidia$ownsRelease = false;
        info.setReturnValue(true);
    }

    /**
     * Closes the window when the items are scrolled away under it.
     *
     * @param mouseX  mouse x on the screen
     * @param mouseY  mouse y on the screen
     * @param scrollX horizontal scrolling
     * @param scrollY vertical scrolling
     * @param info    callback of the injected method, unused
     */
    @Inject(method = "mouseScrolled", at = @At("HEAD"))
    private void obsidia$closeOnScroll(double mouseX, double mouseY, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> info) {
        this.obsidia$picker = null;
    }

    /**
     * Leaves out the tooltip of the slot under the open window.
     *
     * @param screen   this screen
     * @param graphics GUI graphics the tooltip is drawn with
     * @param mouseX   mouse x on the screen
     * @param mouseY   mouse y on the screen
     * @param original vanilla tooltip call
     */
    @WrapOperation(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;renderTooltip(Lnet/minecraft/client/gui/GuiGraphics;II)V")
    )
    private void obsidia$hideTooltip(CreativeModeInventoryScreen screen, GuiGraphics graphics, int mouseX, int mouseY, Operation<Void> original) {
        if (this.obsidia$picker == null)
            original.call(screen, graphics, mouseX, mouseY);
    }

    /**
     * Draws the open window.
     *
     * @param graphics    GUI graphics to draw with
     * @param mouseX      mouse x on the screen
     * @param mouseY      mouse y on the screen
     * @param partialTick unused
     * @param info        callback of the injected method, unused
     */
    @Inject(method = "render", at = @At("TAIL"))
    private void obsidia$renderPicker(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
        if (this.obsidia$picker != null)
            this.obsidia$picker.render(graphics, mouseX, mouseY);
    }

    /**
     * Tells in the tooltip of an item with variants how to choose one.
     *
     * @param lines lines of the tooltip
     * @param stack the item
     * @return the lines with the hint
     */
    @ModifyReturnValue(method = "getTooltipFromContainerItem", at = @At("RETURN"))
    private List<Component> obsidia$addVariantsHint(List<Component> lines, ItemStack stack) {
        if (obsidia$getHoveredVariants().isEmpty())
            return lines;

        List<Component> longer = new ArrayList<>(lines);

        longer.add(OBSIDIA$VARIANTS_HINT);
        return longer;
    }

    /**
     * Returns the variants of the item under the mouse if its slot is one of the Obsidia tab.
     *
     * @return the variants, empty if there are none
     */
    @Unique
    private List<ItemStack> obsidia$getHoveredVariants() {
        if (selectedTab != ObsidiaCreativeTab.TAB || this.hoveredSlot == null || this.hoveredSlot.container == this.minecraft.player.getInventory())
            return List.of();

        return ItemVariants.get(this.hoveredSlot.getItem());
    }

    /**
     * Puts the variants of the current second into the list of the tab and its slots.
     */
    @Unique
    private void obsidia$showVariants() {
        this.obsidia$second = Util.getMillis() / OBSIDIA$VARIANT_MILLIS;

        for (int index = 0; index < this.menu.items.size(); index++) {
            List<ItemStack> variants = ItemVariants.get(this.menu.items.get(index));

            if (!variants.isEmpty())
                this.menu.items.set(index, variants.get((int) (this.obsidia$second % variants.size())));
        }

        this.menu.scrollTo(this.scrollOffs);
    }
}
