package dev.artorias.obsidia.core.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.api.ModOrder;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client mixin into the creative inventory: draws the mod emblem texture as the Obsidia tab icon and adds sub-tabs
 * on the left side of the Obsidia tab. Vanilla tab icons can only be item stacks, and registering a fake item just
 * for the icon would leak it into commands and item list mods, so the icon is a GUI texture drawn in place of the
 * item. The first sub-tab, with the core emblem, shows every item; each next one shows only the items of one
 * Obsidia mod, in {@link ModOrder} whatever order the mods load in, with the {@code creative_tab} texture of that mod as its
 * icon. The title of the tab is the name of the selected mod. The sub-tabs only filter the items the client already has,
 * so the server is not involved.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
    @Unique
    private static final String OBSIDIA$TAB_ICON_PATH = "textures/gui/sprites/creative_tab.png";

    @Unique
    private static final ResourceLocation OBSIDIA$TAB_ICON = ObsidiaCore.REGISTRAR.id(OBSIDIA$TAB_ICON_PATH);

    @Unique
    private static final ResourceLocation OBSIDIA$RECIPE_BOOK = new ResourceLocation("textures/gui/recipe_book.png");

    @Unique
    private static final int OBSIDIA$SUB_TAB_U = 153;

    @Unique
    private static final int OBSIDIA$SELECTED_SUB_TAB_U = 188;

    @Unique
    private static final int OBSIDIA$SUB_TAB_V = 2;

    @Unique
    private static final String OBSIDIA$ALL_ITEMS_KEY = "itemGroup." + ObsidiaCore.MOD_ID + ".all";

    @Unique
    private static final int OBSIDIA$ICON_SIZE = 16;

    @Unique
    private static final int OBSIDIA$SUB_TAB_WIDTH = 35;

    @Unique
    private static final int OBSIDIA$SUB_TAB_HEIGHT = 27;

    @Unique
    private static final int OBSIDIA$SUB_TAB_OFFSET_X = -30;

    @Unique
    private static final int OBSIDIA$SUB_TAB_OFFSET_Y = 3;

    @Unique
    private static final int OBSIDIA$SELECTED_SUB_TAB_SHIFT = 2;

    @Unique
    private static final int OBSIDIA$SUB_TAB_ICON_X = 9;

    @Unique
    private static final int OBSIDIA$SUB_TAB_ICON_Y = 5;

    @Unique
    private static final int OBSIDIA$MIN_SUB_TABS = 2;

    @Unique
    private static final int OBSIDIA$NONE = -1;

    @Unique
    private static final int OBSIDIA$LEFT_BUTTON = 0;

    /**
     * Mod id whose items the Obsidia tab shows, the core id for every item. Static like the selected vanilla tab, so
     * the choice survives reopening the inventory.
     */
    @Unique
    private static String obsidia$selectedNamespace = ObsidiaCore.MOD_ID;

    @Shadow
    private static CreativeModeTab selectedTab;

    /**
     * Mod ids of the sub-tabs in display order, the core first and the others in {@link ModOrder}, rebuilt whenever the screen
     * fills the Obsidia tab.
     */
    @Unique
    private final List<String> obsidia$namespaces = new ArrayList<>();

    /**
     * Tooltips of the sub-tabs, in the order of {@link #obsidia$namespaces}, rebuilt with it instead of on every frame.
     */
    @Unique
    private final List<Component> obsidia$tooltips = new ArrayList<>();

    /**
     * Icon sprites of the sub-tabs, in the order of {@link #obsidia$namespaces}, rebuilt with it instead of on every frame.
     */
    @Unique
    private final List<ResourceLocation> obsidia$icons = new ArrayList<>();

    /**
     * Title of the selected sub-tab, renewed together with the sub-tab list instead of on every frame.
     */
    @Unique
    private Component obsidia$title = Component.empty();

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     *
     * @param menu      unused
     * @param inventory unused
     * @param title     unused
     */
    private CreativeModeInventoryScreenMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory,
                                             Component title) {
        super(menu, inventory, title);
    }

    /**
     * Vanilla tab selection, which refills the item grid from the selected tab.
     *
     * @param tab tab to select
     */
    @Shadow
    private void selectTab(CreativeModeTab tab) {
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

    /**
     * Filters the items put into the grid when a tab is selected.
     *
     * @param tab      tab being selected
     * @param original vanilla display item getter
     * @return items of the selected sub-tab for the Obsidia tab, all display items for any other tab
     */
    @WrapOperation(
            method = "selectTab",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CreativeModeTab;getDisplayItems()Ljava/util/Collection;")
    )
    private Collection<ItemStack> obsidia$filterSelectedTab(CreativeModeTab tab, Operation<Collection<ItemStack>> original) {
        Collection<ItemStack> items = original.call(tab);

        return tab == ObsidiaCreativeTab.TAB ? obsidia$filter(items) : items;
    }

    /**
     * Filters the items put back into the grid when vanilla rebuilds the contents of the selected tab.
     *
     * @param items display items of the selected tab
     * @return items of the selected sub-tab for the Obsidia tab, the given items for any other tab
     */
    @ModifyVariable(method = "refreshCurrentTabContents", at = @At("HEAD"), argsOnly = true)
    private Collection<ItemStack> obsidia$filterRefreshedTab(Collection<ItemStack> items) {
        return selectedTab == ObsidiaCreativeTab.TAB ? obsidia$filter(items) : items;
    }

    /**
     * Titles the Obsidia tab with the name of the selected sub-tab: the tab's own for every item, else the mod's.
     *
     * @param tab      selected tab
     * @param original vanilla tab name getter
     * @return title of the selected sub-tab for the Obsidia tab, the name of any other tab
     */
    @WrapOperation(
            method = "renderLabels",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CreativeModeTab;getDisplayName()Lnet/minecraft/network/chat/Component;")
    )
    private Component obsidia$titleSubTab(CreativeModeTab tab, Operation<Component> original) {
        return tab == ObsidiaCreativeTab.TAB ? obsidia$title : original.call(tab);
    }

    /**
     * Draws the sub-tabs over the left edge of the Obsidia tab background.
     *
     * @param graphics    GUI graphics the sub-tabs are drawn with
     * @param partialTick unused
     * @param mouseX      unused
     * @param mouseY      unused
     * @param info        callback of the injected method, unused
     */
    @Inject(method = "renderBg", at = @At("TAIL"))
    private void obsidia$renderSubTabs(GuiGraphics graphics, float partialTick, int mouseX, int mouseY, CallbackInfo info) {
        if (!obsidia$hasSubTabs())
            return;

        for (int index = 0; index < obsidia$namespaces.size(); index++) {
            String namespace = obsidia$namespaces.get(index);
            boolean selected = namespace.equals(obsidia$selectedNamespace);
            int x = leftPos + OBSIDIA$SUB_TAB_OFFSET_X - (selected ? OBSIDIA$SELECTED_SUB_TAB_SHIFT : 0);
            int y = obsidia$subTabY(index);

            graphics.blit(OBSIDIA$RECIPE_BOOK, x, y, selected ? OBSIDIA$SELECTED_SUB_TAB_U : OBSIDIA$SUB_TAB_U,
                    OBSIDIA$SUB_TAB_V, OBSIDIA$SUB_TAB_WIDTH, OBSIDIA$SUB_TAB_HEIGHT);
            graphics.blit(obsidia$icons.get(index), x + OBSIDIA$SUB_TAB_ICON_X,
                    y + OBSIDIA$SUB_TAB_ICON_Y, 0.0F, 0.0F, OBSIDIA$ICON_SIZE, OBSIDIA$ICON_SIZE, OBSIDIA$ICON_SIZE, OBSIDIA$ICON_SIZE);
        }
    }

    /**
     * Shows the name of the hovered sub-tab: "all" for the core one, the mod's name for the others.
     *
     * @param graphics    GUI graphics the tooltip is drawn with
     * @param mouseX      mouse x on the screen
     * @param mouseY      mouse y on the screen
     * @param partialTick unused
     * @param info        callback of the injected method, unused
     */
    @Inject(method = "render", at = @At("TAIL"))
    private void obsidia$renderSubTabTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
                                             CallbackInfo info) {
        int index = obsidia$hoveredSubTab(mouseX, mouseY);

        if (index == OBSIDIA$NONE)
            return;

        graphics.renderTooltip(font, obsidia$tooltips.get(index), mouseX, mouseY);
    }

    /**
     * Swallows the press on a sub-tab, like vanilla does for its tabs, so it does not reach the slots.
     *
     * @param mouseX mouse x on the screen
     * @param mouseY mouse y on the screen
     * @param button pressed mouse button
     * @param info   callback of the injected method, set to handled on a sub-tab
     */
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void obsidia$pressSubTab(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> info) {
        if (button == OBSIDIA$LEFT_BUTTON && obsidia$hoveredSubTab(mouseX, mouseY) != OBSIDIA$NONE)
            info.setReturnValue(true);
    }

    /**
     * Selects the released sub-tab and refills the grid through the vanilla tab selection, which also scrolls it back
     * to the top.
     *
     * @param mouseX mouse x on the screen
     * @param mouseY mouse y on the screen
     * @param button released mouse button
     * @param info   callback of the injected method, set to handled on a sub-tab
     */
    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void obsidia$selectSubTab(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> info) {
        int index = button == OBSIDIA$LEFT_BUTTON ? obsidia$hoveredSubTab(mouseX, mouseY) : OBSIDIA$NONE;

        if (index == OBSIDIA$NONE)
            return;

        obsidia$selectedNamespace = obsidia$namespaces.get(index);
        selectTab(ObsidiaCreativeTab.TAB);
        info.setReturnValue(true);
    }

    /**
     * Keeps a click on a sub-tab from counting as a click outside the window, which would drop the carried item.
     *
     * @param mouseX mouse x on the screen
     * @param mouseY mouse y on the screen
     * @param left   left edge of the window
     * @param top    top edge of the window
     * @param button mouse button
     * @param info   callback of the injected method, set to {@code false} on a sub-tab
     */
    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void obsidia$keepSubTabInside(double mouseX, double mouseY, int left, int top, int button,
                                          CallbackInfoReturnable<Boolean> info) {
        if (obsidia$hoveredSubTab(mouseX, mouseY) != OBSIDIA$NONE)
            info.setReturnValue(false);
    }

    /**
     * Rebuilds the sub-tab list with their tooltips and icons from the items of the Obsidia tab, renews the title and keeps those of the selected sub-tab. A selected
     * mod that no longer has items falls back to every item.
     *
     * @param items every display item of the Obsidia tab
     * @return items of the selected sub-tab
     */
    @Unique
    private Collection<ItemStack> obsidia$filter(Collection<ItemStack> items) {
        obsidia$namespaces.clear();
        obsidia$namespaces.add(ObsidiaCore.MOD_ID);

        for (ItemStack stack : items) {
            String namespace = obsidia$namespace(stack);

            if (!obsidia$namespaces.contains(namespace))
                obsidia$namespaces.add(namespace);
        }

        obsidia$namespaces.subList(1, obsidia$namespaces.size()).sort(ModOrder.COMPARATOR);
        obsidia$tooltips.clear();
        obsidia$icons.clear();

        for (int index = 0; index < obsidia$namespaces.size(); index++) {
            String namespace = obsidia$namespaces.get(index);

            obsidia$tooltips.add(Component.translatable(index == 0 ? OBSIDIA$ALL_ITEMS_KEY : "itemGroup." + namespace));
            obsidia$icons.add(new ResourceLocation(namespace, OBSIDIA$TAB_ICON_PATH));
        }

        if (!obsidia$namespaces.contains(obsidia$selectedNamespace))
            obsidia$selectedNamespace = ObsidiaCore.MOD_ID;

        obsidia$title = Component.translatable("itemGroup." + obsidia$selectedNamespace);

        if (obsidia$selectedNamespace.equals(ObsidiaCore.MOD_ID))
            return items;

        List<ItemStack> filtered = new ArrayList<>();

        for (ItemStack stack : items) {
            if (obsidia$namespace(stack).equals(obsidia$selectedNamespace))
                filtered.add(stack);
        }

        return filtered;
    }

    /**
     * Returns the namespace of an item's id, which is the id of the mod that registered it.
     *
     * @param stack stack of the item
     * @return namespace of the item id
     */
    @Unique
    private static String obsidia$namespace(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
    }

    /**
     * Returns whether the sub-tabs are shown: only in the Obsidia tab and only when it holds items of more than one
     * mod.
     *
     * @return whether the sub-tabs are shown
     */
    @Unique
    private boolean obsidia$hasSubTabs() {
        return selectedTab == ObsidiaCreativeTab.TAB && obsidia$namespaces.size() >= OBSIDIA$MIN_SUB_TABS;
    }

    /**
     * Returns the top edge of a sub-tab on the screen.
     *
     * @param index index of the sub-tab
     * @return top edge of the sub-tab
     */
    @Unique
    private int obsidia$subTabY(int index) {
        return topPos + OBSIDIA$SUB_TAB_OFFSET_Y + index * OBSIDIA$SUB_TAB_HEIGHT;
    }

    /**
     * Finds the sub-tab under the mouse.
     *
     * @param mouseX mouse x on the screen
     * @param mouseY mouse y on the screen
     * @return index of the hovered sub-tab, or {@code OBSIDIA$NONE}
     */
    @Unique
    private int obsidia$hoveredSubTab(double mouseX, double mouseY) {
        if (!obsidia$hasSubTabs())
            return OBSIDIA$NONE;

        int left = leftPos + OBSIDIA$SUB_TAB_OFFSET_X - OBSIDIA$SELECTED_SUB_TAB_SHIFT;

        if (mouseX < left || mouseX >= leftPos)
            return OBSIDIA$NONE;

        for (int index = 0; index < obsidia$namespaces.size(); index++) {
            int top = obsidia$subTabY(index);

            if (mouseY >= top && mouseY < top + OBSIDIA$SUB_TAB_HEIGHT)
                return index;
        }

        return OBSIDIA$NONE;
    }
}
