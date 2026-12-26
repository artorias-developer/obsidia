package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.core.api.EntityAttachment;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.ShackledState;

/**
 * Registry of the values the mod attaches to entities.
 */
public final class ModAttachments {
    /**
     * Shackles of an entity saved by a version up to 1.1.1; only read, to turn them into the worn item
     * ({@code Shackles.onLoad}).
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
