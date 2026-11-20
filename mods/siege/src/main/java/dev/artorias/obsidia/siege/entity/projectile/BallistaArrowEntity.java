package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The dedicated ballista arrow in flight: same physics as {@link BallistaBoltEntity} (falls 4 times slower than an
 * arrow), drawn with its own GeckoLib model and returned as a ballista arrow item on pickup.
 */
public class BallistaArrowEntity extends BallistaBoltEntity implements GeoEntity {
    /**
     * Distance from the origin back to the tail of the model, in blocks.
     */
    public static final double TAIL_OFFSET = 2.0;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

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

    /**
     * The arrow has no animations.
     *
     * @param controllers registrar of animation controllers, left empty
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    /**
     * Returns the GeckoLib animation cache.
     *
     * @return the GeckoLib animation cache of this arrow
     */
    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
