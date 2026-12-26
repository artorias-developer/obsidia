package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.capture.Pillories;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Seat of a pillory ({@link PrisonSeatEntity}): it stands in the main part and places the rider in the boards.
 */
public class PillorySeatEntity extends PrisonSeatEntity {
    private static final double SIDE = 0.5;
    private static final double FORWARD = 2.0 / ModelUnits.PIXELS_PER_BLOCK;
    private static final double DISMOUNT_DISTANCE = 0.85;
    private static final double BODY_BEHIND = 14.0 / ModelUnits.PIXELS_PER_BLOCK;

    /**
     * Creates a seat, also used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    public PillorySeatEntity(EntityType<? extends PillorySeatEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates the seat of a pillory.
     *
     * @param level  level of the pillory
     * @param main   position of its main part
     * @param facing side the front of the pillory faces
     */
    public PillorySeatEntity(Level level, BlockPos main, Direction facing) {
        super(ModEntities.PILLORY_SEAT, level, main, facing);
    }

    /**
     * Places the prisoner in the middle of the boards, a little in front of them, where the neck hole leaves the view
     * free.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    protected Vec3 getRiderPosition(Entity passenger) {
        return getMiddle().add(getFront().scale(FORWARD));
    }

    /**
     * Places the prisoner and stretches its hitbox back over the body bent behind the boards ({@code PilloryPose}, back
     * of the legs about {@value #BODY_BEHIND} blocks behind its feet), so it can be hit and clicked from behind, and
     * keeps it no higher than the pillory ({@link Pillories#HEIGHT}). Both
     * sides do it each tick after placing it; any other move of the prisoner gives it vanilla's box until then, and
     * getting off gives it back for good. Only the prisoner of a pillory pays for it.
     *
     * @param passenger    the prisoner
     * @param moveFunction moves the prisoner
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);

        AABB box = passenger.getBoundingBox();
        double stretch = Math.max(0.0, BODY_BEHIND - passenger.getBbWidth() / 2.0);

        passenger.setBoundingBox(box.expandTowards(getFront().scale(-stretch)).setMaxY(Math.min(box.maxY, getY() + Pillories.HEIGHT)));
    }

    /**
     * Lets the prisoner off behind the boards, where its body was, or in front of them when something is in the way,
     * otherwise on top of the pillory.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 step = getFront().scale(DISMOUNT_DISTANCE);
        Vec3 behind = getMiddle().subtract(step);
        Vec3 ahead = getMiddle().add(step);

        if (fits(passenger, behind))
            return behind;

        return fits(passenger, ahead) ? ahead : getMiddle().add(0.0, Pillories.HEIGHT, 0.0);
    }

    /**
     * Returns the middle of the floor of the pillory, between its two columns.
     *
     * @return the middle
     */
    private Vec3 getMiddle() {
        return position().add(getRight().scale(SIDE));
    }

    /**
     * Keeps the prisoner from its own items: its hands are locked in the boards.
     *
     * @return always {@code true}
     */
    @Override
    public boolean tiesHands() {
        return true;
    }

    /**
     * Returns the settings of this block.
     *
     * @return the current settings
     */
    @Override
    public PrisonBreakConfig getSettings() {
        return TortureConfig.get().pillory;
    }
}
