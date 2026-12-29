package dev.artorias.obsidia.torture.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.artorias.obsidia.torture.block.GallowsBlock;
import dev.artorias.obsidia.torture.block.GuillotineBlade;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.block.IronMaidenBlock;
import dev.artorias.obsidia.torture.block.PrisonBlock;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.LockDifficulty;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import dev.artorias.obsidia.torture.registry.ModBlocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Subcommands of {@link TortureTestCommand} that show every prison with every mob it takes. {@code /obsidia_torture
 * spawn <cage|pillory|guillotine|gallows|burning_stake|iron_maiden|all>} places one prison, locked if it has a lock,
 * with a shackled prisoner for each mob that can be imprisoned in a square in front of the player, {@code all} one
 * square of each kind, the cages and the pillories side by side, the guillotines and the gallows behind them, the
 * burning stakes and the iron maidens behind those, and gives the player one key for all of them. An iron maiden shuts
 * on its prisoner at once, so it never holds one. {@code /obsidia_torture live <...>} places the same and puts the
 * guillotines, the gallows, the burning stakes and the iron maidens on autopilot ({@link PrisonAutopilot}): they
 * execute their prisoners, get ready again and take a new one, over and over. {@code /obsidia_torture escape <...>}
 * places the same without the iron maidens, not locked and each kind also with a test player ({@link TestPlayers}),
 * whose prisoners get out alone and are put back in, over and over ({@link EscapeAutopilot}). {@code /obsidia_torture
 * clear} removes everything these placed in the player's level, with its drops and keys, and every prison part around
 * the player left without its main part.
 */
final class PrisonTestCommand {
    private static final String PRISONER_TAG = "obsidia_torture.test_prisoner";
    private static final int SPACING = 3;
    private static final int START_DISTANCE = 4;
    private static final int GROUP_GAP = 2;
    private static final double DROPS_AROUND = 8.0;
    private static final Kind CAGE = new Kind("cage", ModBlocks.CAGE, 1, UnaryOperator.identity());
    private static final Kind PILLORY = new Kind("pillory", ModBlocks.PILLORY, 2, UnaryOperator.identity());
    private static final Kind GUILLOTINE = new Kind("guillotine", ModBlocks.GUILLOTINE, 1,
            state -> state.setValue(GuillotineBlock.BLADE, GuillotineBlade.UP));
    private static final Kind GALLOWS = new Kind("gallows", ModBlocks.GALLOWS, -2, UnaryOperator.identity());
    private static final Kind BURNING_STAKE = new Kind("burning_stake", ModBlocks.BURNING_STAKE, -2, UnaryOperator.identity());
    private static final Kind IRON_MAIDEN = new Kind("iron_maiden", ModBlocks.IRON_MAIDEN, 1, state -> state.setValue(IronMaidenBlock.OPEN, true));
    private static final List<Kind> KINDS = List.of(CAGE, PILLORY, GUILLOTINE, GALLOWS, BURNING_STAKE, IRON_MAIDEN);
    private static final List<List<Kind>> ALL_LAYOUT = List.of(List.of(CAGE, PILLORY), List.of(GUILLOTINE, GALLOWS),
            List.of(BURNING_STAKE, IRON_MAIDEN));

    /**
     * Prevents instantiation; the class only holds the static subcommands.
     */
    private PrisonTestCommand() {
    }

    /**
     * Builds the {@code spawn} subcommand with one child per kind of prison and {@code all}.
     *
     * @return the subcommand
     */
    static LiteralArgumentBuilder<CommandSourceStack> spawnCommand() {
        return placing("spawn", Mode.HOLD);
    }

    /**
     * Builds the {@code live} subcommand with one child per kind of prison and {@code all}.
     *
     * @return the subcommand
     */
    static LiteralArgumentBuilder<CommandSourceStack> liveCommand() {
        return placing("live", Mode.EXECUTE);
    }

    /**
     * Builds the {@code escape} subcommand with one child per kind of prison and {@code all}.
     *
     * @return the subcommand
     */
    static LiteralArgumentBuilder<CommandSourceStack> escapeCommand() {
        return placing("escape", Mode.ESCAPE);
    }

