package dev.artorias.obsidia.torture.entity;

import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Seat of a gallows ({@link PrisonSeatEntity}): it stands in the main part and holds the prisoner on the stool between
 * the two columns, its neck in the noose. The prisoner stays there when the stool is kicked away, its feet in the air;
 * clients draw the body swinging on the rope. It never gets off by itself. A client also keeps here the size of the head
 * of the prisoner as it was last drawn, which the noose is fitted to, and its strength, the share of health left followed
 * smoothly, which the struggle of the hanged body grows with.
 */
public class GallowsSeatEntity extends PrisonSeatEntity {
    /**
     * Height of the top of the stool, where the feet of the prisoner stand, in blocks.
     */
    public static final double STOOL_TOP = 9.0 / 16.0;

    private static final double SIDE = 0.5;
    private static final float DEFAULT_NECK = 1.5F;
    private static final float DEFAULT_HALF_WIDTH = 0.25F;
    private static final float STRENGTH_TICKS = 10.0F;

    private float neck = DEFAULT_NECK;
    private float headTop = DEFAULT_NECK + 2.0F * DEFAULT_HALF_WIDTH;
    private float headLeft = -DEFAULT_HALF_WIDTH;
    private float headRight = DEFAULT_HALF_WIDTH;
    private float headFront = -DEFAULT_HALF_WIDTH;
    private float headBack = DEFAULT_HALF_WIDTH;
    private float bodyFront = -DEFAULT_HALF_WIDTH / 2.0F;
    private float strength = -1.0F;
    private double strengthTime;

    /**
     * Creates a seat, also used by the entity type.
     *
     * @param type  type of the seat
     * @param level level of the seat
     */
    public GallowsSeatEntity(EntityType<? extends GallowsSeatEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates the seat of a gallows.
     *
     * @param level  level of the gallows
     * @param main   position of its main part
     * @param facing side the front of the gallows faces
     */
    public GallowsSeatEntity(Level level, BlockPos main, Direction facing) {
        super(ModEntities.GALLOWS_SEAT, level, main, facing);
    }

    /**
     * Never lets the prisoner off by itself: its neck is in the noose.
     *
     * @return always {@code false}
     */
    @Override
    public boolean canLeaveAlone() {
        return false;
    }

    /**
     * Places the prisoner on the stool in the middle between the two columns, facing the front.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    protected Vec3 getRiderPosition(Entity passenger) {
        return getMiddle().add(0.0, STOOL_TOP, 0.0);
    }

    /**
     * Returns the middle of the floor between the two columns.
     *
     * @return the point in the level
     */
    private Vec3 getMiddle() {
        return position().subtract(getRight().scale(SIDE));
    }

    /**
     * Places the prisoner and, on a client, tells the gallows whose seat this is, so its renderer finds the prisoner
     * without searching. Costs a block entity lookup per tick on a client while somebody hangs.
     *
     * @param passenger    the prisoner
     * @param moveFunction moves the prisoner
     */
    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);

        if (level().isClientSide && getPrison() instanceof GallowsBlockEntity gallows)
            gallows.setSeat(this);
    }

    /**
     * Lets the prisoner off in front of the gallows, else behind it, otherwise on the stool.
     *
     * @param passenger the prisoner
     * @return the position of its feet
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 middle = getMiddle();

        for (Vec3 place : new Vec3[]{middle.add(getFront()), middle.subtract(getFront())}) {
            if (fits(passenger, place))
                return place;
        }

        return middle.add(0.0, STOOL_TOP, 0.0);
    }

    /**
     * Notes on a client the head of the prisoner as it is drawn, in blocks around the middle of its feet, as seen in
     * the space of the gallows facing north: the neck is the bottom of the head.
     *
     * @param neck  height of the neck above the feet
     * @param top   height of the top of the head above the feet
     * @param left  least X of the head
     * @param right greatest X of the head
     * @param front least Z of the head, its face
     * @param back  greatest Z of the head
     */
    public void setHead(float neck, float top, float left, float right, float front, float back) {
        this.neck = neck;
        this.headTop = top;
        this.headLeft = left;
        this.headRight = right;
        this.headFront = front;
        this.headBack = back;
    }

    /**
     * Returns the height of the neck of the prisoner above its feet, as last drawn on this client.
     *
     * @return the height in blocks
     */
    public float getNeck() {
        return this.neck;
    }

    /**
     * Returns the height of the top of the head of the prisoner above its feet, as last drawn on this client.
     *
     * @return the height in blocks
     */
    public float getHeadTop() {
        return this.headTop;
    }

    /**
     * Returns the least X of the head of the prisoner, as last drawn on this client.
     *
     * @return the X in blocks
     */
    public float getHeadLeft() {
        return this.headLeft;
    }

    /**
     * Returns the greatest X of the head of the prisoner, as last drawn on this client.
     *
     * @return the X in blocks
     */
    public float getHeadRight() {
        return this.headRight;
    }

    /**
     * Returns the least Z of the head of the prisoner, its face, as last drawn on this client.
     *
     * @return the Z in blocks
     */
    public float getHeadFront() {
        return this.headFront;
    }

    /**
     * Returns the greatest Z of the head of the prisoner, as last drawn on this client.
     *
     * @return the Z in blocks
     */
    public float getHeadBack() {
        return this.headBack;
    }

    /**
     * Notes the front of the body of the prisoner, as drawn on this client, so the noose lies against it under the
     * chin. Client only.
     *
     * @param front least Z of the body, its chest
     */
    public void setBodyFront(float front) {
        this.bodyFront = front;
    }

    /**
     * Returns the least Z of the body of the prisoner, its chest, as last drawn on this client.
     *
     * @return the Z in blocks
     */
    public float getBodyFront() {
        return this.bodyFront;
    }

    /**
     * Returns the strength of the hanged prisoner on this client: the share of its health left, 0 once it is dying,
     * followed smoothly over about half a second, so the struggle does not jump at every hit of the rope. The first call
     * takes the share at once; further calls in the same frame return the same value. Client only.
     *
     * @param prisoner    the prisoner
     * @param partialTick fraction of the current tick
     * @return the strength, 0 to 1
     */
    public float getStrength(LivingEntity prisoner, float partialTick) {
        double time = level().getGameTime() + (double) partialTick;
        float target = prisoner.isDeadOrDying() ? 0.0F : Mth.clamp(prisoner.getHealth() / prisoner.getMaxHealth(), 0.0F, 1.0F);

        if (this.strength < 0.0F || time < this.strengthTime) {
            this.strength = target;
        } else if (time > this.strengthTime) {
            this.strength += (target - this.strength) * (1.0F - (float) Math.exp(-(time - this.strengthTime) / STRENGTH_TICKS));
        }

        this.strengthTime = time;
        return this.strength;
    }
}
