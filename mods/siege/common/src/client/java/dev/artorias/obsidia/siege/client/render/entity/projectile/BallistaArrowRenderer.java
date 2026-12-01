package dev.artorias.obsidia.siege.client.render.entity.projectile;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.client.render.entity.projectile.base.GeoProjectileRenderer;
import dev.artorias.obsidia.siege.entity.projectile.BallistaArrowEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * AzureLib renderer of the ballista arrow projectile, pointed along its flight direction like a vanilla arrow. The model
 * is shifted so its shaft runs through the entity position and its tip leads it by {@link #TIP_LEAD}, like the vanilla
 * arrow, so it sticks into blocks and mobs by the tip. The tail ends up {@link BallistaArrowEntity#TAIL_OFFSET} blocks
 * behind the origin. Like the vanilla arrow it is drawn with back-face culling: the model is made of zero-thickness
 * planes whose up and down faces lie in the same plane, which the default no-cull render type draws both everywhere,
 * so they z-fight and flicker.
 */
public class BallistaArrowRenderer extends GeoProjectileRenderer<BallistaArrowEntity> {
    /**
     * Height of the shaft in the model, in blocks.
     */
    public static final float SHAFT_HEIGHT = (float) (2.0 / ModelUnits.PIXELS_PER_BLOCK);
    /**
     * Z coordinate of the tip in the model, in blocks.
     */
    public static final float TIP_Z = (float) (-16.5 / ModelUnits.PIXELS_PER_BLOCK);
    /**
     * How far the tip is in front of the entity position, in blocks.
     */
    public static final float TIP_LEAD = (float) (2.0 / ModelUnits.PIXELS_PER_BLOCK);

    /**
     * AzureLib renderer of the ballista arrow, model {@code geo/entity/ballista_arrow.geo.json}.
     *
     * @param context renderer provider context supplied by vanilla
     */
    public BallistaArrowRenderer(EntityRendererProvider.Context context) {
        super(context, "ballista_arrow", -SHAFT_HEIGHT, TIP_Z + TIP_LEAD, null, true);
    }
}
