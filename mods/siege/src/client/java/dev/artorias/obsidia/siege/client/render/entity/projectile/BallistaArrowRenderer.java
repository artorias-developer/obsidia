package dev.artorias.obsidia.siege.client.render.entity.projectile;

import dev.artorias.obsidia.siege.entity.projectile.BallistaArrowEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * GeckoLib renderer of the ballista arrow projectile, pointed along its flight direction like a vanilla arrow. The model
 * is shifted so its shaft runs through the entity position and its tip leads it by {@link #TIP_LEAD}, like the vanilla
 * arrow, so it sticks into blocks and mobs by the tip. The tail ends up {@link BallistaArrowEntity#TAIL_OFFSET} blocks
 * behind the origin.
 */
public class BallistaArrowRenderer extends GeoProjectileRenderer<BallistaArrowEntity> {
    /**
     * Height of the shaft in the model, in blocks.
     */
    public static final float SHAFT_HEIGHT = 2.0F / 16.0F;
    /**
     * Z coordinate of the tip in the model, in blocks.
     */
    public static final float TIP_Z = -16.5F / 16.0F;
    /**
     * How far the tip is in front of the entity position, in blocks.
     */
    public static final float TIP_LEAD = 2.0F / 16.0F;

    /**
     * GeckoLib renderer of the ballista arrow, model {@code geo/entity/ballista_arrow.geo.json}.
     *
     * @param context renderer provider context supplied by vanilla
     */
    public BallistaArrowRenderer(EntityRendererProvider.Context context) {
        super(context, "ballista_arrow", -SHAFT_HEIGHT, TIP_Z + TIP_LEAD);
    }

    /**
     * Uses back-face culling like the vanilla arrow. The model is made of zero-thickness planes whose up and down
     * faces lie in the same plane; GeckoLib's default no-cull render type draws both of them everywhere, so they
     * z-fight and flicker. With culling each face is only drawn from its own side.
     *
     * @param arrow        arrow being rendered, unused
     * @param texture      texture of the arrow model
     * @param bufferSource render buffers, unused
     * @param partialTick  fraction of the current tick, unused
     * @return the cutout render type with back-face culling
     */
    @Override
    public RenderType getRenderType(BallistaArrowEntity arrow, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutout(texture);
    }
}
