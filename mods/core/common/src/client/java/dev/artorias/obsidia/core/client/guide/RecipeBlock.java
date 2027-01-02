package dev.artorias.obsidia.core.client.guide;

import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.jetbrains.annotations.Nullable;

/**
 * Crafting recipe: the grid, an arrow and the result. Cells that accept several items show one after another.
 * The recipes are those of the world, so a data pack that changes them changes the book too. Of
 * several recipes one is shown under its name, chosen by its result; in a gallery it follows the shown entry.
 */
final class RecipeBlock extends GuideBlock {
    private static final int SLOT = 18;
    private static final int GRID = 3;
    private static final int NAME_GAP = 1;
    private static final int SPACE_BELOW = 2;
    private static final int ARROW_LENGTH = 16;
    private static final int ARROW_HEAD = 4;
    private static final int ARROW_GAP = 6;
    private static final int RESULT = 24;
    private static final int WIDTH = GRID * SLOT + 2 * ARROW_GAP + ARROW_LENGTH + RESULT;
    private static final int ARROW_COLOR = 0xFF8F6F4C;
    private static final int CHOICE_GAP = 4;
    private static final long MILLIS_PER_ITEM = 1000L;

    private final GuideStyle style;
    private final List<@Nullable Shown> recipes;
    private final GuideSelection selection;
    private final List<List<FormattedCharSequence>> names;
    private final int nameHeight;
    private final boolean choosable;
    private final int perRow;

    /**
     * Creates the block.
     *
     * @param style     style of the pages
     * @param recipes   the recipes, null where the world has none
     * @param selection which of them is shown
     * @param names     lines of the names shown above, one entry for each recipe, empty for none
     * @param choosable whether the results are shown below to choose the recipe
     */
    private RecipeBlock(GuideStyle style, List<@Nullable Shown> recipes, GuideSelection selection,
                        List<List<FormattedCharSequence>> names, boolean choosable) {
        super(getNameHeight(names) + GRID * SLOT + (choosable ? CHOICE_GAP + Mth.positiveCeilDiv(recipes.size(), style.width() / SLOT) * SLOT : 0) + SPACE_BELOW);
        this.style = style;
        this.recipes = recipes;
        this.selection = selection;
        this.names = names;
        this.nameHeight = getNameHeight(names);
        this.choosable = choosable;
        this.perRow = Math.min(recipes.size(), style.width() / SLOT);
    }

    /**
     * Creates a block of its own, in which several recipes are chosen by their results.
     *
     * @param style style of the pages
     * @param ids   ids of the recipes
     * @return the block, empty if the world has none of the recipes
     */
    static Optional<GuideBlock> choice(GuideStyle style, List<ResourceLocation> ids) {
        List<@Nullable Shown> recipes = new ArrayList<>(ids.stream().map(RecipeBlock::find).filter(Objects::nonNull).toList());

        if (recipes.isEmpty())
            return Optional.empty();

        boolean choosable = recipes.size() > 1;
        List<List<FormattedCharSequence>> names = choosable ? recipes.stream().map(recipe -> splitName(style, recipe)).toList() : List.of();

        return Optional.of(new RecipeBlock(style, recipes, new GuideSelection(), names, choosable));
    }

    /**
     * Creates the recipe of a gallery, which shows its name and its entries already.
     *
     * @param style     style of the pages
     * @param ids       ids of the recipes of all entries
     * @param selection which entry is shown
     * @return the block, empty if the world has none of the recipes
     */
    static Optional<GuideBlock> following(GuideStyle style, List<ResourceLocation> ids, GuideSelection selection) {
        List<@Nullable Shown> recipes = new ArrayList<>();

        for (ResourceLocation id : ids) {
            recipes.add(find(id));
        }

        return recipes.stream().allMatch(Objects::isNull) ? Optional.empty() : Optional.of(new RecipeBlock(style, recipes, selection, List.of(), false));
    }

    /**
     * Breaks the name of a result into lines as wide as the page.
     *
     * @param style  style of the pages
     * @param recipe the recipe
     * @return the lines
     */
    private static List<FormattedCharSequence> splitName(GuideStyle style, Shown recipe) {
        return style.font().split(recipe.result().getHoverName().copy().withStyle(ChatFormatting.BOLD), style.width());
    }

    /**
     * Returns the height kept for the names, that of the longest one, so that the grid stays in place when another recipe is chosen.
     *
     * @param names lines of the names
     * @return the height, 0 without names
     */
    private static int getNameHeight(List<List<FormattedCharSequence>> names) {
        return names.isEmpty() ? 0 : names.stream().mapToInt(List::size).max().orElse(0) * GuideStyle.LINE_HEIGHT + NAME_GAP;
    }

    /**
     * Looks a recipe up in the world and prepares what is drawn of it, so that a frame creates no stacks.
     *
     * @param id id of the recipe
     * @return the recipe, or null if there is none
     */
    private static @Nullable Shown find(ResourceLocation id) {
        ClientLevel level = Minecraft.getInstance().level;
        Recipe<?> recipe = level == null ? null : level.getRecipeManager().byKey(id).<Recipe<?>>map(RecipeHolder::value).orElse(null);

        if (recipe == null)
            return null;

        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        List<ItemStack[]> cells = new ArrayList<>(ingredients.size());

        for (int index = 0; index < ingredients.size(); index++) {
            int count = recipe instanceof CountedShapedRecipe counted ? counted.getCount(index) : 1;

            cells.add(Arrays.stream(ingredients.get(index).getItems()).map(item -> item.copyWithCount(count)).toArray(ItemStack[]::new));
        }

        return new Shown(recipe.getResultItem(level.registryAccess()), recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : GRID, cells);
    }

