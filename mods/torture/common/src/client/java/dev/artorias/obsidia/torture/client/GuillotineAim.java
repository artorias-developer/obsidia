package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import java.util.Optional;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a right click hit the winch or the lever of a guillotine anywhere in their enlarged boxes
 * ({@link GuillotineBlock#getWinchZone}, {@link GuillotineBlock#getLeverZone}). Both stick out of the side of the frame
 * block, where vanilla's ray never asks the guillotine for its shape, so a click on them would go through. Searched once
 * per click and once per tick by the hints, never per frame; the server gets an ordinary click on the frame block, its point in the box, and checks it
 * like any other.
 */
public final class GuillotineAim {
    private static final double CELL_MARGIN = 1.0E-7;

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private GuillotineAim() {
    }

    /**
     * Returns what a right click of the own player hits: the guillotine whose winch or lever box is in front of
     * everything else the player aims at, otherwise what vanilla found. A sneaking player with something in a hand uses
     * the item, not the guillotine, so the boxes are left out.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @return a hit of the guillotine, or {@code aimed}
     */
    public static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed) {
        return ZoneAim.aim(player, aimed, GuillotineAim::findMechanism);
    }

    /**
     * Looks for a winch or lever box entered in a block the ray passes: the boxes reach at most into the blocks beside
     * the frame, so the block itself and the four beside it are asked.
     *
     * @param level level of the player
     * @param pos   position of the passed block
     * @param eye   start of the ray
     * @param end   end of the ray
     * @return a hit of the guillotine, or {@code null} if the ray enters no box there
     */
    private static @Nullable BlockHitResult findMechanism(Level level, BlockPos pos, Vec3 eye, Vec3 end) {
        BlockHitResult hit = findMechanism(level, pos, pos, eye, end);

        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (hit == null)
                hit = findMechanism(level, pos.relative(side), pos, eye, end);
        }

        return hit;
    }

    /**
     * Looks for the winch or lever box of the guillotine one block belongs to, entered by the ray inside the passed
     * block.
     *
     * @param level  level of the player
     * @param part   position of the block that may be a part of a guillotine
     * @param passed position of the passed block
     * @param eye    start of the ray
     * @param end    end of the ray
     * @return a hit of the frame block holding the point, or {@code null}
     */
    private static @Nullable BlockHitResult findMechanism(Level level, BlockPos part, BlockPos passed, Vec3 eye, Vec3 end) {
        BlockState state = level.getBlockState(part);

        if (!(state.getBlock() instanceof GuillotineBlock block))
            return null;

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
