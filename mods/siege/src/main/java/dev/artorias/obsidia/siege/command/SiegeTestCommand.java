package dev.artorias.obsidia.siege.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.registry.ModEntities;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Load test of the siege weapons, registered only in the development environment, never in a built jar.
 * {@code /siegetest spawn <weapon|all> [count]} places a square of weapons close to each other in front of the
 * player, each on autopilot ({@link SiegeWeaponEntity#setAutopilot}): they sweep their aim, draw and fire dry shots by
 * themselves, so rendering, animations, hitboxes and syncing can be watched and profiled with many weapons at once.
 * {@code /siegetest live <weapon|all> [count]} does the same with real shots: random ammo of each weapon's ammo tag,
 * exploding, burning and breaking blocks around, and a ram that really strikes; the unarmed mantlet only sweeps its
 * aim in both modes. {@code all} places one square of each kind, the five squares in rows of three, the small
 * weapons in the first row. The placed weapons are invulnerable (the vanilla flag, saved with them), so their own
 * shots never destroy them; a creative player's hit and breaking by hand still remove them.
 * {@code /siegetest clear} removes every weapon on autopilot in the player's level, also ones loaded again after a
 * restart. Needs permission level 2.
 */
public final class SiegeTestCommand {
    private static final int DEFAULT_COUNT = 50;
    private static final int MAX_COUNT = 500;
    private static final double GRID_START = 6.0;
    private static final double GROUP_GAP = 4.0;
    private static final List<Kind> KINDS = List.of(
            new Kind("ballista", ModEntities.BALLISTA, 2.75, 2.75),
            new Kind("cannon", ModEntities.CANNON, 3.0, 3.0),
            new Kind("mantlet", ModEntities.MANTLET, 3.75, 3.25),
            new Kind("catapult", ModEntities.CATAPULT, 6.0, 6.0),
            new Kind("ram", ModEntities.RAM, 7.0, 7.0));

    /**
     * Prevents instantiation; the class only holds the static registration.
     */
    private SiegeTestCommand() {
    }

    /**
     * Registers the command, only in the development environment.
     */
    public static void init() {
        if (FabricLoader.getInstance().isDevelopmentEnvironment())
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    /**
     * Adds {@code /siegetest} with its {@code spawn}, {@code live} and {@code clear} subcommands.
     *
     * @param dispatcher command dispatcher of the server
     */
    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("siegetest")
                .requires(source -> source.hasPermission(2))
                .then(placing("spawn", SiegeWeaponEntity.AUTOPILOT_DRY))
                .then(placing("live", SiegeWeaponEntity.AUTOPILOT_LIVE))
                .then(Commands.literal("clear").executes(SiegeTestCommand::clear)));
    }

    /**
     * Builds a subcommand placing weapons on one autopilot mode, with one child per weapon kind and {@code all}.
     *
     * @param name subcommand name
     * @param mode autopilot mode of the placed weapons
     * @return the subcommand
     */
    private static LiteralArgumentBuilder<CommandSourceStack> placing(String name, byte mode) {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal(name);

        for (Kind kind : KINDS) {
            command.then(withCount(Commands.literal(kind.name()), List.of(kind), mode));
        }

        return command.then(withCount(Commands.literal("all"), KINDS, mode));
    }

    /**
     * Makes a placing subcommand run with the default count or with an explicit count argument.
     *
     * @param literal subcommand of the weapon kind
     * @param kinds   weapon kinds the subcommand places
     * @param mode    autopilot mode of the placed weapons
     * @return the subcommand
     */
    private static LiteralArgumentBuilder<CommandSourceStack> withCount(LiteralArgumentBuilder<CommandSourceStack> literal, List<Kind> kinds,
                                                                        byte mode) {
        return literal.executes(context -> spawn(context, kinds, DEFAULT_COUNT, mode))
                .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_COUNT))
                        .executes(context -> spawn(context, kinds, IntegerArgumentType.getInteger(context, "count"), mode)));
    }

    /**
     * Places a square of weapons on autopilot of each kind in front of the player: as many columns as rows (the square
     * root of the count, rounded up), the weapons close to each other at the spacing of their kind (the least at
     * which neighbours never cross while the autopilot turns them 60 degrees each way); several kinds make a square
     * of squares too, in rows of three for all five, starting in front of the player and going to the right, each
     * square right after the one before it in its row and each row right behind the deepest square of the row before;
     * every weapon stands on the ground and faces where the player looks.
     *
     * @param context command context
     * @param kinds   weapon kinds to place
     * @param count   number of weapons of each kind
     * @param mode    autopilot mode of the placed weapons
     * @return number of weapons placed
     * @throws CommandSyntaxException when the command is not run by a player
     */
    private static int spawn(CommandContext<CommandSourceStack> context, List<Kind> kinds, int count, byte mode) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        float yaw = player.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 right = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
        int columns = Mth.ceil(Math.sqrt(count));
        int rows = Mth.ceil((double) count / columns);
        int groupColumns = Mth.ceil(Math.sqrt(kinds.size()));
        double[] groupDepths = new double[Mth.ceil((double) kinds.size() / groupColumns)];
        int placed = 0;

        for (int group = 0; group < kinds.size(); group++) {
            groupDepths[group / groupColumns] = Math.max(groupDepths[group / groupColumns], rows * kinds.get(group).forward() + GROUP_GAP);
        }

        for (int group = 0; group < kinds.size(); group++) {
            Kind kind = kinds.get(group);
            double side = 0.0;
            double ahead = GRID_START;

            for (int before = group - group % groupColumns; before < group; before++) {
                side += columns * kinds.get(before).side() + GROUP_GAP;
            }

            for (int row = 0; row < group / groupColumns; row++) {
                ahead += groupDepths[row];
            }

            for (int i = 0; i < count; i++) {
                Vec3 spot = player.position()
                        .add(forward.scale(ahead + i / columns * kind.forward()))
                        .add(right.scale(side + i % columns * kind.side()));
                SiegeWeaponEntity weapon = kind.type().create(level);

                if (weapon == null)
                    continue;

                int x = Mth.floor(spot.x);
                int z = Mth.floor(spot.z);

                weapon.moveTo(spot.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), spot.z, yaw, 0.0F);
                weapon.setAutopilot(mode);
                weapon.setInvulnerable(true);

                if (level.addFreshEntity(weapon))
                    placed++;
            }
        }

        int total = placed;

        context.getSource().sendSuccess(() -> Component.literal("Placed " + total + " siege weapons on autopilot"), true);

        return total;
    }

    /**
     * Removes every weapon on autopilot in the player's level.
     *
     * @param context command context
     * @return number of weapons removed
     * @throws CommandSyntaxException when the command is not run by a player
     */
    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerLevel level = context.getSource().getPlayerOrException().serverLevel();
        List<SiegeWeaponEntity> found = new ArrayList<>();

        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof SiegeWeaponEntity weapon && weapon.isAutopilot())
                found.add(weapon);
        }

        found.forEach(weapon -> {
            weapon.ejectPassengers();
            weapon.discard();
        });

        int total = found.size();

        context.getSource().sendSuccess(() -> Component.literal("Removed " + total + " siege weapons on autopilot"), true);

        return total;
    }

    /**
     * One kind of weapon the test places.
     *
     * @param name    subcommand name
     * @param type    entity type of the weapon
     * @param side    distance between two neighbouring weapons side by side, in blocks
     * @param forward distance between two neighbouring weapons one behind the other, in blocks
     */
    private record Kind(String name, EntityType<? extends SiegeWeaponEntity> type, double side, double forward) {
    }
}
