package dev.artorias.obsidia.core.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.artorias.obsidia.core.registry.CoreRecipeSerializers;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Shaped crafting recipe whose cells may require more than one item: a cell matches only when its slot holds at
 * least the required count, and crafting takes that many items from it. It extends the vanilla shaped recipe, so the
 * recipe book, the crafting grid and recipe viewers treat it as a shaped recipe; the core mixins apply the counts
 * where vanilla assumes one item per cell (the crafting result slot, the crafter, the recipe book matcher, placement
 * and ghost recipe) and the core EMI and JEI plugins show them.
 *
 * <p>JSON: like {@code minecraft:crafting_shaped}, but each key entry is
 * {@code {"ingredient": <ingredient>, "count": <n>}} with {@code count} optional (1 by default).
 */
public class CountedShapedRecipe extends ShapedRecipe {
    /**
     * JSON codec of the recipe; encoding needs the key and the pattern rows, present in recipes read from JSON or
     * built by the data generator.
     */
    public static final MapCodec<CountedShapedRecipe> CODEC = Data.MAP_CODEC.flatXmap(
            CountedShapedRecipe::fromData,
            recipe -> recipe.data.map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Cannot encode a counted shaped recipe without its key")));

    /**
     * Network codec of the recipe: the vanilla shaped pattern plus the required count of every cell.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, CountedShapedRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ShapedRecipe::getGroup,
            CraftingBookCategory.STREAM_CODEC, ShapedRecipe::category,
            ShapedRecipePattern.STREAM_CODEC, recipe -> recipe.shape,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), recipe -> Arrays.stream(recipe.counts).boxed().toList(),
            ItemStack.STREAM_CODEC, recipe -> recipe.result,
            ByteBufCodecs.BOOL, ShapedRecipe::showNotification,
            (group, category, shape, counts, result, notification) -> new CountedShapedRecipe(group, category, shape,
                    counts.stream().mapToInt(Integer::intValue).toArray(), result, notification, Optional.empty()));

    private static final int MAX_SIZE = 3;

    private final ShapedRecipePattern shape;
    private final int[] counts;
    private final int[] mirroredCounts;
    private final NonNullList<Ingredient> expandedIngredients;
    private final ItemStack result;
    private final Optional<Data> data;

    /**
     * Creates the recipe from an already unpacked pattern.
     *
     * @param group            recipe book group, empty for none
     * @param category         recipe book category
     * @param shape            trimmed pattern of ingredients
     * @param counts           required count of every pattern cell, in the order of the pattern ingredients, 0 for
     *                         empty cells
     * @param result           crafted stack
     * @param showNotification whether unlocking the recipe shows a toast
     * @param data             key and rows the recipe was unpacked from, needed only to encode it as JSON
     */
    private CountedShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern shape, int[] counts,
                                ItemStack result, boolean showNotification, Optional<Data> data) {
        super(group, category, shape, result, showNotification);
        this.shape = shape;
        this.counts = counts;
        this.mirroredCounts = mirror(counts, shape.width());
        this.expandedIngredients = expand(shape.ingredients(), counts);
        this.result = result;
        this.data = data;
    }

