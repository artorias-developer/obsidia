package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * Tag keys used by the mod.
 */
public final class ModTags {
    /**
     * Entities a captor can put into a cage, a pillory or a guillotine: those shackles fit, without endermen, too tall for them.
     */
    public static final TagKey<EntityType<?>> IMPRISONABLE = ObsidiaTorture.REGISTRAR.entityTypeTag("imprisonable");
    /**
     * Entities shackles can be put on: humanoids (players, zombies, skeletons, piglins, illagers, villagers, witches,
     * endermen) and whatever a data pack adds.
     */
    public static final TagKey<EntityType<?>> SHACKLEABLE = ObsidiaTorture.REGISTRAR.entityTypeTag("shackleable");
    /**
     * Items in the main hand that hit the prisoner of a cage through its bars: swords, axes, the mace, the trident, the
     * whip and whatever a data pack adds. Other items and the bare hand break the cage as usual.
     */
    public static final TagKey<Item> HITS_THROUGH_BARS = ObsidiaTorture.REGISTRAR.itemTag("hits_through_bars");

    /**
     * Prevents instantiation; the class only holds static tag keys.
     */
    private ModTags() {
    }
}
