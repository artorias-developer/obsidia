package dev.artorias.obsidia.siege.client.render.entity.projectile.base;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.entity.projectile.base.ExplosiveProjectileEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * AzureLib renderer of an explosive projectile (cannon ball, catapult boulder), turned along its flight direction so it
 * keeps the same face forward, with its centre on the entity position, where it hits. Its back ends up
 * {@link ExplosiveProjectileEntity#getTailOffset()} behind the origin.
 *
 * @param <T> explosive projectile entity class
 */
public class ExplosiveProjectileRenderer<T extends ExplosiveProjectileEntity> extends GeoProjectileRenderer<T> {
    /**
     * AzureLib renderer of an explosive projectile with the model {@code geo/entity/<name>.geo.json}.
     *
     * @param context            renderer provider context supplied by vanilla
     * @param name               asset name of the projectile
     * @param centerHeightPixels height of the projectile's centre in the model, in pixels
     */
    public ExplosiveProjectileRenderer(EntityRendererProvider.Context context, String name, float centerHeightPixels) {
        super(context, name, (float) (-centerHeightPixels / ModelUnits.PIXELS_PER_BLOCK), 0.0F);
    }
}
