package dev.artorias.obsidia.core.client.api;

import dev.artorias.obsidia.core.api.GuideBookItem;
import dev.artorias.obsidia.core.client.guide.Guide;
import dev.artorias.obsidia.core.client.guide.GuideScreen;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.core.network.OpenGuidePayload;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;

/**
 * Contents of the guide books of all mods. A mod registers the content of its book once; it is created only when the
 * book is opened, so a book nobody reads costs nothing and always names the keys bound and the settings in effect at that moment.
 */
public final class GuideBooks {
    private static final Map<Item, Function<String, Guide>> GUIDES = new HashMap<>();

    /**
     * Prevents instantiation; the class only holds the registered books.
     */
    private GuideBooks() {
    }

    /**
     * Gives the book of a mod without settings its content. Called at client initialization.
     *
     * @param book  the item
     * @param guide creates the content each time the book is opened
     */
    public static void register(GuideBookItem book, Supplier<Guide> guide) {
        put(book, settings -> guide.get());
    }

    /**
     * Gives a book its content. Called at client initialization.
     *
     * @param book     the item
     * @param settings settings the book names numbers of, the same as those of the item
     * @param guide    creates the content from the settings of the server each time the book is opened
     * @param <T>      settings class
     */
    public static <T extends ModConfig> void register(GuideBookItem book, ConfigFile<T> settings, Function<T, Guide> guide) {
        put(book, json -> guide.apply(settings.fromJson(json)));
    }

    /**
     * Keeps the content of a book; the first one also registers what receives the books to open.
     *
     * @param book  the item
     * @param guide creates the content from the received settings
     */
    private static void put(GuideBookItem book, Function<String, Guide> guide) {
        if (GUIDES.isEmpty())
            ObsidiaClientPlatform.INSTANCE.registerClientReceiver(OpenGuidePayload.TYPE, GuideBooks::open);

        GUIDES.put(book, guide);
    }

    /**
     * Opens the screen of a book; does nothing for a book without content or while another screen is open.
     *
     * @param payload the book and the settings of the server
     */
    private static void open(OpenGuidePayload payload) {
        Function<String, Guide> guide = GUIDES.get(payload.book());
        Minecraft minecraft = Minecraft.getInstance();

        if (guide != null && minecraft.screen == null)
            minecraft.setScreen(new GuideScreen(guide.apply(payload.settings()), payload.book()));
    }
}
