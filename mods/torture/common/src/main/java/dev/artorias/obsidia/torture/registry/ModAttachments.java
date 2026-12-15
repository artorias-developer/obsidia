package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.core.api.EntityAttachment;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.ShackledState;

/**
 * Registry of the values the mod attaches to entities.
 */
public final class ModAttachments {
    /**
     * State of a shackled entity: the lock of its shackles. Server only, saved with the entity.
     */
    public static final EntityAttachment<ShackledState> SHACKLED = ObsidiaTorture.REGISTRAR.entityAttachment("shackled", ShackledState.CODEC);

    /**
     * Prevents instantiation; the class only holds the registered attachments.
     */
    private ModAttachments() {
    }

    /**
     * Loads the class, which registers the attachments. Called by {@code ObsidiaTorture.init()}.
     */
    public static void init() {
    }
}
