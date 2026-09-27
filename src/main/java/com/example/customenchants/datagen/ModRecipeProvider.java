package com.example.customenchants.datagen;

import com.example.customenchants.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.data.recipes.RecipeCategory;

import java.util.concurrent.CompletableFuture;

/**
 * Demonstrates the datagen path for recipes. The actual shipped recipes (the crystal and the
 * table) live as hand-authored JSON in src/main/resources/data for full control over crafting
 * cost tuning; this provider reproduces the Beyond Crystal recipe as a template.
 */
public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.OCEAN_CRYSTAL.get())
                .pattern(" D ")
                .pattern("DLD")
                .pattern(" D ")
                .define('D', Items.DIAMOND)
                .define('L', Items.LAPIS_LAZULI)
                .unlockedBy("has_diamond", has(Items.DIAMOND))
                .save(output);
    }
}
