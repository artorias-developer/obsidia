package dev.artorias.obsidia.core.client.tooltip;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Shows a short description under the name of every Obsidia item. The text is data: an item of any Obsidia mod gets
 * a description as soon as its mod's lang files have the key {@code <item translation key>.desc}
 * (e.g. {@code item.obsidia_siege.ballista.desc}); items without that key keep the vanilla tooltip.
 */
public final class ItemDescriptions {
    private static final String NAMESPACE_PREFIX = "obsidia_";
    private static final String KEY_SUFFIX = ".desc";
    private static final int MAX_LINE_WIDTH = 200;

    /**
     * Prevents instantiation; the class only holds static logic.
     */
    private ItemDescriptions() {
    }

    /**
     * Registers the tooltip callback; called once from the core client initializer.
     */
    public static void init() {
        ItemTooltipCallback.EVENT.register(ItemDescriptions::appendDescription);
    }

    /**
     * Inserts the item's description right below its name, in gray, wrapped to {@code MAX_LINE_WIDTH} pixels because
     * vanilla tooltips never wrap long lines. Items of other mods are skipped by their registry namespace, so a
     * {@code .desc} key of another mod is never picked up.
     *
     * @param stack   hovered item stack
     * @param context unused
     * @param flag    unused
     * @param lines   tooltip lines built so far; the first one is the item name
     */
    private static void appendDescription(ItemStack stack, Item.TooltipContext context, TooltipFlag flag,
                                          List<Component> lines) {
        Item item = stack.getItem();
        if (lines.isEmpty() || !BuiltInRegistries.ITEM.getKey(item).getNamespace().startsWith(NAMESPACE_PREFIX)) {
            return;
        }
        String key = item.getDescriptionId() + KEY_SUFFIX;
        if (!I18n.exists(key)) {
            return;
        }
        List<FormattedText> wrapped = Minecraft.getInstance().font.getSplitter()
                .splitLines(Component.translatable(key), MAX_LINE_WIDTH, Style.EMPTY);
        int index = 1;
        for (FormattedText line : wrapped) {
            lines.add(index++, Component.literal(line.getString()).withStyle(ChatFormatting.GRAY));
        }
    }
}
