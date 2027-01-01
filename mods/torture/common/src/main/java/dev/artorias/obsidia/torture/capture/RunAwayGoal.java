package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.mixin.MobAccessor;
import java.util.EnumSet;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a mob that got out of a prison block alone run {@value #DISTANCE} blocks away from it, before anything else it
 * wants. It is added to the mob when it gets out and taken off again when the mob is far enough, was caught or has not made
 * it in {@value #MAX_TICKS} ticks, so other mobs cost nothing. Mobs with a brain (villagers, piglins) walk where their
 * walk target says, which it sets; the others are sent by their navigation. Not saved: a mob unloaded on the run stays there.
 */
final class RunAwayGoal extends Goal {
    private static final int DISTANCE = 20;
    private static final int MAX_TICKS = 600;
    private static final int STEP = 12;
    private static final int STEP_HEIGHT = 7;
    private static final int TRIES = 5;
    private static final double SPEED = 1.3;
    private static final float BRAIN_SPEED = 0.8F;
    private static final double REACHED = 2.0;
    private static final int REPATH_TICKS = 10;
    private static final double PLAYER_RANGE = 16.0;
    private static final double DOORSTEP = 1.5;

    private final PathfinderMob mob;
    private final Vec3 prison;
    private final Vec3 doorstep;
    private final boolean hasBrain;
    private final long endAt;
    private @Nullable Vec3 target;
    private @Nullable WalkTarget walkTarget;
    private long nextPathAt;

    /**
     * Creates the goal of one mob.
     *
     * @param mob    the mob
     * @param prison where it got out
     * @param front  side the front of the prison faces
     */
    private RunAwayGoal(PathfinderMob mob, Vec3 prison, Direction front) {
        this.mob = mob;
        this.prison = prison;
        this.doorstep = prison.add(front.getStepX() * DOORSTEP, 0.0, front.getStepZ() * DOORSTEP);
        this.hasBrain = mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED);
        this.endAt = mob.level().getGameTime() + MAX_TICKS;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /**
     * Makes a mob run away, once it is off its seat. Mobs that find no paths, like slimes, stay.
     *
     * @param mob    the mob
     * @param prison where it got out
     * @param front  side the front of the prison faces
     */
    static void start(Mob mob, Vec3 prison, Direction front) {
        if (!(mob instanceof PathfinderMob walker))
            return;

        walker.setTarget(null);
        LeavingGoals.give(walker, new RunAwayGoal(walker, prison, front));
    }

    /**
     * Tells whether the mob still has to run.
     *
     * @return {@code false} once it is far enough, caught or out of time
     */
    @Override
    public boolean canUse() {
        return !this.mob.isPassenger() && !this.mob.isLeashed() && this.mob.level().getGameTime() < this.endAt
                && this.mob.distanceToSqr(this.prison) < DISTANCE * DISTANCE;
    }

    /**
     * Keeps the way out of a cage steered every tick.
     *
     * @return {@code true}
     */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /**
     * Walks a caged mob straight out of the door, since no path leads out of the block of a cage; then picks the next place when the last one is reached or the way there ended, and keeps the mob going there.
     */
    @Override
    public void tick() {
        if (Cages.isInCage(this.mob)) {
            this.mob.getMoveControl().setWantedPosition(this.doorstep.x, this.mob.getY(), this.doorstep.z, SPEED);
            return;
        }

        long time = this.mob.level().getGameTime();
        boolean arrived = this.target == null || this.mob.distanceToSqr(this.target) < REACHED * REACHED;

        if (time >= this.nextPathAt && (arrived || this.mob.getNavigation().isDone())) {
            this.nextPathAt = time + REPATH_TICKS;
            this.target = findPlace();
            this.walkTarget = this.target == null || !this.hasBrain ? null : new WalkTarget(this.target, BRAIN_SPEED, 1);

            if (this.target != null && !this.hasBrain)
                this.mob.getNavigation().moveTo(this.target.x, this.target.y, this.target.z, SPEED);
        }

        if (this.walkTarget != null)
            this.mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, this.walkTarget);
    }

    /**
     * Finds a place to run to, farther from the prison and as far as possible from the nearest player.
     *
     * @return the place, or {@code null} if none was found this time
     */
    private @Nullable Vec3 findPlace() {
        Player player = this.mob.level().getNearestPlayer(this.mob, PLAYER_RANGE);
        double from = this.mob.distanceToSqr(this.prison);
        double best = -1.0;
        Vec3 place = null;

        for (int i = 0; i < TRIES; i++) {
            Vec3 found = DefaultRandomPos.getPosAway(this.mob, STEP, STEP_HEIGHT, this.prison);

            if (found == null || found.distanceToSqr(this.prison) <= from)
                continue;

            double worth = player == null ? found.distanceToSqr(this.prison) : player.distanceToSqr(found);

            if (worth > best) {
                best = worth;
                place = found;
            }
        }

        return place;
    }

    /**
     * Stops the mob and takes the goal off it, after the goals of this tick are done.
     */
    @Override
    public void stop() {
        MinecraftServer server = this.mob.getServer();

        this.mob.getNavigation().stop();

        if (this.hasBrain)
            this.mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);

        if (server != null)
            server.tell(new TickTask(server.getTickCount(), () -> ((MobAccessor) this.mob).obsidia$getGoalSelector().removeGoal(this)));
    }
}
