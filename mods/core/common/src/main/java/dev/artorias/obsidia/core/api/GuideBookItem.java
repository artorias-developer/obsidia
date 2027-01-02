package dev.artorias.obsidia.core.api;

import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.core.network.OpenGuidePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Guide book of a mod, which explains its content. At a right click the server sends its settings of the mod, and the client opens the book
 * with them, so its numbers are those of the world played in. What it shows is registered on the client ({@code GuideBooks}). It is found in
 * the creative tab and has no recipe.
 */
public class GuideBookItem extends Item {
    private final @Nullable ConfigFile<?> settings;

    /**
     * Creates the item.
     *
     * @param properties item properties
     * @param settings   settings the book names numbers of, or null for a mod without any
     */
    public GuideBookItem(Properties properties, @Nullable ConfigFile<?> settings) {
        super(properties);
        this.settings = settings;
    }

    /**
     * Lets the client of the player open the book with the settings of the server.
     *
     * @param level  level of the player
     * @param player the player
     * @param hand   hand holding the book
     * @return success, with the book unchanged
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer reader)
            ObsidiaNetworking.sendToPlayer(reader, new OpenGuidePayload(this, this.settings == null ? "" : this.settings.toJson()));

        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
