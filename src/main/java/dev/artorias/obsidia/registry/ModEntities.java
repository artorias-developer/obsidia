package dev.artorias.obsidia.registry;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.entity.projectile.BallistaArrowEntity;
import dev.artorias.obsidia.entity.projectile.BallistaBoltEntity;
import dev.artorias.obsidia.entity.siege.BallistaEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	public static final EntityType<BallistaEntity> BALLISTA = register("ballista",
			EntityType.Builder.<BallistaEntity>of(BallistaEntity::new, MobCategory.MISC)
					.sized(1.6F, 1.2F)
					.clientTrackingRange(10)
					.updateInterval(1));

	public static final EntityType<BallistaBoltEntity> BALLISTA_BOLT = register("ballista_bolt",
			EntityType.Builder.<BallistaBoltEntity>of(BallistaBoltEntity::new, MobCategory.MISC)
					.sized(0.5F, 0.5F)
					.clientTrackingRange(8)
					.updateInterval(20));

	public static final EntityType<BallistaArrowEntity> BALLISTA_ARROW = register("ballista_arrow",
			EntityType.Builder.<BallistaArrowEntity>of(BallistaArrowEntity::new, MobCategory.MISC)
					.sized(0.5F, 0.5F)
					.clientTrackingRange(8)
					.updateInterval(20));

	private ModEntities() {}

	/**
	 * Builds and registers an entity type under the mod namespace.
	 */
	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, Obsidia.id(name), builder.build(name));
	}

	/**
	 * Forces class loading so the static registrations run during mod initialization.
	 */
	public static void init() {}
}
