package dev.artorias.obsidia.core.api;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.world.entity.Entity;

/**
 * Passengers that cannot get off by themselves: a player riding such a vehicle is not dismounted by the sneak key, and
 * the client does not show the "press sneak to dismount" hint. The mods that put an entity on another one decide when
 * it is locked and take it off themselves. Rules are added once at initialization and checked on both sides, so they
 * read only state every side knows (synced data, attributes, the vehicle).
 */
public final class LockedPassengers {
    private static final List<BiPredicate<Entity, Entity>> RULES = new ArrayList<>();

    /**
     * Prevents instantiation; the class only holds the registered rules.
     */
    private LockedPassengers() {
    }

    /**
     * Adds a rule. Called during mod initialization only.
     *
     * @param rule given the passenger and its vehicle, tells whether the passenger is locked on it
     */
    public static void register(BiPredicate<Entity, Entity> rule) {
        RULES.add(rule);
    }

    /**
     * Tells whether an entity rides a vehicle it cannot leave by itself. Costs one field read for an entity that rides
     * nothing.
     *
     * @param passenger the entity
     * @return {@code true} if it rides and a rule locks it on its vehicle
     */
    public static boolean isLocked(Entity passenger) {
        Entity vehicle = passenger.getVehicle();

        if (vehicle == null)
            return false;

        for (int index = 0; index < RULES.size(); index++) {
            if (RULES.get(index).test(passenger, vehicle))
                return true;
        }

        return false;
    }
}
