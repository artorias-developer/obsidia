package dev.artorias.obsidia.torture.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/**
 * Test command of the prisons, registered only in the development environment, never in a built jar. {@code spawn} and
 * {@code clear} place and remove prisons with prisoners, {@code live} places them on autopilot, {@code escape} lets the
 * prisoners get out over and over ({@link PrisonTestCommand}). Needs permission level 2.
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
     * Adds {@code /obsidia_torture} with its {@code spawn}, {@code live}, {@code escape} and {@code clear} subcommands.
     * Called by the loader part of the mod when commands are registered, only in the development environment.
     *
     * @param dispatcher command dispatcher of the server
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("obsidia_torture")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(PrisonTestCommand.spawnCommand())
                .then(PrisonTestCommand.liveCommand())
                .then(PrisonTestCommand.escapeCommand())
                .then(PrisonTestCommand.clearCommand()));
    }
}
