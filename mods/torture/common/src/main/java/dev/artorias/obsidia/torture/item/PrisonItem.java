package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Lock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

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
     * @param stack the item
     * @param level level the tooltip is shown in, or null
     * @param lines tooltip lines to add to
     * @param flag  tooltip flags
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        Lock.addTooltip(Lock.of(stack), lines);
    }

    /**
     * Gives the lock of the item to the placed block, which is unlocked. Runs on both sides, like placing itself.
     *
     * @param pos    position of the placed part
     * @param level  level of the block
     * @param player player who places it, or null
     * @param stack  the item
     * @param state  placed state
     * @return whether the data of the block was changed
     */
    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player, ItemStack stack, BlockState state) {
        boolean changed = super.updateCustomBlockEntityTag(pos, level, player, stack, state);

        return level.getBlockEntity(pos) instanceof PrisonBlockEntity prison && applyLock(prison, stack) || changed;
    }

    /**
     * Binds a placed block to the lock of its item, if the item has one.
     *
     * @param prison block entity of the block
     * @param stack  the item
     * @return whether the item had a lock
     */
    public static boolean applyLock(PrisonBlockEntity prison, ItemStack stack) {
        Lock lock = Lock.of(stack);

        if (lock == null)
            return false;

        prison.setLock(lock);
        return true;
    }
}
