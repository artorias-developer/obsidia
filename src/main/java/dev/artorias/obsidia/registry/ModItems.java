package dev.artorias.obsidia.registry;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.item.SiegeWeaponItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

public final class ModItems {
	public static final SiegeWeaponItem BALLISTA = register("ballista",
			new SiegeWeaponItem(ModEntities.BALLISTA, new Item.Properties().stacksTo(1)));

	public static final Item BALLISTA_ARROW = register("ballista_arrow", new Item(new Item.Properties()));

	public static final Item WOODEN_BEAM = register("wooden_beam", new Item(new Item.Properties()));

	public static final Item IRON_RING = register("iron_ring", new Item(new Item.Properties()));

	private ModItems() {}

	/**
	 * Registers an item under the mod namespace.
	 */
	private static <T extends Item> T register(String name, T item) {
		return Registry.register(BuiltInRegistries.ITEM, Obsidia.id(name), item);
	}

	/**
	 * Forces class loading so the static registrations run during mod initialization.
	 */
	public static void init() {}
}
