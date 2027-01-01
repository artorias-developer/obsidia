package dev.artorias.obsidia.core.forge;

import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * Values Obsidia mods attach to an entity. Every entity has it through {@code EntityMixin}: a field costs nothing for the entities without
 * values, while a capability of Forge would add an object to each of them.
 */
public interface AttachedValues {
    /**
     * Returns the values by their attachment.
     *
     * @return the values, or {@code null} if the entity has none
     */
    @Nullable Map<ForgeEntityAttachment<?>, Object> obsidia$getAttachedValues();

    /**
     * Replaces the values.
     *
     * @param values the values by their attachment, or {@code null} for none
     */
    void obsidia$setAttachedValues(@Nullable Map<ForgeEntityAttachment<?>, Object> values);
}
