package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.block.GallowsBlock;
import java.util.Optional;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a right click on the stool kicked away from a gallows set it up again. The fallen stool lies in the block in
 * front of the gallows, where vanilla's ray never asks the gallows for its shape, so the click would go through it.
 * Searched once per click, never per frame; the server gets an ordinary click on the front of the gallows, its point on
 * the face behind the stool, and checks it like any other.
 */
public final class GallowsStoolAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private GallowsStoolAim() {
    }

    /**
     * Returns what a right click of the own player hits: the gallows whose fallen stool is in front of everything else
     * the player aims at, otherwise what vanilla found. A sneaking player with something in a hand uses the item, not
     * the gallows, so the stool is left out.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @return a hit of the gallows, or {@code aimed}
     */
    public static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed) {
        if (aimed == null || player.isSecondaryUseActive() && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()))
            return aimed;

        Vec3 eye = player.getEyePosition();
        double reach = PlayerReach.getBlockReach(player);

        if (aimed.getType() != HitResult.Type.MISS)
            reach = Math.min(reach, aimed.getLocation().distanceTo(eye));

        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        HitResult stool = BlockGetter.traverseBlocks(eye, end, player.level(), (level, pos) -> findStool(level, pos, eye, end), level -> null);

        return stool == null ? aimed : stool;
    }

    /**
     * Looks for a fallen stool lying in a block the ray passes: one of the four blocks beside it is the lowest block of
     * gallows that face it with the stool kicked away.
     *
     * @param level level of the player
     * @param pos   position of the passed block
     * @param eye   start of the ray
     * @param end   end of the ray
     * @return a hit of the gallows, or {@code null} if the ray meets no stool there
     */
    private static @Nullable BlockHitResult findStool(Level level, BlockPos pos, Vec3 eye, Vec3 end) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos part = pos.relative(facing.getOpposite());
            BlockState state = level.getBlockState(part);

            if (!(state.getBlock() instanceof GallowsBlock block) || state.getValue(GallowsBlock.HEIGHT) != 0 || !state.getValue(GallowsBlock.KICKED)
                    || state.getValue(GallowsBlock.FACING) != facing)
                continue;

            AABB stool = GallowsBlock.getFallenStool(block.getMainPos(part, state), facing);
            Optional<Vec3> hit = stool.clip(eye, end);

            if (hit.isPresent())
                return new BlockHitResult(clampInto(part, hit.get()), facing, part, false);
        }

        return null;
    }

    /**
     * Moves a point to the nearest one of a block: the server refuses a click whose point lies far from its block.
     *
     * @param pos   position of the block
     * @param point the point
     * @return the nearest point of the block
     */
    private static Vec3 clampInto(BlockPos pos, Vec3 point) {
        return new Vec3(Mth.clamp(point.x, pos.getX(), pos.getX() + 1.0), Mth.clamp(point.y, pos.getY(), pos.getY() + 1.0),
                Mth.clamp(point.z, pos.getZ(), pos.getZ() + 1.0));
    }
}
