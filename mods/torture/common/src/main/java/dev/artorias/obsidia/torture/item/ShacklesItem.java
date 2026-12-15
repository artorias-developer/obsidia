package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Shackles;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Shackles. Bound to a key with an empty key ({@link KeyItem}), they are put on a weakened humanoid with a right
 * click; the rules live in {@link Shackles}, which the loader part calls before vanilla's entity interaction, so a
 * villager does not open its trades instead.
 */
public class ShacklesItem extends Item {
    /**
     * Creates the item.
     *
     * @param properties item properties
     */
    public ShacklesItem(Properties properties) {
        super(properties);
    }

    /**
     * Adds the name of the lock of bound shackles.
     *
     * @param stack   the shackles
     * @param level   level the tooltip is shown in, or null, unused
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags, unused
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        Lock.addTooltip(Lock.of(stack), lines);
    }
}
