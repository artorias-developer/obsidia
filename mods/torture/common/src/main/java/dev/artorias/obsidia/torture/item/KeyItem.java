package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.network.c2s.BindShacklesPayload;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import dev.artorias.obsidia.torture.registry.ModItems;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Key. Crafted empty; a right click with an empty key and shackles not bound yet, one in each hand, or with an empty
 * key in the main hand on an unbound cage, opens the screen for the name of the lock, after which the server binds
 * both to one new lock ({@code BindShacklesPayload}, {@code BindCagePayload}). A bound key opens only that lock, see
 * {@link Shackles}.
 */
public class KeyItem extends Item {
    private static Consumer<Function<String, CustomPacketPayload>> lockNameScreen = payload -> {
    };

    /**
     * Creates the item.
     *
     * @param properties item properties
     */
    public KeyItem(Properties properties) {
        super(properties);
    }

    /**
     * Sets what opens the screen for the name of a lock. Called by the client initializer, because common code cannot
     * reference client screens; on a dedicated server nothing is set and nothing opens.
     *
     * @param opener opens the screen on the client, given what builds the binding payload from the typed name
     */
    public static void setLockNameScreen(Consumer<Function<String, CustomPacketPayload>> opener) {
        lockNameScreen = opener;
    }

    /**
     * Opens the screen for the name of a lock on the client.
     *
     * @param payload builds the payload that binds the lock from the typed name
     */
    public static void openLockNameScreen(Function<String, CustomPacketPayload> payload) {
        lockNameScreen.accept(payload);
    }

    /**
     * Opens the screen for the name of the lock when an empty key in one hand meets unbound shackles in the other,
     * whichever hand holds which. Both sides decide the same from the synced items; neither swings the arm, and the server does nothing
     * until the client sends the name.
     *
     * @param level  level of the player
     * @param player player using the key
     * @param hand   hand holding the key
     * @return consumed when binding is possible, otherwise passed
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!canBind(player))
            return InteractionResultHolder.pass(stack);

        if (level.isClientSide)
            openLockNameScreen(BindShacklesPayload::new);

        return InteractionResultHolder.consume(stack);
    }

    /**
     * Tells whether a player holds an empty key in one hand and shackles not bound yet in the other, in either
     * hand, the only way to bind them.
     *
     * @param player the player
     * @return {@code true} if the key and the shackles can be bound
     */
    public static boolean canBind(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();

        return isUnbound(main, ModItems.KEY) && isUnbound(off, ModItems.SHACKLES)
                || isUnbound(main, ModItems.SHACKLES) && isUnbound(off, ModItems.KEY);
    }

    /**
     * Tells whether a stack is the item and not bound to a lock.
     *
     * @param stack the stack
     * @param item  the item
     * @return {@code true} for an unbound stack of the item
     */
    private static boolean isUnbound(ItemStack stack, Item item) {
        return stack.is(item) && !stack.has(ModDataComponents.LOCK);
    }

    /**
     * Adds the name of the lock of a bound key.
     *
     * @param stack   the key
     * @param context tooltip context, unused
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags, unused
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Lock.addTooltip(stack.get(ModDataComponents.LOCK), lines);
    }
}
