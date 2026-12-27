package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.capture.Cages;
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
 * Lets a right click on the open door of a cage use the cage. The open door stands in the block in front of the cage,
 * where vanilla's ray never asks the cage for its shape, so the click would go through it. Searched once per click and once per tick by the
 * hints, never per frame; the server gets an ordinary click on the cage and does nothing more.
 */
public final class CageDoorAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private CageDoorAim() {
    }

    /**
     * Returns what a right click of the own player hits: the cage whose open door is in front of everything else the
     * player aims at, otherwise what vanilla found. A sneaking player with something in a hand uses the item, not the
     * cage, so the door is left out.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @return a hit of the cage, or {@code aimed}
     */
    public static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed) {
        return ZoneAim.aim(player, aimed, CageDoorAim::findDoor);
    }

    /**
     * Looks for an open door standing in a block the ray passes: one of the four blocks beside it is an open cage that
     * faces it.
     *
     * @param level level of the player
     * @param pos   position of the passed block
     * @param eye   start of the ray
     * @param end   end of the ray
     * @return a hit of the cage, or {@code null} if the ray meets no door there
     */
    private static @Nullable BlockHitResult findDoor(Level level, BlockPos pos, Vec3 eye, Vec3 end) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos cage = pos.relative(facing.getOpposite());
            BlockState state = level.getBlockState(cage);

            if (!(state.getBlock() instanceof CageBlock) || !state.getValue(CageBlock.OPEN) || state.getValue(CageBlock.FACING) != facing)
                continue;

            AABB door = CageBlock.getOpenDoor(Cages.getLowerPos(cage, state), facing);
            Optional<Vec3> hit = door.clip(eye, end);

            if (hit.isPresent())
                return new BlockHitResult(ZoneAim.clampInto(cage, hit.get()), facing, cage, false);
        }

        return null;
    }
}
