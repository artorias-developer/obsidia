package dev.artorias.obsidia.registry;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.item.SiegeWeaponItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Registry of the mod's items: the siege weapons, their ammo and crafting parts.
 */
public final class ModItems {
    /**
     * Item that places a ballista.
     */
    public static final SiegeWeaponItem BALLISTA = register("ballista",
            new SiegeWeaponItem(ModEntities.BALLISTA, new Item.Properties().stacksTo(1)));

    /**
     * Dedicated ballista ammo.
     */
    public static final Item BALLISTA_ARROW = register("ballista_arrow", new Item(new Item.Properties()));

    /**
     * Item that places a cannon.
     */
    public static final SiegeWeaponItem CANNON = register("cannon",
            new SiegeWeaponItem(ModEntities.CANNON, new Item.Properties().stacksTo(1)));

    /**
     * Cannon ammo.
     */
    public static final Item CANNON_BALL = register("cannon_ball", new Item(new Item.Properties()));

    /**
     * Crafting part of siege weapons.
     */
    public static final Item WOODEN_BEAM = register("wooden_beam", new Item(new Item.Properties()));

    /**
     * Crafting part of siege weapons.
     */
    public static final Item IRON_RING = register("iron_ring", new Item(new Item.Properties()));

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private ModItems() {
    }

    /**
     * Registers an item under the mod namespace.
     *
     * @param <T>  item class
     * @param name id path of the item
     * @param item item to register
     * @return the same item, now registered
     */
    private static <T extends Item> T register(String name, T item) {
        return Registry.register(BuiltInRegistries.ITEM, Obsidia.id(name), item);
    }

    /**
     * Forces class loading so the static registrations run during mod initialization.
     */
    public static void init() {
    }
}
