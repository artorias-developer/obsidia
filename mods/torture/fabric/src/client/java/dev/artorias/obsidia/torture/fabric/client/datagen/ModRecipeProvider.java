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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

/**
 * Data generator provider of the mod's crafting recipes: the shackles, the keys, the key ring, the lockpick, the whip, the sack, the cage, the pillory, the guillotine, the gallows,
 * the burning stake and the iron maiden.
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
     * Generates the recipes and their recipe book unlock advancements. All but the devices are a single column, from top
     * to bottom: the shackles (a counted recipe) two iron ingots as the ball, a chain and an iron ring (a core
     * crafting part) as the cuff; the keys an ingot of their metal as the bow and two nuggets as the shaft and the bit, of gold for the golden key and of iron for the others; the key ring an iron ring over an iron nugget as its clasp; the lockpick
     * an iron nugget as the pick and a stick as the grip; the whip two ropes (a core crafting part) as the lash and a
     * stick. The shackles and the keys come out empty, without a lock.
     * The sack is a block of wool over a rope that ties it.
     * The cage is a counted recipe: a row of iron ingots as the roof, an iron door between two stacks of iron bars and a
     * row of planks as the floor; the pillory a row of planks as the boards, an iron ingot on each side as the hinge and the
     * hasp and two wooden beams (a core crafting part) as the posts; the guillotine an iron block as the blade between two columns of wooden beams as the posts, a
     * rope under it and a row of planks as the bench; the gallows a row of wooden beams as the beam over a column of them as the
     * post, a rope as the noose under the beam and a plank as the stool under it; the burning stake (a counted recipe) two wooden beams as
     * the post between sticks as the brushwood, three per cell, over two hay bales; the iron maiden
     * (a counted recipe) an iron block as the head over two iron doors between iron nuggets as the spikes, six per cell,
     * and a row of iron ingots as the base. The cage, the pillory, the guillotine and the iron maiden come out without a lock too.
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

        saveKey(output, ModItems.COPPER_KEY, Items.COPPER_INGOT, Items.IRON_NUGGET);
        saveKey(output, ModItems.IRON_KEY, Items.IRON_INGOT, Items.IRON_NUGGET);
        saveKey(output, ModItems.GOLDEN_KEY, Items.GOLD_INGOT, Items.GOLD_NUGGET);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.KEY_RING)
                .pattern("R")
                .pattern("N")
                .define('R', CoreItems.IRON_RING)
                .define('N', Items.IRON_NUGGET)
                .unlockedBy(getHasName(CoreItems.IRON_RING), has(CoreItems.IRON_RING))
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
                .define('L', CoreItems.WOODEN_BEAM)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.GUILLOTINE)
                .pattern("LRL")
                .pattern("LBL")
                .pattern("PPP")
                .define('L', CoreItems.WOODEN_BEAM)
                .define('B', Items.IRON_BLOCK)
                .define('R', CoreItems.ROPE)
                .define('P', ItemTags.PLANKS)
                .unlockedBy(getHasName(Items.IRON_BLOCK), has(Items.IRON_BLOCK))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.GALLOWS)
                .pattern("LLL")
                .pattern("LR ")
                .pattern("LP ")
                .define('L', CoreItems.WOODEN_BEAM)
                .define('R', CoreItems.ROPE)
                .define('P', ItemTags.PLANKS)
                .unlockedBy(getHasName(CoreItems.ROPE), has(CoreItems.ROPE))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.BURNING_STAKE)
                .pattern(" L ")
                .pattern("SLS")
                .pattern("HSH")
                .define('L', CoreItems.WOODEN_BEAM)
                .define('S', Items.STICK, 3)
                .define('H', Items.HAY_BLOCK)
                .unlockedBy(getHasName(Items.HAY_BLOCK), has(Items.HAY_BLOCK))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.IRON_MAIDEN)
                .pattern(" B ")
                .pattern("NDN")
                .pattern("III")
                .define('B', Items.IRON_BLOCK)
                .define('D', Items.IRON_DOOR, 2)
                .define('N', Items.IRON_NUGGET, 6)
                .define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.IRON_BLOCK), has(Items.IRON_BLOCK))
                .save(output);
    }

    /**
     * Generates the recipe of a key.
     *
     * @param output receiver of the generated recipe
     * @param key    the key
     * @param ingot  ingot of its bow, which unlocks the recipe
     * @param nugget nugget of its shaft and its bit
     */
    private static void saveKey(RecipeOutput output, Item key, Item ingot, Item nugget) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, key)
                .pattern("I")
                .pattern("N")
                .pattern("N")
                .define('I', ingot)
                .define('N', nugget)
                .unlockedBy(getHasName(ingot), has(ingot))
                .save(output);
    }
}
