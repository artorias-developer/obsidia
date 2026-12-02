package dev.artorias.obsidia.siege.entity;

import dev.artorias.obsidia.core.mixin.MobAccessor;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import net.minecraft.SharedConstants;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;

/**
 * Vanilla bees released by a catapult beehive, marked with {@link #TAG} (saved with the bee). Until it stings, such a
 * bee stays angry ({@link StayAngryGoal}) and attacks every player it sees, not only the one it is angry at:
 * whenever it has no target it takes the nearest player it can see within its follow range (not creative, not
 * spectator), like a vanilla bee under universal anger; vanilla then makes that player the target of its anger.
 * Otherwise it stays a vanilla bee: it stings once, calms down like a vanilla bee, attacks no more and dies some time
 * later. A bee that never stings dies the configured lifetime
 * ({@link dev.artorias.obsidia.siege.config.CatapultConfig#beeLifetimeSeconds}) after it was released, so the bees of
 * many beehives never pile up in the world. Its age is saved with it ({@link HiveBee}), so unloading and loading its
 * chunk does not give it a new lifetime.
 */
public final class HiveBees {
    /**
     * Entity tag of a bee released by a beehive.
     */
    public static final String TAG = "obsidia_siege.hive_bee";
    /**
     * Key of the saved age of a bee released by a beehive, see {@link HiveBee}.
     */
    public static final String AGE_TAG = "obsidia_siege.hive_bee_age";
    /**
     * Priority of the extra target goal: after the bee's own reaction to being hurt (1), with its own anger target goal
     * (2), so neither is interrupted.
     */
    public static final int TARGET_PRIORITY = 2;
    /**
     * Priority of {@link StayAngryGoal}; it has no flags, so it runs beside every other goal.
     */
    public static final int ANGER_PRIORITY = 0;
    /**
     * Remaining anger time, in ticks, below which the anger time is started again.
     */
    public static final int ANGER_REFRESH_TICKS = 40;
    private static final int TARGET_SEARCH_CHANCE = 10;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private HiveBees() {
    }

    /**
     * Gives a marked bee its extra goals. Called by the loader part of the mod for every entity loaded on the server,
     * so a bee gets them whenever it is released or read from disk, since goals are not saved.
     *
     * @param entity entity loaded into a server level
     */
    public static void onLoad(Entity entity) {
        if (entity instanceof Bee bee && bee.getTags().contains(TAG))
            addGoals(bee);
    }

    /**
     * Adds the goal that keeps the bee angry and the goal that targets the nearest player it can see while angry; the
     * target goal looks for a player on one tick in {@code TARGET_SEARCH_CHANCE} on average, like vanilla mobs.
     *
     * @param bee a marked bee
     */
    private static void addGoals(Bee bee) {
        MobAccessor mob = (MobAccessor) bee;

        mob.obsidia$getGoalSelector().addGoal(ANGER_PRIORITY, new StayAngryGoal(bee));
        mob.obsidia$getTargetSelector().addGoal(TARGET_PRIORITY,
                new NearestAttackableTargetGoal<>(bee, Player.class, TARGET_SEARCH_CHANCE, true, false, player -> bee.isAngry()));
    }

    /**
     * Keeps a bee angry until it stings: starts its vanilla anger time again whenever less than
     * {@link #ANGER_REFRESH_TICKS} is left; after its sting the bee calms down as in vanilla and is left alone. Kills
     * the bee once its age ({@link HiveBee}) reaches its configured lifetime, which is cached and read again only when the
     * settings change. A few checks on the ticks the bee's goals are updated; no flags, so it never blocks another
     * goal.
     */
    static final class StayAngryGoal extends Goal {
        private final Bee bee;
        private int settingsVersion = -1;
        private int lifetimeTicks;

        /**
         * Creates the goal.
         *
         * @param bee bee to keep angry
         */
        StayAngryGoal(Bee bee) {
            this.bee = bee;
        }

        /**
         * Always runs.
         *
         * @return true
         */
        @Override
        public boolean canUse() {
            return true;
        }

        /**
         * Kills the bee at the end of its lifetime, otherwise restarts the anger time when it is nearly over, unless
         * the bee has stung. Killing shows the vanilla death to every client, like a bee that has stung.
         */
        @Override
        public void tick() {
            int version = SiegeConfig.FILE.getVersion();

            if (version != this.settingsVersion) {
                this.settingsVersion = version;
                this.lifetimeTicks = SiegeConfig.get().catapult.beeLifetimeSeconds * SharedConstants.TICKS_PER_SECOND;
            }

            if (((HiveBee) this.bee).obsidia$getHiveAge() >= this.lifetimeTicks) {
                this.bee.kill();
                return;
            }

            if (!this.bee.hasStung() && this.bee.getRemainingPersistentAngerTime() < ANGER_REFRESH_TICKS)
                this.bee.startPersistentAngerTimer();
        }
    }
}
