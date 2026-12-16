package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.LockedPassengers;
import dev.artorias.obsidia.torture.block.PilloryBlock;
import dev.artorias.obsidia.torture.block.entity.PilloryBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.entity.PillorySeatEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the pillory as a prison on top of the shared ones ({@link Prisons}): the prisoner is held in the boards by
 * riding an invisible seat ({@link PillorySeatEntity}). Its hands are held too, so it uses, hits and breaks nothing and
 * picks no lock, and it gets out by itself (sneaking) only while the pillory is not locked and it wears no shackles;
 * anyone else lets it out by opening an unlocked pillory, leading the prisoner away or breaking the block. Who is held is told on every
 * side from what it rides, so nothing more is stored or synced.
 */
public final class Pillories {
    /**
     * Height of a closed pillory, in blocks.
     */
    public static final double HEIGHT = 26.5 / 16.0;

    private static volatile float serverBreakHardness = Float.NaN;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Pillories() {
    }

    /**
     * Locks prisoners in pillories. Called once by the common initializer.
     */
    public static void init() {
        LockedPassengers.register(Pillories::isLockedIn);
    }

    /**
     * Tells whether an entity is held by a pillory. Costs a field read and a type check.
     *
     * @param entity the entity
     * @return {@code true} if it is in the boards of one
     */
    public static boolean isHeld(Entity entity) {
        return entity.getVehicle() instanceof PillorySeatEntity;
    }

    /**
     * Tells whether a passenger is held by a pillory it cannot leave by itself: it is shackled or the pillory is locked.
     * Told from synced state on every side.
     *
     * @param passenger the passenger
     * @param vehicle   the entity it rides
     * @return {@code true} if it cannot get out
     */
    private static boolean isLockedIn(Entity passenger, Entity vehicle) {
        return vehicle instanceof PillorySeatEntity && (passenger instanceof LivingEntity prisoner && Shackles.isShackled(prisoner) || isLocked(vehicle));
    }

    /**
     * Tells whether a vehicle is the seat of a locked pillory, so nobody can take its prisoner out without the key.
     *
     * @param vehicle the vehicle of a prisoner, or {@code null}
     * @return {@code true} for the seat of a locked pillory
     */
    public static boolean isLocked(@Nullable Entity vehicle) {
        if (!(vehicle instanceof PillorySeatEntity))
            return false;

        PilloryBlockEntity pillory = getPillory(vehicle);

        return pillory != null && pillory.isLocked();
    }

    /**
     * Returns the pillory a seat stands in.
     *
     * @param seat the seat
     * @return the block entity of the pillory, or {@code null} if it is gone
     */
    private static @Nullable PilloryBlockEntity getPillory(Entity seat) {
        return seat.level().getBlockEntity(seat.blockPosition()) instanceof PilloryBlockEntity pillory ? pillory : null;
    }

    /**
     * Returns the seats in a pillory, at most one except for a moment after a player who left in it comes back.
     *
     * @param level level of the pillory
     * @param main  position of its main part
     * @return the seats
     */
    private static List<PillorySeatEntity> getSeats(Level level, BlockPos main) {
        return level.getEntitiesOfClass(PillorySeatEntity.class, new AABB(main));
    }

    /**
     * Refuses a click of a player held by a pillory on a block, an item or an entity, on both sides. Called by the
     * loader part from the interaction events.
     *
     * @param player the clicking player
     * @return failure for a held player, otherwise passed
     */
    public static InteractionResult onHandsUsed(Player player) {
        return isHeld(player) && !player.isSpectator() ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    /**
     * Tells why an unlocked pillory cannot take a prisoner: someone else is in it, or the prisoner is a baby, too small
     * to reach the boards.
     *
     * @param level    level of the pillory
     * @param main     position of its main part
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    public static @Nullable String getFailure(Level level, BlockPos main, LivingEntity prisoner) {
        if (prisoner.isBaby())
            return "pillory_too_small";

        return getSeats(level, main).isEmpty() ? null : "pillory_occupied";
    }

    /**
     * Puts a led prisoner into the boards on the server: creates the seat, moves the prisoner onto it, looking to the
     * front, and closes the upper board, which every client then moves and sounds from the synced state.
     *
     * @param level    level of the pillory
     * @param pillory  block entity of the pillory
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    public static void hold(ServerLevel level, PrisonBlockEntity pillory, Player captor, LivingEntity prisoner) {
        PillorySeatEntity seat = new PillorySeatEntity(level, Vec3.atBottomCenterOf(pillory.getBlockPos()),
                pillory.getBlockState().getValue(PilloryBlock.FACING));

        if (!level.addFreshEntity(seat))
            return;

        prisoner.stopUsingItem();
        prisoner.setYRot(seat.getYRot());
        prisoner.setXRot(0.0F);
        prisoner.setYHeadRot(seat.getYRot());
        prisoner.startRiding(seat, true);
        Prisons.setOpen(level, pillory, captor, false);
    }

    /**
     * Lets the prisoner of a pillory out on the server and removes its seat.
     *
     * @param level level of the pillory
     * @param main  position of its main part
     */
    public static void release(Level level, BlockPos main) {
        for (PillorySeatEntity seat : getSeats(level, main)) {
            seat.ejectPassengers();
            seat.discard();
        }
    }

    /**
     * Tells whether a seat that just appeared or was loaded still belongs to a closed pillory that holds nobody else.
     * A player who left the game in a pillory comes back with the seat, while the pillory may be gone, open or taken.
     *
     * @param seat the seat
     * @return {@code true} if its prisoner stays
     */
    public static boolean isValid(PillorySeatEntity seat) {
        PilloryBlockEntity pillory = getPillory(seat);

        return pillory != null && !pillory.isOpen() && getSeats(seat.level(), pillory.getBlockPos()).size() == 1;
    }

    /**
     * Opens the pillory its prisoner has left by itself or with a captor, unless it is locked (the prisoner died or was
     * teleported away) or holds somebody else. Runs on the server once per prisoner.
     *
     * @param seat the removed seat
     */
    public static void onLeft(PillorySeatEntity seat) {
        PilloryBlockEntity pillory = getPillory(seat);

        if (pillory != null && !pillory.isLocked() && getSeats(seat.level(), pillory.getBlockPos()).isEmpty())
            Prisons.setOpen(seat.level(), pillory, null, true);
    }

    /**
     * Returns how much of a pillory a player breaks per tick: nothing for a held one, whose hands are in the boards,
     * otherwise vanilla's formula with the hardness of the {@code pillory.breakHardness} setting
     * ({@link Prisons#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player) {
        if (isHeld(player))
            return 0.0F;

        return Prisons.getDestroyProgress(state, player, serverBreakHardness, TortureConfig.get().pillory.getHardness());
    }

    /**
     * Keeps the hardness a remote server sent.
     *
     * @param hardness the server's hardness
     */
    static void setServerBreakHardness(float hardness) {
        serverBreakHardness = hardness;
    }
}
