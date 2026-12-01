package dev.artorias.obsidia.siege.entity.projectile;

import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.projectile.base.ExplosiveProjectileEntity;
import dev.artorias.obsidia.siege.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Catapult boulder in flight: an {@link ExplosiveProjectileEntity} falling as fast as an arrow, whose crater size comes
 * from {@link dev.artorias.obsidia.siege.config.CatapultConfig#craterBlocks}.
 */
public class CatapultBoulderEntity extends ExplosiveProjectileEntity {
    /**
     * Gravity of the boulder, in blocks per tick squared, shared by everything the catapult throws: with
     * {@link dev.artorias.obsidia.siege.entity.siege.CatapultEntity#MAX_THROW_SPEED} it gives the catapult a range of
     * 192 blocks.
     */
    public static final double GRAVITY = 0.0335;
    /**
     * Distance from the origin, the centre of the boulder, back to its surface, in blocks (the model reaches 5 pixels
     * behind its centre).
     */
    public static final double TAIL_OFFSET = 5.0 / ModelUnits.PIXELS_PER_BLOCK;
    /**
     * How far the bottom of the hitbox lies below the entity position, in blocks; the hitbox covers the whole boulder,
     * whose centre lies on the entity position.
     */
    public static final double HITBOX_DROP = 4.5 / ModelUnits.PIXELS_PER_BLOCK;

    /**
     * Constructor used by the entity type (client spawn packets, loading from disk).
     *
     * @param type  entity type of the boulder
     * @param level level the boulder exists in
     */
    public CatapultBoulderEntity(EntityType<? extends CatapultBoulderEntity> type, Level level) {
        super(type, level);
    }

    /**
     * Creates a boulder made from one item of the given ammo. Its damage is set by the catapult when launched.
     *
     * @param type  entity type of the boulder
     * @param level level the boulder is created in
     * @param ammo  ammo stack the boulder is made from; one item of it is copied
     */
    public CatapultBoulderEntity(EntityType<? extends CatapultBoulderEntity> type, Level level, ItemStack ammo) {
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
     * The boulder's back lies {@link #TAIL_OFFSET} behind the centre.
     *
     * @return {@link #TAIL_OFFSET}, in blocks
     */
    @Override
    public double getTailOffset() {
        return TAIL_OFFSET;
    }

    /**
     * The hitbox is lowered so it covers the whole boulder, whose centre lies on the entity position.
     *
     * @return {@link #HITBOX_DROP}, in blocks
     */
    @Override
    protected double getHitboxDrop() {
        return HITBOX_DROP;
    }

    /**
     * Takes the crater size from {@link dev.artorias.obsidia.siege.config.CatapultConfig#craterBlocks}.
     *
     * @return number of blocks the explosion breaks, from the settings
     */
    @Override
    protected int getCraterBlocks() {
        return SiegeConfig.get().catapult.craterBlocks;
    }

    /**
     * Fallback ammo item when the boulder was created without ammo.
     *
     * @return a single catapult boulder item
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CATAPULT_BOULDER);
    }
}
