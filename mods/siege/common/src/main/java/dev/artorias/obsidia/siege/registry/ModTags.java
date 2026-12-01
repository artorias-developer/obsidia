package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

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
     * Items a multi-barrel cannon accepts as ammo.
     */
    public static final TagKey<Item> MULTI_BARREL_CANNON_AMMO = ObsidiaSiege.REGISTRAR.itemTag("multi_barrel_cannon_ammo");
    /**
     * Entities a ballista bola can entangle: humanoids (players, zombies, skeletons, piglins, illagers, villagers,
     * witches, endermen) and whatever a data pack adds; the bola falls off anything else without hurting it.
     */
    public static final TagKey<EntityType<?>> ENTANGLEABLE = ObsidiaSiege.REGISTRAR.entityTypeTag("entangleable");
    /**
     * Blocks a player thrown by a catapult lands on, or in, without the landing damage, like a fall into water.
     */
    public static final TagKey<Block> SOFT_LANDING = ObsidiaSiege.REGISTRAR.blockTag("soft_landing");

    /**
     * Prevents instantiation; the class only holds static tag keys.
     */
    private ModTags() {
    }
}
