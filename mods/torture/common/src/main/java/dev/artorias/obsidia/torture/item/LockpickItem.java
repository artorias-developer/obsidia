package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Lockpicking;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Lockpick. A shackled player uses it to pick their own shackles, any player uses it on a locked prison block to pick
 * its lock ({@code Prisons.useItem}) or on a shackled prisoner ({@code Shackles.onUseEntity}); all open the picking minigame ({@link Lockpicking}). A pick breaks when the lock
 * is forced too long.
 */
public class LockpickItem extends Item {
    /**
     * Creates the item.
     *
     * @param properties item properties
     */
    public LockpickItem(Properties properties) {
        super(properties);
    }

    /**
     * Starts picking the shackles of a shackled player. Both sides decide the same from the synced shackles; neither
     * swings the arm.
     *
     * @param level  level of the player
     * @param player player using the lockpick
     * @param hand   hand holding it
     * @return consumed for a shackled player, otherwise passed
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!Shackles.isShackled(player))
            return InteractionResultHolder.pass(stack);

        Lockpicking.start(player, hand, null);
        return InteractionResultHolder.consume(stack);
    }
}
