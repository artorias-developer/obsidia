package dev.artorias.obsidia.torture.forge.mixin;

import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Tells Forge how much room a prison takes when drawn: it skips block entities out of view and takes the collision box of the main
 * block for their size, while a prison is several blocks high and wide.
 */
@Mixin(PrisonBlockEntity.class)
public abstract class PrisonBlockEntityMixin extends BlockEntity {
    @Unique
    private static final double OBSIDIA$REACH = 5.0;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     *
     * @param type  type of the block entity
     * @param pos   position of the block
     * @param state state of the block
     */
    private PrisonBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * Returns a box that holds every part of the prison, whichever way it faces.
     *
     * @return the box
     */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(getBlockPos()).inflate(OBSIDIA$REACH);
    }
}
