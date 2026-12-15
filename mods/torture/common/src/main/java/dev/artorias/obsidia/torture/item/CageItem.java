package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/**
 * Item of the ground cage. A cage bound to a key keeps its lock in the item ({@code obsidia_torture:lock}) and shows
 * its name; placing it gives the lock back to the cage.
 */
public class CageItem extends BlockItem {
    /**
     * Creates the item.
     *
     * @param block      the cage block
     * @param properties item properties
     */
    public CageItem(Block block, Properties properties) {
        super(block, properties);
    }

    /**
     * Adds the name of the lock of a bound cage.
     *
     * @param stack   the cage
     * @param context tooltip context
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Lock.addTooltip(stack.get(ModDataComponents.LOCK), lines);
    }
}
