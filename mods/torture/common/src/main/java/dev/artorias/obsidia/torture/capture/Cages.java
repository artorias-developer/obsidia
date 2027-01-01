package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.CageSeatEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.network.s2c.BreakHardness;
import dev.artorias.obsidia.torture.registry.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the cage as a prison on top of the shared ones ({@link Prisons}): the prisoner stands in the middle on an
 * invisible seat ({@link CageSeatEntity}), turning but not walking, with free hands, and the door closes behind it, the
 * shackles staying on; opening the door lets it out; daylight does not burn a mob inside; a player inside can never break the cage, and anyone outside breaks
 * it with the hardness of the {@code cage.breakHardness} setting, or of {@code cage.occupiedBreakHardness} while a
 * prisoner is held in it, unless {@code cage.breakable} is off.
 */
public final class Cages {
    private static final double INNER_MARGIN = 2.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * Height of the floor of a cage above its lower block, in blocks.
     */
    public static final double FLOOR = 2.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double ROOF = 40.5 / ModelUnits.PIXELS_PER_BLOCK;

    private static volatile @Nullable BreakHardness serverBreakHardness;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Cages() {
    }

    /**
     * Returns the position of the lower part of a cage, which holds its block entity.
     *
     * @param pos   position of any part
     * @param state state of that part
     * @return the position of the lower part
     */
    public static BlockPos getLowerPos(BlockPos pos, BlockState state) {
        return pos.below(state.getValue(CageBlock.PART).ordinal());
    }

    /**
     * Returns the space inside a cage, between its walls, its floor and its roof.
     *
     * @param lower position of the lower part
     * @return the inner box
     */
    public static AABB getInside(BlockPos lower) {
        return new AABB(lower.getX() + INNER_MARGIN, lower.getY() + FLOOR, lower.getZ() + INNER_MARGIN,
                lower.getX() + 1 - INNER_MARGIN, lower.getY() + ROOF, lower.getZ() + 1 - INNER_MARGIN);
    }

    /**
     * Tells whether an entity stands inside a cage: its block position is one of the cage's parts.
     *
     * @param entity the entity
     * @param lower  position of the lower part
     * @return {@code true} if the entity is inside
     */
    public static boolean isInside(Entity entity, BlockPos lower) {
        BlockPos pos = entity.blockPosition();

        return pos.getX() == lower.getX() && pos.getZ() == lower.getZ()
                && pos.getY() >= lower.getY() && pos.getY() < lower.getY() + CageBlock.HEIGHT;
    }

    /**
     * Tells whether an entity is held on the seat of a cage. Costs a field read and a type check.
     *
     * @param entity the entity
     * @return {@code true} if it rides such a seat
     */
    public static boolean isCaged(Entity entity) {
        return entity.getVehicle() instanceof CageSeatEntity;
    }

    /**
     * Tells whether an entity stands inside any cage. One block lookup.
     *
     * @param entity the entity
     * @return {@code true} if it is inside a cage
     */
    public static boolean isInCage(Entity entity) {
        return entity.level().getBlockState(entity.blockPosition()).getBlock() instanceof CageBlock;
    }

    /**
     * Lets the prisoner of an opened cage out on the server; a mob walks out of the door ({@link WalkOutGoal}).
     *
     * @param level level of the cage
     * @param lower position of the lower part
     */
    public static void letOut(Level level, BlockPos lower) {
        for (PrisonSeatEntity seat : Prisons.getSeats(level, lower)) {
            Entity prisoner = seat.getFirstPassenger();

            seat.ejectPassengers();
            seat.discard();

            if (prisoner instanceof Mob mob)
                WalkOutGoal.start(mob, seat.position(), seat.getDirection());
        }
    }

