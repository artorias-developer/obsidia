package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import dev.artorias.obsidia.torture.capture.Lock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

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
     * @param level   level the tooltip is shown in, or null
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        Lock.addTooltip(Lock.of(stack), lines);
    }

    /**
     * Gives the lock of the item to the placed cage, which is unlocked. Runs on both sides, like placing itself.
     *
     * @param pos    position of the placed lower half
     * @param level  level of the cage
     * @param player player who places it, or null
     * @param stack  the item
     * @param state  placed state
     * @return whether the data of the cage was changed
     */
    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player, ItemStack stack, BlockState state) {
        boolean changed = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        Lock lock = Lock.of(stack);

        if (lock == null || !(level.getBlockEntity(pos) instanceof CageBlockEntity cage))
            return changed;

        cage.setLock(lock);
        return true;
    }
}
