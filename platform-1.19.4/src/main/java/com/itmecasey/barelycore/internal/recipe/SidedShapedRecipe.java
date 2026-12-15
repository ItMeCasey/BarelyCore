package com.itmecasey.barelycore.internal.recipe;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** Vanilla shaped recipe behavior with matching restricted to the written orientation. */
public final class SidedShapedRecipe extends ShapedRecipe {
    public static final RecipeSerializer<SidedShapedRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public SidedShapedRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new SidedShapedRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
        }

        @Override
        public SidedShapedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new SidedShapedRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, SidedShapedRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
        }
    };

    private SidedShapedRecipe(ShapedRecipe vanilla) {
        super(vanilla.getId(), vanilla.getGroup(), vanilla.category(), vanilla.getWidth(), vanilla.getHeight(),
                vanilla.getIngredients(), vanilla.getResultItem(null), vanilla.showNotification());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        // The pattern may sit anywhere in the grid, but never mirrored.
        for (int left = 0; left <= grid.getWidth() - getWidth(); left++) {
            for (int top = 0; top <= grid.getHeight() - getHeight(); top++) {
                if (at(grid, left, top)) return true;
            }
        }
        return false;
    }

    private boolean at(CraftingContainer grid, int left, int top) {
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                int col = x - left, row = y - top;
                var ingredient = col >= 0 && row >= 0 && col < getWidth() && row < getHeight()
                        ? getIngredients().get(col + row * getWidth()) : net.minecraft.world.item.crafting.Ingredient.EMPTY;
                if (!ingredient.test(grid.getItem(x + y * grid.getWidth()))) return false;
            }
        }
        return true;
    }
}
