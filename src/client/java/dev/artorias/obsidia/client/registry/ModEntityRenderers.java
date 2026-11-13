package dev.artorias.obsidia.client.registry;

import dev.artorias.obsidia.client.render.entity.projectile.BallistaArrowRenderer;
import dev.artorias.obsidia.client.render.entity.projectile.BallistaBoltRenderer;
import dev.artorias.obsidia.client.render.entity.siege.SiegeWeaponRenderer;
import dev.artorias.obsidia.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class ModEntityRenderers {
	private ModEntityRenderers() {}

	/**
	 * Registers a renderer for every mod entity type.
	 */
	public static void init() {
		EntityRendererRegistry.register(ModEntities.BALLISTA, ctx -> new SiegeWeaponRenderer<>(ctx, "ballista", 0.0F));
		EntityRendererRegistry.register(ModEntities.BALLISTA_BOLT, BallistaBoltRenderer::new);
		EntityRendererRegistry.register(ModEntities.BALLISTA_ARROW, BallistaArrowRenderer::new);
	}
}
