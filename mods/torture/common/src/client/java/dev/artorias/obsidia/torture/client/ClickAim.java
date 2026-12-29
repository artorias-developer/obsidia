package dev.artorias.obsidia.torture.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * What a right click of the own player hits, with the parts of the prison blocks and the caged prisoners vanilla's ray
 * misses. Asked by the click and by the hints ({@link CaptureHints}), so both always agree.
 */
public final class ClickAim {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private ClickAim() {
    }

    /**
     * Returns the cage if its open door is in front, the gallows if its fallen stool is, the guillotine if its winch or
     * lever is, the iron maiden if one of its open doors is, or the prisoner of a cage if the click is meant for it. Without any of them the aim stays vanilla's.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @return what the click hits
     */
    public static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed) {
        HitResult block = aimAtBlocks(player, aimed);

        return CagedPrisonerAim.aim(player, block, CageAttackAim.aimThroughBars(player, block));
    }

    /**
     * Returns the same as {@link #aim(LocalPlayer, HitResult)} for a caller that has already looked behind the bars, so
     * the cage is searched only once.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @param behind what {@link CageAttackAim#aimThroughBars} found from it
     * @return what the click hits
     */
    static @Nullable HitResult aim(LocalPlayer player, @Nullable HitResult aimed, @Nullable HitResult behind) {
        HitResult block = aimAtBlocks(player, aimed);

        return CagedPrisonerAim.aim(player, block, block == aimed ? behind : CageAttackAim.aimThroughBars(player, block));
    }

    /**
     * Returns the prison block whose door, stool, winch or lever is in front, otherwise what vanilla found.
     *
     * @param player the own player
     * @param aimed  what vanilla found, or {@code null}
     * @return what the click hits without a look behind the bars
     */
    private static @Nullable HitResult aimAtBlocks(LocalPlayer player, @Nullable HitResult aimed) {
        return IronMaidenDoorAim.aim(player, GuillotineAim.aim(player, GallowsStoolAim.aim(player, CageDoorAim.aim(player, aimed))));
    }
}
