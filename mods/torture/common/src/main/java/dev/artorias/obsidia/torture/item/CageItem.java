package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.block.CageBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Item of the cage. Used on the lower end of a vertical chain, from any side but the top, it hangs the cage on it.
 */
public class CageItem extends PrisonItem {
    /**
     * Creates the item.
     *
     * @param block      the cage
     * @param properties item properties
     */
    public CageItem(Block block, Properties properties) {
        super(block, properties);
    }

    /**
     * Moves the placement of a cage used on the lower end of a chain down, so that its top part is right below the chain.
     *
     * @param context context of the click
     * @return the context at the lower part of the hanging cage, the same one when no end of a chain was clicked, or
     * {@code null} when the cage does not fit under the chain
     */
    @Override
    public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        Direction face = context.getClickedFace();

        if (face == Direction.UP || context.replacingClickedOnBlock())
            return context;

        Level level = context.getLevel();
        BlockPos chain = context.getClickedPos().relative(face.getOpposite());

        if (!CageBlock.isChain(level.getBlockState(chain)) || CageBlock.isChain(level.getBlockState(chain.below())))
            return context;

        BlockPos lower = chain.below(CageBlock.HEIGHT);

        return level.getBlockState(lower).canBeReplaced(context) ? BlockPlaceContext.at(context, lower, Direction.DOWN) : null;
    }
}
