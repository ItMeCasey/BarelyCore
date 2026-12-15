package com.itmecasey.barelycore.api.compat;

import net.minecraft.world.item.ItemStack;

/**
 * A block's item storage on any loader. The storage behind it decides which slots accept what, their limits and what
 * may be taken out. With {@code simulate} nothing changes and the result says what would have happened.
 */
public interface BarelyCoreItemStorage {
    int size();

    /** A copy of what a slot holds; empty when the slot is empty. */
    ItemStack getStack(int slot);

    /** Inserts into any slot that accepts the stack; returns a copy of what did not fit. */
    ItemStack insert(ItemStack stack, boolean simulate);

    /** Inserts into one slot; returns a copy of what did not fit. */
    ItemStack insertSlot(int slot, ItemStack stack, boolean simulate);

    /** Extracts up to {@code amount} from one slot; returns what was taken. */
    ItemStack extract(int slot, int amount, boolean simulate);
}
