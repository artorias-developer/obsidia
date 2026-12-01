package dev.artorias.obsidia.core.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.DataResult;
import dev.artorias.obsidia.core.registry.CoreRecipeSerializers;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Shaped crafting recipe whose cells may require more than one item: a cell matches only when its slot holds at
 * least the required count, and crafting takes that many items from it. It extends the vanilla shaped recipe, so the
 * recipe book, the crafting grid and recipe viewers treat it as a shaped recipe; the core mixins apply the counts
 * where vanilla assumes one item per cell (the crafting result slot, the recipe book matcher, placement and ghost
 * recipe) and the core EMI and JEI plugins show them.
 *
 * <p>JSON: like {@code minecraft:crafting_shaped}, but each key entry is
 * {@code {"ingredient": <ingredient>, "count": <n>}} with {@code count} optional (1 by default).
 */
public class CountedShapedRecipe extends ShapedRecipe {
    private static final int MAX_SIZE = 3;

    private final int[] counts;
    private final int[] mirroredCounts;
    private final NonNullList<Ingredient> expandedIngredients;
    private final ItemStack result;

    /**
     * Creates the recipe from an already unpacked pattern.
     *
     * @param id               recipe id
     * @param group            recipe book group, empty for none
     * @param category         recipe book category
     * @param width            width of the trimmed pattern
     * @param height           height of the trimmed pattern
     * @param ingredients      ingredients of the trimmed pattern cells, row by row
     * @param counts           required count of every pattern cell, in the order of the pattern ingredients, 0 for
     *                         empty cells
     * @param result           crafted stack
     * @param showNotification whether unlocking the recipe shows a toast
     */
    private CountedShapedRecipe(ResourceLocation id, String group, CraftingBookCategory category, int width, int height,
                                NonNullList<Ingredient> ingredients, int[] counts, ItemStack result,
                                boolean showNotification) {
        super(id, group, category, width, height, ingredients, result, showNotification);
        this.counts = counts;
        this.mirroredCounts = mirror(counts, width);
        this.expandedIngredients = expand(ingredients, counts);
        this.result = result;
    }

    /**
     * Builds a recipe from its key and pattern rows, validating them like the vanilla shaped recipe: at most 3x3,
     * rows of equal length, every symbol defined and every key used. Rows and columns made only of spaces around the
     * pattern are trimmed, so the recipe fits any position in the grid.
     *
     * @param id   recipe id
     * @param data key, rows and the other recipe fields
     * @return the recipe, or an error describing the invalid part
     */
    public static DataResult<CountedShapedRecipe> fromData(ResourceLocation id, Data data) {
        List<String> rows = data.pattern();

        if (rows.isEmpty() || rows.size() > MAX_SIZE)
            return DataResult.error(() -> "Pattern must have 1 to " + MAX_SIZE + " rows");

        int width = rows.get(0).length();

        if (width == 0 || width > MAX_SIZE || rows.stream().anyMatch(row -> row.length() != width))
            return DataResult.error(() -> "Pattern rows must have the same width of 1 to " + MAX_SIZE);

        Set<Character> unused = new HashSet<>(data.key().keySet());
        int left = width;
        int right = -1;
        int top = rows.size();
        int bottom = -1;

        for (int y = 0; y < rows.size(); y++) {
            for (int x = 0; x < width; x++) {
                char symbol = rows.get(y).charAt(x);

                if (symbol == ' ')
                    continue;

                if (!data.key().containsKey(symbol))
                    return DataResult.error(() -> "Pattern references symbol '" + symbol + "' missing from the key");

                unused.remove(symbol);
                left = Math.min(left, x);
                right = Math.max(right, x);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
            }
        }

        if (!unused.isEmpty())
            return DataResult.error(() -> "Key defines symbols unused in the pattern: " + unused);

        if (right < 0)
            return DataResult.error(() -> "Pattern is empty");

        int trimmedWidth = right - left + 1;
        int trimmedHeight = bottom - top + 1;
        NonNullList<Ingredient> ingredients = NonNullList.withSize(trimmedWidth * trimmedHeight, Ingredient.EMPTY);
        int[] counts = new int[trimmedWidth * trimmedHeight];

        for (int y = 0; y < trimmedHeight; y++) {
            for (int x = 0; x < trimmedWidth; x++) {
                char symbol = rows.get(top + y).charAt(left + x);

                if (symbol == ' ')
                    continue;

                CountedIngredient entry = data.key().get(symbol);

                ingredients.set(x + y * trimmedWidth, entry.ingredient());
                counts[x + y * trimmedWidth] = entry.count();
            }
        }

        return DataResult.success(new CountedShapedRecipe(id, data.group(), data.category(), trimmedWidth,
                trimmedHeight, ingredients, counts, data.result(), data.showNotification()));
    }

