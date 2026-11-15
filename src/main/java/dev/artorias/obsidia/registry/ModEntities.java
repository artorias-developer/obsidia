package dev.artorias.obsidia.registry;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.entity.projectile.BallistaArrowEntity;
import dev.artorias.obsidia.entity.projectile.BallistaBoltEntity;
import dev.artorias.obsidia.entity.projectile.CannonBallEntity;
import dev.artorias.obsidia.entity.siege.BallistaEntity;
import dev.artorias.obsidia.entity.siege.CannonEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registry of the mod's entity types: the siege weapons and their projectiles.
 */
public final class ModEntities {
    /**
     * Ballista siege weapon.
     */
    public static final EntityType<BallistaEntity> BALLISTA = register("ballista",
            EntityType.Builder.<BallistaEntity>of(BallistaEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.2F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Bolt fired by a ballista from a vanilla arrow.
     */
    public static final EntityType<BallistaBoltEntity> BALLISTA_BOLT = register("ballista_bolt",
            EntityType.Builder.<BallistaBoltEntity>of(BallistaBoltEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Ballista arrow in flight.
     */
    public static final EntityType<BallistaArrowEntity> BALLISTA_ARROW = register("ballista_arrow",
            EntityType.Builder.<BallistaArrowEntity>of(BallistaArrowEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Cannon siege weapon.
     */
    public static final EntityType<CannonEntity> CANNON = register("cannon",
            EntityType.Builder.<CannonEntity>of(CannonEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.3F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Cannon ball in flight.
     */
    public static final EntityType<CannonBallEntity> CANNON_BALL = register("cannon_ball",
            EntityType.Builder.<CannonBallEntity>of(CannonBallEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private ModEntities() {
    }

    /**
     * Builds and registers an entity type under the mod namespace.
     *
     * @param <T>     entity class
     * @param name    id path of the entity type
     * @param builder builder of the entity type
     * @return the registered entity type
     */
    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, Obsidia.id(name), builder.build(name));
    }

    /**
     * Forces class loading so the static registrations run during mod initialization.
     */
    public static void init() {
    }
}
