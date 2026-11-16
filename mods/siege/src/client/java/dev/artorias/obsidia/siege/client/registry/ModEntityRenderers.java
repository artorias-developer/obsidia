package dev.artorias.obsidia.siege.client.registry;

import dev.artorias.obsidia.siege.client.render.entity.projectile.BallistaArrowRenderer;
import dev.artorias.obsidia.siege.client.render.entity.projectile.BallistaBoltRenderer;
import dev.artorias.obsidia.siege.client.render.entity.projectile.CannonBallRenderer;
import dev.artorias.obsidia.siege.client.render.entity.siege.SiegeWeaponRenderer;
import dev.artorias.obsidia.siege.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/**
 * Client registry of the renderers of the mod's entities.
 */
public final class ModEntityRenderers {
    /**
     * Prevents instantiation; the class only holds the static registration.
     */
    private ModEntityRenderers() {
    }

    /**
     * Registers a renderer for every mod entity type.
     */
    public static void init() {
        EntityRendererRegistry.register(ModEntities.BALLISTA, ctx -> new SiegeWeaponRenderer<>(ctx, "ballista", 0.0F));
        EntityRendererRegistry.register(ModEntities.BALLISTA_BOLT, BallistaBoltRenderer::new);
        EntityRendererRegistry.register(ModEntities.BALLISTA_ARROW, BallistaArrowRenderer::new);
        EntityRendererRegistry.register(ModEntities.CANNON, ctx -> new SiegeWeaponRenderer<>(ctx, "cannon", "cannon", "barrel", 0.0F, true));
        EntityRendererRegistry.register(ModEntities.CANNON_BALL, CannonBallRenderer::new);
    }
}
