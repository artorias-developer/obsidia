package dev.artorias.obsidia.registry;

import dev.artorias.obsidia.Obsidia;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
	public static final TagKey<Item> BALLISTA_AMMO = item("ballista_ammo");

	private ModTags() {}

	/**
	 * Creates an item tag key under the mod namespace; contents live in {@code data/obsidia/tags/item/<name>.json}.
	 */
	private static TagKey<Item> item(String name) {
		return TagKey.create(Registries.ITEM, Obsidia.id(name));
	}
}
