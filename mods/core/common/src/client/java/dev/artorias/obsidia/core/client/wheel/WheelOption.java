package dev.artorias.obsidia.core.client.wheel;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * One choice of an {@link ActionWheelScreen}: its name, the item drawn as its icon and what it does once chosen.
 *
 * @param label  name of the choice, shown in the middle of the wheel while it is picked
 * @param icon   item drawn in its sector
 * @param action runs on the client after the wheel has closed, so it may open another screen
 */
public record WheelOption(Component label, ItemStack icon, Runnable action) {
}