    /**
     * Mirrors per-cell values left to right, row by row, the way vanilla matches a mirrored shaped pattern.
     *
     * @param values per-cell values of a pattern
     * @param width  width of the pattern
     * @return a new array with every row reversed
     */
    private static int[] mirror(int[] values, int width) {
        int[] mirrored = new int[values.length];

        for (int i = 0; i < values.length; i++) {
            int x = i % width;

            mirrored[i] = values[i - x + width - 1 - x];
        }

        return mirrored;
    }

    /**
     * Repeats the ingredient of every cell as many times as the cell requires items, keeping empty cells once.
     *
     * @param ingredients ingredients of the pattern cells
     * @param counts      required count of every cell
     * @return the expanded list, in cell order
     */
    private static NonNullList<Ingredient> expand(NonNullList<Ingredient> ingredients, int[] counts) {
        NonNullList<Ingredient> expanded = NonNullList.create();

        for (int cell = 0; cell < ingredients.size(); cell++) {
            for (int copy = 0; copy < Math.max(1, counts[cell]); copy++) {
                expanded.add(ingredients.get(cell));
            }
        }

        return expanded;
    }

    /**
     * Returns the number of items a pattern cell requires.
     *
     * @param cell index of the cell in {@link #getIngredients()}
     * @return the required count, 0 for an empty cell
     */
    public int getCount(int cell) {
        return this.counts[cell];
    }

    /**
     * Returns the cell ingredients with every cell repeated as many times as it requires items (empty cells once),
     * for the recipe book matcher ({@code StackedContents}), which counts one item per ingredient and craft: each copy
     * then reserves one more item per craft. With an ingredient accepting several items (a tag), copies of one cell
     * may be satisfied by different items, which a single slot cannot hold; the craft itself still checks the slot.
     *
     * @return the expanded list in cell order, not to be modified
     */
    public NonNullList<Ingredient> getExpandedIngredients() {
        return this.expandedIngredients;
    }

    /**
     * Turns the items the recipe book matcher picked for the expanded ingredients back into one item per cell,
     * keeping the item picked for the first copy of each cell, so the recipe book places one stack per cell.
     *
     * @param picks item ids picked for {@link #getExpandedIngredients()}; replaced in place by one id per cell. Left
     *              unchanged if it does not hold one id per expanded ingredient.
     */
    public void collapsePicks(IntList picks) {
        if (picks.size() != this.expandedIngredients.size())
            return;

        IntList collapsed = new IntArrayList(this.counts.length);
        int index = 0;

        for (int count : this.counts) {
            collapsed.add(picks.getInt(index));
            index += Math.max(1, count);
        }

        picks.clear();
        picks.addAll(collapsed);
    }

