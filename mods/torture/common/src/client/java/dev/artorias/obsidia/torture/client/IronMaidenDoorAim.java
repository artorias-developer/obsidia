package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.IronMaidenBlock;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a right click on an open door of an iron maiden use it. The open doors stand in the blocks beside it, where
 * vanilla's ray never asks the iron maiden for its shape, so the click would go through them. Searched by
 * {@link ZoneAim}; the server gets an ordinary click on the iron maiden and does nothing more.
 */
final class IronMaidenDoorAim {
    private static final float OPEN_ANGLE = 115.0F * Mth.DEG_TO_RAD;
    private static final double HINGE = 9.8 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DEPTH = 8.8 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double BOTTOM = 5.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double TOP = 36.0 / ModelUnits.PIXELS_PER_BLOCK;

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private IronMaidenDoorAim() {
    }

    /**
     * Looks for the open doors of an iron maiden, which stand in the eight blocks around its column.
     *
     * @param block  the iron maiden
     * @param state  state of the part of the iron maiden
     * @param part   position of the part
     * @param passed position of the passed block
     * @param eye    start of the ray
     * @param end    end of the ray
     * @return a hit of the iron maiden, or {@code null} if the ray meets no door there
     */
    static @Nullable BlockHitResult findDoor(IronMaidenBlock block, BlockState state, BlockPos part, BlockPos passed, Vec3 eye, Vec3 end) {
        if (!state.getValue(IronMaidenBlock.OPEN) || part.equals(passed))
            return null;

        Direction facing = state.getValue(IronMaidenBlock.FACING);
        Vec3 hit = hitDoors(Vec3.atBottomCenterOf(block.getMainPos(part, state)), facing, eye, end);

        return hit == null ? null : new BlockHitResult(ZoneAim.clampInto(part, hit), facing, part, false);
    }

    /**
     * Returns where a ray first meets one of the two open doors.
     *
     * @param floor  middle of the floor of the lowest block
     * @param facing side the doors face when closed
     * @param eye    start of the ray
     * @param end    end of the ray
     * @return the point, or {@code null} if it meets none
     */
    private static @Nullable Vec3 hitDoors(Vec3 floor, Direction facing, Vec3 eye, Vec3 end) {
        double right = hitDoor(floor, facing, 1.0F, eye, end);
        double left = hitDoor(floor, facing, -1.0F, eye, end);
        double first = Math.min(right, left);

        return first > 1.0 ? null : eye.lerp(end, first);
    }

    /**
     * Returns how far along a ray it meets an open door. The ray is turned back around the hinge by the angle of the open
     * door instead of turning the door, whose box is then the one of the closed half of the front.
     *
     * @param floor  middle of the floor of the lowest block
     * @param facing side the doors face when closed
     * @param side   1 for the door on the right of the front, -1 for the one on the left
     * @param eye    start of the ray
     * @param end    end of the ray
     * @return the share of the ray, or {@link Double#MAX_VALUE} if it misses the door
     */
    private static double hitDoor(Vec3 floor, Direction facing, float side, Vec3 eye, Vec3 end) {
        Vec3 from = turnBack(eye.subtract(floor), facing, side);
        Vec3 to = turnBack(end.subtract(floor), facing, side);
        AABB closed = new AABB(-side * HINGE, BOTTOM, -DEPTH, 0.0, TOP, 0.0);
        Optional<Vec3> hit = closed.clip(from, to);

        return hit.map(point -> point.distanceTo(from) / to.distanceTo(from)).orElse(Double.MAX_VALUE);
    }

    /**
     * Brings a point into the space of a closed door: X to the right of the front and Z to the back, from the hinge.
     *
     * @param point  the point, measured from the middle of the floor
     * @param facing side the doors face when closed
     * @param side   1 for the door on the right of the front, -1 for the one on the left
     * @return the point before the door was opened
     */
    private static Vec3 turnBack(Vec3 point, Direction facing, float side) {
        Direction right = facing.getClockWise();
        double x = point.x * right.getStepX() + point.z * right.getStepZ();
        double z = -point.x * facing.getStepX() - point.z * facing.getStepZ();

        return new Vec3(x - side * HINGE, point.y, z).yRot(side * OPEN_ANGLE);
    }
}
