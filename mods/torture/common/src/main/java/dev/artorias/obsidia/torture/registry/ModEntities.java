package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.entity.BurningStakeSeatEntity;
import dev.artorias.obsidia.torture.entity.CageSeatEntity;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import dev.artorias.obsidia.torture.entity.GuillotineSeatEntity;
import dev.artorias.obsidia.torture.entity.IronMaidenSeatEntity;
import dev.artorias.obsidia.torture.entity.PillorySeatEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registry of the mod's entity types.
 */
public final class ModEntities {
    private static final float SEAT_SIZE = 0.1F;
    private static final int SEAT_TRACKING_RANGE = 10;

    /**
     * Seat that holds the prisoner of a cage. It never moves, so after it appears no position is sent for it.
     */
    public static final EntityType<CageSeatEntity> CAGE_SEAT = ObsidiaTorture.REGISTRAR.entityType("cage_seat",
            EntityType.Builder.<CageSeatEntity>of(CageSeatEntity::new, MobCategory.MISC)
                    .sized(SEAT_SIZE, SEAT_SIZE)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(SEAT_TRACKING_RANGE)
                    .updateInterval(Integer.MAX_VALUE));

    /**
     * Seat that holds the prisoner of a pillory. It never moves, so after it appears no position is sent for it.
     */
    public static final EntityType<PillorySeatEntity> PILLORY_SEAT = ObsidiaTorture.REGISTRAR.entityType("pillory_seat",
            EntityType.Builder.<PillorySeatEntity>of(PillorySeatEntity::new, MobCategory.MISC)
                    .sized(SEAT_SIZE, SEAT_SIZE)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(SEAT_TRACKING_RANGE)
                    .updateInterval(Integer.MAX_VALUE));

    /**
     * Seat that holds the prisoner of a guillotine. It never moves, so after it appears no position is sent for it.
     */
    public static final EntityType<GuillotineSeatEntity> GUILLOTINE_SEAT = ObsidiaTorture.REGISTRAR.entityType("guillotine_seat",
            EntityType.Builder.<GuillotineSeatEntity>of(GuillotineSeatEntity::new, MobCategory.MISC)
                    .sized(SEAT_SIZE, SEAT_SIZE)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(SEAT_TRACKING_RANGE)
                    .updateInterval(Integer.MAX_VALUE));

    /**
     * Seat that holds the prisoner of a gallows. It never moves, so after it appears no position is sent for it.
     */
    public static final EntityType<GallowsSeatEntity> GALLOWS_SEAT = ObsidiaTorture.REGISTRAR.entityType("gallows_seat",
            EntityType.Builder.<GallowsSeatEntity>of(GallowsSeatEntity::new, MobCategory.MISC)
                    .sized(SEAT_SIZE, SEAT_SIZE)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(SEAT_TRACKING_RANGE)
                    .updateInterval(Integer.MAX_VALUE));

    /**
     * Seat that holds the prisoner of a burning stake. It never moves, so after it appears no position is sent for it.
     */
    public static final EntityType<BurningStakeSeatEntity> BURNING_STAKE_SEAT = ObsidiaTorture.REGISTRAR.entityType("burning_stake_seat",
            EntityType.Builder.<BurningStakeSeatEntity>of(BurningStakeSeatEntity::new, MobCategory.MISC)
                    .sized(SEAT_SIZE, SEAT_SIZE)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(SEAT_TRACKING_RANGE)
                    .updateInterval(Integer.MAX_VALUE));

    /**
     * Seat that holds the prisoner of an iron maiden. It never moves, so after it appears no position is sent for it.
     */
    public static final EntityType<IronMaidenSeatEntity> IRON_MAIDEN_SEAT = ObsidiaTorture.REGISTRAR.entityType("iron_maiden_seat",
            EntityType.Builder.<IronMaidenSeatEntity>of(IronMaidenSeatEntity::new, MobCategory.MISC)
                    .sized(SEAT_SIZE, SEAT_SIZE)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(SEAT_TRACKING_RANGE)
                    .updateInterval(Integer.MAX_VALUE));

    /**
     * Prevents instantiation; the class only holds the registered entity types.
     */
    private ModEntities() {
    }

    /**
     * Loads the class, which registers the entity types. Called by {@code ObsidiaTorture.init()}.
     */
    public static void init() {
    }
}
