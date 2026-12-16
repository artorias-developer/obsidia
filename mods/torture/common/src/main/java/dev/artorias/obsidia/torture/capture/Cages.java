package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.block.CagePart;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the cage as a prison on top of the shared ones ({@link Prisons}): the prisoner stands inside and the
 * door closes behind it, the shackles staying on; daylight does not burn a mob inside; a player inside can never break the cage, and anyone outside breaks
 * it with the hardness of the {@code cage.breakHardness} setting, unless {@code cage.breakable} is off.
 */
public final class Cages {
    private static final double INNER_MARGIN = 2.0 / 16.0;
    private static final double FLOOR = 2.0 / 16.0;
    private static final double ROOF = 40.5 / 16.0;

    private static volatile float serverBreakHardness = Float.NaN;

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
     * Tells whether an entity stands inside any cage. One block lookup.
     *
     * @param entity the entity
     * @return {@code true} if it is inside a cage
     */
    public static boolean isInCage(Entity entity) {
        return entity.level().getBlockState(entity.blockPosition()).getBlock() instanceof CageBlock;
    }

    /**
     * Returns how much of a cage a player breaks per tick: nothing from inside, otherwise vanilla's formula with the
     * hardness of the setting ({@link Prisons#getDestroyProgress}).
     *
     * @param state  state of the broken part
     * @param player the player
     * @param pos    position of the broken part
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player, BlockPos pos) {
        if (isInside(player, getLowerPos(pos, state)))
            return 0.0F;

        return Prisons.getDestroyProgress(state, player, serverBreakHardness, TortureConfig.get().cage.getHardness());
    }

    /**
     * Keeps the hardness a remote server sent.
     *
     * @param hardness the server's hardness
     */
    static void setServerBreakHardness(float hardness) {
        serverBreakHardness = hardness;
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
     * Puts a led prisoner into a cage on the server: lets it go, puts out its fire, moves it to the middle of the floor
     * facing the door and closes the door, which every client then swings and sounds from the synced state.
     *
     * @param level    level of the cage
     * @param cage     block entity of the cage
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    public static void cage(ServerLevel level, PrisonBlockEntity cage, Player captor, LivingEntity prisoner) {
        BlockPos lower = cage.getBlockPos();

        prisoner.stopRiding();
        prisoner.clearFire();
        prisoner.teleportTo(level, lower.getX() + 0.5, lower.getY() + FLOOR, lower.getZ() + 0.5, Set.of(),
                cage.getBlockState().getValue(CageBlock.FACING).toYRot(), 0.0F);
        Prisons.setOpen(level, cage, captor, false);
    }
}
