package com.itmecasey.barelycore.internal.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

/** Vanilla shaped recipe behavior with matching restricted to the written orientation. */
public final class SidedShapedRecipe extends ShapedRecipe {
    private static final MapCodec<SidedShapedRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            com.mojang.serialization.Codec.STRING.optionalFieldOf("group", "").forGetter(ShapedRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(ShapedRecipe::category),
            ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.shape),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
            com.mojang.serialization.Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(ShapedRecipe::showNotification)
    ).apply(instance, SidedShapedRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, SidedShapedRecipe> STREAM = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ShapedRecipe::getGroup,
            CraftingBookCategory.STREAM_CODEC, ShapedRecipe::category,
            ShapedRecipePattern.STREAM_CODEC, recipe -> recipe.shape,
            ItemStack.STREAM_CODEC, recipe -> recipe.result,
            ByteBufCodecs.BOOL, ShapedRecipe::showNotification,
            SidedShapedRecipe::new);
    public static final RecipeSerializer<SidedShapedRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<SidedShapedRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SidedShapedRecipe> streamCodec() {
            return STREAM;
        }
    };

    private final ShapedRecipePattern shape;
    private final ItemStack result;

    private SidedShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result,
            boolean notify) {
        super(group, category, pattern, result, notify);
        this.shape = pattern;
        this.result = result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != getWidth() || input.height() != getHeight()) return false;
        var ingredients = shape.ingredients();
        for (int slot = 0; slot < ingredients.size(); slot++) {
            if (!ingredients.get(slot).test(input.getItem(slot))) return false;
        }
        return true;
    }
}
