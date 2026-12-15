package com.itmecasey.barelycore.internal.compat;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.crafting.Recipe;

/** The recipe API as Minecraft 26.4 names it. */
public final class RecipeCompat {
    private RecipeCompat() {}

    public static Codec<Recipe<?>> codec() {
        return Recipe.DIRECT_CODEC;
    }
}
