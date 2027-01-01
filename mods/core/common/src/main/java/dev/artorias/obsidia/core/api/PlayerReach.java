package dev.artorias.obsidia.core.api;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * How far a player reaches blocks and entities. Vanilla has no reach attributes in this version, so these are the base values the
 * attributes of later versions have; where the loader has such attributes, their values count. The reach is measured from the eyes to the
 * nearest point of the block or the hitbox, like in later versions.
 */
public final class PlayerReach {
    /**
     * Reach for blocks in survival, in blocks.
     */
    public static final double BLOCK = 4.5;
    /**
     * Reach for entities in survival, in blocks.
     */
    public static final double ENTITY = 3.0;
    /**
     * Reach for blocks and entities in creative mode, in blocks.
     */
    public static final double CREATIVE = 5.0;

    private static final double CREATIVE_EXTRA_BLOCK = CREATIVE - BLOCK;
    private static final double CREATIVE_EXTRA_ENTITY = CREATIVE - ENTITY;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private PlayerReach() {
    }

    /**
     * Returns how far a player reaches blocks.
     *
     * @param player the player
     * @return the reach in blocks
     */
    public static double getBlockReach(Player player) {
        return addCreative(player, ObsidiaPlatform.INSTANCE.getBlockReach(player), CREATIVE_EXTRA_BLOCK);
    }

    /**
     * Returns how far a player reaches entities.
     *
     * @param player the player
     * @return the reach in blocks
     */
    public static double getEntityReach(Player player) {
        return addCreative(player, ObsidiaPlatform.INSTANCE.getEntityReach(player), CREATIVE_EXTRA_ENTITY);
    }

    /**
     * Tells whether a block lies within a player's reach.
     *
     * @param player the player
     * @param pos    position of the block
     * @param margin extra distance allowed, in blocks
     * @return {@code true} if it does
     */
    public static boolean canReachBlock(Player player, BlockPos pos, double margin) {
        return isWithin(player, new AABB(pos), getBlockReach(player) + margin);
    }

    /**
     * Tells whether an entity lies within a player's reach.
     *
     * @param player the player
     * @param entity the entity
     * @param margin extra distance allowed, in blocks
     * @return {@code true} if it does and the entity still exists
     */
    public static boolean canReachEntity(Player player, Entity entity, double margin) {
        return !entity.isRemoved() && isWithin(player, entity.getBoundingBox(), getEntityReach(player) + margin);
    }

    /**
     * Adds what creative mode adds to a reach, unless another mod took the reach away.
     *
     * @param player the player
     * @param reach  the reach in survival, in blocks
     * @param extra  distance creative mode adds, in blocks
     * @return the reach in blocks
     */
    private static double addCreative(Player player, double reach, double extra) {
        return reach > 0.0 && player.getAbilities().instabuild ? reach + extra : reach;
    }

    /**
     * Tells whether a box lies closer to a player's eyes than a distance.
     *
     * @param player   the player
     * @param box      the box
     * @param distance the distance in blocks
     * @return {@code true} if it does
     */
    private static boolean isWithin(Player player, AABB box, double distance) {
        return box.distanceToSqr(player.getEyePosition()) < distance * distance;
    }
}