    /**
     * Builds a recipe from its key and pattern rows, validating them like the vanilla shaped recipe: at most 3x3,
     * rows of equal length, every symbol defined and every key used. Rows and columns made only of spaces around the
     * pattern are trimmed, so the recipe fits any position in the grid.
     *
     * @param data key, rows and the other recipe fields
     * @return the recipe, or an error describing the invalid part
     */
    public static DataResult<CountedShapedRecipe> fromData(Data data) {
        List<String> rows = data.pattern();

        if (rows.isEmpty() || rows.size() > MAX_SIZE)
            return DataResult.error(() -> "Pattern must have 1 to " + MAX_SIZE + " rows");

        int width = rows.getFirst().length();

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

        ShapedRecipePattern shape = new ShapedRecipePattern(trimmedWidth, trimmedHeight, ingredients, Optional.empty());

        return DataResult.success(new CountedShapedRecipe(data.group(), data.category(), shape, counts, data.result(),
                data.showNotification(), Optional.of(data)));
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
     * @param input trimmed crafting grid contents
     * @param level level the crafting happens in, unused
     * @return whether the grid holds this recipe
     */
    @Override
    public boolean matches(CraftingInput input, Level level) {
        return requiredCounts(input) != null;
    }

    /**
     * Returns the number of items crafting takes from every cell of the input grid, following the orientation the
     * grid matches in.
     *
     * @param input trimmed crafting grid contents
     * @return the counts indexed like the input items (0 for empty cells), shared and not to be modified, or
     * {@code null} if the input does not match this recipe
     */
    private int @Nullable [] requiredCounts(CraftingInput input) {
        if (input.width() != this.shape.width() || input.height() != this.shape.height())
            return null;

        if (matches(input, this.counts, false))
            return this.counts;

        if (matches(input, this.mirroredCounts, true))
            return this.mirroredCounts;

        return null;
    }

    /**
     * Checks one orientation of the pattern against the grid.
     *
     * @param input    trimmed crafting grid contents of the pattern size
     * @param counts   required counts in the checked orientation, indexed like the input items
     * @param mirrored whether the pattern ingredients are read mirrored left to right
     * @return whether every slot holds a matching ingredient in at least the required count
     */
    private boolean matches(CraftingInput input, int[] counts, boolean mirrored) {
        int width = this.shape.width();
        NonNullList<Ingredient> ingredients = this.shape.ingredients();

        for (int y = 0; y < this.shape.height(); y++) {
            for (int x = 0; x < width; x++) {
                int cell = x + y * width;
                Ingredient ingredient = ingredients.get(mirrored ? width - 1 - x + y * width : cell);
                ItemStack stack = input.getItem(cell);

                if (!ingredient.test(stack) || stack.getCount() < counts[cell])
                    return false;
            }
        }

        return true;
    }

    /**
     * Returns the items left in the grid after crafting: the vanilla remainder (e.g. an empty bucket) of each cell,
     * multiplied by the count the cell takes, since every taken item leaves its remainder.
     *
     * @param input trimmed crafting grid contents
     * @return remainders indexed like the input items
     */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        int[] required = requiredCounts(input);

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

        CraftingInput.Positioned positioned = container.asPositionedCraftInput();
        CraftingInput input = positioned.input();
        int[] required = counted.requiredCounts(input);

        if (required == null)
            return null;

        int[] bySlot = new int[container.getContainerSize()];

        for (int y = 0; y < input.height(); y++) {
            for (int x = 0; x < input.width(); x++) {
                bySlot[x + positioned.left() + (y + positioned.top()) * container.getWidth()] = required[x + y * input.width()];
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
         * Codec of the entry: an object with the ingredient and an optional count, 1 by default.
         */
        public static final Codec<CountedIngredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CountedIngredient::ingredient),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(CountedIngredient::count)
        ).apply(instance, CountedIngredient::new));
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
        private static final Codec<Character> SYMBOL_CODEC = Codec.STRING.comapFlatMap(
                symbol -> symbol.length() != 1 || symbol.equals(" ")
                        ? DataResult.error(() -> "Invalid key symbol '" + symbol + "': must be one character, not a space")
                        : DataResult.success(symbol.charAt(0)),
                String::valueOf);

        /**
         * JSON codec of the recipe fields.
         */
        public static final MapCodec<Data> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(Data::group),
                CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(Data::category),
                Codec.unboundedMap(SYMBOL_CODEC, CountedIngredient.CODEC).fieldOf("key").forGetter(Data::key),
                Codec.STRING.listOf().fieldOf("pattern").forGetter(Data::pattern),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(Data::result),
                Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(Data::showNotification)
        ).apply(instance, Data::new));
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
         * Returns the JSON codec.
         *
         * @return {@link CountedShapedRecipe#CODEC}
         */
        @Override
        public MapCodec<CountedShapedRecipe> codec() {
            return CODEC;
        }

        /**
         * Returns the network codec.
         *
         * @return {@link CountedShapedRecipe#STREAM_CODEC}
         */
        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CountedShapedRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
