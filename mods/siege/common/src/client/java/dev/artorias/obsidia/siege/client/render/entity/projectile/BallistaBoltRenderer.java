package dev.artorias.obsidia.siege.client.render.entity.projectile;

import dev.artorias.obsidia.siege.entity.projectile.BallistaBoltEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Renderer of the ballista bolt: the vanilla arrow model with the texture of the arrow kind the bolt was made from.
 */
public class BallistaBoltRenderer extends ArrowRenderer<BallistaBoltEntity> {
    /**
     * Vanilla texture of a regular arrow.
     */
    public static final ResourceLocation ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");
    /**
     * Vanilla texture of a tipped arrow.
     */
    public static final ResourceLocation TIPPED_ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/tipped_arrow.png");
    /**
     * Vanilla texture of a spectral arrow.
     */
    public static final ResourceLocation SPECTRAL_ARROW_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/spectral_arrow.png");

    /**
     * Renders the bolt as the vanilla arrow it was made from (regular, tipped or spectral), at the vanilla size that
     * {@link BallistaBoltEntity#TAIL_OFFSET} is measured on.
     *
     * @param context renderer provider context supplied by vanilla
     */
    public BallistaBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /**
     * Picks the arrow texture from the ammo item synced with the bolt.
     *
     * @param bolt bolt being rendered
     * @return the vanilla texture of the arrow kind the bolt was made from
     */
    @Override
    public ResourceLocation getTextureLocation(BallistaBoltEntity bolt) {
        ItemStack ammo = bolt.getAmmo();

        if (ammo.is(Items.SPECTRAL_ARROW))
            return SPECTRAL_ARROW_TEXTURE;

        if (ammo.is(Items.TIPPED_ARROW))
            return TIPPED_ARROW_TEXTURE;

        return ARROW_TEXTURE;
    }
}
