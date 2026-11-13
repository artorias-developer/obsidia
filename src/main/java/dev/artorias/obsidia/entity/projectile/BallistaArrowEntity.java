package dev.artorias.obsidia.entity.projectile;

import dev.artorias.obsidia.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BallistaArrowEntity extends BallistaBoltEntity implements GeoEntity {
	public static final double TAIL_OFFSET = 2.0;

	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

	/**
	 * Constructor used by the entity type (client spawn packets, loading from disk).
	 */
	public BallistaArrowEntity(EntityType<? extends BallistaArrowEntity> type, Level level) {
		super(type, level);
	}

	/**
	 * The dedicated ballista arrow in flight: same physics as {@link BallistaBoltEntity} (falls 3 times slower than an
	 * arrow), drawn with its own GeckoLib model and returned as a ballista arrow item on pickup.
	 * Its damage is set by the ballista when launched.
	 */
	public BallistaArrowEntity(EntityType<? extends BallistaArrowEntity> type, Level level, ItemStack ammo) {
		super(type, level, ammo);
	}

	/**
	 * The model's tail lies 2 blocks behind the origin, which the renderer places just behind the tip.
	 */
	@Override
	public double getTailOffset() {
		return TAIL_OFFSET;
	}

	/**
	 * Fallback pickup item when the arrow was created without ammo.
	 */
	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(ModItems.BALLISTA_ARROW);
	}

	/**
	 * The arrow has no animations.
	 */
	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	/**
	 * @return the GeckoLib animation cache of this arrow
	 */
	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.geoCache;
	}
}
