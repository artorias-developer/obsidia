package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import java.util.Optional;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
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
 * per click, never per frame; the server gets an ordinary click on the frame block, its point in the box, and checks it
 * like any other.
 */
public final class GuillotineAim {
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
        if (aimed == null || player.isSecondaryUseActive() && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()))
            return aimed;

        Vec3 eye = player.getEyePosition();
        double reach = PlayerReach.getBlockReach(player);

        if (aimed.getType() != HitResult.Type.MISS)
            reach = Math.min(reach, aimed.getLocation().distanceTo(eye));

        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        HitResult mechanism = BlockGetter.traverseBlocks(eye, end, player.level(), (level, pos) -> findMechanism(level, pos, eye, end), level -> null);

        return mechanism == null ? aimed : mechanism;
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
        AABB cell = new AABB(passed).inflate(1.0E-7);

        for (AABB zone : new AABB[]{GuillotineBlock.getWinchZone(main, state), GuillotineBlock.getLeverZone(main, state)}) {
            Optional<Vec3> point = zone.clip(eye, end);

            if (point.isPresent() && cell.contains(point.get())) {
                Vec3 at = point.get();
                Vec3 back = eye.subtract(at);
                BlockPos frame = at.y >= main.getY() + 1.0 ? main.above() : main;

                return new BlockHitResult(at, Direction.getNearest(back.x, back.y, back.z), frame, false);
            }
        }

        return null;
    }
}
