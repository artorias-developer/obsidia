package dev.artorias.obsidia.torture.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Shackles;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Test command of the shackles and prisons, registered only in the development environment, never in a built jar.
 * {@code /obsidia_torture shackle <targets> [name]} shackles every living target not shackled yet, skipping the tag, the
 * health limit and the game mode, each with its own new lock (named {@code name}, by default {@value #DEFAULT_NAME}),
 * and gives the key of each to the player running it. {@code /obsidia_torture unshackle <targets>} takes the shackles off
 * every target, giving nothing. {@code spawn} and {@code clear} place and remove prisons with prisoners, {@code live}
 * places them on autopilot ({@link PrisonTestCommand}). Needs permission level 2.
 */
public final class TortureTestCommand {
    /**
     * Name of the locks made by the test commands.
     */
    static final String DEFAULT_NAME = "Test";

    /**
     * Prevents instantiation; the class only holds the static registration.
     */
    private TortureTestCommand() {
    }

    /**
     * Adds {@code /obsidia_torture} with its {@code shackle}, {@code unshackle}, {@code spawn}, {@code live} and {@code clear} subcommands.
     * Called by the loader part of the mod when commands are registered, only in the development environment.
     *
     * @param dispatcher command dispatcher of the server
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("obsidia_torture")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("shackle")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(context -> shackle(context, DEFAULT_NAME))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(context -> shackle(context, StringArgumentType.getString(context, "name"))))))
                .then(Commands.literal("unshackle")
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(TortureTestCommand::unshackle)))
                .then(PrisonTestCommand.spawnCommand())
                .then(PrisonTestCommand.liveCommand())
                .then(PrisonTestCommand.clearCommand()));
    }

    /**
     * Shackles the targets and gives their keys to the running player.
     *
     * @param context command context
     * @param name    name of the new locks
     * @return the number of shackled targets
     * @throws CommandSyntaxException if the targets cannot be resolved
     */
    private static int shackle(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
        String lockName = Lock.toName(name);

        if (lockName == null) {
            context.getSource().sendFailure(Component.literal("Invalid lock name"));
            return 0;
        }

        Collection<? extends Entity> targets = EntityArgument.getEntities(context, "targets");
        ServerPlayer runner = context.getSource().getPlayer();
        int count = 0;

        for (Entity entity : targets) {
            if (!(entity instanceof LivingEntity target) || Shackles.isShackled(target))
                continue;

            Lock lock = new Lock(UUID.randomUUID(), lockName);

            Shackles.putOn(target, lock);

            if (runner != null)
                runner.getInventory().placeItemBackInInventory(Shackles.createKey(lock));

            count++;
        }

        int total = count;

        context.getSource().sendSuccess(() -> Component.literal("Shackled " + total + " entities"), true);
        return total;
    }

    /**
     * Takes the shackles off the targets.
     *
     * @param context command context
     * @return the number of freed targets
     * @throws CommandSyntaxException if the targets cannot be resolved
     */
    private static int unshackle(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int count = 0;

        for (Entity entity : EntityArgument.getEntities(context, "targets")) {
            if (entity instanceof LivingEntity target && Shackles.isShackled(target)) {
                Shackles.takeOff(target);
                count++;
            }
        }

        int total = count;

        context.getSource().sendSuccess(() -> Component.literal("Unshackled " + total + " entities"), true);
        return total;
    }
}
