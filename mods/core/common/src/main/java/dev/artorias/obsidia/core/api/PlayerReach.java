package dev.artorias.obsidia.core.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * How far a player reaches blocks and entities. This version has no reach attributes, so these are the base values the
 * attributes of later versions have, measured from the eyes to the nearest point of the block or the hitbox like there.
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
        return player.getAbilities().instabuild ? CREATIVE : BLOCK;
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
        return !entity.isRemoved()
                && isWithin(player, entity.getBoundingBox(), (player.getAbilities().instabuild ? CREATIVE : ENTITY) + margin);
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
