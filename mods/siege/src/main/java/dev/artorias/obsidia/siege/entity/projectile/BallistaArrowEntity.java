package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The dedicated ballista arrow in flight: same physics as {@link BallistaBoltEntity} (falls with its
 * gravity), drawn with its own AzureLib model and returned as a ballista arrow item on pickup.
 */
public class BallistaArrowEntity extends BallistaBoltEntity {
    /**
     * Distance from the origin back to the tail of the model, in blocks.
     */
    public static final double TAIL_OFFSET = 2.0;
    /**
     * How far the bottom of the hitbox lies below the entity position, in blocks; the hitbox covers the arrowhead,
     * whose middle lies on the entity position.
     */
    public static final double HITBOX_DROP = 2.0 / ModelUnits.PIXELS_PER_BLOCK;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the arrow
     * @param level level the arrow exists in
     */
    public BallistaArrowEntity(EntityType<? extends BallistaArrowEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a ballista arrow made from one item of the given ammo. Its damage is set by the ballista when launched.
     *
     * @param type  entity type of the arrow
     * @param level level the arrow is created in
     * @param ammo  ammo stack the arrow is made from; one item of it is copied
     */
    public BallistaArrowEntity(EntityType<? extends BallistaArrowEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * The model's tail lies 2 blocks behind the origin, which the renderer places just behind the tip.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * The hitbox is lowered so it covers the arrowhead, whose middle lies on the entity position.
     *
     * @return {@link #HITBOX_DROP}, in blocks
     */
    @Override
    protected double getHitboxDrop() {
        return HITBOX_DROP;
    }

    /**
     * The ballista arrow is the mod's own ammo, see {@link SiegeProjectileEntity#isModAmmo()}.
     *
     * @return true
     */
    @Override
    public boolean isModAmmo() {
        return true;
    }

    /**
     * Fallback pickup item when the arrow was created without ammo.
     *
     * @return a single ballista arrow item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.BALLISTA_ARROW);
    }
}
