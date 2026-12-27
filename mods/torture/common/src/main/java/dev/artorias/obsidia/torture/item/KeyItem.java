package dev.artorias.obsidia.torture.item;

import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.LockDifficulty;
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
 * Key of one metal, which decides how hard the lock bound with it is to pick ({@link LockDifficulty}). Crafted empty; a right click with an empty key and shackles not bound yet, one in each hand, or with an empty
 * key in the main hand on an unbound cage, opens the screen for the name of the lock, after which the server binds
 * both to one new lock ({@code BindShacklesPayload}, {@code BindPrisonPayload}). A bound key opens only that lock, see
 * {@link Shackles}.
 */
public class KeyItem extends Item {
    private static Consumer<Function<String, CustomPacketPayload>> lockNameScreen = payload -> {
    };

    private final LockDifficulty difficulty;

    /**
     * Creates the item.
     *
     * @param difficulty difficulty of the locks bound with the key
     * @param properties item properties
     */
    public KeyItem(LockDifficulty difficulty, Properties properties) {
        super(properties);
        this.difficulty = difficulty;
    }

    /**
     * Tells whether an item is a key of any metal, bound or empty.
     *
     * @param stack the item
     * @return {@code true} for a key
     */
    public static boolean isKey(ItemStack stack) {
        return stack.getItem() instanceof KeyItem;
    }

    /**
     * Tells whether an item is a key not bound to a lock yet.
     *
     * @param stack the item
     * @return {@code true} for an empty key
     */
    public static boolean isEmptyKey(ItemStack stack) {
        return isKey(stack) && !stack.has(ModDataComponents.LOCK);
    }

    /**
     * Returns the difficulty of the locks bound with this key.
     *
     * @return the difficulty
     */
    public LockDifficulty getDifficulty() {
        return this.difficulty;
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

        startBinding(level);
        return InteractionResultHolder.consume(stack);
    }

    /**
     * Opens the screen for the name of the lock of the key and the shackles in the hands ({@link #canBind}) on the client;
     * the server waits for the name.
     *
     * @param level level of the player
     */
    public static void startBinding(Level level) {
        if (level.isClientSide)
            openLockNameScreen(BindShacklesPayload::new);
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

        return isEmptyKey(main) && isUnboundShackles(off) || isUnboundShackles(main) && isEmptyKey(off);
    }

    /**
     * Tells whether a stack is shackles not bound to a lock yet.
     *
     * @param stack the stack
     * @return {@code true} for unbound shackles
     */
    private static boolean isUnboundShackles(ItemStack stack) {
        return stack.is(ModItems.SHACKLES) && !stack.has(ModDataComponents.LOCK);
    }

    /**
     * Adds the name of the lock of a bound key and the difficulty, which an empty key shows too.
     *
     * @param stack   the key
     * @param context tooltip context, unused
     * @param lines   tooltip lines to add to
     * @param flag    tooltip flags, unused
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Lock lock = stack.get(ModDataComponents.LOCK);

        if (lock == null)
            lines.add(this.difficulty.getTooltip());
        else
            Lock.addTooltip(lock, lines);
    }
}
