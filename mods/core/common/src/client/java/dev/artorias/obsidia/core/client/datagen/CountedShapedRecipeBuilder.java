package dev.artorias.obsidia.core.client.datagen;

import com.google.gson.JsonObject;
import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import dev.artorias.obsidia.core.registry.CoreRecipeSerializers;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.RequirementsStrategy;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Data generator builder of {@link CountedShapedRecipe}s, used like the vanilla {@code ShapedRecipeBuilder}; a symbol
 * defined with a count makes its cells require that many items. It also generates the recipe book unlock
 * advancement.
 */
public class CountedShapedRecipeBuilder implements RecipeBuilder {
    private final RecipeCategory category;
    private final Item result;
    private final int count;
    private final List<String> rows = new ArrayList<>();
    private final Map<Character, CountedShapedRecipe.CountedIngredient> key = new LinkedHashMap<>();
    private final Advancement.Builder advancement = Advancement.Builder.recipeAdvancement();
    @Nullable
    private String group;
    private boolean showNotification = true;

    /**
     * Creates a builder of a recipe crafting the given number of items.
     *
     * @param category recipe book category, also the folder of the unlock advancement
     * @param result   crafted item
     * @param count    number of crafted items
     */
    public CountedShapedRecipeBuilder(RecipeCategory category, ItemLike result, int count) {
        this.category = category;
        this.result = result.asItem();
        this.count = count;
    }

    /**
     * Starts a recipe crafting one item.
     *
     * @param category recipe book category
     * @param result   crafted item
     * @return the new builder
     */
    public static CountedShapedRecipeBuilder shaped(RecipeCategory category, ItemLike result) {
        return shaped(category, result, 1);
    }

    /**
     * Starts a recipe crafting several items.
     *
     * @param category recipe book category
     * @param result   crafted item
     * @param count    number of crafted items
     * @return the new builder
     */
    public static CountedShapedRecipeBuilder shaped(RecipeCategory category, ItemLike result, int count) {
        return new CountedShapedRecipeBuilder(category, result, count);
    }

    /**
     * Defines a symbol whose cells take one item.
     *
     * @param symbol pattern symbol
     * @param item   accepted item
     * @return this builder
     */
    public CountedShapedRecipeBuilder define(char symbol, ItemLike item) {
        return define(symbol, Ingredient.of(item), 1);
    }

    /**
     * Defines a symbol whose cells take several items.
     *
     * @param symbol pattern symbol
     * @param item   accepted item
     * @param count  number of items each cell of the symbol requires
     * @return this builder
     */
    public CountedShapedRecipeBuilder define(char symbol, ItemLike item, int count) {
        return define(symbol, Ingredient.of(item), count);
    }

    /**
     * Defines a symbol accepting any item of a tag, with several items per cell.
     *
     * @param symbol pattern symbol
     * @param tag    accepted items
     * @param count  number of items each cell of the symbol requires
     * @return this builder
     */
    public CountedShapedRecipeBuilder define(char symbol, TagKey<Item> tag, int count) {
        return define(symbol, Ingredient.of(tag), count);
    }

    /**
     * Defines a symbol from an ingredient, with several items per cell.
     *
     * @param symbol     pattern symbol
     * @param ingredient accepted items
     * @param count      number of items each cell of the symbol requires, at least 1
     * @return this builder
     * @throws IllegalArgumentException if the symbol is already defined, is a space or the count is below 1
     */
    public CountedShapedRecipeBuilder define(char symbol, Ingredient ingredient, int count) {
        if (this.key.containsKey(symbol))
            throw new IllegalArgumentException("Symbol '" + symbol + "' is already defined");

        if (symbol == ' ')
            throw new IllegalArgumentException("Symbol ' ' is reserved for empty cells");

        if (count < 1)
            throw new IllegalArgumentException("Count of symbol '" + symbol + "' must be at least 1");

        this.key.put(symbol, new CountedShapedRecipe.CountedIngredient(ingredient, count));
        return this;
    }

    /**
     * Adds a row of the pattern, top to bottom.
     *
     * @param row symbols of the row, a space for an empty cell
     * @return this builder
     */
    public CountedShapedRecipeBuilder pattern(String row) {
        this.rows.add(row);
        return this;
    }

