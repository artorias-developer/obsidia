package dev.artorias.obsidia.core.forge.client;

import java.util.function.Consumer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the renderers of all living entities, players included, so a mod can add its layers to each of them.
 */
public final class LivingEntityLayers {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private LivingEntityLayers() {
    }

    /**
     * Passes every renderer of a living entity to a mod.
     *
     * @param event the event in which layers are added
     * @param adder adds the layers of the mod to a renderer
     */
    @SuppressWarnings("unchecked")
    public static void forEach(EntityRenderersEvent.AddLayers event, Consumer<LivingEntityRenderer<?, ?>> adder) {
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES) {
            accept(event.getRenderer((EntityType<LivingEntity>) type), adder);
        }

        for (String model : event.getSkins()) {
            accept(event.getSkin(model), adder);
        }
    }

    /**
     * Passes a renderer on if it draws living entities.
     *
     * @param renderer the renderer
     * @param adder    adds the layers of the mod to a renderer
     */
    private static void accept(@Nullable EntityRenderer<?> renderer, Consumer<LivingEntityRenderer<?, ?>> adder) {
        if (renderer instanceof LivingEntityRenderer<?, ?> living)
            adder.accept(living);
    }
}
