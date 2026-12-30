package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.block.GallowsBlock;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.block.IronMaidenBlock;
import dev.artorias.obsidia.torture.block.PrisonBlock;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the parts of the prisons a right click hits where vanilla's ray cannot, since they stand out of their blocks: the
 * open door of a cage ({@link CageDoorAim}), the fallen stool of a gallows ({@link GallowsStoolAim}), the winch and the lever
 * of a guillotine ({@link GuillotineAim}) and the open doors of an iron maiden ({@link IronMaidenDoorAim}). One ray from the
 * eyes of the own player up to what vanilla found serves all of them: around every block it passes, nine blocks are looked
 * up, and only a prison block among them is asked for its part. Run once per click and once per tick by the hints.
 */
final class ZoneAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private ZoneAim() {
    }

    /**
     * Returns what a right click of the own player hits: the nearest such part in front of everything else the player aims
     * at, otherwise what vanilla found. A sneaking player with something in a hand uses the item, so nothing is searched.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @return a hit of the block the part belongs to, or {@code aimed}
     */
    static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed) {
        if (aimed == null || player.isSecondaryUseActive() && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()))
            return aimed;

        Vec3 eye = player.getEyePosition();
        double reach = PlayerReach.getBlockReach(player);

        if (aimed.getType() != HitResult.Type.MISS)
            reach = Math.min(reach, aimed.getLocation().distanceTo(eye));

        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        HitResult found = BlockGetter.traverseBlocks(eye, end, new Search(player.level(), eye, end), Search::pass, Search::getNearest);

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
     * Search along one ray, which keeps the nearest part found so far.
     */
    private static final class Search {
        private final Level level;
        private final Vec3 eye;
        private final Vec3 end;
        private final BlockPos.MutableBlockPos around = new BlockPos.MutableBlockPos();
        private @Nullable BlockHitResult nearest;

        /**
         * Starts a search.
         *
         * @param level level of the player
         * @param eye   start of the ray
         * @param end   end of the ray
         */
        private Search(Level level, Vec3 eye, Vec3 end) {
            this.level = level;
            this.eye = eye;
            this.end = end;
        }

        /**
         * Asks the prison blocks in and around a block the ray passes for a part it hits.
         *
         * @param passed position of the passed block
         * @return always {@code null}, so the ray goes on: a part found later may be nearer
         */
        private @Nullable BlockHitResult pass(BlockPos passed) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockState state = this.level.getBlockState(this.around.setWithOffset(passed, x, 0, z));

                    if (state.getBlock() instanceof PrisonBlock)
                        keepNearer(find(state, this.around.immutable(), passed));
                }
            }

            return null;
        }

        /**
         * Looks for the part of one prison block.
         *
         * @param state  state of the block
         * @param part   position of the block
         * @param passed position of the passed block
         * @return a hit of the block, or {@code null} if the ray meets no part of it
         */
        private @Nullable BlockHitResult find(BlockState state, BlockPos part, BlockPos passed) {
            if (state.getBlock() instanceof CageBlock)
                return CageDoorAim.findDoor(state, part, passed, this.eye, this.end);

            if (state.getBlock() instanceof GallowsBlock gallows)
                return GallowsStoolAim.findStool(gallows, state, part, passed, this.eye, this.end);

            if (state.getBlock() instanceof GuillotineBlock guillotine)
                return GuillotineAim.findMechanism(guillotine, state, part, passed, this.eye, this.end);

            return state.getBlock() instanceof IronMaidenBlock maiden
                    ? IronMaidenDoorAim.findDoor(maiden, state, part, passed, this.eye, this.end) : null;
        }

        /**
         * Keeps a found hit if none nearer was found before.
         *
         * @param hit the hit, or {@code null}
         */
        private void keepNearer(@Nullable BlockHitResult hit) {
            if (hit != null && (this.nearest == null
                    || hit.getLocation().distanceToSqr(this.eye) < this.nearest.getLocation().distanceToSqr(this.eye)))
                this.nearest = hit;
        }

        /**
         * Returns the result at the end of the ray.
         *
         * @return the nearest hit, or {@code null}
         */
        private @Nullable BlockHitResult getNearest() {
            return this.nearest;
        }
    }
}