    /**
     * Draws the shown recipe, nothing if the world does not have it.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    @Override
    public void render(GuideView view, int x, int y) {
        Shown recipe = this.recipes.get(this.selection.get());

        if (recipe == null)
            return;

        GuiGraphics graphics = view.getGraphics();
        ItemStack result = recipe.result();
        int left = x + (this.style.width() - WIDTH) / 2;
        int top = y + this.nameHeight;

        if (!this.names.isEmpty())
            drawName(graphics, this.names.get(this.selection.get()), x, top - NAME_GAP);

        drawGrid(view, recipe, left, top);

        int middle = top + GRID * SLOT / 2;
        int arrow = left + GRID * SLOT + ARROW_GAP;
        int resultX = arrow + ARROW_LENGTH + ARROW_GAP;

        drawArrow(graphics, arrow, middle);
        ItemBlock.drawSlot(graphics, resultX, middle - RESULT / 2, RESULT);
        view.drawItem(result, resultX + (RESULT - GuideStyle.ITEM_SIZE) / 2, middle - GuideStyle.ITEM_SIZE / 2);
        graphics.renderItemDecorations(this.style.font(), result, resultX + (RESULT - GuideStyle.ITEM_SIZE) / 2, middle - GuideStyle.ITEM_SIZE / 2);

        if (this.choosable)
            drawChoices(view, x + getChoicesX(), top + GRID * SLOT + CHOICE_GAP);
    }

    /**
     * Draws the name of the result in the middle, its last line right above the grid.
     *
     * @param graphics GUI graphics to draw with
     * @param lines    lines of the name
     * @param x        left edge in the book
     * @param bottom   bottom edge in the book
     */
    private void drawName(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int bottom) {
        int lineY = bottom - lines.size() * GuideStyle.LINE_HEIGHT;

        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.style.font(), line, x + (this.style.width() - this.style.font().width(line)) / 2, lineY, this.style.accent(), false);
            lineY += GuideStyle.LINE_HEIGHT;
        }
    }

    /**
     * Returns the left edge of the results to choose from, which stand in the middle.
     *
     * @return left edge in the block
     */
    private int getChoicesX() {
        return (this.style.width() - this.perRow * SLOT) / 2;
    }

    /**
     * Draws the results of all recipes, the shown one in a slot.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    private void drawChoices(GuideView view, int x, int y) {
        for (int index = 0; index < this.recipes.size(); index++) {
            int itemX = x + index % this.perRow * SLOT;
            int itemY = y + index / this.perRow * SLOT;

            if (index == this.selection.get())
                ItemBlock.drawSlot(view.getGraphics(), itemX, itemY, SLOT);

            view.drawItem(this.recipes.get(index).result(), itemX + 1, itemY + 1);
        }
    }

    /**
     * Shows the recipe of the clicked result.
     *
     * @param x x of the mouse in the block
     * @param y y of the mouse in the block
     * @return true if a result was clicked
     */
    @Override
    public boolean click(double x, double y) {
        double choiceX = x - getChoicesX();
        double choiceY = y - this.nameHeight - GRID * SLOT - CHOICE_GAP;

        if (!this.choosable || choiceX < 0.0 || choiceY < 0.0 || choiceX >= this.perRow * SLOT)
            return false;

        int index = (int) (choiceY / SLOT) * this.perRow + (int) (choiceX / SLOT);

        if (index >= this.recipes.size())
            return false;

        this.selection.set(index);
        return true;
    }

    /**
     * Draws the nine cells with their ingredients and how many of each are needed.
     *
     * @param view   the frame
     * @param recipe the recipe
     * @param left   left edge of the grid
     * @param top    top edge of the grid
     */
    private void drawGrid(GuideView view, Shown recipe, int left, int top) {
        for (int cell = 0; cell < GRID * GRID; cell++) {
            ItemBlock.drawSlot(view.getGraphics(), left + cell % GRID * SLOT, top + cell / GRID * SLOT, SLOT);
        }

        for (int index = 0; index < recipe.cells().size(); index++) {
            ItemStack[] items = recipe.cells().get(index);

            if (items.length == 0)
                continue;

            ItemStack shown = items[(int) (Util.getMillis() / MILLIS_PER_ITEM % items.length)];
            int cellX = left + index % recipe.columns() * SLOT + 1;
            int cellY = top + index / recipe.columns() * SLOT + 1;

            view.drawItem(shown, cellX, cellY);
            view.getGraphics().renderItemDecorations(this.style.font(), shown, cellX, cellY);
        }
    }

    /**
     * Draws an arrow to the right.
     *
     * @param graphics GUI graphics to draw with
     * @param x        its left end
     * @param y        its middle
     */
    private static void drawArrow(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y - 1, x + ARROW_LENGTH - ARROW_HEAD, y + 1, ARROW_COLOR);

        for (int step = 0; step < ARROW_HEAD; step++) {
            graphics.fill(x + ARROW_LENGTH - ARROW_HEAD + step, y - ARROW_HEAD + step, x + ARROW_LENGTH - ARROW_HEAD + step + 1, y + ARROW_HEAD - step,
                    ARROW_COLOR);
        }
    }

    /**
     * What is drawn of a recipe.
     *
     * @param result  its result
     * @param columns cells in a row of the recipe
     * @param cells   items every cell accepts, with the needed count, none for an empty cell
     */
    private record Shown(ItemStack result, int columns, List<ItemStack[]> cells) {
    }
}