    /**
     * Builds a subcommand placing prisons, with one child per kind of prison and {@code all}.
     *
     * @param name subcommand name
     * @param mode what the placed prisons do
     * @return the subcommand
     */
    private static LiteralArgumentBuilder<CommandSourceStack> placing(String name, Mode mode) {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal(name);

        for (Kind kind : KINDS) {
            if (kind == IRON_MAIDEN && mode == Mode.ESCAPE)
                continue;

            command.then(Commands.literal(kind.name()).executes(context -> spawn(context, List.of(List.of(kind)), mode)));
        }

        return command.then(Commands.literal("all").executes(context -> spawn(context, ALL_LAYOUT, mode)));
    }

    /**
     * Builds the {@code clear} subcommand.
     *
     * @return the subcommand
     */
    static LiteralArgumentBuilder<CommandSourceStack> clearCommand() {
        return Commands.literal("clear").executes(PrisonTestCommand::clear);
    }

    /**
     * Places the prisons with their prisoners in squares in front of the player, one square of each kind, facing the
     * player, and gives the player the key of their common lock. A square has as many columns as rows (the square root
     * of the number of prisoners, rounded up), {@value #SPACING} blocks apart. The squares follow a layout of rows, each
     * row of kinds side by side: rows start {@value #START_DISTANCE} blocks in front of the player, each right behind the
     * deepest square of the row before, squares go to the right, each right after the one before, all
     * {@value #GROUP_GAP} blocks apart.
     *
     * @param context command context
     * @param layout  rows of kinds of prisons to place
     * @param mode    what the placed prisons do
     * @return number of prisons placed with a prisoner
     * @throws CommandSyntaxException when the command is not run by a player
     */
    private static int spawn(CommandContext<CommandSourceStack> context, List<List<Kind>> layout, Mode mode) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Direction forward = player.getDirection();
        Lock lock = new Lock(UUID.randomUUID(), TortureTestCommand.DEFAULT_NAME, LockDifficulty.MEDIUM);
        int rowAhead = START_DISTANCE;
        int placed = 0;

        for (List<Kind> row : layout) {
            int side = 0;
            int rowDepth = 0;

            for (Kind kind : row) {
                if (kind == IRON_MAIDEN && mode == Mode.ESCAPE)
                    continue;

                List<LivingEntity> prisoners = new ArrayList<>(createPrisoners(player.serverLevel(), kind));

                if (mode == Mode.ESCAPE)
                    prisoners.addFirst(TestPlayers.join(player.serverLevel(), player.blockPosition()));

                int columns = Mth.ceil(Math.sqrt(prisoners.size()));

                for (int i = 0; i < prisoners.size(); i++) {
                    BlockPos column = player.blockPosition()
                            .relative(forward, rowAhead + i / columns * SPACING)
                            .relative(forward.getClockWise(), side + i % columns * SPACING);

                    if (place(player, kind, column, prisoners.get(i), lock, mode))
                        placed++;
                }

                rowDepth = Math.max(rowDepth, Mth.ceil((double) prisoners.size() / Math.max(columns, 1)) * SPACING + GROUP_GAP);
                side += columns * SPACING + GROUP_GAP;
            }

            rowAhead += rowDepth;
        }

        if (placed > 0)
            player.getInventory().placeItemBackInInventory(Shackles.createKey(lock));

        int total = placed;