    /**
     * Matches like the vanilla shaped recipe, normal or mirrored, but also requires every non-empty slot to hold at
     * least the count of its cell.
     *
     * @param container crafting grid
     * @param level     level the crafting happens in, unused
     * @return whether the grid holds this recipe
     */
    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return orientation(container, occupiedBounds(container)) != null;
    }

    /**
     * Finds the smallest rectangle of the grid holding every non-empty slot; the pattern is trimmed the same way, so
     * the grid can only match when this rectangle has the pattern size.
     *
     * @param container crafting grid
     * @return left column, top row, width and height of the rectangle, or {@code null} if the grid is empty
     */
    private static int @Nullable [] occupiedBounds(CraftingContainer container) {
        int gridWidth = container.getWidth();
        int left = gridWidth;
        int right = -1;
        int top = container.getHeight();
        int bottom = -1;

        for (int y = 0; y < container.getHeight(); y++) {
            for (int x = 0; x < gridWidth; x++) {
                if (container.getItem(x + y * gridWidth).isEmpty())
                    continue;

                left = Math.min(left, x);
                right = Math.max(right, x);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
            }
        }

        return right < 0 ? null : new int[]{left, top, right - left + 1, bottom - top + 1};
    }

    /**
     * Returns the required counts of the orientation the occupied part of the grid matches in.
     *
     * @param container crafting grid
     * @param bounds    occupied rectangle of the grid, see {@link #occupiedBounds(CraftingContainer)}
     * @return the counts indexed like the pattern cells (0 for empty cells), shared and not to be modified, or
     * {@code null} if the grid does not match this recipe
     */
    private int @Nullable [] orientation(CraftingContainer container, int @Nullable [] bounds) {
        if (bounds == null || bounds[2] != getWidth() || bounds[3] != getHeight())
            return null;

        if (matches(container, bounds, this.counts, false))
            return this.counts;

        if (matches(container, bounds, this.mirroredCounts, true))
            return this.mirroredCounts;

        return null;
    }

    /**
     * Checks one orientation of the pattern against the occupied part of the grid.
     *
     * @param container crafting grid
     * @param bounds    occupied rectangle of the grid, of the pattern size
     * @param counts    required counts in the checked orientation, indexed like the pattern cells
     * @param mirrored  whether the pattern ingredients are read mirrored left to right
     * @return whether every slot holds a matching ingredient in at least the required count
     */
    private boolean matches(CraftingContainer container, int[] bounds, int[] counts, boolean mirrored) {
        int width = getWidth();
        NonNullList<Ingredient> ingredients = getIngredients();

        for (int y = 0; y < getHeight(); y++) {
            for (int x = 0; x < width; x++) {
                int cell = x + y * width;
                Ingredient ingredient = ingredients.get(mirrored ? width - 1 - x + y * width : cell);
                ItemStack stack = container.getItem(bounds[0] + x + (bounds[1] + y) * container.getWidth());

                if (!ingredient.test(stack) || stack.getCount() < counts[cell])
                    return false;
            }
        }

        return true;
    }

    /**
     * Returns the items left in the grid after crafting: the vanilla remainder (e.g. an empty bucket) of each slot,
     * multiplied by the count the slot gives up, since every taken item leaves its remainder.
     *
     * @param container crafting grid
     * @return remainders indexed like the grid slots
     */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(container);
        int[] required = requiredCountsBySlot(container, this);

        if (required != null) {
            for (int i = 0; i < remaining.size(); i++) {
                ItemStack stack = remaining.get(i);

                if (!stack.isEmpty())
                    stack.setCount(stack.getCount() * required[i]);
            }
        }

        return remaining;
    }

    /**
     * Returns the serializer of counted shaped recipes, so the recipe is sent and saved with its counts.
     *
     * @return the {@code obsidia_core:crafting_shaped_counted} serializer
     */
    @Override
    public RecipeSerializer<?> getSerializer() {
        return CoreRecipeSerializers.CRAFTING_SHAPED_COUNTED;
    }

    /**
     * Returns how many items crafting takes from every slot of a crafting container, for the code that removes the
     * ingredients after a craft; vanilla removes one item per slot.
     *
     * @param container crafting grid the recipe was crafted in
     * @param recipe    recipe crafted from the grid, may be any recipe
     * @return the counts indexed like the container slots (0 for slots outside the recipe), or {@code null} if the
     * recipe is not a counted shaped recipe or does not match the container
     */
    public static int @Nullable [] requiredCountsBySlot(CraftingContainer container, @Nullable Recipe<?> recipe) {
        if (!(recipe instanceof CountedShapedRecipe counted))
            return null;

        int[] bounds = occupiedBounds(container);
        int[] required = counted.orientation(container, bounds);

        if (required == null)
            return null;

        int[] bySlot = new int[container.getContainerSize()];
        int width = counted.getWidth();

        for (int y = 0; y < counted.getHeight(); y++) {
            for (int x = 0; x < width; x++) {
                bySlot[bounds[0] + x + (bounds[1] + y) * container.getWidth()] = required[x + y * width];
            }
        }

        return bySlot;
    }

    /**
     * Ingredient of one pattern symbol with the number of items its cell requires.
     *
     * @param ingredient items accepted in the cell
     * @param count      number of items the cell needs and crafting takes, at least 1
     */
    public record CountedIngredient(Ingredient ingredient, int count) {
        /**
         * Reads the entry: an object with the ingredient and an optional count, 1 by default.
         *
         * @param json the entry
         * @return the entry
         * @throws JsonSyntaxException if the ingredient is missing or empty or the count is below 1
         */
        public static CountedIngredient fromJson(JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(GsonHelper.getNonNull(json, "ingredient"), false);
            int count = GsonHelper.getAsInt(json, "count", 1);

            if (count < 1)
                throw new JsonSyntaxException("Invalid count " + count + ": must be at least 1");

            return new CountedIngredient(ingredient, count);
        }

        /**
         * Writes the entry, leaving out a count of 1.
         *
         * @return the entry as JSON
         */
        public JsonObject toJson() {
            JsonObject json = new JsonObject();

            json.add("ingredient", this.ingredient.toJson());

            if (this.count != 1)
                json.addProperty("count", this.count);

            return json;
        }
    }

    /**
     * Recipe as written in JSON, before the pattern is validated and trimmed.
     *
     * @param group            recipe book group, empty for none
     * @param category         recipe book category
     * @param key              ingredient and count of every pattern symbol
     * @param pattern          rows of symbols, a space for an empty cell
     * @param result           crafted stack
     * @param showNotification whether unlocking the recipe shows a toast
     */
    public record Data(String group, CraftingBookCategory category, Map<Character, CountedIngredient> key,
                       List<String> pattern, ItemStack result, boolean showNotification) {
        /**
         * Reads the recipe fields from the recipe JSON.
         *
         * @param json the recipe
         * @return the recipe fields
         * @throws JsonSyntaxException if a field is missing or invalid
         */
        public static Data fromJson(JsonObject json) {
            Map<Character, CountedIngredient> key = new LinkedHashMap<>();

            for (Map.Entry<String, JsonElement> entry : GsonHelper.getAsJsonObject(json, "key").entrySet()) {
                String symbol = entry.getKey();

                if (symbol.length() != 1 || symbol.equals(" "))
                    throw new JsonSyntaxException("Invalid key symbol '" + symbol + "': must be one character, not a space");

                key.put(symbol.charAt(0), CountedIngredient.fromJson(GsonHelper.convertToJsonObject(entry.getValue(),
                        "key entry '" + symbol + "'")));
            }

            JsonArray rows = GsonHelper.getAsJsonArray(json, "pattern");
            String[] pattern = new String[rows.size()];

            for (int i = 0; i < pattern.length; i++) {
                pattern[i] = GsonHelper.convertToString(rows.get(i), "pattern[" + i + "]");
            }

            return new Data(GsonHelper.getAsString(json, "group", ""),
                    CraftingBookCategory.CODEC.byName(GsonHelper.getAsString(json, "category", null), CraftingBookCategory.MISC),
                    key, List.of(pattern), ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")),
                    GsonHelper.getAsBoolean(json, "show_notification", true));
        }

        /**
         * Writes the recipe fields into the recipe JSON, except its type and category, which the data generator
         * writes itself.
         *
         * @param json the recipe to write into
         */
        public void toJson(JsonObject json) {
            if (!this.group.isEmpty())
                json.addProperty("group", this.group);

            JsonArray rows = new JsonArray();

            this.pattern.forEach(rows::add);
            json.add("pattern", rows);

            JsonObject keyJson = new JsonObject();

            this.key.forEach((symbol, entry) -> keyJson.add(String.valueOf(symbol), entry.toJson()));
            json.add("key", keyJson);

            JsonObject resultJson = new JsonObject();

            resultJson.addProperty("item", BuiltInRegistries.ITEM.getKey(this.result.getItem()).toString());

            if (this.result.getCount() > 1)
                resultJson.addProperty("count", this.result.getCount());

            json.add("result", resultJson);
            json.addProperty("show_notification", this.showNotification);
        }
    }

    /**
     * Serializer of counted shaped recipes, registered as {@code obsidia_core:crafting_shaped_counted}.
     */
    public static final class Serializer implements RecipeSerializer<CountedShapedRecipe> {
        /**
         * Creates the serializer; one instance is registered in {@link CoreRecipeSerializers}.
         */
        public Serializer() {
        }

        /**
         * Reads a recipe from its JSON.
         *
         * @param id   recipe id
         * @param json the recipe
         * @return the recipe
         * @throws JsonSyntaxException if the recipe is invalid
         */
        @Override
        public CountedShapedRecipe fromJson(ResourceLocation id, JsonObject json) {
            return fromData(id, Data.fromJson(json))
                    .getOrThrow(false, message -> {
                        throw new JsonSyntaxException("Invalid recipe " + id + ": " + message);
                    });
        }

        /**
         * Reads a recipe sent by the server: the vanilla shaped fields plus the required count of every cell.
         *
         * @param id  recipe id
         * @param buf received data
         * @return the recipe
         */
        @Override
        public CountedShapedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int width = buf.readVarInt();
            int height = buf.readVarInt();
            String group = buf.readUtf();
            CraftingBookCategory category = buf.readEnum(CraftingBookCategory.class);
            NonNullList<Ingredient> ingredients = NonNullList.withSize(width * height, Ingredient.EMPTY);
            int[] counts = new int[width * height];

            for (int cell = 0; cell < ingredients.size(); cell++) {
                ingredients.set(cell, Ingredient.fromNetwork(buf));
                counts[cell] = buf.readVarInt();
            }

            ItemStack result = buf.readItem();
            boolean showNotification = buf.readBoolean();

            return new CountedShapedRecipe(id, group, category, width, height, ingredients, counts, result,
                    showNotification);
        }

        /**
         * Writes a recipe for the clients.
         *
         * @param buf    data to send
         * @param recipe the recipe
         */
        @Override
        public void toNetwork(FriendlyByteBuf buf, CountedShapedRecipe recipe) {
            buf.writeVarInt(recipe.getWidth());
            buf.writeVarInt(recipe.getHeight());
            buf.writeUtf(recipe.getGroup());
            buf.writeEnum(recipe.category());

            for (int cell = 0; cell < recipe.getIngredients().size(); cell++) {
                recipe.getIngredients().get(cell).toNetwork(buf);
                buf.writeVarInt(recipe.counts[cell]);
            }

            buf.writeItem(recipe.result);
            buf.writeBoolean(recipe.showNotification());
        }
    }
}