    /**
     * Adds a criterion that unlocks the recipe in the recipe book.
     *
     * @param name      criterion name
     * @param criterion criterion to meet
     * @return this builder
     */
    @Override
    public CountedShapedRecipeBuilder unlockedBy(String name, CriterionTriggerInstance criterion) {
        this.advancement.addCriterion(name, criterion);
        return this;
    }

    /**
     * Sets the recipe book group.
     *
     * @param group group name, or {@code null} for none
     * @return this builder
     */
    @Override
    public CountedShapedRecipeBuilder group(@Nullable String group) {
        this.group = group;
        return this;
    }

    /**
     * Sets whether unlocking the recipe shows a toast.
     *
     * @param showNotification whether to show the toast
     * @return this builder
     */
    public CountedShapedRecipeBuilder showNotification(boolean showNotification) {
        this.showNotification = showNotification;
        return this;
    }

    /**
     * Returns the crafted item, used for the default recipe id.
     *
     * @return the crafted item
     */
    @Override
    public Item getResult() {
        return this.result;
    }

    /**
     * Validates the recipe and writes it with its unlock advancement.
     *
     * @param output receiver of the recipe and the advancement
     * @param id     recipe id
     * @throws IllegalStateException if the recipe has no unlock criterion or an invalid pattern
     */
    @Override
    public void save(Consumer<FinishedRecipe> output, ResourceLocation id) {
        if (this.advancement.getCriteria().isEmpty())
            throw new IllegalStateException("No way of obtaining recipe " + id);

        CountedShapedRecipe.Data data = new CountedShapedRecipe.Data(Objects.requireNonNullElse(this.group, ""),
                bookCategory(this.category), new LinkedHashMap<>(this.key),
                List.copyOf(this.rows), new ItemStack(this.result, this.count), this.showNotification);

        CountedShapedRecipe.fromData(id, data)
                .getOrThrow(false, message -> {
                    throw new IllegalStateException("Invalid recipe " + id + ": " + message);
                });
        this.advancement
                .parent(ROOT_RECIPE_ADVANCEMENT)
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(RequirementsStrategy.OR);
        output.accept(new Result(id, data, this.advancement,
                id.withPrefix("recipes/" + this.category.getFolderName() + "/")));
    }

    /**
     * Picks the crafting book tab of a recipe category, like the vanilla crafting recipe builders.
     *
     * @param category recipe category
     * @return the crafting book category
     */
    private static CraftingBookCategory bookCategory(RecipeCategory category) {
        return switch (category) {
            case BUILDING_BLOCKS -> CraftingBookCategory.BUILDING;
            case TOOLS, COMBAT -> CraftingBookCategory.EQUIPMENT;
            case REDSTONE -> CraftingBookCategory.REDSTONE;
            default -> CraftingBookCategory.MISC;
        };
    }

    /**
     * Generated recipe with its unlock advancement, as the data generator writes it.
     *
     * @param id            recipe id
     * @param data          recipe fields
     * @param advancement   unlock advancement
     * @param advancementId id of the unlock advancement
     */
    private record Result(ResourceLocation id, CountedShapedRecipe.Data data, Advancement.Builder advancement,
                          ResourceLocation advancementId) implements FinishedRecipe {
        /**
         * Writes the recipe fields.
         *
         * @param json recipe JSON to write into
         */
        @Override
        public void serializeRecipeData(JsonObject json) {
            json.addProperty("category", this.data.category().getSerializedName());
            this.data.toJson(json);
        }

        /**
         * Returns the recipe id.
         *
         * @return the recipe id
         */
        @Override
        public ResourceLocation getId() {
            return this.id;
        }

        /**
         * Returns the serializer written as the recipe type.
         *
         * @return the counted shaped recipe serializer
         */
        @Override
        public RecipeSerializer<?> getType() {
            return CoreRecipeSerializers.CRAFTING_SHAPED_COUNTED;
        }

        /**
         * Writes the unlock advancement.
         *
         * @return the advancement JSON
         */
        @Override
        public JsonObject serializeAdvancement() {
            return this.advancement.serializeToJson();
        }

        /**
         * Returns the id of the unlock advancement.
         *
         * @return the advancement id
         */
        @Override
        public ResourceLocation getAdvancementId() {
            return this.advancementId;
        }
    }
}
