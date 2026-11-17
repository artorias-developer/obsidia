package dev.artorias.obsidia.siege.client.registry;

import dev.artorias.obsidia.siege.client.render.entity.projectile.BallistaArrowRenderer;
import dev.artorias.obsidia.siege.client.render.entity.projectile.BallistaBoltRenderer;
import dev.artorias.obsidia.siege.client.render.entity.projectile.ExplosiveProjectileRenderer;
import dev.artorias.obsidia.siege.client.render.entity.siege.SiegeWeaponModel;
import dev.artorias.obsidia.siege.client.render.entity.siege.SiegeWeaponRenderer;
import dev.artorias.obsidia.siege.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.NoopRenderer;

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
     * Registers a renderer for every mod entity type. The catapult turns its {@code catapult} bone, has no pitch bone,
     * two wheel bones and zero-thickness ropes (drawn with back-face culling); the boulder's centre lies 4.5 pixels
     * high in its model, the cannon ball's 2 pixels. The carrier of a thrown player is invisible, only the player is
     * drawn.
     */
    public static void init() {
        EntityRendererRegistry.register(ModEntities.BALLISTA, ctx -> new SiegeWeaponRenderer<>(ctx, "ballista", 0.0F));
        EntityRendererRegistry.register(ModEntities.BALLISTA_BOLT, BallistaBoltRenderer::new);
        EntityRendererRegistry.register(ModEntities.BALLISTA_ARROW, BallistaArrowRenderer::new);
        EntityRendererRegistry.register(ModEntities.CANNON, ctx -> new SiegeWeaponRenderer<>(ctx, "cannon", "cannon", "barrel", 0.0F, true,
                SiegeWeaponModel.WHEELS_BONE));
        EntityRendererRegistry.register(ModEntities.CANNON_BALL, ctx -> new ExplosiveProjectileRenderer<>(ctx, "cannon_ball", 2.0F));
        EntityRendererRegistry.register(ModEntities.CATAPULT, ctx -> new SiegeWeaponRenderer<>(ctx, "catapult", "catapult", null, 0.0F, true,
                "wheels_front", "wheels_back"));
        EntityRendererRegistry.register(ModEntities.CATAPULT_BOULDER, ctx -> new ExplosiveProjectileRenderer<>(ctx, "catapult_boulder", 4.5F));
        EntityRendererRegistry.register(ModEntities.THROWN_PASSENGER, NoopRenderer::new);
    }
}
