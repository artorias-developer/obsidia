package dev.artorias.obsidia.core.client.render;

import dev.artorias.obsidia.core.api.EasedSeat;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Eases the first-person camera to an {@link EasedSeat}. Taking the seat moves the player and turns the view at once, so the
 * camera goes there from the view of the last frame within {@value #EASE_TICKS} ticks. Only the picture is eased: the
 * player already looks and aims from the seat.
 */
public final class SeatCamera {
    private static final float EASE_TICKS = 6.0F;
    private static final float MAX_FRAME_GAP = 2.0F;
    private static final double MAX_DISTANCE_SQR = 64.0;

    private static Vec3 lastPosition = Vec3.ZERO;
    private static float lastYaw;
    private static float lastPitch;
    private static float lastTime;
    private static int lastEntity;
    private static int lastVehicle;
    private static int lastSeat = EasedSeat.NO_EASED_SEAT;

    private static Vec3 startPosition = Vec3.ZERO;
    private static float startYaw;
    private static float startPitch;
    private static float startTime;
    private static boolean easing;

    /**
     * Prevents instantiation; the class only holds the state of the one camera.
     */
    private SeatCamera() {
    }

    /**
     * Starts easing when the followed entity has taken a seat since the last frame, and tells how far it is. Not
     * after a third-person view, a change of the followed entity or a jump from far away.
     *
     * @param entity      entity the camera follows
     * @param position    position the camera belongs at
     * @param partialTick fraction of the current tick
     * @return the smoothed progress from 0 to 1, 1 when nothing is eased
     */
    public static float advance(Entity entity, Vec3 position, float partialTick) {
        float time = entity.tickCount + partialTick;
        Entity vehicle = entity.getVehicle();
        int seat = vehicle instanceof EasedSeat eased ? eased.getEasedSeat(entity) : EasedSeat.NO_EASED_SEAT;
        boolean continued = entity.getId() == lastEntity && Math.abs(time - lastTime) <= MAX_FRAME_GAP;

        if (seat == EasedSeat.NO_EASED_SEAT || !continued) {
            easing = false;
        } else if ((seat != lastSeat || vehicle.getId() != lastVehicle) && position.distanceToSqr(lastPosition) <= MAX_DISTANCE_SQR) {
            easing = true;
            startPosition = lastPosition;
            startYaw = lastYaw;
            startPitch = lastPitch;
            startTime = lastTime;
        }

        lastEntity = entity.getId();
        lastVehicle = vehicle != null ? vehicle.getId() : 0;
        lastSeat = seat;
        lastTime = time;

        if (!easing)
            return 1.0F;

        float progress = Mth.clamp((time - startTime) / EASE_TICKS, 0.0F, 1.0F);

        easing = progress < 1.0F;

        return progress * progress * (3.0F - 2.0F * progress);
    }

    /**
     * Returns the eased camera position.
     *
     * @param position position the camera belongs at
     * @param progress progress from {@link #advance}
     * @return the position to draw from
     */
    public static Vec3 easePosition(Vec3 position, float progress) {
        return startPosition.lerp(position, progress);
    }

    /**
     * Returns the eased camera yaw, turned the shorter way.
     *
     * @param yaw      yaw the camera belongs at, in degrees
     * @param progress progress from {@link #advance}
     * @return the yaw to draw with, in degrees
     */
    public static float easeYaw(float yaw, float progress) {
        return Mth.rotLerp(progress, startYaw, yaw);
    }

    /**
     * Returns the eased camera pitch.
     *
     * @param pitch    pitch the camera belongs at, in degrees
     * @param progress progress from {@link #advance}
     * @return the pitch to draw with, in degrees
     */
    public static float easePitch(float pitch, float progress) {
        return Mth.lerp(progress, startPitch, pitch);
    }

    /**
     * Remembers the view a frame is drawn with, which the next easing starts from.
     *
     * @param position camera position
     * @param yaw      camera yaw in degrees
     * @param pitch    camera pitch in degrees
     */
    public static void remember(Vec3 position, float yaw, float pitch) {
        lastPosition = position;
        lastYaw = yaw;
        lastPitch = pitch;
    }
}