    /**
     * Returns how much of a cage a player breaks per tick: nothing from inside, otherwise vanilla's formula with the
     * hardness of the setting for an empty or an occupied cage ({@link Prisons#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param pos    position of the broken part
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player, BlockPos pos) {
        BlockPos lower = getLowerPos(pos, state);

        if (isInside(player, lower))
            return 0.0F;

        return Prisons.getDestroyProgress(state, player, serverBreakHardness, TortureConfig.get().cage,
                Prisons.isOccupied(player.level(), lower));
    }

    /**
     * Keeps the hardness a remote server sent, or forgets it when the client plays on its own server.
     *
     * @param hardness the server's hardnesses, or {@code null} to use the own settings
     */
    static void setServerBreakHardness(@Nullable BreakHardness hardness) {
        serverBreakHardness = hardness;
    }

    /**
     * Tells whether an open cage can close: whoever stands in it, also half in the doorway, must be one living entity
     * the cage can hold ({@link ModTags#CAGEABLE}, not led, not a spectator), which then goes back onto the seat
     * ({@link #onClosed}), and nobody else may be in it while a prisoner is still seated. Otherwise the door would
     * close through somebody. One entity search per click that would close the door.
     *
     * @param level level of the cage
     * @param lower position of the lower part
     * @return {@code true} if the door can close
     */
    public static boolean canClose(Level level, BlockPos lower) {
        List<LivingEntity> inside = getStandingInside(level, lower);

        if (inside.isEmpty())
            return true;

        if (inside.size() > 1 || Prisons.isOccupied(level, lower))
            return false;

        LivingEntity entity = inside.getFirst();

        return !entity.isPassenger() && entity.getType().is(ModTags.CAGEABLE);
    }

    /**
     * Puts whoever still stands in a cage that just closed back onto a new seat in the middle, facing the door. Runs on
     * the server only; {@link #canClose} let the door close, so it is at most one entity the cage can hold.
     *
     * @param level level of the cage
     * @param cage  block entity of the cage
     */
    public static void onClosed(ServerLevel level, PrisonBlockEntity cage) {
        BlockPos lower = cage.getBlockPos();
        List<LivingEntity> inside = getStandingInside(level, lower);

        if (inside.size() != 1 || Prisons.isOccupied(level, lower))
            return;

        LivingEntity prisoner = inside.getFirst();

        if (prisoner.isPassenger() || !prisoner.getType().is(ModTags.CAGEABLE))
            return;

        prisoner.clearFire();
        Prisons.putOnSeat(level, prisoner, new CageSeatEntity(level, lower, cage.getBlockState().getValue(CageBlock.FACING)));
    }

    /**
     * Returns the living entities that are not spectators and stand at least partly in a cage, the seated prisoner
     * left out.
     *
     * @param level level of the cage
     * @param lower position of the lower part
     * @return the entities
     */
    private static List<LivingEntity> getStandingInside(Level level, BlockPos lower) {
        AABB column = new AABB(lower.getX(), lower.getY(), lower.getZ(), lower.getX() + 1, lower.getY() + CageBlock.HEIGHT,
                lower.getZ() + 1);

        return level.getEntitiesOfClass(LivingEntity.class, column, entity -> !entity.isSpectator() && !isCaged(entity));
    }

    /**
     * Tells why an unlocked cage cannot take a prisoner: someone else is inside.
     *
     * @param level    level of the cage
     * @param lower    position of the lower part
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    public static @Nullable String getFailure(Level level, BlockPos lower, LivingEntity prisoner) {
        return level.getEntities(prisoner, getInside(lower), entity -> entity instanceof LivingEntity).isEmpty() ? null : "cage_occupied";
    }

    /**
     * Puts a led prisoner into a cage on the server: puts out its fire, puts it on a new seat in the middle of the floor
     * facing the door and closes the door, which every client then swings and sounds from the synced state.
     *
     * @param level    level of the cage
     * @param cage     block entity of the cage
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    public static void cage(ServerLevel level, PrisonBlockEntity cage, Player captor, LivingEntity prisoner) {
        prisoner.clearFire();
        Prisons.seat(level, cage, captor, prisoner,
                new CageSeatEntity(level, cage.getBlockPos(), cage.getBlockState().getValue(CageBlock.FACING)));
    }
}
