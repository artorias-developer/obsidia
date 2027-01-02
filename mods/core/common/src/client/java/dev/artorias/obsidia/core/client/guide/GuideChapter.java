package dev.artorias.obsidia.core.client.guide;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.client.api.KeyNames;
import dev.artorias.obsidia.core.registry.CoreItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Chapter of a guide: a title, an introduction and sections from top to bottom. Every text is the lang key of the chapter followed by the
 * given name; the headings every mod needs are those of the core.
 */
public final class GuideChapter {
    private static final String CORE_KEY = "guide." + ObsidiaCore.MOD_ID + ".";

    private final String key;
    private final Component title;
    private final ItemStack icon;
    private final boolean first;
    private final List<GuideSection> sections = new ArrayList<>();
    private final GuideSelection galleryShown = new GuideSelection();
    private List<GuideEntry> gallery = List.of();

    /**
     * Creates a chapter without content.
     *
     * @param key   lang key its texts begin with
     * @param title its title
     * @param icon  item on its tab
     * @param first whether it begins a group of chapters
     */
    GuideChapter(String key, Component title, ItemLike icon, boolean first) {
        this.key = key;
        this.title = title;
        this.icon = new ItemStack(icon);
        this.first = first;
        this.sections.add(new GuideSection(null));
    }

    /**
     * Returns the title.
     *
     * @return the title
     */
    public Component getTitle() {
        return this.title;
    }

    /**
     * Returns the item on the tab.
     *
     * @return the item
     */
    public ItemStack getIcon() {
        return this.icon;
    }

    /**
     * Tells whether the chapter begins a group, set apart in the contents.
     *
     * @return true for the first chapter of a group
     */
    public boolean isFirstOfGroup() {
        return this.first;
    }

    /**
     * Returns the sections of the chapter.
     *
     * @return the sections from top to bottom, the first one without a heading
     */
    List<GuideSection> getSections() {
        return this.sections;
    }

    /**
     * Begins a section.
     *
     * @param name end of the lang key of its heading
     * @return this chapter
     */
    public GuideChapter section(String name) {
        return section(Component.translatable(this.key + "." + name));
    }

    /**
     * Begins a section whose heading is not a text of this chapter alone.
     *
     * @param heading the heading
     * @return this chapter
     */
    public GuideChapter section(Component heading) {
        this.sections.add(new GuideSection(heading));
        return this;
    }

    /**
     * Begins the section with the keys.
     *
     * @return this chapter
     */
    public GuideChapter controls() {
        return section(Component.translatable(CORE_KEY + "controls"));
    }

    /**
     * Begins the section with what is worth knowing.
     *
     * @return this chapter
     */
    public GuideChapter features() {
        return section(Component.translatable(CORE_KEY + "features"));
    }

    /**
     * Adds a paragraph.
     *
     * @param name      end of its lang key
     * @param arguments key mappings and numbers the text names as {@code %1$s}, {@code %2$s}
     * @return this chapter
     */
    public GuideChapter text(String name, Object... arguments) {
        return add((style, blocks) -> blocks.accept(ParagraphBlock.plain(style, getText(style, name, arguments))));
    }

    /**
     * Adds a step of an instruction, numbered within the section.
     *
     * @param name      end of its lang key
     * @param arguments key mappings and numbers the text names as {@code %1$s}, {@code %2$s}
     * @return this chapter
     */
    public GuideChapter step(String name, Object... arguments) {
        int number = this.sections.get(this.sections.size() - 1).nextStep();

        return add((style, blocks) -> blocks.accept(ParagraphBlock.step(style, number, getText(style, name, arguments))));
    }

    /**
     * Adds a point of a list, one fact each.
     *
     * @param name      end of its lang key
     * @param arguments key mappings and numbers the text names as {@code %1$s}, {@code %2$s}
     * @return this chapter
     */
    public GuideChapter point(String name, Object... arguments) {
        return add((style, blocks) -> blocks.accept(ParagraphBlock.point(style, getText(style, name, arguments))));
    }

    /**
     * Adds a point of a list that is not a text of this chapter alone.
     *
     * @param text the text
     * @return this chapter
     */
    GuideChapter point(Component text) {
        return add((style, blocks) -> blocks.accept(ParagraphBlock.point(style, text)));
    }

    /**
     * Adds a number in a row of its own.
     *
     * @param name  what the number is
     * @param value the number with its unit
     * @return this chapter
     */
    public GuideChapter stat(Component name, Component value) {
        return add((style, blocks) -> blocks.accept(new StatBlock(style, name, value)));
    }

