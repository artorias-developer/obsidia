package dev.artorias.obsidia.core.api;

import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Tells mods which players cannot use their hands, without depending on the mod that binds them (shackles, a pillory).
 * Asked before an action that does not go through a vanilla click, such as a key of a mod; clicks are refused by the
 * binding mod itself. Rules are registered during mod initialization and answer from synced state, the same on every
 * side.
 */
public final class BoundHands {
    private static final List<Predicate<Player>> RULES = new ArrayList<>();

    /**
     * Prevents instantiation; the class only holds the registered rules.
     */
    private BoundHands() {
    }

    /**
     * Adds a rule. Called during mod initialization only.
     *
     * @param rule tells whether the hands of a player are bound
     */
    public static void register(Predicate<Player> rule) {
        RULES.add(rule);
    }

    /**
     * Tells whether a player cannot use its hands.
     *
     * @param player the player
     * @return {@code true} if a rule says its hands are bound
     */
    public static boolean isBound(Player player) {
        for (int index = 0; index < RULES.size(); index++) {
            if (RULES.get(index).test(player))
                return true;
        }

        return false;
    }
}
