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
 * Item of a block that holds a prisoner (the pillory, the guillotine, the iron maiden, and the cage, see {@link CageItem}). One bound to a key keeps its lock in the item ({@code obsidia_torture:lock}) and shows
 * its name; placing it gives the lock back to the block.
 */
public class PrisonItem extends BlockItem {
    /**
     * Creates the item.
     *
     * @param block      the block
     * @param properties item properties
     */
    public PrisonItem(Block block, Properties properties) {
        super(block, properties);
    }

    /**
     * Adds the name of the lock of a bound block.
     *
     * @param stack   the item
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
