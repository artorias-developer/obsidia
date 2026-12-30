package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.IronMaidenBlock;
import dev.artorias.obsidia.torture.block.entity.IronMaidenBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.IronMaidenSeatEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.network.s2c.BreakHardness;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the iron maiden as a prison on top of the shared ones ({@link Prisons}): a led prisoner is put in through the
 * open doors and held between them on an invisible seat ({@link IronMaidenSeatEntity}) until somebody closes them. When
 * the second door is shut, one scheduled block tick kills it by the {@code obsidia_torture:iron_maiden} damage, credited
 * to whoever closed them. Its drops lie in the middle of the floor. Nobody else is hurt: the doors do not close while
 * somebody stands inside.
 */
public final class IronMaidens {
    /**
     * Height of the floor of an iron maiden above its lowest block, in blocks.
     */
    public static final double FLOOR = 5.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Height of an entity that still fits inside without looking out of the head, in blocks.
     */
    public static final double INNER_HEIGHT = 35.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Damage type of the spikes.
     */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ObsidiaTorture.REGISTRAR.id("iron_maiden"));

    private static volatile @Nullable BreakHardness serverBreakHardness;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private IronMaidens() {
    }

    /**
     * Tells whether an entity is held by an iron maiden. Costs a field read and a type check.
     *
     * @param entity the entity
     * @return {@code true} if it stands in one
     */
    public static boolean isHeld(Entity entity) {
        return entity.getVehicle() instanceof IronMaidenSeatEntity;
    }

    /**
     * Tells why an unlocked iron maiden cannot take a prisoner: the prisoner is a baby, below the spikes, or someone else
     * is inside.
     *
     * @param level    level of the iron maiden
     * @param lowest   position of its lowest part
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    public static @Nullable String getFailure(Level level, BlockPos lowest, LivingEntity prisoner) {
        if (prisoner.isBaby())
            return "iron_maiden_too_small";

        return Prisons.getSeats(level, lowest).isEmpty() && isEmpty(level, lowest, prisoner) ? null : "iron_maiden_occupied";
    }

    /**
     * Tells whether nobody stands in an iron maiden, also half in the doorway, so its doors close through no one. One
     * entity search per click that would close them.
     *
     * @param level   level of the iron maiden
     * @param lowest  position of its lowest part
     * @param ignored an entity that does not count, or {@code null}
     * @return {@code true} if no living entity but a spectator or a prisoner on a seat is in its blocks
     */
    public static boolean isEmpty(Level level, BlockPos lowest, @Nullable Entity ignored) {
        AABB column = new AABB(lowest).expandTowards(0.0, IronMaidenBlock.HEIGHT - 1.0, 0.0);

        return level.getEntities(ignored, column, entity -> entity instanceof LivingEntity && !entity.isSpectator()
                && !(entity.getVehicle() instanceof PrisonSeatEntity)).isEmpty();
    }

    /**
     * Puts a led prisoner in on the server: puts it on a new seat, looking to the front, between the doors, which stay
     * open; everyone near hears it.
     *
     * @param level    level of the iron maiden
     * @param maiden   block entity of the iron maiden
     * @param prisoner the led prisoner
     */
    public static void hold(ServerLevel level, PrisonBlockEntity maiden, LivingEntity prisoner) {
        if (Prisons.putOnSeat(level, prisoner,
                new IronMaidenSeatEntity(level, maiden.getBlockPos(), maiden.getBlockState().getValue(IronMaidenBlock.FACING))))
            Shackles.playAt(prisoner, SoundEvents.ARMOR_EQUIP_LEATHER, PrisonSeatEntity.SIT_PITCH);
    }

    /**
     * Starts the execution on the server when the doors close on a prisoner: schedules the moment they are shut. Notes the
     * closing on the block and on the seat it holds, so a player who was away meanwhile is not taken for one they shut on
     * ({@link IronMaidenSeatEntity#canHold}). One entity search per closing.
     *
     * @param level  level of the iron maiden
     * @param maiden block entity of the iron maiden
     * @param player player who closed the doors, or {@code null}
     */
    public static void onClosed(ServerLevel level, PrisonBlockEntity maiden, @Nullable Player player) {
        if (!(maiden instanceof IronMaidenBlockEntity closing))
            return;

        BlockPos lowest = maiden.getBlockPos();
        long time = level.getGameTime();
        boolean occupied = false;

        closing.setShutAt(time);

        for (PrisonSeatEntity seat : Prisons.getSeats(level, lowest)) {
            if (seat.isVehicle() && seat instanceof IronMaidenSeatEntity held) {
                held.setShutAt(time);
                occupied = true;
            }
        }

        if (!occupied)
            return;

        closing.setExecutioner(player == null ? null : player.getUUID());
        level.scheduleTick(lowest, maiden.getBlockState().getBlock(), IronMaidenBlockEntity.HIT_TICKS);
    }

    /**
     * Lets a prisoner whose shackles were opened go out of open doors: nothing holds it there any more, and no click could
     * let it out without closing them. Runs on the server once per opened shackles.
     *
     * @param prisoner the prisoner without shackles
     */
    static void onUnshackled(LivingEntity prisoner) {
        if (!(prisoner.getVehicle() instanceof IronMaidenSeatEntity seat))
            return;

        PrisonBlockEntity maiden = seat.getPrison();

        if (maiden != null && maiden.isOpen())
            prisoner.stopRiding();
    }

    /**
     * Ends a movement of the doors at its scheduled tick: shut ones kill the prisoner, if any, open ones let out one
     * that survived.
     *
     * @param level  level of the iron maiden
     * @param lowest position of its lowest part
     * @param state  state of the lowest part
     */
    public static void onDoorTick(ServerLevel level, BlockPos lowest, BlockState state) {
        if (state.getValue(IronMaidenBlock.OPEN)) {
            Prisons.release(level, lowest);
            return;
        }

        if (!(level.getBlockEntity(lowest) instanceof IronMaidenBlockEntity maiden))
            return;

        UUID executioner = maiden.getExecutioner();

        maiden.setExecutioner(null);

        for (PrisonSeatEntity seat : Prisons.getSeats(level, lowest)) {
            for (Entity passenger : seat.getPassengers()) {
                if (passenger instanceof LivingEntity prisoner)
                    Prisons.execute(level, prisoner, executioner == null ? null : level.getPlayerByUUID(executioner), DAMAGE);
            }
        }
    }

    /**
     * Kills the prisoner at once if the doors are closing on it and are not shut yet. The tick scheduled for that moment
     * finds nobody then.
     *
     * @param level  level of the iron maiden
     * @param lowest position of its lowest part
     */
    public static void killNow(ServerLevel level, BlockPos lowest) {
        BlockState state = level.getBlockState(lowest);

        if (state.getBlock() instanceof IronMaidenBlock && !state.getValue(IronMaidenBlock.OPEN)
                && level.getBlockTicks().hasScheduledTick(lowest, state.getBlock()))
            onDoorTick(level, lowest, state);
    }

    /**
     * Returns how far a prisoner taller than the inside (a wither skeleton) stands in the base, so its head does not look
     * out of the head of the iron maiden.
     *
     * @param prisoner the prisoner
     * @return the depth of its feet under the floor, in blocks
     */
    public static double getSink(Entity prisoner) {
        return Mth.clamp(prisoner.getBbHeight() - INNER_HEIGHT, 0.0, FLOOR);
    }

    /**
     * Returns how much of an iron maiden a player breaks per tick: nothing for a held one, whose hands are bound, otherwise
     * vanilla's formula with the hardness of the {@code ironMaiden.breakHardness} setting, or of
     * {@code ironMaiden.occupiedBreakHardness} while a prisoner is held in it ({@link Prisons#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param lowest position of the lowest part
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player, BlockPos lowest) {
        if (Prisons.isHeld(player))
            return 0.0F;

        return Prisons.getDestroyProgress(state, player, serverBreakHardness, TortureConfig.get().ironMaiden,
                Prisons.isOccupied(player.level(), lowest));
    }

    /**
     * Keeps the hardness a remote server sent, or forgets it when the client plays on its own server.
     *
     * @param hardness the server's hardnesses, or {@code null} to use the own settings
     */
    static void setServerBreakHardness(@Nullable BreakHardness hardness) {
        serverBreakHardness = hardness;
    }
}
