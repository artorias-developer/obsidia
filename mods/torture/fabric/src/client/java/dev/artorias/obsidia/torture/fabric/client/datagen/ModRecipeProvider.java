package dev.artorias.obsidia.torture.fabric.client.datagen;

import dev.artorias.obsidia.core.client.datagen.CountedShapedRecipeBuilder;
import dev.artorias.obsidia.core.registry.CoreItems;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

/**
 * Data generator provider of the mod's crafting recipes: the shackles, the key, the lockpick, the whip, the sack, the cage, the pillory, the guillotine, the gallows and
 * the burning stake.
 */
public class ModRecipeProvider extends FabricRecipeProvider {
    /**
     * Creates the provider for the mod's crafting recipes.
     *
     * @param output           data output the recipes are written to
     * @param registriesFuture lookup of the game registries, resolved asynchronously by Fabric
     */
    public ModRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    /**
     * Generates the recipes and their recipe book unlock advancements. All but the cage, the pillory, the guillotine and the gallows are a single column, from top
     * to bottom: the shackles (a counted recipe) two iron ingots as the ball, a chain and an iron ring (a core
     * crafting part) as the cuff; the key an iron ingot as the bow and two iron nuggets as the shaft and the bit; the lockpick
     * an iron nugget as the pick and a stick as the grip; the whip two ropes (a core crafting part) as the lash and a
     * stick. The shackles and the key come out empty, without a lock.
     * The sack is a block of wool over a rope that ties it.
     * The cage is a counted recipe: a row of iron ingots as the roof, an iron door between two stacks of iron bars and a
     * row of planks as the floor; the pillory a row of planks as the boards, an iron ingot on each side as the hinge and the
     * hasp and two logs as the posts; the guillotine an iron block as the blade between two columns of logs as the posts, a
     * rope under it and a row of planks as the bench; the gallows a row of logs as the beam over a column of logs as the
     * post, a rope as the noose under the beam and a plank as the stool under it; the burning stake (a counted recipe) two logs as
     * the post between sticks as the brushwood, three per cell, over two hay bales. The cage, the pillory and the
     * guillotine come out without a lock too.
     *
     * @param output receiver of the generated recipes and their advancements
     */
    @Override
    public void buildRecipes(RecipeOutput output) {
        CountedShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.SHACKLES)
                .pattern("I")
                .pattern("C")
                .pattern("R")
                .define('I', Items.IRON_INGOT, 2)
                .define('C', Items.CHAIN)
                .define('R', CoreItems.IRON_RING)
                .unlockedBy(getHasName(CoreItems.IRON_RING), has(CoreItems.IRON_RING))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.KEY)
                .pattern("I")
                .pattern("N")
                .pattern("N")
                .define('I', Items.IRON_INGOT)
                .define('N', Items.IRON_NUGGET)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.LOCKPICK)
                .pattern("N")
                .pattern("S")
                .define('N', Items.IRON_NUGGET)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.IRON_NUGGET), has(Items.IRON_NUGGET))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.WHIP)
                .pattern("R")
                .pattern("R")
                .pattern("S")
                .define('R', CoreItems.ROPE)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(CoreItems.ROPE), has(CoreItems.ROPE))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.SACK)
                .pattern("W")
                .pattern("R")
                .define('W', ItemTags.WOOL)
                .define('R', CoreItems.ROPE)
                .unlockedBy(getHasName(CoreItems.ROPE), has(CoreItems.ROPE))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.CAGE)
                .pattern("III")
                .pattern("BDB")
                .pattern("PPP")
                .define('I', Items.IRON_INGOT)
                .define('B', Items.IRON_BARS, 4)
                .define('D', Items.IRON_DOOR)
                .define('P', ItemTags.PLANKS, 1)
                .unlockedBy(getHasName(Items.IRON_BARS), has(Items.IRON_BARS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.PILLORY)
                .pattern("PPP")
                .pattern("I I")
                .pattern("L L")
                .define('P', ItemTags.PLANKS)
                .define('I', Items.IRON_INGOT)
                .define('L', ItemTags.LOGS)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.GUILLOTINE)
                .pattern("LBL")
                .pattern("LRL")
                .pattern("PPP")
                .define('L', ItemTags.LOGS)
                .define('B', Items.IRON_BLOCK)
                .define('R', CoreItems.ROPE)
                .define('P', ItemTags.PLANKS)
                .unlockedBy(getHasName(Items.IRON_BLOCK), has(Items.IRON_BLOCK))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.GALLOWS)
                .pattern("LLL")
                .pattern("LR ")
                .pattern("LP ")
                .define('L', ItemTags.LOGS)
                .define('R', CoreItems.ROPE)
                .define('P', ItemTags.PLANKS)
                .unlockedBy(getHasName(CoreItems.ROPE), has(CoreItems.ROPE))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.BURNING_STAKE)
                .pattern(" L ")
                .pattern("SLS")
                .pattern("HSH")
                .define('L', ItemTags.LOGS, 1)
                .define('S', Items.STICK, 3)
                .define('H', Items.HAY_BLOCK)
                .unlockedBy(getHasName(Items.HAY_BLOCK), has(Items.HAY_BLOCK))
                .save(output);
    }
}
