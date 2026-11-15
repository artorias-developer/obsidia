package dev.artorias.obsidia.registry;

import dev.artorias.obsidia.Obsidia;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Tag keys used by the mod, such as the items each siege weapon accepts as ammo.
 */
public final class ModTags {
    /**
     * Items a ballista accepts as ammo.
     */
    public static final TagKey<Item> BALLISTA_AMMO = item("ballista_ammo");
    /**
     * Items a cannon accepts as ammo.
     */
    public static final TagKey<Item> CANNON_AMMO = item("cannon_ammo");

    /**
     * Prevents instantiation; the class only holds static tag keys.
     */
    private ModTags() {
    }

    /**
     * Creates an item tag key under the mod namespace; contents live in {@code data/obsidia/tags/item/<name>.json}.
     *
     * @param name id path of the tag
     * @return the item tag key
     */
    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, Obsidia.id(name));
    }
}
