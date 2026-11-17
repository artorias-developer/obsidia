package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Tag keys used by the mod, such as the items each siege weapon accepts as ammo.
 */
public final class ModTags {
    /**
     * Items a ballista accepts as ammo.
     */
    public static final TagKey<Item> BALLISTA_AMMO = ObsidiaSiege.REGISTRAR.itemTag("ballista_ammo");
    /**
     * Items a cannon accepts as ammo.
     */
    public static final TagKey<Item> CANNON_AMMO = ObsidiaSiege.REGISTRAR.itemTag("cannon_ammo");
    /**
     * Items a catapult accepts as ammo.
     */
    public static final TagKey<Item> CATAPULT_AMMO = ObsidiaSiege.REGISTRAR.itemTag("catapult_ammo");

    /**
     * Prevents instantiation; the class only holds static tag keys.
     */
    private ModTags() {
    }
}
