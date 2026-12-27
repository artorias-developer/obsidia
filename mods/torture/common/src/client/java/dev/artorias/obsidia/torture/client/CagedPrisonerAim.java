package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.torture.capture.Sacks;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a right click reach the prisoner of a cage through its bars ({@link CageAttackAim#aimThroughBars}) when it is meant
 * for the prisoner: a sack in the hand for one that can wear it or wears one, shackles for an unshackled one, or an empty hand
 * aimed at a sacked head. Any other click uses the cage. The caller looks behind the bars ({@link ClickAim}).
 */
public final class CagedPrisonerAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private CagedPrisonerAim() {
    }

    /**
     * Returns what a right click of the own player hits.
     *
     * @param player the own player
     * @param aimed  what was found before, or {@code null}
     * @param behind what {@link CageAttackAim#aimThroughBars} found from it
     * @return a hit of the caged prisoner, or {@code aimed}
     */
    public static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed, @Nullable HitResult behind) {
        ItemStack stack = player.getMainHandItem();

        if (!stack.isEmpty() && !stack.is(ModItems.SACK) && !stack.is(ModItems.SHACKLES))
            return aimed;

        if (behind == aimed || !(behind instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity prisoner))
            return aimed;

        return isMeantFor(player, prisoner, hit, stack) ? hit : aimed;
    }

    /**
     * Tells whether a click is meant for the prisoner behind the bars.
     *
     * @param player   the own player
     * @param prisoner the entity in the cage
     * @param hit      where it is hit
     * @param stack    a sack, shackles or nothing, in the main hand
     * @return {@code true} if the prisoner gets the click instead of the cage
     */
    private static boolean isMeantFor(LocalPlayer player, LivingEntity prisoner, EntityHitResult hit, ItemStack stack) {
        if (stack.is(ModItems.SACK))
            return Sacks.canWear(prisoner) || Sacks.isSacked(prisoner);

        if (stack.is(ModItems.SHACKLES))
            return Shackles.canWear(prisoner);

        return Sacks.isTakenOff(player, prisoner, hit.getLocation());
    }
}
