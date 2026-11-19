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
    private static final float NO_SHADOW = 0.0F;
    private static final float CANNON_BALL_CENTER_PIXELS = 2.0F;
    private static final float CATAPULT_BOULDER_CENTER_PIXELS = 4.5F;

    /**
     * Prevents instantiation; the class only holds the static registration.
     */
    private ModEntityRenderers() {
    }

    /**
     * Registers a renderer for every mod entity type. The catapult turns its {@code catapult} bone, has no pitch bone,
     * two wheel bones and ropes one pixel thick; the boulder's centre lies 4.5 pixels
     * high in its model, the cannon ball's 2 pixels. The ram turns its {@code ram} bone like the catapult, without a
     * pitch bone, with two wheel bones. The carrier of a thrown player is invisible, only the player is
     * drawn.
     */
    public static void init() {
        EntityRendererRegistry.register(ModEntities.BALLISTA, context -> new SiegeWeaponRenderer<>(context, "ballista", NO_SHADOW));
        EntityRendererRegistry.register(ModEntities.BALLISTA_BOLT, BallistaBoltRenderer::new);
        EntityRendererRegistry.register(ModEntities.BALLISTA_ARROW, BallistaArrowRenderer::new);
        EntityRendererRegistry.register(ModEntities.CANNON, context -> new SiegeWeaponRenderer<>(context, "cannon", "cannon", "barrel", NO_SHADOW, true,
                SiegeWeaponModel.WHEELS_BONE));
        EntityRendererRegistry.register(ModEntities.CANNON_BALL, context -> new ExplosiveProjectileRenderer<>(context, "cannon_ball", CANNON_BALL_CENTER_PIXELS));
        EntityRendererRegistry.register(ModEntities.CATAPULT, context -> new SiegeWeaponRenderer<>(context, "catapult", "catapult", null, NO_SHADOW, true,
                "wheels_front", "wheels_back"));
        EntityRendererRegistry.register(ModEntities.CATAPULT_BOULDER, context -> new ExplosiveProjectileRenderer<>(context, "catapult_boulder",
                CATAPULT_BOULDER_CENTER_PIXELS));
        EntityRendererRegistry.register(ModEntities.RAM, context -> new SiegeWeaponRenderer<>(context, "ram", "ram", null, NO_SHADOW, true,
                "wheels_front", "wheels_back"));
        EntityRendererRegistry.register(ModEntities.THROWN_PASSENGER, NoopRenderer::new);
    }
}
