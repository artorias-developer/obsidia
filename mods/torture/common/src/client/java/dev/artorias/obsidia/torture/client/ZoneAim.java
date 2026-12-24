package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.PlayerReach;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the right-click aims of the prisons share ({@link CageDoorAim}, {@link GallowsStoolAim}, {@link GuillotineAim}):
 * a ray from the eyes of the own player up to what vanilla found, through the blocks it passes, asking each for a part
 * vanilla's ray cannot hit.
 */
final class ZoneAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private ZoneAim() {
    }

    /**
     * Returns what a right click of the own player hits: the first part the finder finds along the ray, in front of
     * everything else the player aims at, otherwise what vanilla found. A sneaking player with something in a hand uses
     * the item, so nothing is searched.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @param finder looks for a part in one block the ray passes
     * @return the found part, or {@code aimed}
     */
    static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed, Finder finder) {
        if (aimed == null || player.isSecondaryUseActive() && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()))
            return aimed;

        Vec3 eye = player.getEyePosition();
        double reach = PlayerReach.getBlockReach(player);

        if (aimed.getType() != HitResult.Type.MISS)
            reach = Math.min(reach, aimed.getLocation().distanceTo(eye));

        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        HitResult found = BlockGetter.traverseBlocks(eye, end, player.level(), (level, pos) -> finder.find(level, pos, eye, end), level -> null);

        return found == null ? aimed : found;
    }

    /**
     * Moves a point into a block, so a hit on a part reaching out of its block lies on the block the server checks.
     *
     * @param pos   the block
     * @param point the point
     * @return the nearest point inside the block
     */
    static Vec3 clampInto(BlockPos pos, Vec3 point) {
        return new Vec3(Mth.clamp(point.x, pos.getX(), pos.getX() + 1.0), Mth.clamp(point.y, pos.getY(), pos.getY() + 1.0),
                Mth.clamp(point.z, pos.getZ(), pos.getZ() + 1.0));
    }

    /**
     * Looks for a part in one block the ray passes.
     */
    @FunctionalInterface
    interface Finder {
        /**
         * Looks for a part in a block.
         *
         * @param level level of the player
         * @param pos   block the ray passes
         * @param eye   start of the ray
         * @param end   end of the ray
         * @return the hit of the part, or {@code null} to go on along the ray
         */
        @Nullable BlockHitResult find(Level level, BlockPos pos, Vec3 eye, Vec3 end);
    }
}
