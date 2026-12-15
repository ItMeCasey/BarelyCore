package com.itmecasey.barelycore.internal.recipe;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

/** Vanilla shaped recipe behavior with matching restricted to the written orientation. */
public final class SidedShapedRecipe extends ShapedRecipe {
    private static final MapCodec<SidedShapedRecipe> CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
                    CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
                    ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.shape),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
            ).apply(instance, SidedShapedRecipe::new));
    /** Core's own pattern codec: Forge's optional ingredient codec throws on an empty cell. */
    private static final StreamCodec<RegistryFriendlyByteBuf, ShapedRecipePattern> PATTERN = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ShapedRecipePattern::width,
            ByteBufCodecs.VAR_INT, ShapedRecipePattern::height,
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).apply(ByteBufCodecs.list()),
            ShapedRecipePattern::ingredients,
            (width, height, ingredients) -> new ShapedRecipePattern(width, height, ingredients, Optional.empty()));
    private static final StreamCodec<RegistryFriendlyByteBuf, SidedShapedRecipe> STREAM = StreamCodec.composite(
                    CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
                    CraftingBookInfo.STREAM_CODEC, recipe -> recipe.bookInfo,
                    PATTERN, recipe -> recipe.shape,
                    ItemStackTemplate.STREAM_CODEC, recipe -> recipe.result,
                    SidedShapedRecipe::new);
    public static final RecipeSerializer<ShapedRecipe> SERIALIZER = new RecipeSerializer<>(
            CODEC.xmap(recipe -> recipe, recipe -> (SidedShapedRecipe) recipe),
            STREAM.map(recipe -> recipe, recipe -> (SidedShapedRecipe) recipe));

    private final ItemStackTemplate result;
    /** Vanilla keeps its own copy private on some loaders. */
    private final ShapedRecipePattern shape;

    private SidedShapedRecipe(CommonInfo info, CraftingBookInfo book, ShapedRecipePattern pattern, ItemStackTemplate result) {
        super(info, book, pattern, result);
        this.result = result;
        this.shape = pattern;
    }

    @Override
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != getWidth() || input.height() != getHeight()) return false;
        var ingredients = shape.ingredients();
        for (int slot = 0; slot < ingredients.size(); slot++) {
            var ingredient = ingredients.get(slot);
            var stack = input.getItem(slot);
            if (ingredient.isPresent() ? !ingredient.get().test(stack) : !stack.isEmpty()) return false;
        }
        return true;
    }
}
