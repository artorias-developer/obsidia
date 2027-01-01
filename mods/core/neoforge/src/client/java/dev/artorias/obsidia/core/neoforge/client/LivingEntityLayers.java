package dev.artorias.obsidia.core.neoforge.client;

import java.util.function.Consumer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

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
        for (EntityType<?> type : event.getEntityTypes()) {
            EntityRenderer<Entity> renderer = event.getRenderer((EntityType<Entity>) type);

            accept(renderer, adder);
        }

        for (PlayerSkin.Model model : event.getSkins()) {
            accept(event.getSkin(model), adder);
        }
    }

    /**
     * Passes a renderer on if it draws living entities.
     *
     * @param renderer the renderer
     * @param adder    adds the layers of the mod to a renderer
     */
    private static void accept(EntityRenderer<?> renderer, Consumer<LivingEntityRenderer<?, ?>> adder) {
        if (renderer instanceof LivingEntityRenderer<?, ?> living)
            adder.accept(living);
    }
}
