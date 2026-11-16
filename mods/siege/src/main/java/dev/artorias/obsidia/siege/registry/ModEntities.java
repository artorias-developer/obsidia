package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.projectile.BallistaArrowEntity;
import dev.artorias.obsidia.siege.entity.projectile.BallistaBoltEntity;
import dev.artorias.obsidia.siege.entity.projectile.CannonBallEntity;
import dev.artorias.obsidia.siege.entity.siege.BallistaEntity;
import dev.artorias.obsidia.siege.entity.siege.CannonEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registry of the mod's entity types: the siege weapons and their projectiles.
 */
public final class ModEntities {
    /**
     * Ballista siege weapon.
     */
    public static final EntityType<BallistaEntity> BALLISTA = ObsidiaSiege.REGISTRAR.entityType("ballista",
            EntityType.Builder.<BallistaEntity>of(BallistaEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.2F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Bolt fired by a ballista from a vanilla arrow.
     */
    public static final EntityType<BallistaBoltEntity> BALLISTA_BOLT = ObsidiaSiege.REGISTRAR.entityType("ballista_bolt",
            EntityType.Builder.<BallistaBoltEntity>of(BallistaBoltEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Ballista arrow in flight.
     */
    public static final EntityType<BallistaArrowEntity> BALLISTA_ARROW = ObsidiaSiege.REGISTRAR.entityType("ballista_arrow",
            EntityType.Builder.<BallistaArrowEntity>of(BallistaArrowEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Cannon siege weapon.
     */
    public static final EntityType<CannonEntity> CANNON = ObsidiaSiege.REGISTRAR.entityType("cannon",
            EntityType.Builder.<CannonEntity>of(CannonEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.3F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Cannon ball in flight.
     */
    public static final EntityType<CannonBallEntity> CANNON_BALL = ObsidiaSiege.REGISTRAR.entityType("cannon_ball",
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
     * Forces class loading so the static registrations run during mod initialization.
     */
    public static void init() {
    }
}
