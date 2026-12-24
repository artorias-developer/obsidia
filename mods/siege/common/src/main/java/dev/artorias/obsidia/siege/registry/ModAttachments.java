package dev.artorias.obsidia.siege.registry;

import com.mojang.serialization.Codec;
import dev.artorias.obsidia.core.api.EntityAttachment;
import dev.artorias.obsidia.siege.ObsidiaSiege;

/**
 * Registry of the values the mod attaches to entities.
 */
public final class ModAttachments {
    /**
     * Game time at which a bee was released by a catapult beehive, see {@code HiveBees}. Server only, saved with the bee.
     */
    public static final EntityAttachment<Long> HIVE_BEE_RELEASED = ObsidiaSiege.REGISTRAR.entityAttachment("hive_bee_released", Codec.LONG);

    /**
     * Prevents instantiation; the class only holds the registered attachments.
     */
    private ModAttachments() {
    }

    /**
     * Loads the class, which registers the attachments. Called by {@code ObsidiaSiege.init()}.
     */
    public static void init() {
    }
}
