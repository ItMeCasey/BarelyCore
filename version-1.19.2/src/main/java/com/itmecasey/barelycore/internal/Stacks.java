package com.itmecasey.barelycore.internal;

import net.minecraft.world.item.ItemStack;

public final class Stacks {
    private Stacks() {
    }

    public static ItemStack one(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    public static ItemStack withCount(ItemStack stack, int count) {
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }
}
