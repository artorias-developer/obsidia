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
     * Entities a captor can put into a pillory, a guillotine, a gallows, a burning stake or an iron maiden: the
     * humanoids and creepers shackles fit, without endermen, too tall for them.
     */
    public static final TagKey<EntityType<?>> IMPRISONABLE = ObsidiaTorture.REGISTRAR.entityTypeTag("imprisonable");
    /**
     * Entities a captor can put into a cage: everything of {@link #IMPRISONABLE} and whatever a data pack
     * adds. Its prisoners need no pose, being drawn standing.
     */
    public static final TagKey<EntityType<?>> CAGEABLE = ObsidiaTorture.REGISTRAR.entityTypeTag("cageable");
    /**
     * Entities a sack can be put over the head of: the humanoids and creepers shackles fit, players included.
     */
    public static final TagKey<EntityType<?>> SACKABLE = ObsidiaTorture.REGISTRAR.entityTypeTag("sackable");
    /**
     * Entities shackles can be put on: humanoids (players, zombies, skeletons, piglins, illagers, villagers, witches,
     * endermen), creepers and whatever a data pack adds; no animals.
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
