package dev.artorias.obsidia.furniture.registry;

import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.entity.SeatEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registry of the mod's entity types.
 */
public final class ModEntities {
    private static final float SEAT_SIZE = 0.1F;
    private static final int SEAT_TRACKING_RANGE = 10;

    /**
     * Seat of a sitting player. It never moves, so no position is sent after it appears.
     */
    public static final EntityType<SeatEntity> SEAT = ObsidiaFurniture.REGISTRAR.entityType("seat",
            EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(SEAT_SIZE, SEAT_SIZE)
                    .passengerAttachments(0.0F)
                    .fireImmune()
                    .noSummon()
                    .clientTrackingRange(SEAT_TRACKING_RANGE)
                    .updateInterval(Integer.MAX_VALUE));

    /**
     * Prevents instantiation; the class only holds the registered entity type.
     */
    private ModEntities() {
    }

    /**
     * Loads the class, which registers the entity type. Called by {@code ObsidiaFurniture.init()}.
     */
    public static void init() {
    }
}
