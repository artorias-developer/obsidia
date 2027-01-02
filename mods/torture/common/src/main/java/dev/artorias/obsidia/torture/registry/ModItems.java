package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.core.api.GuideBookItem;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.LockDifficulty;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.item.CageItem;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.item.KeyRingItem;
import dev.artorias.obsidia.torture.item.LockpickItem;
import dev.artorias.obsidia.torture.item.PrisonItem;
import dev.artorias.obsidia.torture.item.SackItem;
import dev.artorias.obsidia.torture.item.ShacklesItem;
import dev.artorias.obsidia.torture.item.WhipItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

/**
 * Registry of the mod's items.
 */
public final class ModItems {
    /**
     * Guide book of the mod, only in the creative tab.
     */
    public static final GuideBookItem GUIDE = ObsidiaTorture.REGISTRAR.item("guide",
            new GuideBookItem(new Item.Properties().stacksTo(1), TortureConfig.FILE));

    /**
     * Shackles, bound to their own key before they can be put on. They do not stack, so binding never binds several
     * pairs to one lock.
     */
    public static final ShacklesItem SHACKLES = ObsidiaTorture.REGISTRAR.item("ball_and_chain", new ShacklesItem(new Item.Properties().stacksTo(1)));
    /**
     * Copper key, whose locks are easy to pick; otherwise like the iron one.
     */
    public static final KeyItem COPPER_KEY = ObsidiaTorture.REGISTRAR.item("copper_key",
            new KeyItem(LockDifficulty.EASY, new Item.Properties().stacksTo(1)));
    /**
     * Iron key, empty when crafted and bound to one lock of medium difficulty afterwards. It does not stack, so binding
     * never binds several keys.
     */
    public static final KeyItem IRON_KEY = ObsidiaTorture.REGISTRAR.item("iron_key", new KeyItem(LockDifficulty.MEDIUM, new Item.Properties().stacksTo(1)));
    /**
     * Golden key, whose locks are hard to pick; otherwise like the iron one.
     */
    public static final KeyItem GOLDEN_KEY = ObsidiaTorture.REGISTRAR.item("golden_key",
            new KeyItem(LockDifficulty.HARD, new Item.Properties().stacksTo(1)));
    /**
     * Key ring, which holds bound keys and opens their locks. It does not stack, as each holds its own keys.
     */
    public static final KeyRingItem KEY_RING = ObsidiaTorture.REGISTRAR.item("key_ring", new KeyRingItem(new Item.Properties().stacksTo(1)));
    /**
     * Lockpick, used up when it breaks. It stacks up to 16.
     */
    public static final LockpickItem LOCKPICK = ObsidiaTorture.REGISTRAR.item("lockpick", new LockpickItem(new Item.Properties().stacksTo(16)));
    /**
     * Whip, a melee weapon. It does not stack, like other weapons, and does not wear out.
     */
    public static final WhipItem WHIP = ObsidiaTorture.REGISTRAR.item("whip", new WhipItem(new Item.Properties().stacksTo(1)));
    /**
     * Sack put over the head of a prisoner. It stacks up to 16; one is worn.
     */
    public static final SackItem SACK = ObsidiaTorture.REGISTRAR.item("sack", new SackItem(new Item.Properties().stacksTo(16)));
    /**
     * Item that places a cage.
     */
    public static final CageItem CAGE = ObsidiaTorture.REGISTRAR.item("cage", new CageItem(ModBlocks.CAGE, new Item.Properties()));

    /**
     * Item that places a pillory.
     */
    public static final PrisonItem PILLORY = ObsidiaTorture.REGISTRAR.item("pillory", new PrisonItem(ModBlocks.PILLORY, new Item.Properties()));
    /**
     * Item that places a guillotine.
     */
    public static final PrisonItem GUILLOTINE = ObsidiaTorture.REGISTRAR.item("guillotine", new PrisonItem(ModBlocks.GUILLOTINE, new Item.Properties()));
    /**
     * Item that places a gallows, which has no lock.
     */
    public static final BlockItem GALLOWS = ObsidiaTorture.REGISTRAR.item("gallows", new BlockItem(ModBlocks.GALLOWS, new Item.Properties()));
    /**
     * Item that places a burning stake, which has no lock.
     */
    public static final BlockItem BURNING_STAKE = ObsidiaTorture.REGISTRAR.item("burning_stake",
            new BlockItem(ModBlocks.BURNING_STAKE, new Item.Properties()));
    /**
     * Item that places an iron maiden.
     */
    public static final PrisonItem IRON_MAIDEN = ObsidiaTorture.REGISTRAR.item("iron_maiden", new PrisonItem(ModBlocks.IRON_MAIDEN, new Item.Properties()));

    /**
     * Prevents instantiation; the class only holds the registered items.
     */
    private ModItems() {
    }

    /**
     * Loads the class, which registers the items, and adds them to the Obsidia tab. Called by
     * {@code ObsidiaTorture.init()} after the blocks.
     */
    public static void init() {
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.GUIDES, GUIDE);
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.TOOLS, COPPER_KEY, IRON_KEY, GOLDEN_KEY, KEY_RING, LOCKPICK, WHIP);
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.BLOCKS, SHACKLES, SACK, CAGE, PILLORY, GUILLOTINE, GALLOWS, BURNING_STAKE,
                IRON_MAIDEN);
    }
}
