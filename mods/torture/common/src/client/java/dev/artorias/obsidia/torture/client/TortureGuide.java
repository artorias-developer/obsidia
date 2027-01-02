package dev.artorias.obsidia.torture.client;

import dev.artorias.obsidia.core.client.guide.Guide;
import dev.artorias.obsidia.core.client.guide.GuideChapter;
import dev.artorias.obsidia.core.client.guide.GuideModel;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.client.registry.ModKeyMappings;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.item.KeyRingItem;
import dev.artorias.obsidia.torture.item.WhipItem;
import dev.artorias.obsidia.torture.registry.ModBlocks;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;

/**
 * Content of the guide book of the mod: capturing, locks, leading, lockpicking, escaping and the tools of a guard, a chapter for every device and the
 * recipes.
 * The sizes of the models are those of their geometry, the numbers in the texts come from the settings of the
 * server.
 */
final class TortureGuide {
    private static final int ACCENT = 0x53306E;
    private static final float HALF_BLOCK = 0.5F;
    private static final float BLOCK = 1.0F;

    /**
     * Prevents instantiation; the class only creates the guide.
     */
    private TortureGuide() {
    }

    /**
     * Creates the guide.
     *
     * @param config settings of the server
     * @return the guide
     */
    static Guide create(TortureConfig config) {
        Guide guide = new Guide(ObsidiaTorture.REGISTRAR, ACCENT);

        guide.setup().point("jade");
        addPrisoners(guide, config);
        addTools(guide, config);
        guide.beginGroup();
        addDevices(guide, config);
        guide.recipes()
                .recipes("devices", ModItems.CAGE, ModItems.PILLORY, ModItems.GUILLOTINE, ModItems.GALLOWS, ModItems.BURNING_STAKE, ModItems.IRON_MAIDEN)
                .recipes("locks", ModItems.SHACKLES, ModItems.COPPER_KEY, ModItems.IRON_KEY, ModItems.GOLDEN_KEY, ModItems.KEY_RING, ModItems.LOCKPICK)
                .recipes("tools", ModItems.WHIP, ModItems.SACK)
                .materials();
        return guide;
    }

    /**
     * Adds the chapters about getting, keeping and losing prisoners.
     *
     * @param guide  the guide
     * @param config settings of the server
     */
    private static void addPrisoners(Guide guide, TortureConfig config) {
        Options options = Minecraft.getInstance().options;

        guide.chapter("capture", ModItems.SHACKLES)
                .section("targets")
                .point("players")
                .point("mobs")
                .section("prisoner")
                .point("effect")
                .point("free")
                .section("steps")
                .step("hands")
                .step("bind", options.keyUse)
                .step("weaken", config.shackles.captureHealthPercent)
                .step("shackle", options.keyUse)
                .point("bola");
        guide.chapter("locks", ModItems.IRON_KEY)
                .text("about")
                .section("steps")
                .step("bind", options.keyUse)
                .step("name")
                .step("lock")
                .section("keys")
                .item(ModItems.COPPER_KEY, "copper_key")
                .item(ModItems.IRON_KEY, "iron_key")
                .item(ModItems.GOLDEN_KEY, "golden_key")
                .item(ModItems.KEY_RING, "key_ring", KeyRingItem.MAX_KEYS)
                .section("picking")
                .step("start", options.keyUse)
                .step("tilt")
                .step("turn", ModKeyMappings.TURN_LOCK)
                .step("stuck")
                .features()
                .point("angle")
                .point("break")
                .point("own", options.keyUse);
        guide.chapter("leading", Items.LEAD)
                .controls()
                .key("lead", options.keyUse)
                .key("imprison", options.keyUse)
                .key("search", ModKeyMappings.SEARCH)
                .features()
                .point("closed")
                .point("vehicles")
                .point("items");
        guide.chapter("escape", Items.LEATHER_BOOTS)
                .section("escaping")
                .key("hold", options.keyShift)
                .point("fail")
                .point("limits")
                .section("saving")
                .key("break", options.keyAttack)
                .point("totem")
                .features()
                .point("shackles")
                .point("leaving");
    }

