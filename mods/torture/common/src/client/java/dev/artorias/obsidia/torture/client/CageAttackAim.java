package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.registry.ModTags;
import java.util.Optional;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a left click with a weapon ({@link ModTags#HITS_THROUGH_BARS}) hit the prisoner of a cage through its bars.
 * Vanilla's ray stops at the walls of the cage, so the prisoner behind them could never be aimed at; other items and
 * the bare hand break the cage as usual. Searched only for a left click aimed at a cage, never per frame; the
 * server gets an ordinary attack, which it checks by reach as any other.
 */
public final class CageAttackAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private CageAttackAim() {
    }

    /**
     * Returns what a left click of the own player hits: with a weapon in the main hand, a living entity inside the aimed
     * cage that the ray meets within the player's entity reach, otherwise what vanilla found.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @return a hit of the prisoner, or {@code aimed}
     */
    public static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed) {
        return player.getMainHandItem().is(ModTags.HITS_THROUGH_BARS) ? aimThroughBars(player, aimed) : aimed;
    }

    /**
     * Returns the living entity inside the aimed cage that the ray of the own player meets behind the bars within the
     * player's entity reach, otherwise what was found before.
     *
     * @param player the own player
     * @param aimed  what was found before, or {@code null}
     * @return a hit of the prisoner, or {@code aimed}
     */
    static @Nullable HitResult aimThroughBars(LocalPlayer player, @Nullable HitResult aimed) {
        if (!(aimed instanceof BlockHitResult block) || aimed.getType() != HitResult.Type.BLOCK)
            return aimed;

        BlockState state = player.level().getBlockState(block.getBlockPos());

        if (!(state.getBlock() instanceof CageBlock))
            return aimed;

        double reach = player.isCreative() ? PlayerReach.CREATIVE : PlayerReach.ENTITY;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        AABB inside = Cages.getInside(Cages.getLowerPos(block.getBlockPos(), state));
        Entity target = null;
        Vec3 point = null;
        double nearest = reach * reach;

        for (Entity entity : player.level().getEntities(player, inside, entity -> entity instanceof LivingEntity && entity.isPickable() && !entity.isSpectator())) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(entity.getPickRadius()).clip(eye, end);

            if (hit.isPresent() && hit.get().distanceToSqr(eye) <= nearest) {
                target = entity;
                point = hit.get();
                nearest = point.distanceToSqr(eye);
            }
        }

        return target == null ? aimed : new EntityHitResult(target, point);
    }
}
