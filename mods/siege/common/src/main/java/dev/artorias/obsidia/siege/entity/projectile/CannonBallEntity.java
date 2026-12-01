package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.base.ExplosiveProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Cannon ball in flight: an {@link ExplosiveProjectileEntity} falling half as fast as an arrow, whose crater size comes
 * from {@link dev.artorias.obsidia.siege.config.CannonConfig#craterBlocks}.
 */
public class CannonBallEntity extends ExplosiveProjectileEntity {
    /**
     * Gravity of the ball, in blocks per tick squared, 5 times weaker than an arrow's: with
     * {@link dev.artorias.obsidia.siege.entity.siege.CannonEntity#BALL_SPEED} a ball sinks about 2 blocks below the
     * crosshair at 64 blocks and 9 at 128, and the cannon reaches about 283 blocks at its highest elevation.
     */
    public static final double GRAVITY = 0.01;
    /**
     * Distance from the origin, the centre of the ball, back to its surface, in blocks (the model is 4 pixels across).
     */
    public static final double TAIL_OFFSET = 2.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * How far the bottom of the hitbox lies below the entity position, in blocks; the hitbox covers the whole ball,
     * whose centre lies on the entity position.
     */
    public static final double HITBOX_DROP = 2.0 / ModelUnits.PIXELS_PER_BLOCK;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the ball
     * @param level level the ball exists in
     */
    public CannonBallEntity(EntityType<? extends CannonBallEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a cannon ball made from one item of the given ammo. Its damage is set by the cannon when launched.
     *
     * @param type  entity type of the ball
     * @param level level the ball is created in
     * @param ammo  ammo stack the ball is made from; one item of it is copied
     */
    public CannonBallEntity(EntityType<? extends CannonBallEntity> type, Level level, ItemStack ammo) {
        super(type, level, ammo);
    }

    /**
     * Falls with {@link #GRAVITY}.
     *
     * @return the downward acceleration per tick, {@link #GRAVITY}
     */
    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    /**
     * The ball's back lies its radius behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * The hitbox is lowered so it covers the whole ball, whose centre lies on the entity position.
     *
     * @return {@link #HITBOX_DROP}, in blocks
     */
    @Override
    protected double getHitboxDrop() {
        return HITBOX_DROP;
    }

    /**
     * Takes the crater size from {@link dev.artorias.obsidia.siege.config.CannonConfig#craterBlocks}.
     *
     * @return number of blocks the explosion breaks, from the settings
     */
    @Override
    protected int getCraterBlocks() {
        return SiegeConfig.get().cannon.craterBlocks;
    }

    /**
     * Fallback ammo item when the ball was created without ammo.
     *
     * @return a single cannon ball item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CANNON_BALL);
    }
}