    /**
     * Adds a chapter for every device.
     *
     * @param guide  the guide
     * @param config settings of the server
     */
    private static void addDevices(Guide guide, TortureConfig config) {
        Options options = Minecraft.getInstance().options;

        addDevice(guide, ModBlocks.CAGE, config.cage, HALF_BLOCK, HALF_BLOCK, 0.75F, 2.88F)
                .controls()
                .key("door", options.keyUse)
                .features()
                .point("hands")
                .point("hanging");
        addDevice(guide, ModBlocks.PILLORY, config.pillory, BLOCK, HALF_BLOCK, 0.99F, 1.62F)
                .controls()
                .key("board", options.keyUse)
                .features()
                .point("hands");
        addDevice(guide, ModBlocks.GUILLOTINE, config.guillotine, HALF_BLOCK, BLOCK, 1.25F, 2.94F)
                .section("steps")
                .step("winch", options.keyUse)
                .step("prisoner", options.keyUse)
                .step("lever", options.keyUse);
        addDevice(guide, ModBlocks.GALLOWS, config.gallows, 0.0F, HALF_BLOCK, 1.12F, 4.03F)
                .controls()
                .key("stool", options.keyUse)
                .key("untie", options.keyUse)
                .features()
                .point("choking", config.gallows.chokeDelay, config.gallows.chokeDamagePercent)
                .point("row");
        addDevice(guide, ModBlocks.BURNING_STAKE, config.burningStake, 0.0F, BLOCK, 1.12F, 3.0F)
                .controls()
                .key("light", options.keyUse)
                .key("put_out", options.keyUse)
                .key("untie", options.keyUse)
                .features()
                .point("burning", config.burningStake.igniteDelay, config.burningStake.fireDamagePercent)
                .point("resistance");
        addDevice(guide, ModBlocks.IRON_MAIDEN, config.ironMaiden, HALF_BLOCK, HALF_BLOCK, 1.13F, 3.27F)
                .controls()
                .key("doors", options.keyUse)
                .features()
                .point("danger")
                .point("key");
    }

    /**
     * Adds the chapter about the whip and the sack.
     *
     * @param guide  the guide
     * @param config settings of the server
     */
    private static void addTools(Guide guide, TortureConfig config) {
        Options options = Minecraft.getInstance().options;

        guide.chapter("tools", ModItems.WHIP)
                .section(ModItems.WHIP.getDescription())
                .stat(Component.translatable("guide.obsidia_torture.damage"), Component.literal(Guide.format(config.whip.damage)))
                .stat(Component.translatable("guide.obsidia_torture.reach"), Component.literal(Guide.format(Player.DEFAULT_ENTITY_INTERACTION_RANGE + WhipItem.EXTRA_REACH)))
                .section(ModItems.SACK.getDescription())
                .key("put_on", options.keyUse)
                .key("take_off", options.keyUse)
                .point("blind")
                .point("mobs");
    }

    /**
     * Adds the chapter of a device and its first page: the model, the chances to get out and what it does. The default state of every device is its main part facing
     * north.
     *
     * @param <T>     type of the block
     * @param guide   the guide
     * @param block   the device
     * @param config  settings of the device
     * @param middleX x of the middle of the whole device, from the corner of its main part
     * @param middleZ z of the middle of the whole device, from the corner of its main part
     * @param radius  how far the model reaches from its middle, in blocks
     * @param height  height of the model, in blocks
     * @return the chapter
     */
    private static <T extends Block & EntityBlock> GuideChapter addDevice(Guide guide, T block, PrisonBreakConfig config, float middleX, float middleZ,
                                                                          float radius, float height) {
        boolean escapable = config.escapeTime > 0.0F;
        Component never = Component.translatable("guide.obsidia_torture.never");

        return guide.chapter(block)
                .model(GuideModel.blockEntity(block, block.defaultBlockState(), middleX, middleZ, radius, height))
                .stat(Component.translatable("guide.obsidia_torture.escape_time"),
                        escapable ? Component.translatable("guide.obsidia_torture.seconds", Guide.format(config.escapeTime)) : never)
                .stat(Component.translatable("guide.obsidia_torture.mob_escape"),
                        escapable && config.mobEscape ? Component.literal(config.mobEscapeChance + "%") : never)
                .text("about");
    }
}
