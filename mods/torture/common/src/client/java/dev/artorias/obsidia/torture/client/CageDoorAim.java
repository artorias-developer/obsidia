package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.capture.Cages;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a right click on the open door of a cage use the cage. The open door stands in the block in front of the cage,
 * where vanilla's ray never asks the cage for its shape, so the click would go through it. Searched by
 * {@link ZoneAim}; the server gets an ordinary click on the cage and does nothing more.
 */
final class CageDoorAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private CageDoorAim() {
    }

    /**
     * Looks for the open door of a cage, which stands in the block in front of its part.
     *
     * @param state  state of the part of the cage
     * @param part   position of the part
     * @param passed position of the passed block
     * @param eye    start of the ray
     * @param end    end of the ray
     * @return a hit of the cage, or {@code null} if the ray meets no door there
     */
    static @Nullable BlockHitResult findDoor(BlockState state, BlockPos part, BlockPos passed, Vec3 eye, Vec3 end) {
        Direction facing = state.getValue(CageBlock.FACING);

        if (!state.getValue(CageBlock.OPEN) || !part.relative(facing).equals(passed))
            return null;

        AABB door = CageBlock.getOpenDoor(Cages.getLowerPos(part, state), facing);
        Optional<Vec3> hit = door.clip(eye, end);

        return hit.map(point -> new BlockHitResult(ZoneAim.clampInto(part, point), facing, part, false)).orElse(null);
    }
}
