package dev.artorias.obsidia.furniture.client;

import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.core.client.api.EntityRendererSink;
import dev.artorias.obsidia.core.client.api.GuideBooks;
import dev.artorias.obsidia.core.client.config.ClientConfig;
import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.block.ClothAction;
import dev.artorias.obsidia.furniture.block.ClothedTableBlock;
import dev.artorias.obsidia.furniture.block.Seat;
import dev.artorias.obsidia.furniture.registry.ModEntities;
import dev.artorias.obsidia.furniture.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Common client initializer of Obsidia Furniture.
 */
public final class ObsidiaFurnitureClient {
    /**
     * Client settings of the mod, {@code config/obsidia_furniture-client.json}.
     */
    public static final ConfigFile<ClientConfig> CONFIG = ClientConfig.createFile(ObsidiaFurniture.MOD_ID);

    private static final String SIT_HINT = "hint.obsidia_furniture.sit";
    private static final String COVER_HINT = "hint.obsidia_furniture.cover";
    private static final String UNCOVER_HINT = "hint.obsidia_furniture.uncover";
    private static final String DYE_HINT = "hint.obsidia_furniture.dye";

    /**
     * Prevents instantiation; the class only holds the client initialization of the mod.
     */
    private ObsidiaFurnitureClient() {
    }

    /**
     * Loads the client settings and registers the hint and the guide book. Called once by the loader part of the mod.
     */
    public static void init() {
        CONFIG.load();
        ActionHints.register(CONFIG, ObsidiaFurnitureClient::collectHints);
        GuideBooks.register(ModItems.GUIDE, FurnitureGuide::create);
    }

    /**
     * Passes the renderer of the seat, which is never drawn, to the loader's registration.
     *
     * @param sink the loader's registration of entity renderers
     */
    public static void registerEntityRenderers(EntityRendererSink sink) {
        sink.register(ModEntities.SEAT, NoopRenderer::new);
    }

    /**
     * Shows the hint to sit down while a free seat is aimed at, or what the held item does with the cloth of a table. Runs once per client tick.
     *
     * @param minecraft the client instance
     * @param player    the own player
     * @param hints     takes the hint
     */
    private static void collectHints(Minecraft minecraft, LocalPlayer player, ActionHints.Collector hints) {
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
            return;

        ClothAction action = ClothedTableBlock.getAction(player.level(), hit.getBlockPos(), player, player.getMainHandItem());

        if (action != null)
            hints.add(minecraft.options.keyUse, getHint(action));

        boolean seat = player.level().getBlockState(hit.getBlockPos()).getBlock() instanceof Seat;

        if (seat && Seat.canSit(player.level(), hit.getBlockPos(), player))
            hints.add(minecraft.options.keyUse, SIT_HINT);
    }

    /**
     * Returns the hint of an action with a cloth.
     *
     * @param action the action
     * @return translation key of the hint
     */
    private static String getHint(ClothAction action) {
        return switch (action) {
            case COVER -> COVER_HINT;
            case UNCOVER -> UNCOVER_HINT;
            case DYE -> DYE_HINT;
        };
    }
}
