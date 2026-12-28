package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.CannonSmokeCloudEntity;
import dev.artorias.obsidia.siege.entity.projectile.BallistaArrowEntity;
import dev.artorias.obsidia.siege.entity.projectile.BallistaBolaEntity;
import dev.artorias.obsidia.siege.entity.projectile.BallistaBoltEntity;
import dev.artorias.obsidia.siege.entity.projectile.CannonBallEntity;
import dev.artorias.obsidia.siege.entity.projectile.CannonGrapeshotEntity;
import dev.artorias.obsidia.siege.entity.projectile.CannonSmokeShellEntity;
import dev.artorias.obsidia.siege.entity.projectile.CatapultBeehiveEntity;
import dev.artorias.obsidia.siege.entity.projectile.CatapultBoulderEntity;
import dev.artorias.obsidia.siege.entity.projectile.CatapultFirePotEntity;
import dev.artorias.obsidia.siege.entity.projectile.CatapultStoneBundleEntity;
import dev.artorias.obsidia.siege.entity.projectile.CatapultStoneFragmentEntity;
import dev.artorias.obsidia.siege.entity.projectile.MultiBarrelCannonBallEntity;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.entity.siege.BallistaEntity;
import dev.artorias.obsidia.siege.entity.siege.CannonEntity;
import dev.artorias.obsidia.siege.entity.siege.CatapultEntity;
import dev.artorias.obsidia.siege.entity.siege.CloudLadderEntity;
import dev.artorias.obsidia.siege.entity.siege.MantletEntity;
import dev.artorias.obsidia.siege.entity.siege.MultiBarrelCannonEntity;
import dev.artorias.obsidia.siege.entity.siege.BatteringRamEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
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
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Bola in flight. Tracked like the ballista arrow.
     */
    public static final EntityType<BallistaBolaEntity> BALLISTA_BOLA = ObsidiaSiege.REGISTRAR.entityType("ballista_bola",
            EntityType.Builder.<BallistaBolaEntity>of(BallistaBolaEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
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
     * Smoke shell in flight. Tracked like the cannon ball.
     */
    public static final EntityType<CannonSmokeShellEntity> CANNON_SMOKE_SHELL = ObsidiaSiege.REGISTRAR.entityType("cannon_smoke_shell",
            EntityType.Builder.<CannonSmokeShellEntity>of(CannonSmokeShellEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.328125F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Grapeshot pellet in flight. Tracked like the cannon ball.
     */
    public static final EntityType<CannonGrapeshotEntity> CANNON_GRAPESHOT = ObsidiaSiege.REGISTRAR.entityType("cannon_grapeshot",
            EntityType.Builder.<CannonGrapeshotEntity>of(CannonGrapeshotEntity::new, MobCategory.MISC)
                    .sized(0.125F, 0.125F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Multi-barrel cannon siege weapon. Its hitbox is as wide as the wheels and as high as the barrels; the disc and
     * the trail reach farther.
     */
    public static final EntityType<MultiBarrelCannonEntity> MULTI_BARREL_CANNON = ObsidiaSiege.REGISTRAR.entityType("multi_barrel_cannon",
            EntityType.Builder.<MultiBarrelCannonEntity>of(MultiBarrelCannonEntity::new, MobCategory.MISC)
                    .sized(1.25F, 1.15F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Small cannon ball of the multi-barrel cannon in flight. Tracked like the cannon ball.
     */
    public static final EntityType<MultiBarrelCannonBallEntity> MULTI_BARREL_CANNON_BALL = ObsidiaSiege.REGISTRAR.entityType("multi_barrel_cannon_ball",
            EntityType.Builder.<MultiBarrelCannonBallEntity>of(MultiBarrelCannonBallEntity::new, MobCategory.MISC)
                    .sized(0.125F, 0.125F)
                    .clientTrackingRange(8)
                    .updateInterval(20));

    /**
     * Smoke cloud left by a smoke shell. Tracked from afar, since the cloud is seen from far away; it never moves, so
     * it sends no movement updates, like a vanilla area effect cloud.
     */
    public static final EntityType<CannonSmokeCloudEntity> CANNON_SMOKE_CLOUD = ObsidiaSiege.REGISTRAR.entityType("cannon_smoke_cloud",
            EntityType.Builder.<CannonSmokeCloudEntity>of(CannonSmokeCloudEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(Integer.MAX_VALUE));

    /**
     * Catapult siege weapon. Its hitbox is as wide as the frame; the model reaches farther along its length.
     */
    public static final EntityType<CatapultEntity> CATAPULT = ObsidiaSiege.REGISTRAR.entityType("catapult",
            EntityType.Builder.<CatapultEntity>of(CatapultEntity::new, MobCategory.MISC)
                    .sized(3.15F, 2.95F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Catapult boulder in flight. Tracked farther than other projectiles, because it is thrown high and far.
     */
    public static final EntityType<CatapultBoulderEntity> CATAPULT_BOULDER = ObsidiaSiege.REGISTRAR.entityType("catapult_boulder",
            EntityType.Builder.<CatapultBoulderEntity>of(CatapultBoulderEntity::new, MobCategory.MISC)
                    .sized(0.65625F, 0.5625F)
                    .clientTrackingRange(10)
                    .updateInterval(20));

    /**
     * Stone bundle in flight, until it breaks apart. Tracked like the boulder, because it is thrown as high and far.
     */
    public static final EntityType<CatapultStoneBundleEntity> CATAPULT_STONE_BUNDLE = ObsidiaSiege.REGISTRAR.entityType("catapult_stone_bundle",
            EntityType.Builder.<CatapultStoneBundleEntity>of(CatapultStoneBundleEntity::new, MobCategory.MISC)
                    .sized(0.640625F, 0.59375F)
                    .clientTrackingRange(10)
                    .updateInterval(20));

    /**
     * Stone fragment of a stone bundle that broke apart. Tracked like the bundle, since it appears where the bundle
     * was.
     */
    public static final EntityType<CatapultStoneFragmentEntity> CATAPULT_STONE_FRAGMENT = ObsidiaSiege.REGISTRAR.entityType("catapult_stone_fragment",
            EntityType.Builder.<CatapultStoneFragmentEntity>of(CatapultStoneFragmentEntity::new, MobCategory.MISC)
                    .sized(0.328125F, 0.265625F)
                    .clientTrackingRange(10)
                    .updateInterval(20));

    /**
     * Fire pot in flight. Tracked like the boulder, because it is thrown as high and far.
     */
    public static final EntityType<CatapultFirePotEntity> CATAPULT_FIRE_POT = ObsidiaSiege.REGISTRAR.entityType("catapult_fire_pot",
            EntityType.Builder.<CatapultFirePotEntity>of(CatapultFirePotEntity::new, MobCategory.MISC)
                    .sized(0.4375F, 0.625F)
                    .clientTrackingRange(10)
                    .updateInterval(20));

    /**
     * Beehive in flight. Tracked like the boulder, because it is thrown as high and far.
     */
    public static final EntityType<CatapultBeehiveEntity> CATAPULT_BEEHIVE = ObsidiaSiege.REGISTRAR.entityType("catapult_beehive",
            EntityType.Builder.<CatapultBeehiveEntity>of(CatapultBeehiveEntity::new, MobCategory.MISC)
                    .sized(0.625F, 0.625F)
                    .clientTrackingRange(10)
                    .updateInterval(20));

    /**
     * Battering ram siege weapon. Its hitbox is as wide as the wheels and as high as the roof; the model reaches
     * farther along its length.
     */
    public static final EntityType<BatteringRamEntity> BATTERING_RAM = ObsidiaSiege.REGISTRAR.entityType("battering_ram",
            EntityType.Builder.<BatteringRamEntity>of(BatteringRamEntity::new, MobCategory.MISC)
                    .sized(3.15F, 3.35F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Mantlet, the wheeled shield. Its hitbox is as wide as the wall and as high as it; the pole dragged behind
     * reaches farther back.
     */
    public static final EntityType<MantletEntity> MANTLET = ObsidiaSiege.REGISTRAR.entityType("mantlet",
            EntityType.Builder.<MantletEntity>of(MantletEntity::new, MobCategory.MISC)
                    .sized(2.5F, 2.25F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Cloud ladder, the wheeled cart with a sliding ladder. Its hitbox is as wide as the wheels and as high as the
     * folded ladder; the cart and the slid out ladder reach farther along its length.
     */
    public static final EntityType<CloudLadderEntity> CLOUD_LADDER = ObsidiaSiege.REGISTRAR.entityType("cloud_ladder",
            EntityType.Builder.<CloudLadderEntity>of(CloudLadderEntity::new, MobCategory.MISC)
                    .sized(3.15F, 5.0F)
                    .clientTrackingRange(10)
                    .updateInterval(1));

    /**
     * Invisible carrier a player thrown by a catapult rides; tracked like the boulder and never saved.
     */
    public static final EntityType<ThrownPassengerEntity> THROWN_PASSENGER = ObsidiaSiege.REGISTRAR.entityType("thrown_passenger",
            EntityType.Builder.<ThrownPassengerEntity>of(ThrownPassengerEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .noSummon()
                    .clientTrackingRange(10)
                    .updateInterval(20));

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private ModEntities() {
    }

    /**
     * Forces class loading so the static registrations run during mod initialization, and loads the model shapes of
     * all siege weapons so none is read from the jar during play.
     */
    public static void init() {
        SiegeWeaponEntity.loadShapes(BallistaEntity.PROPERTIES, CannonEntity.PROPERTIES, CatapultEntity.PROPERTIES, BatteringRamEntity.PROPERTIES,
                MantletEntity.PROPERTIES, CloudLadderEntity.PROPERTIES, MultiBarrelCannonEntity.PROPERTIES);
    }
}