        context.getSource().sendSuccess(() -> Component.literal("Placed " + total + " prisons with prisoners"), true);
        return total;
    }

    /**
     * Creates one mob of every type the kind of prison can hold ({@link PrisonBlock#getPrisoners}), not added to the
     * level yet. Types that are no mobs, like the player, are left out.
     *
     * @param level level of the mobs
     * @param kind  kind of prison
     * @return the mobs, in the order of the tag
     */
    private static List<Mob> createPrisoners(ServerLevel level, Kind kind) {
        List<Mob> prisoners = new ArrayList<>();

        for (Holder<EntityType<?>> type : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(((PrisonBlock) kind.block()).getPrisoners())) {
            if (type.value().create(level) instanceof Mob mob)
                prisoners.add(mob);
        }

        return prisoners;
    }

    /**
     * Places a prison on the ground and puts a prisoner into it the way a captor does, then locks it if it has a
     * lock and nobody should escape.
     *
     * @param player   player running the command, the captor
     * @param kind     kind of prison
     * @param column   any position in the column of the main part
     * @param prisoner a mob not in the level yet, or a test player
     * @param lock     lock of the shackles and the prison
     * @param mode     what the prison does
     * @return {@code true} if the prison stands with the prisoner in it
     */
    private static boolean place(ServerPlayer player, Kind kind, BlockPos column, LivingEntity prisoner, Lock lock, Mode mode) {
        ServerLevel level = player.serverLevel();
        Direction facing = player.getDirection().getOpposite();
        BlockPos pos = findGround(level, kind, column, facing);
        BlockState state = kind.state().apply(kind.block().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));

        if (pos.getY() > level.getMaxBuildHeight() - GallowsBlock.HEIGHT_BLOCKS || !level.setBlock(pos, state, Block.UPDATE_ALL))
            return false;

        TestPrisons.of(level).add(pos, lock);
        kind.block().setPlacedBy(level, pos, state, null, ItemStack.EMPTY);

        PrisonBlockEntity prison = Prisons.getPrison(level, pos);

        if (prison == null || !imprison(player, prison, prisoner, lock))
            return false;

        if (mode == Mode.EXECUTE)
            PrisonAutopilot.add(prison, prisoner.getType(), lock, player);

        if (mode == Mode.ESCAPE) {
            prison.setLocked(false);
            EscapeAutopilot.add(prison, prisoner, player);
        }

        return true;
    }

    /**
     * Puts a new mob or a test player into a standing prison the way a captor does, shackled with the lock, then locks the prison if it
     * has a lock.
     *
     * @param player   the captor
     * @param prison   block entity of the prison
     * @param prisoner a mob not in the level yet, or a test player
     * @param lock     lock of the shackles and the prison
     * @return {@code true} if the prisoner is in the prison
     */
    static boolean imprison(ServerPlayer player, PrisonBlockEntity prison, LivingEntity prisoner, Lock lock) {
        if (!(prison.getLevel() instanceof ServerLevel prisonLevel) || !(prison.getBlockState().getBlock() instanceof PrisonBlock block))
            return false;

        if (prisoner instanceof Mob mob) {
            prepare(prisonLevel, mob, prison.getBlockPos(), prison.getBlockState().getValue(HorizontalDirectionalBlock.FACING));

            if (!prisonLevel.addFreshEntity(mob))
                return false;
        }

        Shackles.putOn(prisoner, lock);
        block.imprison(prisonLevel, prison, player, prisoner);
        EscapeAutopilot.keepIn(prisoner);

        if (block.isLockable()) {
            prison.setLock(lock);
            prison.setLocked(true);
        }

        return true;
    }

    /**
     * Returns the position of the main part on the highest ground under the columns of a prison.
     *
     * @param level  level of the prison
     * @param kind   kind of prison
     * @param column any position in the column of the main part
     * @param facing side the front faces
     * @return the position of the main part
     */
    private static BlockPos findGround(ServerLevel level, Kind kind, BlockPos column, Direction facing) {
        int ground = level.getMinBuildHeight();

        for (int i = 0; i < Math.abs(kind.width()); i++) {
            BlockPos part = column.relative(kind.width() > 0 ? facing.getClockWise() : facing.getCounterClockWise(), i);

            ground = Math.max(ground, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, part.getX(), part.getZ()));
        }

        return column.atY(ground);
    }

    /**
     * Gives a mob its usual equipment and looks as an adult without a mount, marks it for {@code clear} and turns it to
     * the front. It is invulnerable, so daylight does not kill the undead (only the blade of a guillotine and the
     * spikes of an iron maiden do), and a piglin does not turn into a zombified one.
     *
     * @param level  level of the mob
     * @param mob    the mob
     * @param pos    position of the main part of its prison
     * @param facing side the front faces
     */
    private static void prepare(ServerLevel level, Mob mob, BlockPos pos, Direction facing) {
        float yaw = facing.toYRot();

        mob.moveTo(pos, yaw, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.COMMAND, createGroupData(mob));
        mob.setBaby(false);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setInvulnerable(true);
        mob.addTag(PRISONER_TAG);

        if (mob instanceof AbstractPiglin piglin)
            piglin.setImmuneToZombification(true);
    }

    /**
     * Returns the spawn data that keeps a zombie from spawning as a baby on a chicken.
     *
     * @param mob the mob
     * @return data of an adult zombie, or {@code null} for any other mob
     */
    private static @Nullable SpawnGroupData createGroupData(Mob mob) {
        return mob instanceof Zombie ? new Zombie.ZombieGroupData(false, false) : null;
    }

    /**
     * Removes, without drops, everything the subcommands placed in the player's level: the mobs in the loaded chunks and the
     * test players, every noted prison ({@link TestPrisons}), also an empty one or one placed before a restart, the
     * items and experience within {@value #DROPS_AROUND} blocks of them, the keys of their locks in the player's
     * inventory, and in the chunks of these mobs and within the view distance of the player the prison parts whose main part
     * is gone, which nothing draws. Other prisons, such as ones placed by hand, stay.
     *
     * @param context command context
     * @return number of prisoners and prisons removed
     * @throws CommandSyntaxException when the command is not run by a player
     */
    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        List<Entity> prisoners = new ArrayList<>();
        Set<BlockPos> prisons = new HashSet<>();
        Set<ChunkPos> chunks = ChunkPos.rangeClosed(player.chunkPosition(), level.getServer().getPlayerList().getViewDistance())
                .collect(Collectors.toSet());

        for (Entity entity : level.getAllEntities()) {
            if (!entity.getTags().contains(PRISONER_TAG))
                continue;

            prisoners.add(entity);
            chunks.add(entity.chunkPosition());

            if (entity.getVehicle() instanceof PrisonSeatEntity seat && seat.getPrison() instanceof PrisonBlockEntity prison)
                prisons.add(prison.getBlockPos());
        }

        prisoners.forEach(Entity::discard);
        prisons.addAll(PrisonAutopilot.remove(level));
        prisons.addAll(EscapeAutopilot.remove(level));

        TestPrisons placed = TestPrisons.of(level);

        prisons.addAll(placed.getPrisons());

        int players = TestPlayers.leave(level);

        int removed = 0;

        for (BlockPos pos : prisons) {
            if (removePrison(level, pos))
                removed++;

            AABB around = new AABB(pos).inflate(DROPS_AROUND);

            level.getEntitiesOfClass(ItemEntity.class, around).forEach(Entity::discard);
            level.getEntitiesOfClass(ExperienceOrb.class, around).forEach(Entity::discard);
        }

        player.getInventory().clearOrCountMatchingItems(placed::isTestItem, -1, player.inventoryMenu.getCraftSlots());
        placed.forget();

        List<BlockPos> parts = new ArrayList<>();

        for (ChunkPos pos : chunks) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);

            if (chunk != null)
                chunk.findBlocks(state -> state.getBlock() instanceof PrisonBlock, (part, state) -> parts.add(part.immutable()));
        }

        for (BlockPos part : parts) {
            removeOrphan(level, part);
        }

        int total = removed;

        context.getSource().sendSuccess(() -> Component.literal("Removed " + (prisoners.size() + players) + " prisoners and " + total + " prisons"), true);
        return prisoners.size() + players + total;
    }

    /**
     * Removes the prison a part belongs to without a drop: first its main part, the only one with a drop, which takes
     * the others along, then the part itself in case its main part was already gone.
     *
     * @param level level of the prison
     * @param pos   position of the part
     * @return {@code false} if there was no prison part
     */
    private static boolean removePrison(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof PrisonBlock block))
            return false;

        BlockPos main = block.getMainPos(pos, state);

        if (hasMain(level, block, pos, state))
            level.setBlock(main, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);

        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        return true;
    }

    /**
     * Removes a prison part without a drop if its main part is gone.
     *
     * @param level level of the part
     * @param pos   position of the part
     */
    private static void removeOrphan(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof PrisonBlock block && !hasMain(level, block, pos, state))
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
    }

    /**
     * Tells whether the main part of a prison part is still there.
     *
     * @param level level of the part
     * @param block the prison block
     * @param pos   position of the part
     * @param state the part
     * @return {@code true} if its main part stands at its place
     */
    private static boolean hasMain(ServerLevel level, PrisonBlock block, BlockPos pos, BlockState state) {
        BlockPos main = block.getMainPos(pos, state);
        BlockState mainState = level.getBlockState(main);

        return mainState.is(state.getBlock()) && block.getMainPos(main, mainState).equals(main);
    }

    /**
     * What the prisons placed by a subcommand do.
     */
    private enum Mode {
        /**
         * Hold their prisoners.
         */
        HOLD,
        /**
         * Execute them over and over, if the kind does.
         */
        EXECUTE,
        /**
         * Let them escape over and over.
         */
        ESCAPE
    }

    /**
     * One kind of prison the command places.
     *
     * @param name  subcommand name
     * @param block the block, a {@link PrisonBlock}
     * @param width blocks it takes side by side, from the main part to the side clockwise from the front, negative for
     *              counterclockwise
     * @param state turns the placed state into one that takes a prisoner
     */
    private record Kind(String name, Block block, int width, UnaryOperator<BlockState> state) {
    }
}
