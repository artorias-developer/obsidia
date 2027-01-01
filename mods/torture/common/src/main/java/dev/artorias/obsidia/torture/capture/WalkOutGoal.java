package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.mixin.MobAccessor;
import java.util.EnumSet;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Lets a mob walk calmly out of a cage somebody opened, before anything else it wants: the paths of vanilla do not see the
 * walls around it and lead through them. It is added to the mob when the cage lets it go and taken off again when the mob is
 * outside, was caught or has not made it in {@value #MAX_TICKS} ticks, so other mobs cost nothing. Not saved.
 */
final class WalkOutGoal extends Goal {
    private static final int PRIORITY = -1;
    private static final int MAX_TICKS = 100;
    private static final int MAX_DROP = 3;
    private static final double WALK_SPEED = 0.18;
    private static final double DOORSTEP = 1.5;
    private static final double OUTSIDE = 1.2;

    private final PathfinderMob mob;
    private final Vec3 cage;
    private final Vec3 doorstep;
    private final double speed;
    private final long endAt;

    /**
     * Creates the goal of one mob. All walk at the same slow pace: the own speed of some, like villagers, is a run.
     *
     * @param mob   the mob
     * @param cage  middle of the floor of the cage
     * @param front side the door faces
     */
    private WalkOutGoal(PathfinderMob mob, Vec3 cage, Direction front) {
        this.mob = mob;
        this.cage = cage;
        this.doorstep = cage.add(front.getStepX() * DOORSTEP, 0.0, front.getStepZ() * DOORSTEP);
        this.speed = Math.min(1.0, WALK_SPEED / mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
        this.endAt = mob.level().getGameTime() + MAX_TICKS;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /**
     * Makes a mob walk out, once it is off its seat. It stays if something stands in front of the door or the ground there is
     * more than {@value #MAX_DROP} blocks down, as under a hanging cage. Mobs that find no paths, like slimes, stay too.
     *
     * @param mob   the mob
     * @param cage  middle of the floor of the cage
     * @param front side the door faces
     */
    static void start(Mob mob, Vec3 cage, Direction front) {
        if (!(mob instanceof PathfinderMob walker))
            return;

        AABB ahead = walker.getBoundingBox().move(front.getStepX(), 0.0, front.getStepZ());

        if (!touchesBlocks(walker, ahead) && touchesBlocks(walker, ahead.expandTowards(0.0, -MAX_DROP, 0.0)))
            ((MobAccessor) walker).obsidia$getGoalSelector().addGoal(PRIORITY, new WalkOutGoal(walker, cage, front));
    }

    /**
     * Tells whether a box touches the collision shape of any block.
     *
     * @param mob the mob the shapes are asked for
     * @param box the box
     * @return {@code true} if it does
     */
    private static boolean touchesBlocks(Mob mob, AABB box) {
        for (VoxelShape shape : mob.level().getBlockCollisions(mob, box)) {
            if (!shape.isEmpty())
                return true;
        }

        return false;
    }

    /**
     * Tells whether the mob still has to walk.
     *
     * @return {@code false} once it is outside, caught or out of time
     */
    @Override
    public boolean canUse() {
        double x = this.mob.getX() - this.cage.x;
        double z = this.mob.getZ() - this.cage.z;

        return !this.mob.isPassenger() && !this.mob.isLeashed() && this.mob.level().getGameTime() < this.endAt && x * x + z * z < OUTSIDE * OUTSIDE;
    }

    /**
     * Keeps the way steered every tick.
     *
     * @return {@code true}
     */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /**
     * Walks the mob straight out of the door, without the path something else, like the brain of a villager, has found.
     */
    @Override
    public void tick() {
        this.mob.getNavigation().stop();
        this.mob.getLookControl().setLookAt(this.doorstep.x, this.mob.getEyeY(), this.doorstep.z);
        this.mob.getMoveControl().setWantedPosition(this.doorstep.x, this.mob.getY(), this.doorstep.z, this.speed);
    }

    /**
     * Takes the goal off the mob, after the goals of this tick are done.
     */
    @Override
    public void stop() {
        MinecraftServer server = this.mob.getServer();

        if (server != null)
            server.tell(new TickTask(server.getTickCount(), () -> ((MobAccessor) this.mob).obsidia$getGoalSelector().removeGoal(this)));
    }
}
