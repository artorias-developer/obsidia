package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/**
 * Tag keys used by the mod.
 */
public final class ModTags {
    /**
     * Entities a captor can put into a cage.
     */
    public static final TagKey<EntityType<?>> CAGEABLE = ObsidiaTorture.REGISTRAR.entityTypeTag("cageable");
    /**
     * Entities shackles can be put on: humanoids (players, zombies, skeletons, piglins, illagers, villagers, witches,
     * endermen) and whatever a data pack adds.
     */
    public static final TagKey<EntityType<?>> SHACKLEABLE = ObsidiaTorture.REGISTRAR.entityTypeTag("shackleable");

    /**
     * Prevents instantiation; the class only holds static tag keys.
     */
    private ModTags() {
    }
}
