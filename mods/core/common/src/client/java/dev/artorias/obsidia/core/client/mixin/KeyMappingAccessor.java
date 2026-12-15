package dev.artorias.obsidia.core.client.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * Client accessor of the order of the key categories, so the categories of Obsidia mods can follow each other.
 */
@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    /**
     * Returns the position of every category in the controls menu, by translation key.
     *
     * @return vanilla's own modifiable map
     */
    @Accessor("CATEGORY_SORT_ORDER")
    static Map<String, Integer> obsidia$getCategorySortOrder() {
        throw new AssertionError();
    }
}
