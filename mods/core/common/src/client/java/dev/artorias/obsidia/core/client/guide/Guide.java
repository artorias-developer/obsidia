package dev.artorias.obsidia.core.client.guide;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.api.ModRegistrar;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * Content of the guide book of one mod: its chapters in reading order. The book looks as the mod's texture
 * {@code textures/gui/guide.png} (painted by {@code tools/textures/shared/paint_guide_book.py}); the texts are the lang
 * keys {@code guide.<mod id>.<chapter>} (title) and {@code guide.<mod id>.<chapter>.<text>}.
 */
public final class Guide {
    private static final int MAX_DECIMALS = 2;

    private final ModRegistrar registrar;
    private final int accent;
    private final List<GuideChapter> chapters = new ArrayList<>();
    private boolean groupBegins;

    /**
     * Creates a guide without chapters.
     *
     * @param registrar registrar of the mod, whose namespace the texts and the texture have
     * @param accent    colour of titles and key names, RGB
     */
    public Guide(ModRegistrar registrar, int accent) {
        this.registrar = registrar;
        this.accent = accent;
    }

    /**
     * Writes a number with at most two decimals and without needless zeros.
     *
     * @param number the number
     * @return its text
     */
    public static String format(Number number) {
        return BigDecimal.valueOf(number.doubleValue()).setScale(MAX_DECIMALS, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    /**
     * Lets the next chapter begin a group, set apart in the contents.
     */
    public void beginGroup() {
        this.groupBegins = true;
    }

    /**
     * Adds a chapter with a title of its own.
     *
     * @param name end of the lang key of the title
     * @param icon item on the tab of the chapter
     * @return the chapter, to be filled
     */
    public GuideChapter chapter(String name, ItemLike icon) {
        String key = getKey(name);

        return add(key, Component.translatable(key), icon);
    }

    /**
     * Adds a chapter about one item, titled with its name.
     *
     * @param item the item, also shown on the tab
     * @return the chapter, to be filled
     */
    public GuideChapter chapter(ItemLike item) {
        String key = item.asItem().getDescriptionId();

        return add(getKey(key.substring(key.lastIndexOf('.') + 1)), item.asItem().getDescription(), item);
    }

    /**
     * Adds the chapter about the settings and the mods this one works with, the first one of every book. The mod adds what other mods show
     * of it.
     *
     * @return the chapter
     */
    public GuideChapter setup() {
        return add(getKey("setup"), getCoreText("setup"), Items.COMPARATOR)
                .point(getCoreText("settings.open"))
                .point(getCoreText("settings.client"))
                .point(getCoreText("settings.server"))
                .point(getCoreText("settings.keys"))
                .section(getCoreText("integrations"))
                .point(getCoreText("integrations.mod_menu"))
                .point(getCoreText("integrations.recipes"));
    }

    /**
     * Adds the chapter about the mods this one works with, the first one of the book of a mod without settings.
     *
     * @return the chapter
     */
    public GuideChapter integrations() {
        return add(getKey("setup"), getCoreText("integrations"), Items.COMPARATOR).point(getCoreText("integrations.recipes"));
    }

    /**
     * Returns a text all books share.
     *
     * @param name end of its lang key
     * @return the text
     */
    private static Component getCoreText(String name) {
        return Component.translatable("guide." + ObsidiaCore.MOD_ID + "." + name);
    }

    /**
     * Adds the chapter with the recipes, the last one of every book, as a group of its own.
     *
     * @return the chapter, to be filled
     */
    public GuideChapter recipes() {
        beginGroup();
        return add(getKey("recipes"), getCoreText("recipes"), Items.CRAFTING_TABLE);
    }

    /**
     * Adds a chapter to the end of the book.
     *
     * @param key   lang key its texts begin with
     * @param title its title
     * @param icon  item on its tab
     * @return the chapter
     */
    private GuideChapter add(String key, Component title, ItemLike icon) {
        GuideChapter chapter = new GuideChapter(key, title, icon, this.groupBegins);

        this.groupBegins = false;
        this.chapters.add(chapter);
        return chapter;
    }

    /**
     * Builds the lang key of a text of this guide.
     *
     * @param path end of the key
     * @return the key
     */
    public String getKey(String path) {
        return "guide." + this.registrar.namespace() + "." + path;
    }

    /**
     * Returns the mod the guide is about.
     *
     * @return mod id
     */
    public String getModId() {
        return this.registrar.namespace();
    }

    /**
     * Returns the texture with the open book, its tabs and arrows.
     *
     * @return id of the texture
     */
    public ResourceLocation getTexture() {
        return this.registrar.id("textures/gui/guide.png");
    }

    /**
     * Returns the picture on the title page, the icon of the mod.
     *
     * @return id of the texture
     */
    public ResourceLocation getEmblem() {
        return this.registrar.id("icon.png");
    }

    /**
     * Returns the colour of titles and key names.
     *
     * @return colour, RGB
     */
    public int getAccent() {
        return this.accent;
    }

    /**
     * Returns the chapters.
     *
     * @return chapters in reading order
     */
    public List<GuideChapter> getChapters() {
        return this.chapters;
    }
}
