package dev.artorias.obsidia.siege.fabric.client.datagen;

import dev.artorias.obsidia.core.client.datagen.CountedShapedRecipeBuilder;
import dev.artorias.obsidia.core.registry.CoreItems;
import dev.artorias.obsidia.siege.registry.ModItems;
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
 * Data generator provider of the mod's crafting recipes: the siege weapons, their ammo and the repair hammer.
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
     * Generates the recipes and their recipe book unlock advancements. Beams, rings, wheels and ropes are the core
     * crafting parts. The ballista is assembled from them, a rope per cell for the bow and a tripwire hook as the
     * trigger, its base taking stacks of rings and beams; the cannon is a barrel of two iron blocks over a flint and
     * steel to light the charge, a wheel on each side of a stack of beams below; the multi-barrel cannon has stacks of
     * iron ingots for the barrels on top, a flint and steel between two iron rings in the middle and a wheel on each
     * side of a stack of beams below; the catapult has an iron block between
     * two iron rings on top, single ropes for the torsion skein beside a stack of beams, and a stack of beams for the
     * frame between pairs of wheels; the ram has an iron block head between two pairs of beams on top, two ropes
     * between two iron rings in the middle and a stack of beams for the frame between pairs of wheels; all five are
     * counted recipes. The mantlet is a counted wall of planks, two per cell, with an iron ring as the slit frame in the
     * middle of the top row, and a wheel on each side of a beam as the pole below. The cloud ladder is counted too: ladders between two pairs of beams on top,
     * two ropes for the winch between two iron rings in the middle and a stack of beams for the cart between two
     * wheels. Cannon balls are cast from iron, smoke shells are three iron ingots around coal or charcoal with
     * a string on top as the fuse, grapeshot is iron nuggets around an iron ingot, small cannon balls are cast from four iron nuggets, catapult boulders hewn from four cobblestone-like blocks, stone bundles are four of them
     * around a rope, fire pots a brick pot around a fire charge plugged with a wooden button, beehives a skep of wheat
     * around a honeycomb with a rope at the bottom. The repair hammer is a row of iron ingots as the head over an iron
     * ring and a stick as the handle.
     *
     * @param output receiver of the generated recipes and their advancements
     */
    @Override
    public void buildRecipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BALLISTA_ARROW, 2)
                .pattern(" I ")
                .pattern(" S ")
                .pattern("FSF")
                .define('I', Items.IRON_INGOT)
                .define('S', Items.STICK)
                .define('F', Items.FEATHER)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BALLISTA_BOLA)
                .pattern(" N ")
                .pattern(" R ")
                .pattern("N N")
                .define('N', Items.IRON_NUGGET)
                .define('R', CoreItems.ROPE)
                .unlockedBy(getHasName(CoreItems.ROPE), has(CoreItems.ROPE))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BALLISTA)
                .pattern("BBB")
                .pattern("STS")
                .pattern("RWR")
                .define('B', CoreItems.WOODEN_BEAM)
                .define('S', CoreItems.ROPE)
                .define('T', Items.TRIPWIRE_HOOK)
                .define('R', CoreItems.IRON_RING, 2)
                .define('W', CoreItems.WOODEN_BEAM, 4)
                .unlockedBy(getHasName(CoreItems.WOODEN_BEAM), has(CoreItems.WOODEN_BEAM))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CANNON)
                .pattern(" I ")
                .pattern(" F ")
                .pattern("WBW")
                .define('I', Items.IRON_BLOCK, 2)
                .define('F', Items.FLINT_AND_STEEL)
                .define('B', CoreItems.WOODEN_BEAM, 4)
                .define('W', CoreItems.WHEEL)
                .unlockedBy(getHasName(CoreItems.WHEEL), has(CoreItems.WHEEL))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CANNON_BALL, 2)
                .pattern("II")
                .pattern("II")
                .define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CANNON_SMOKE_SHELL, 2)
                .pattern(" S ")
                .pattern("ICI")
                .pattern(" I ")
                .define('I', Items.IRON_INGOT)
                .define('C', ItemTags.COALS)
                .define('S', Items.STRING)
                .unlockedBy("has_coal", has(ItemTags.COALS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CANNON_GRAPESHOT, 2)
                .pattern("NNN")
                .pattern("NIN")
                .pattern("NNN")
                .define('N', Items.IRON_NUGGET)
                .define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.IRON_NUGGET), has(Items.IRON_NUGGET))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.MULTI_BARREL_CANNON)
                .pattern("III")
                .pattern("RFR")
                .pattern("WBW")
                .define('I', Items.IRON_INGOT, 4)
                .define('R', CoreItems.IRON_RING)
                .define('F', Items.FLINT_AND_STEEL)
                .define('B', CoreItems.WOODEN_BEAM, 4)
                .define('W', CoreItems.WHEEL)
                .unlockedBy(getHasName(CoreItems.WHEEL), has(CoreItems.WHEEL))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.MULTI_BARREL_CANNON_BALL, 2)
                .pattern("NN")
                .pattern("NN")
                .define('N', Items.IRON_NUGGET)
                .unlockedBy(getHasName(Items.IRON_NUGGET), has(Items.IRON_NUGGET))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CATAPULT)
                .pattern("RIR")
                .pattern("SBS")
                .pattern("KFK")
                .define('R', CoreItems.IRON_RING)
                .define('I', Items.IRON_BLOCK)
                .define('S', CoreItems.ROPE)
                .define('B', CoreItems.WOODEN_BEAM, 3)
                .define('K', CoreItems.WHEEL, 2)
                .define('F', CoreItems.WOODEN_BEAM, 4)
                .unlockedBy(getHasName(CoreItems.WOODEN_BEAM), has(CoreItems.WOODEN_BEAM))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CATAPULT_BOULDER)
                .pattern("CC")
                .pattern("CC")
                .define('C', ItemTags.STONE_CRAFTING_MATERIALS)
                .unlockedBy("has_stone_crafting_material", has(ItemTags.STONE_CRAFTING_MATERIALS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CATAPULT_STONE_BUNDLE)
                .pattern(" C ")
                .pattern("CRC")
                .pattern(" C ")
                .define('C', ItemTags.STONE_CRAFTING_MATERIALS)
                .define('R', CoreItems.ROPE)
                .unlockedBy(getHasName(CoreItems.ROPE), has(CoreItems.ROPE))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CATAPULT_FIRE_POT)
                .pattern(" W ")
                .pattern("BFB")
                .pattern(" B ")
                .define('W', ItemTags.WOODEN_BUTTONS)
                .define('B', Items.BRICK)
                .define('F', Items.FIRE_CHARGE)
                .unlockedBy(getHasName(Items.FIRE_CHARGE), has(Items.FIRE_CHARGE))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CATAPULT_BEEHIVE)
                .pattern("WWW")
                .pattern("WHW")
                .pattern("WRW")
                .define('W', Items.WHEAT)
                .define('H', Items.HONEYCOMB)
                .define('R', CoreItems.ROPE)
                .unlockedBy(getHasName(Items.HONEYCOMB), has(Items.HONEYCOMB))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BATTERING_RAM)
                .pattern("BIB")
                .pattern("OSO")
                .pattern("KFK")
                .define('O', CoreItems.IRON_RING)
                .define('S', CoreItems.ROPE, 2)
                .define('I', Items.IRON_BLOCK)
                .define('B', CoreItems.WOODEN_BEAM, 2)
                .define('K', CoreItems.WHEEL, 2)
                .define('F', CoreItems.WOODEN_BEAM, 4)
                .unlockedBy(getHasName(CoreItems.WOODEN_BEAM), has(CoreItems.WOODEN_BEAM))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.MANTLET)
                .pattern("PRP")
                .pattern("PPP")
                .pattern("KBK")
                .define('P', ItemTags.PLANKS, 2)
                .define('R', CoreItems.IRON_RING)
                .define('K', CoreItems.WHEEL)
                .define('B', CoreItems.WOODEN_BEAM)
                .unlockedBy(getHasName(CoreItems.WHEEL), has(CoreItems.WHEEL))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CLOUD_LADDER)
                .pattern("BLB")
                .pattern("OSO")
                .pattern("KFK")
                .define('B', CoreItems.WOODEN_BEAM, 2)
                .define('L', Items.LADDER, 4)
                .define('O', CoreItems.IRON_RING)
                .define('S', CoreItems.ROPE, 2)
                .define('K', CoreItems.WHEEL)
                .define('F', CoreItems.WOODEN_BEAM, 4)
                .unlockedBy(getHasName(CoreItems.WOODEN_BEAM), has(CoreItems.WOODEN_BEAM))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.REPAIR_HAMMER)
                .pattern("III")
                .pattern(" R ")
                .pattern(" S ")
                .define('I', Items.IRON_INGOT)
                .define('R', CoreItems.IRON_RING)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(CoreItems.IRON_RING), has(CoreItems.IRON_RING))
                .save(output);
    }
}
