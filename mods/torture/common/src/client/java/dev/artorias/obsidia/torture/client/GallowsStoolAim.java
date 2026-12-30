package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.torture.block.GallowsBlock;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a right click on the stool kicked away from a gallows set it up again. The fallen stool lies in the block in
 * front of the gallows, where vanilla's ray never asks the gallows for its shape, so the click would go through it.
 * Searched by {@link ZoneAim}; the server gets an ordinary click on the front of the gallows, its point on
 * the face behind the stool, and checks it like any other.
 */
final class GallowsStoolAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private GallowsStoolAim() {
    }

    /**
     * Looks for the stool kicked away from a gallows, which lies in the block in front of its lowest part.
     *
     * @param block  the gallows
     * @param state  state of the part of the gallows
     * @param part   position of the part
     * @param passed position of the passed block
     * @param eye    start of the ray
     * @param end    end of the ray
     * @return a hit of the gallows, or {@code null} if the ray meets no stool there
     */
    static @Nullable BlockHitResult findStool(GallowsBlock block, BlockState state, BlockPos part, BlockPos passed, Vec3 eye, Vec3 end) {
        Direction facing = state.getValue(GallowsBlock.FACING);

        if (state.getValue(GallowsBlock.HEIGHT) != 0 || !state.getValue(GallowsBlock.KICKED) || !part.relative(facing).equals(passed))
            return null;

        AABB stool = GallowsBlock.getFallenStool(block.getMainPos(part, state), facing);
        Optional<Vec3> hit = stool.clip(eye, end);

        return hit.map(point -> new BlockHitResult(ZoneAim.clampInto(part, point), facing, part, false)).orElse(null);
    }
}
