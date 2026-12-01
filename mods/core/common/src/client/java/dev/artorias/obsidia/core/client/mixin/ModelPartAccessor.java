package dev.artorias.obsidia.core.client.mixin;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Map;

/**
 * Client accessor of the cubes and children of a model part, so a mod can walk and measure the parts of any vanilla
 * model.
 */
@Mixin(ModelPart.class)
public interface ModelPartAccessor {
    /**
     * Returns the cubes of the part, in the part's own space (pixels, around its pivot).
     *
     * @return the cubes of the part
     */
    @Accessor("cubes")
    List<ModelPart.Cube> obsidia$getCubes();

    /**
     * Returns the child parts by name.
     *
     * @return the children of the part
     */
    @Accessor("children")
    Map<String, ModelPart> obsidia$getChildren();
}
