package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.ObsidiaNetworking;
import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.network.s2c.CageHardnessPayload;
import dev.artorias.obsidia.torture.registry.ModTags;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Rules of the ground cage as a prison: a captor leading a prisoner of {@code obsidia_torture:cageable} puts it inside
 * with a right click on the cage and the door closes behind it, the shackles staying on; a locked cage cannot be
 * opened; a player inside can never break the cage, and anyone outside breaks it with the hardness of the
 * {@code cage.breakHardness} setting, which every client gets from the server once when joining.
 */
public final class Cages {
    private static final double INNER_MARGIN = 2.0 / 16.0;
    private static final double FLOOR = 2.0 / 16.0;
    private static final double INNER_HEIGHT = 2.0;
    private static final int CORRECT_TOOL_DIVISOR = 30;
    private static final int WRONG_TOOL_DIVISOR = 100;

    private static volatile float serverBreakHardness = Float.NaN;
    private static Consumer<BlockPos> cageQuestion = pos -> {
    };

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Cages() {
    }

    /**
     * Returns the position of the lower half of a cage, which holds its block entity.
     *
     * @param pos   position of either half
     * @param state state of that half
     * @return the position of the lower half
     */
    public static BlockPos getLowerPos(BlockPos pos, BlockState state) {
        return state.getValue(CageBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    /**
     * Returns the block entity of the cage at a position.
     *
     * @param level level of the cage
     * @param pos   position of either half
     * @return the block entity of its lower half, or {@code null} if there is no cage
     */
    public static @Nullable CageBlockEntity getCage(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof CageBlock))
            return null;

        return level.getBlockEntity(getLowerPos(pos, state)) instanceof CageBlockEntity cage ? cage : null;
    }

    /**
     * Returns the space inside a cage, between its walls, its floor and its roof.
     *
     * @param lower position of the lower half
     * @return the inner box
     */
    public static AABB getInside(BlockPos lower) {
        return new AABB(lower.getX() + INNER_MARGIN, lower.getY() + FLOOR, lower.getZ() + INNER_MARGIN,
                lower.getX() + 1 - INNER_MARGIN, lower.getY() + INNER_HEIGHT, lower.getZ() + 1 - INNER_MARGIN);
    }

    /**
     * Tells whether an entity stands inside a cage: its block position is one of the cage's halves.
     *
     * @param entity the entity
     * @param lower  position of the lower half
     * @return {@code true} if the entity is inside
     */
    public static boolean isInside(Entity entity, BlockPos lower) {
        BlockPos pos = entity.blockPosition();

        return pos.getX() == lower.getX() && pos.getZ() == lower.getZ()
                && (pos.getY() == lower.getY() || pos.getY() == lower.getY() + 1);
    }

    /**
     * Returns how much of a cage a player breaks per tick: nothing from inside, otherwise vanilla's formula with the
     * hardness of the setting. A client uses the hardness its server sent, so its prediction matches the server.
     *
     * @param state  state of the broken half
     * @param player the player
     * @param pos    position of the broken half
     * @return the progress per tick, 1 for a whole block
     */
    public static float getDestroyProgress(BlockState state, Player player, BlockPos pos) {
        if (isInside(player, getLowerPos(pos, state)))
            return 0.0F;

        float hardness = player.level().isClientSide && !Float.isNaN(serverBreakHardness)
                ? serverBreakHardness : TortureConfig.get().cage.breakHardness;

        return player.getDestroySpeed(state) / hardness / (player.hasCorrectToolForDrops(state) ? CORRECT_TOOL_DIVISOR : WRONG_TOOL_DIVISOR);
    }

    /**
     * Keeps the hardness a remote server sent. Called by the client.
     *
     * @param hardness the server's hardness
     */
    public static void setServerBreakHardness(float hardness) {
        serverBreakHardness = hardness;
    }

    /**
     * Sends the hardness to a player who joins. Called by the loader part once per join; one small packet.
     *
     * @param player the joining player
     */
    public static void onJoin(ServerPlayer player) {
        ObsidiaNetworking.sendToPlayer(player, new CageHardnessPayload(TortureConfig.get().cage.breakHardness));
    }

