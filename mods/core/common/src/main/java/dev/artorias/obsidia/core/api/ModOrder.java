package dev.artorias.obsidia.core.api;

import dev.artorias.obsidia.core.ObsidiaCore;
import java.util.Comparator;
import java.util.List;

/**
 * Order in which the Obsidia mods are listed wherever several of them are shown together: in the creative tab and its sub-tabs
 * and in the controls menu. It does not depend on the order the mods load in.
 */
public final class ModOrder {
    /**
     * Compares mod ids by their place in the order. Mods without a place come last, sorted by id.
     */
    public static final Comparator<String> COMPARATOR = Comparator.comparingInt(ModOrder::getPlace).thenComparing(Comparator.naturalOrder());

    /**
     * Mod ids in display order.
     */
    private static final List<String> ORDER = List.of(ObsidiaCore.MOD_ID, "obsidia_siege", "obsidia_torture", "obsidia_furniture");

    /**
     * Prevents instantiation; the class only holds the order.
     */
    private ModOrder() {
    }

    /**
     * Returns the place of a mod.
     *
     * @param modId the mod id
     * @return its index in the order, the one after the last for a mod that is not listed
     */
    private static int getPlace(String modId) {
        int index = ORDER.indexOf(modId);

        return index < 0 ? ORDER.size() : index;
    }
}