    /**
     * Adds a key with what it does; the cap shows the key bound now.
     *
     * @param name end of the lang key of the text
     * @param keys key mappings pressed together
     * @return this chapter
     */
    public GuideChapter key(String name, KeyMapping... keys) {
        GuideSection section = this.sections.get(this.sections.size() - 1);

        section.addKeys(keys);
        return add((style, blocks) -> blocks.accept(KeyBlock.of(style, getNames(keys), getText(style, name),
                KeyBlock.getColumn(style, section.getKeys().stream().map(GuideChapter::getNames).toList()))));
    }

    /**
     * Adds an item with its name and a text.
     *
     * @param item      the item
     * @param name      end of the lang key of the text
     * @param arguments key mappings and numbers the text names as {@code %1$s}, {@code %2$s}
     * @return this chapter
     */
    public GuideChapter item(ItemLike item, String name, Object... arguments) {
        return add((style, blocks) -> blocks.accept(ItemBlock.of(style, new ItemStack(item), getText(style, name, arguments))));
    }

    /**
     * Adds the picture of a model.
     *
     * @param model the model
     * @return this chapter
     */
    public GuideChapter model(GuideModel model) {
        return add((style, blocks) -> blocks.accept(new ModelBlock(style, List.of(model), List.of(), new GuideSelection())));
    }

    /**
     * Adds a section with the recipes of items, whose ids are those of the items. One is shown at a time, chosen by a click on the items
     * below it. Recipes the world does not have are left out.
     *
     * @param heading the heading
     * @param items   the items
     * @return this chapter
     */
    public GuideChapter recipes(Component heading, ItemLike... items) {
        List<ResourceLocation> ids = Arrays.stream(items).map(item -> BuiltInRegistries.ITEM.getKey(item.asItem())).toList();

        return section(heading).add((style, blocks) -> RecipeBlock.choice(style, ids).ifPresent(blocks));
    }

    /**
     * Adds a section with the recipes of items.
     *
     * @param name  end of the lang key of its heading
     * @param items the items
     * @return this chapter
     */
    public GuideChapter recipes(String name, ItemLike... items) {
        return recipes(Component.translatable(this.key + "." + name), items);
    }

    /**
     * Adds the section with the recipes of the crafting parts all mods share.
     *
     * @return this chapter
     */
    public GuideChapter materials() {
        return recipes(Component.translatable(CORE_KEY + "materials"), CoreItems.WOODEN_BEAM, CoreItems.IRON_RING, CoreItems.WHEEL, CoreItems.ROPE);
    }

    /**
     * Adds a gallery: one large model, chosen by a click on the items below it.
     *
     * @param entries the entries
     * @return this chapter
     */
    public GuideChapter gallery(List<GuideEntry> entries) {
        this.gallery = entries;
        return add((style, blocks) -> blocks.accept(new ModelBlock(style, entries.stream().map(entry -> GuideModel.item(entry.stack())).toList(), entries,
                this.galleryShown)));
    }

    /**
     * Adds the section with the recipe of the entry shown in the gallery.
     *
     * @return this chapter
     */
    public GuideChapter galleryRecipe() {
        return section(Component.translatable(CORE_KEY + "recipe")).add((style, blocks) ->
                RecipeBlock.following(style, this.gallery.stream().map(GuideEntry::recipe).toList(), this.galleryShown).ifPresent(blocks));
    }

    /**
     * Adds a part to the end of the last section.
     *
     * @param element the part
     * @return this chapter
     */
    private GuideChapter add(GuideElement element) {
        this.sections.get(this.sections.size() - 1).add(element);
        return this;
    }

    /**
     * Returns a text of the chapter with its bound keys in the colour of titles and its numbers without needless zeros.
     *
     * @param style     style of the pages
     * @param name      end of its lang key
     * @param arguments key mappings and numbers the text names
     * @return the text
     */
    private Component getText(GuideStyle style, String name, Object... arguments) {
        return Component.translatable(this.key + "." + name, Arrays.stream(arguments).map(argument -> getArgument(style, argument)).toArray());
    }

    /**
     * Returns what a text shows for an argument.
     *
     * @param style    style of the pages
     * @param argument a key mapping or a number
     * @return the name of the bound key or the number
     */
    private static Object getArgument(GuideStyle style, Object argument) {
        return argument instanceof KeyMapping key ? KeyNames.get(key).copy().withStyle(text -> text.withColor(style.accent())) : Guide.format((Number) argument);
    }

    /**
     * Returns the names of the bound keys.
     *
     * @param keys the key mappings
     * @return the names
     */
    private static List<Component> getNames(KeyMapping... keys) {
        return Arrays.stream(keys).map(KeyNames::get).toList();
    }
}