    /**
     * Tells why a captor cannot put the prisoner they lead, one of {@code obsidia_torture:cageable}, into a cage: the
     * cage is locked or someone else is inside. Both sides decide the same from synced state.
     *
     * @param level    level of the cage
     * @param lower    position of the lower half
     * @param cage     block entity of the cage
     * @param prisoner the led prisoner
     * @return the name of the failure message, or {@code null} if the prisoner can go in
     */
    public static @Nullable String getCageFailure(Level level, BlockPos lower, CageBlockEntity cage, LivingEntity prisoner) {
        if (cage.isLocked())
            return "cage_locked";

        return level.getEntities(prisoner, getInside(lower), entity -> entity instanceof LivingEntity).isEmpty() ? null : "cage_occupied";
    }

    /**
     * Sets what asks the captor whether to take the shackles off before caging. Called by the client initializer,
     * because common code cannot reference client screens; on a dedicated server nothing is set.
     *
     * @param question opens the question on the client, given the position of the clicked cage
     */
    public static void setCageQuestion(Consumer<BlockPos> question) {
        cageQuestion = question;
    }

    /**
     * Handles a captor's click that would put the led prisoner into the cage at a position. Both sides decide the same
     * from synced state; when the prisoner can go in, the client asks whether to take the shackles off
     * ({@code CagePrisonerPayload} carries the answer) and the server waits for it, otherwise the server tells the
     * captor why it cannot.
     *
     * @param captor   the captor
     * @param pos      position of either half of the cage
     * @param prisoner the led prisoner
     * @return passed if there is no cage or the prisoner is not one of {@code obsidia_torture:cageable}, failure if the
     * cage cannot take it now, otherwise consumed
     */
    public static InteractionResult onCageClick(Player captor, BlockPos pos, LivingEntity prisoner) {
        InteractionResult check = check(captor, pos, prisoner);

        if (check == InteractionResult.SUCCESS && captor.level().isClientSide)
            cageQuestion.accept(pos.immutable());

        return check == InteractionResult.SUCCESS ? InteractionResult.CONSUME : check;
    }

    /**
     * Tells whether the led prisoner can go into the cage at a position now, telling the captor why not on the server.
     *
     * @param captor   the captor
     * @param pos      position of either half of the cage
     * @param prisoner the led prisoner
     * @return passed if there is no cage or the prisoner is not one of {@code obsidia_torture:cageable}, failure if the
     * cage cannot take it now, otherwise success
     */
    public static InteractionResult check(Player captor, BlockPos pos, LivingEntity prisoner) {
        Level level = captor.level();
        CageBlockEntity cage = getCage(level, pos);

        if (cage == null || !prisoner.getType().is(ModTags.CAGEABLE))
            return InteractionResult.PASS;

        String failure = getCageFailure(level, cage.getBlockPos(), cage, prisoner);

        if (failure != null)
            return level.isClientSide ? InteractionResult.FAIL : Shackles.fail(captor, failure);

        return InteractionResult.SUCCESS;
    }

    /**
     * Returns the cage a captor's click on the prisoner they lead points at behind the prisoner: the block of the
     * captor's view within block reach, if it is a cage. One block ray per click on the own prisoner.
     *
     * @param captor the captor
     * @return position of the cage, or {@code null}
     */
    public static @Nullable BlockPos findCageBehind(Player captor) {
        if (captor.pick(PlayerReach.getBlockReach(captor), 1.0F, false) instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK && getCage(captor.level(), hit.getBlockPos()) != null)
            return hit.getBlockPos();

        return null;
    }

    /**
     * Puts a led prisoner into a cage on the server: lets it go, moves it to the middle of the floor facing the door and
     * closes the door, which every client then swings and sounds from the synced state.
     *
     * @param level    level of the cage
     * @param lower    position of the lower half
     * @param state    state of the lower half
     * @param captor   the captor
     * @param prisoner the led prisoner
     */
    public static void cage(ServerLevel level, BlockPos lower, BlockState state, Player captor, LivingEntity prisoner) {
        prisoner.stopRiding();
        prisoner.teleportTo(level, lower.getX() + 0.5, lower.getY() + FLOOR, lower.getZ() + 0.5, Set.of(),
                state.getValue(CageBlock.FACING).toYRot(), 0.0F);

        if (state.getValue(CageBlock.OPEN)) {
            level.setBlock(lower, state.setValue(CageBlock.OPEN, false), Block.UPDATE_ALL);
            level.gameEvent(captor, GameEvent.BLOCK_CLOSE, lower);
        }
    }
}
