package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.torture.block.GuillotineBlock;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a right click hit the winch or the lever of a guillotine anywhere in their enlarged boxes
 * ({@link GuillotineBlock#getWinchZone}, {@link GuillotineBlock#getLeverZone}). Both stick out of the side of the frame
 * block, where vanilla's ray never asks the guillotine for its shape, so a click on them would go through.
 * Searched by {@link ZoneAim}; the server gets an ordinary click on the frame block, its point in the box, and checks it
 * like any other.
 */
final class GuillotineAim {
    private static final double CELL_MARGIN = 1.0E-7;

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private GuillotineAim() {
    }

    /**
     * Looks for the winch or lever box of a guillotine entered by the ray inside the passed block. The boxes reach at most
     * into the blocks beside the frame.
     *
     * @param block  the guillotine
     * @param state  state of the part of the guillotine
     * @param part   position of the part
     * @param passed position of the passed block
     * @param eye    start of the ray
     * @param end    end of the ray
     * @return a hit of the frame block holding the point, or {@code null}
     */
    static @Nullable BlockHitResult findMechanism(GuillotineBlock block, BlockState state, BlockPos part, BlockPos passed, Vec3 eye, Vec3 end) {
        BlockPos main = block.getMainPos(part, state);
        AABB cell = new AABB(passed).inflate(CELL_MARGIN);
        BlockHitResult winch = hitZone(GuillotineBlock.getWinchZone(main, state), main, cell, eye, end);

        return winch != null ? winch : hitZone(GuillotineBlock.getLeverZone(main, state), main, cell, eye, end);
    }

    /**
     * Checks whether the ray enters a box of the mechanism inside the passed block.
     *
     * @param zone the winch or lever box
     * @param main position of the main part of the guillotine
     * @param cell the passed block, grown a little so that a point on its face counts
     * @param eye  start of the ray
     * @param end  end of the ray
     * @return a hit of the frame block holding the point, or {@code null}
     */
    private static @Nullable BlockHitResult hitZone(AABB zone, BlockPos main, AABB cell, Vec3 eye, Vec3 end) {
        Optional<Vec3> point = zone.clip(eye, end);

        if (point.isEmpty() || !cell.contains(point.get()))
            return null;

        Vec3 at = point.get();
        Vec3 back = eye.subtract(at);
        BlockPos frame = at.y >= main.getY() + 1.0 ? main.above() : main;

        return new BlockHitResult(at, Direction.getNearest(back.x, back.y, back.z), frame, false);
    }
}
